"""PreToolUse hook (Bash): keeps git flow and Conventional Commits.

- Blocks `git commit` on `main` or `develop`, unless it concludes a merge.
- Blocks `git push` to `main` or `develop`, in any refspec form. Those branches only change through pull requests.
  A refspec that names them counts (`develop`, `HEAD:main`, `+refs/heads/develop`); so do `HEAD`, `@`, no refspec and
  a name the shell computes (`$(git branch --show-current)`) while one of them is checked out; `--all`, `--mirror`
  and `:`, which push every branch; and a refspec glob that matches them. A push of tags alone is allowed.
- Blocks commit messages whose subject does not follow Conventional Commits or is longer than 72 characters.

`git` is found with any global options (`git -C app --no-pager push`) and inside `bash -c`, `eval`, `$(...)` and
backticks. Quoted text and heredoc bodies are only text, so a commit message or a PR body can mention
`git push origin main`.

Other subcommands that create commits locally (`merge`, `cherry-pick`, `revert`, `rebase`) are not checked: those
commits cannot reach `main` or `develop` on GitHub, because pushing to them is blocked.
"""

import fnmatch
import os
import re
import shlex
import sys
from pathlib import Path
from typing import List, Optional, Tuple

sys.path.insert(0, str(Path(__file__).resolve().parent))
import hook_io  # noqa: E402

PROTECTED_BRANCHES = {"main", "develop"}
# A refspec with one of these names pushes the branch that is checked out (`git push origin HEAD`).
CURRENT_BRANCH_NAMES = {"HEAD", "@"}
MAX_SUBJECT_LENGTH = 72
CONVENTIONAL_SUBJECT = re.compile(
    r"^(feat|fix|docs|style|refactor|perf|test|build|ci|chore|revert)"
    r"(\([a-z0-9][a-z0-9._/-]*\))?!?: \S.*$"
)
# Global options git reads before the subcommand (`git -C app --no-pager push`). These take their value as the next
# word; any other option is a single word (`--no-pager`, `-p`, `--git-dir=.git`).
GIT_OPTIONS_WITH_VALUE = ("-C", "-c", "--git-dir", "--work-tree", "--namespace", "--config-env", "--attr-source")
SHELL_WORD = r"(?:\"[^\"]*\"|'[^']*'|\S+)"
GIT_OPTION = (
    r"(?:(?:" + "|".join(map(re.escape, GIT_OPTIONS_WITH_VALUE)) + r")\s+" + SHELL_WORD
    + r"|-[\w-]+(?:=" + SHELL_WORD + r")?)"
)
GIT_SUBCOMMAND = re.compile(r"\bgit(?P<options>(?:\s+" + GIT_OPTION + r")*)\s+(?P<sub>commit|push)\b")
HEREDOC_START = re.compile(r"<<-?\s*['\"]?(\w+)['\"]?")
# An unquoted run of these characters is a shell operator: a redirection (`>`, `2>&1`, `<<'EOF'`) when it has `<` or
# `>`, otherwise the end of a command (`&&`, `;`, `|`, a newline, or the `)` or backtick that closes a substitution).
SHELL_OPERATOR_CHARS = "();<>|&`\n"
# Short options of `git commit` that take no value, so other options can follow them in the same word (`-am`, `-qsm`).
# Any other letter takes the rest of the word as its value, or the next word when it is last. That includes `-S` and
# `-u`: their value is optional and has to be glued to them, so `-Sm "x"` signs with the key id "m" and gives no message.
COMMIT_FLAGS_WITHOUT_VALUE = set("aeinopqsvz")
# Options of `git push` that push every local branch, main and develop included.
PUSH_EVERY_BRANCH_OPTIONS = {"--all", "--branches", "--mirror"}
# Options of `git push` whose value is the next word, so that word is neither the remote nor a refspec.
PUSH_OPTIONS_WITH_VALUE = {"-o", "--push-option", "--repo", "--receive-pack", "--exec"}
# A quoted string right after these runs as a command, so its content is checked instead of masked.
SHELL_WRAPPER_BEFORE = re.compile(r"(?:\b(?:ba|z)?sh(?:\s+-\w+)*?\s+-\w*c\w*|\beval)\s+$")


