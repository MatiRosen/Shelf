import os
import shutil
import stat
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import gitflow_guard  # noqa: E402


WORK_DIR = tempfile.mkdtemp(prefix="shelf-hook-test-")


def tearDownModule():
    # git writes its objects read-only, which stops a plain rmtree on Windows.
    def make_writable_and_retry(function, path, _):
        os.chmod(path, stat.S_IWRITE)
        function(path)

    if sys.version_info >= (3, 12):
        shutil.rmtree(WORK_DIR, onexc=make_writable_and_retry)
    else:
        shutil.rmtree(WORK_DIR, onerror=make_writable_and_retry)


def make_repo(branch: str) -> str:
    """Creates a git repository with one commit, checked out on branch. Removed when the module finishes."""
    repo = tempfile.mkdtemp(dir=WORK_DIR)
    run = lambda *args: subprocess.run(["git", "-C", repo, *args], check=True, capture_output=True)  # noqa: E731
    run("init", "-q", "-b", "main")
    run("-c", "user.email=test@example.com", "-c", "user.name=Test", "commit", "-q", "--allow-empty", "-m", "chore: init")
    if branch != "main":
        run("checkout", "-q", "-b", branch)
    return repo


class SubjectProblemTest(unittest.TestCase):
    def test_accepts_conventional_subjects(self):
        for subject in (
            "feat(cart): add clear cart button",
            "fix: keep the search query on rotation",
            "refactor(catalog)!: split the product mapper",
            "chore(claude): add the /release skill",
        ):
            with self.subTest(subject=subject):
                self.assertIsNone(gitflow_guard.subject_problem(subject))

    def test_rejects_subjects_without_a_known_type(self):
        for subject in ("Add cart", "feature: add cart", "feat add cart", "feat(Cart): add cart", "wip"):
            with self.subTest(subject=subject):
                self.assertIn("Conventional Commits", gitflow_guard.subject_problem(subject))

    def test_rejects_subjects_longer_than_72_characters(self):
        subject = "feat(cart): " + "x" * 61
        self.assertEqual(73, len(subject))
        self.assertIn("72", gitflow_guard.subject_problem(subject))


class CommitSubjectTest(unittest.TestCase):
    def subject(self, command: str):
        return gitflow_guard.commit_subject(command, command.index("commit"))

    def test_reads_dash_m_message(self):
        self.assertEqual("feat: add cart", self.subject('git commit -m "feat: add cart"'))

    def test_reads_the_first_line_of_a_multiline_message(self):
        self.assertEqual("fix: x", self.subject("git commit -m 'fix: x\n\nbody'"))

    def test_reads_message_equals_form(self):
        self.assertEqual("docs: readme", self.subject('git commit --message="docs: readme"'))

    def test_reads_cat_heredoc_inside_dash_m(self):
        command = "git commit -m \"$(cat <<'EOF'\nfeat(cart): add totals\n\nBody.\nEOF\n)\""
        self.assertEqual("feat(cart): add totals", self.subject(command))

    def test_reads_heredoc_passed_with_dash_f(self):
        command = "git commit -q -F - <<'EOF'\ntest: cover the mapper\n\nBody\nEOF"
        self.assertEqual("test: cover the mapper", self.subject(command))

    def test_reads_dash_m_at_the_end_of_combined_short_options(self):
        for command in (
            'git commit -am "feat: x"',
            'git commit -qm "feat: x"',
            'git commit -a -svm "feat: x"',
            "git commit -amfeat:' x'",
            'git commit -mfeat:" x"',
            'git commit -uno -m "feat: x"',
        ):
            with self.subTest(command=command):
                self.assertEqual("feat: x", self.subject(command))

    def test_an_option_with_a_value_takes_the_rest_of_the_word(self):
        # -S and -u take an optional value glued to them: `-Sm` signs with the key id "m", the message is not given.
        for command in ('git commit -Sm "feat: x"', 'git commit -um "feat: x"', 'git commit -C HEAD -tm "feat: x"'):
            with self.subTest(command=command):
                self.assertIsNone(self.subject(command))

    def test_returns_none_when_the_message_comes_from_an_editor(self):
        self.assertIsNone(self.subject("git commit --amend --no-edit"))

    def test_stops_at_the_next_command(self):
        self.assertIsNone(self.subject('git commit && echo -m "nope"'))


