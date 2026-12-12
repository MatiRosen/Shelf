import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import tests_before_pr  # noqa: E402


class FakeRunner:
    """Records the commands it gets and answers with the exit code configured for each one."""

    def __init__(self, failing: str = "", output: str = ""):
        self.failing = failing
        self.output = output
        self.commands = []

    def __call__(self, command, cwd):
        self.commands.append(command)
        if self.failing and self.failing in " ".join(command):
            return 1, self.output
        return 0, ""


class OpensPullRequestTest(unittest.TestCase):
    def test_detects_gh_pr_create(self):
        self.assertTrue(tests_before_pr.opens_pull_request('gh pr create --base develop --title "x"'))
        self.assertTrue(tests_before_pr.opens_pull_request("git push -u origin feature/x && gh pr create --fill"))

    def test_ignores_other_gh_commands(self):
        for command in ("gh pr view 3", "gh pr list", "gh pr merge 3", "gh issue create"):
            with self.subTest(command=command):
                self.assertFalse(tests_before_pr.opens_pull_request(command))

    def test_also_matches_a_mention_inside_another_command(self):
        # Accepted trade-off: running the tests one extra time is harmless, missing a PR is not.
        self.assertTrue(tests_before_pr.opens_pull_request("git commit -m 'docs: explain gh pr create'"))


class GradleCommandTest(unittest.TestCase):
    def test_uses_the_batch_wrapper_by_absolute_path_on_windows(self):
        command = tests_before_pr.gradle_command("C:/repo", "win32")
        self.assertEqual(["cmd", "/c"], command[:2])
        self.assertEqual(Path("C:/repo") / "gradlew.bat", Path(command[2]))

    def test_uses_the_shell_wrapper_by_absolute_path_elsewhere(self):
        command = tests_before_pr.gradle_command("/repo", "linux")
        self.assertEqual(Path("/repo") / "gradlew", Path(command[0]))
        self.assertIn("testDebugUnitTest", command)


class FirstFailureTest(unittest.TestCase):
    def test_returns_none_when_every_check_passes(self):
        runner = FakeRunner()
        self.assertIsNone(tests_before_pr.first_failure("/repo", runner, "linux", "python3"))
        self.assertEqual(2, len(runner.commands))

    def test_reports_the_failing_check_with_the_end_of_its_output(self):
        output = "\n".join(f"line {n}" for n in range(100))
        runner = FakeRunner(failing="gradlew", output=output)
        problem = tests_before_pr.first_failure("/repo", runner, "linux", "python3")
        self.assertIn("./gradlew testDebugUnitTest failed", problem)
        self.assertIn("line 99", problem)
        self.assertNotIn("line 59\n", problem)

    def test_stops_at_the_first_failure(self):
        runner = FakeRunner(failing="unittest")
        problem = tests_before_pr.first_failure("/repo", runner, "linux", "python3")
        self.assertIn("hook tests failed", problem)
        self.assertEqual(1, len(runner.commands))


if __name__ == "__main__":
    unittest.main()