def subject_problem(subject: str) -> Optional[str]:
    """Returns why a commit subject is not acceptable, or None when it is fine."""
    if not CONVENTIONAL_SUBJECT.match(subject):
        return (
            f'Commit subject "{subject}" does not follow Conventional Commits. '
            "Use `type(scope): description` with type one of feat, fix, docs, style, refactor, perf, test, "
            "build, ci, chore, revert."
        )
    if len(subject) > MAX_SUBJECT_LENGTH:
        return f"Commit subject is {len(subject)} characters long; keep it at {MAX_SUBJECT_LENGTH} or fewer."
    return None


def first_line_after_heredoc(text: str) -> Optional[str]:
    """The first non-empty line of the heredoc body in text, if text opens one."""
    match = HEREDOC_START.search(text)
    if not match:
        return None
    body = text[match.end():].split("\n")[1:]
    for line in body:
        if line.strip() == match.group(1):
            return None
        if line.strip():
            return line.strip()
    return None


def mask_literals(command: str) -> str:
    """Blanks out quoted text and heredoc bodies, keeping the length and the newlines.

    A commit message or a PR body can mention `git push origin main`; only the commands themselves must be checked.
    What the shell runs is kept, so it is still checked: command substitutions (`$(...)` and backticks, also inside
    double quotes) and strings run as commands (`bash -c "..."`, `eval "..."`), which are masked recursively.
    Positions in the masked text match positions in the original, so parsing still reads the original.
    """
    chars = list(command)
    length = len(command)

    def blank(start: int, end: int) -> None:
        for k in range(start, min(end, length)):
            if chars[k] != "\n":
                chars[k] = " "

    def heredoc_body(heredoc: "re.Match[str]") -> int:
        """Blanks the body of the heredoc that heredoc opens; returns the position of its closing line."""
        body_start = command.find("\n", heredoc.end())
        if body_start == -1:
            return heredoc.end()
        end = length
        position = body_start + 1
        while position < length:
            line_end = command.find("\n", position)
            line_end = length if line_end == -1 else line_end
            if command[position:line_end].strip() == heredoc.group(1):
                end = position
                break
            position = line_end + 1
        blank(body_start + 1, end)
        return end

    def double_quoted(i: int) -> int:
        """Blanks the text of the double-quoted string whose content starts at i, but not the command substitutions
        in it, which run. Returns the position of the closing quote."""
        while i < length and command[i] != '"':
            if command[i] == "\\":
                blank(i, i + 2)
                i += 2
            elif command.startswith("$(", i):
                i = code(i + 2, ")") + 1
            elif command[i] == "`":
                i = code(i + 1, "`") + 1
            else:
                blank(i, i + 1)
                i += 1
        return i

    def code(i: int, closer: str = "") -> int:
        """Masks the literals in the shell code from i up to closer (the `)` of a `$(`, or a backtick), or to the end
        when there is no closer. Returns the position of closer, or the length of the command."""
        depth = 0  # parentheses opened inside a `$(...)`, such as a subshell
        while i < length:
            char = command[i]
            if char == "\\":
                i += 2
            elif char == closer and depth == 0:
                return i
            elif char in ("'", '"'):
                if char == '"':
                    end = double_quoted(i + 1)
                else:
                    end = command.find("'", i + 1)
                    end = length if end == -1 else end
                if SHELL_WRAPPER_BEFORE.search(command, 0, i):
                    chars[i + 1:end] = mask_literals(command[i + 1:end])
                elif char == "'":
                    blank(i + 1, end)
                i = end + 1
            elif command.startswith("$(", i):
                i = code(i + 2, ")") + 1
            elif char == "`":
                i = code(i + 1, "`") + 1
            elif command.startswith("<<<", i):  # a here-string, not a heredoc: the quoted word after it is masked
                i += 3
            elif HEREDOC_START.match(command, i):
                i = heredoc_body(HEREDOC_START.match(command, i))
            else:
                depth += {"(": 1, ")": -1}.get(char, 0)
                i += 1
        return length

    code(0)
    return "".join(chars)