class PushTargetsTest(unittest.TestCase):
    def targets(self, command: str):
        return gitflow_guard.push_targets(command, command.index("push"))

    def test_plain_branch(self):
        self.assertEqual(["feature/cart"], self.targets("git push -u origin feature/cart"))

    def test_refspec_destination(self):
        self.assertEqual(["main"], self.targets("git push origin HEAD:refs/heads/main"))

    def test_forced_refspec(self):
        self.assertEqual(["develop"], self.targets("git push origin +develop"))

    def test_no_refspec(self):
        self.assertEqual([], self.targets("git push"))

    def test_every_branch_is_a_wildcard(self):
        self.assertEqual(["*"], self.targets("git push --all"))
        self.assertEqual(["*"], self.targets("git push origin :"))
        self.assertEqual(["*", "feature/*"], self.targets("git push origin refs/heads/*:refs/heads/* feature/*"))

    def test_leaves_out_redirections(self):
        self.assertEqual(["feature/x"], self.targets("git push origin feature/x 2>&1 > push.log"))
        self.assertEqual([], self.targets("git push 2>&1 | tail -3"))

    def test_leaves_out_the_values_of_push_options(self):
        self.assertEqual(["feature/x"], self.targets("git push -o ci.skip --repo origin origin feature/x"))

    def test_stops_at_the_end_of_the_line_but_not_at_a_line_continuation(self):
        self.assertEqual([], self.targets("git push origin\ngit log develop"))
        self.assertEqual(["develop"], self.targets("git push \\\n  origin \\\n  develop"))