def command_words(text: str) -> List[str]:
    """The words of the shell command at the start of text, up to where that command ends: `&&`, `;`, `|`, a newline,
    or the `)` or backtick that closes a substitution around it. Redirections (`2>&1`, `> push.log`) are left out.

    A command nested in `bash -c "..."` ends with the wrapper's closing quote, which leaves the quotes unbalanced: then
    the text up to that last quote is read instead.
    """
    text = text.replace("\\\n", "")  # line continuations
    last_quote = max(text.rfind('"'), text.rfind("'"))
    for candidate in (text, text[:last_quote]) if last_quote >= 0 else (text,):
        lexer = shlex.shlex(candidate, posix=True, punctuation_chars=SHELL_OPERATOR_CHARS)
        lexer.whitespace_split = True
        lexer.whitespace = " \t\r"  # a newline ends the command, so it is read as an operator
        words: List[str] = []
        redirect_target = False
        try:
            for token in lexer:  # one at a time: the rest of the text, past the end of the command, is never read
                if token and not token.strip(SHELL_OPERATOR_CHARS):
                    if "<" not in token and ">" not in token:
                        return words
                    if words and words[-1].isdigit():
                        words.pop()  # the 2 of 2>&1
                    redirect_target = True
                elif redirect_target:
                    redirect_target = False
                else:
                    words.append(token)
        except ValueError:
            continue
        return words
    return []


def short_option_with_value(word: str) -> Tuple[str, str]:
    """For a word of `git commit` short options (`-m`, `-am`, `-qmfix: x`, `-F-`), the first option in it that takes a
    value and the rest of the word after that option, which is the value when it is not empty. ("", "") when every
    option in the word is a flag."""
    for position in range(1, len(word)):
        if word[position] not in COMMIT_FLAGS_WITHOUT_VALUE:
            return word[position], word[position + 1:]
    return "", ""


def commit_subject(command: str, commit_start: int) -> Optional[str]:
    """Extracts the subject of the message passed to the `git commit` that starts at commit_start.

    Handles `-m "..."`, `-am "..."`, `-m "$(cat <<'EOF' ... EOF)"`, `--message=...` and `-F -` with a heredoc. Returns
    None when the message comes from an editor or a file, so it cannot be checked here.
    """
    segment = command[commit_start:]
    tokens = command_words(segment)
    for index, token in enumerate(tokens):
        following = tokens[index + 1] if index + 1 < len(tokens) else None
        message = None
        if token == "--message":
            message = following
        elif token.startswith("--message="):
            message = token[len("--message="):]
        elif token == "--file=-" or (token == "--file" and following == "-"):
            return first_line_after_heredoc(segment)
        elif token.startswith("-") and not token.startswith("--"):
            option, glued_value = short_option_with_value(token)
            value = glued_value or following
            if option == "m":
                message = value
            elif option == "F" and value == "-":
                return first_line_after_heredoc(segment)
        if message is not None:
            from_heredoc = first_line_after_heredoc(message)
            if from_heredoc is not None:
                return from_heredoc
            lines = [line.strip() for line in message.split("\n") if line.strip()]
            return lines[0] if lines else ""
    return None


def push_arguments(command: str, push_start: int) -> List[str]:
    """The arguments of the `git push` that starts at push_start, up to the end of that command."""
    return command_words(command[push_start:])[1:]  # skip "push"


def push_targets(command: str, push_start: int) -> List[str]:
    """The branch names a `git push` writes to, taken from its refspecs (`main`, `HEAD:main`, `+develop`).

    `HEAD` and `@` come back as they are: they name the current branch, which the caller resolves. A name can be a
    pattern: `*` for a push of every branch (`--all`, the matching refspec `:`), or a refspec glob such as `feature/*`.
    """
    arguments = push_arguments(command, push_start)
    positional = [
        argument
        for index, argument in enumerate(arguments)
        if not argument.startswith("-") and (index == 0 or arguments[index - 1] not in PUSH_OPTIONS_WITH_VALUE)
    ]
    refspecs = positional[1:]  # the first positional argument is the remote
    targets = ["*"] if any(argument in PUSH_EVERY_BRANCH_OPTIONS for argument in arguments) else []
    for refspec in refspecs:
        source, _, destination = refspec.lstrip("+").partition(":")
        destination = (destination or source).replace("refs/heads/", "")
        targets.append(destination or "*")  # `:` alone pushes every branch that exists on both sides
    return targets


def git_directory(git_options: str, repo_dir: str) -> str:
    """The directory a git command runs in: repo_dir, moved by each `-C <path>` in its global options in turn, as git
    does (a relative path is relative to the directory before it)."""
    directory = repo_dir
    words = command_words(git_options)
    for option, value in zip(words, words[1:]):
        if option == "-C":
            directory = os.path.join(directory, hook_io.native_path(value))
    return directory


def check(command: str, repo_dir: str) -> Optional[str]:
    """Returns the reason to block the command, or None to let it run."""
    for match in GIT_SUBCOMMAND.finditer(mask_literals(command)):
        target_dir = git_directory(command[match.start("options"):match.end("options")], repo_dir)
        if match.group("sub") == "commit":
            problem = check_commit(command, match.start("sub"), target_dir)
        else:
            problem = check_push(command, match.start("sub"), target_dir)
        if problem:
            return problem
    return None


def check_commit(command: str, commit_start: int, repo_dir: str) -> Optional[str]:
    merging = hook_io.git(repo_dir, "rev-parse", "-q", "--verify", "MERGE_HEAD") is not None
    branch = hook_io.git(repo_dir, "rev-parse", "--abbrev-ref", "HEAD")
    if branch in PROTECTED_BRANCHES and not merging:
        return (
            f"Do not commit on `{branch}`. Create a branch from develop first: "
            "`git checkout develop && git checkout -b feature/<name>` (git flow, CLAUDE.md rule 9)."
        )
    if merging:
        return None
    subject = commit_subject(command, commit_start)
    return subject_problem(subject) if subject is not None else None


def names_current_branch(target: str) -> bool:
    """Whether a push target stands for the branch that is checked out: `HEAD`, `@`, or a name the shell computes
    (`$BRANCH`, `"$(git branch --show-current)"`). A computed name cannot be read here, and the current branch is what
    such a command is usually written to push."""
    return target in CURRENT_BRANCH_NAMES or "$" in target or "`" in target


def check_push(command: str, push_start: int, repo_dir: str) -> Optional[str]:
    targets = push_targets(command, push_start)
    if not targets and "--tags" in push_arguments(command, push_start):
        return None  # tags only: a refspec next to --tags is still pushed, so it is checked below
    targets = targets or ["HEAD"]  # no refspec: git pushes the current branch
    if any(names_current_branch(target) for target in targets):
        current = hook_io.git(repo_dir, "rev-parse", "--abbrev-ref", "HEAD")
        targets = [current if names_current_branch(target) else target for target in targets]
    protected = [
        branch
        for branch in sorted(PROTECTED_BRANCHES)
        if any(target and fnmatch.fnmatchcase(branch, target) for target in targets)
    ]
    if protected:
        return (
            f"Do not push to `{protected[0]}`. Push a feature/release/hotfix branch and open a pull request "
            "(git flow, CLAUDE.md rule 9)."
        )
    return None


def main() -> None:
    data = hook_io.read_input()
    command = hook_io.bash_command(data)
    if not command:
        return
    problem = check(command, hook_io.working_dir(data))
    if problem:
        hook_io.block(problem)


if __name__ == "__main__":
    main()