class CheckTest(unittest.TestCase):
    def test_blocks_commits_on_protected_branches(self):
        for branch in ("main", "develop"):
            with self.subTest(branch=branch):
                problem = gitflow_guard.check('git commit -m "feat: x"', make_repo(branch))
                self.assertIn(f"Do not commit on `{branch}`", problem)

    def test_allows_conventional_commits_on_feature_branches(self):
        self.assertIsNone(gitflow_guard.check('git add . && git commit -m "feat: x"', make_repo("feature/x")))

    def test_blocks_bad_subjects_on_feature_branches(self):
        problem = gitflow_guard.check('git commit -m "update stuff"', make_repo("feature/x"))
        self.assertIn("Conventional Commits", problem)

    def test_blocks_bad_subjects_given_with_combined_short_options(self):
        repo = make_repo("feature/x")
        for command in ('git commit -am "update stuff"', 'git commit -qm "update stuff"'):
            with self.subTest(command=command):
                self.assertIn("Conventional Commits", gitflow_guard.check(command, repo))

    def test_honors_dash_c_directory(self):
        repo = make_repo("develop")
        problem = gitflow_guard.check(f'git -C "{repo}" commit -m "feat: x"', tempfile.gettempdir())
        self.assertIn("Do not commit on `develop`", problem)

    def test_reads_any_global_options_before_the_subcommand(self):
        repo = make_repo("develop")
        for command in (
            "git --no-pager push origin develop",
            "git -c x=y -C . push origin develop",
            "git -p --git-dir=.git --work-tree . --namespace=x --no-replace-objects push",
            'git --bare -c "user.name=A B" commit -m "feat: x"',
        ):
            with self.subTest(command=command):
                self.assertIn("develop", gitflow_guard.check(command, repo))

    def test_resolves_each_dash_c_against_the_previous_directory_as_git_does(self):
        repo = Path(make_repo("develop"))
        self.assertIn("Do not push to `develop`", gitflow_guard.check(f'git -C "{repo.name}" push', str(repo.parent)))
        command = f'git -C "{repo.parent}" --no-pager -C {repo.name} push'
        self.assertIn("Do not push to `develop`", gitflow_guard.check(command, tempfile.gettempdir()))

    def test_blocks_pushes_to_protected_branches(self):
        repo = make_repo("feature/x")
        for command in ("git push origin main", "git push origin HEAD:develop", "git push origin --delete main"):
            with self.subTest(command=command):
                self.assertIn("Do not push", gitflow_guard.check(command, repo))

    def test_blocks_a_bare_push_from_a_protected_branch(self):
        self.assertIn("Do not push to `main`", gitflow_guard.check("git push", make_repo("main")))

    def test_resolves_head_and_at_to_the_current_branch(self):
        repo = make_repo("develop")
        for command in ("git push -u origin HEAD", "git push origin @", "git push origin +HEAD", "git push origin @:main"):
            with self.subTest(command=command):
                self.assertIn("Do not push to", gitflow_guard.check(command, repo))
        self.assertIsNone(gitflow_guard.check("git push -u origin HEAD", make_repo("feature/x")))

    def test_allows_feature_branch_and_tag_pushes(self):
        repo = make_repo("feature/x")
        for command in ("git push -u origin feature/x", "git push origin v1.0.0", "git push --tags"):
            with self.subTest(command=command):
                self.assertIsNone(gitflow_guard.check(command, repo))

    def test_tags_only_skip_the_check_when_the_push_has_no_refspec(self):
        repo = make_repo("develop")
        for command in ("git push --tags origin develop", "git push origin develop && git push --tags"):
            with self.subTest(command=command):
                self.assertIn("Do not push to `develop`", gitflow_guard.check(command, repo))
        for command in ("git push --tags", "git push origin --tags", "git push origin v1.0.0"):
            with self.subTest(command=command):
                self.assertIsNone(gitflow_guard.check(command, repo))

    def test_takes_refspecs_the_shell_computes_as_the_current_branch(self):
        repo = make_repo("develop")
        for command in (
            'git push -u origin "$(git branch --show-current)"',
            "git push -u origin $(git branch --show-current)",
            'git push origin "$BRANCH"',
            "git push origin HEAD:${TARGET}",
        ):
            with self.subTest(command=command):
                self.assertIn("Do not push to `develop`", gitflow_guard.check(command, repo))
        command = 'git push -u origin "$(git branch --show-current)"'
        self.assertIsNone(gitflow_guard.check(command, make_repo("feature/x")))

    def test_blocks_pushes_that_update_every_branch(self):
        repo = make_repo("feature/x")
        for command in (
            "git push --all",
            "git push origin --branches",
            "git push --mirror origin",
            "git push origin :",
            "git push origin +:",
            "git push origin 'refs/heads/*:refs/heads/*'",
        ):
            with self.subTest(command=command):
                self.assertIn("Do not push to", gitflow_guard.check(command, repo))
        self.assertIsNone(gitflow_guard.check("git push origin 'refs/heads/feature/*'", repo))

    def test_redirections_and_option_values_are_not_refspecs(self):
        repo = make_repo("develop")
        for command in (
            "git push 2>&1 | tail -3",
            "git push -u origin > push.log",
            "git push -o ci.skip origin",
            "git push \\\n  origin",
        ):
            with self.subTest(command=command):
                self.assertIn("Do not push to `develop`", gitflow_guard.check(command, repo))

    def test_a_push_ends_at_the_end_of_its_line(self):
        self.assertIsNone(gitflow_guard.check("git push origin feature/x\necho develop", make_repo("feature/x")))

    def test_ignores_other_commands(self):
        self.assertIsNone(gitflow_guard.check("./gradlew testDebugUnitTest", make_repo("main")))

    def test_ignores_git_commands_quoted_inside_messages(self):
        repo = make_repo("feature/x")
        for command in (
            "git commit -F - <<'EOF'\ndocs: explain releases\n\nNever run git push origin main by hand.\nEOF",
            'git commit -m "docs: explain releases" -m "Never run git push origin main by hand."',
            'gh pr create --base develop --body "Do not git commit on develop or git push origin main."',
        ):
            with self.subTest(command=command):
                self.assertIsNone(gitflow_guard.check(command, repo))

    def test_checks_commands_nested_in_shell_wrappers(self):
        for command in (
            'bash -c "git push origin main"',
            "sh -c 'cd app && git push origin develop'",
            'eval "git push origin main"',
        ):
            with self.subTest(command=command):
                self.assertIn("Do not push to", gitflow_guard.check(command, make_repo("feature/x")))
        self.assertIn("Do not commit on `main`", gitflow_guard.check("bash -lc 'git commit --amend --no-edit'", make_repo("main")))

    def test_checks_commands_run_by_command_substitutions(self):
        repo = make_repo("develop")
        for command in (
            'out="$(git push origin develop)"',
            'out="`git push origin develop`"',
            "out=`git push origin develop`",
            'echo "pushed: $(git push 2>&1)" && echo done',
            'echo "$(echo "$(git push origin develop)")"',
            'echo "$(cd app && git commit -m "feat: x")"',
        ):
            with self.subTest(command=command):
                self.assertIn("develop", gitflow_guard.check(command, repo))

    def test_still_ignores_the_text_around_and_inside_substitutions(self):
        repo = make_repo("feature/x")
        for command in (
            "git commit -m \"$(cat <<'EOF'\nfeat(cart): add totals :)\n\nNever git push origin main.\nEOF\n)\"",
            "gh pr create --title \"feat: x\" --body \"$(cat <<'EOF'\nDo not git push origin develop) by hand.\nEOF\n)\"",
            'echo "$(date): do not git push origin main" \'nor `git push origin develop`\'',
        ):
            with self.subTest(command=command):
                self.assertIsNone(gitflow_guard.check(command, repo))

    def test_a_here_string_does_not_hide_the_commands_after_it(self):
        command = 'grep -c x <<< "hello world"\ngit push origin main'
        self.assertIn("Do not push to `main`", gitflow_guard.check(command, make_repo("feature/x")))

    def test_still_checks_real_commands_after_a_heredoc(self):
        command = "cat > notes.txt <<'EOF'\ngit push origin main\nEOF\ngit push origin develop"
        self.assertIn("Do not push to `develop`", gitflow_guard.check(command, make_repo("feature/x")))


if __name__ == "__main__":
    unittest.main()
