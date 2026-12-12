"""PreToolUse hook (Bash): keeps git flow and Conventional Commits.

- Blocks `git commit` on `main` or `develop`, unless it concludes a merge.
- Blocks `git push` to `main` or `develop`. Those branches only change through pull requests. Tags can be pushed.
- Blocks commit messages whose subject does not follow Conventional Commits or is longer than 72 characters.
"""

import re
import shlex
import sys
from pathlib import Path
from typing import List, Optional

sys.path.insert(0, str(Path(__file__).resolve().parent))
import hook_io  # noqa: E402

PROTECTED_BRANCHES = {"main", "develop"}
MAX_SUBJECT_LENGTH = 72
CONVENTIONAL_SUBJECT = re.compile(
    r"^(feat|fix|docs|style|refactor|perf|test|build|ci|chore|revert)"
    r"(\([a-z0-9][a-z0-9._/-]*\))?!?: \S.*$"
)
GIT_SUBCOMMAND = re.compile(r"\bgit(?:\s+-C\s+(?P<dir>\"[^\"]+\"|'[^']+'|\S+))?(?:\s+-c\s+\S+)*\s+(?P<sub>commit|push)\b")
HEREDOC_START = re.compile(r"<<-?\s*['\"]?(\w+)['\"]?")
COMMAND_SEPARATORS = {"&&", "||", ";", "|", "&"}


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


def tokens_of(segment: str) -> List[str]:
    lexer = shlex.shlex(segment, posix=True, punctuation_chars=True)
    lexer.whitespace_split = True
    try:
        return list(lexer)
    except ValueError:  # unbalanced quotes: give up on parsing
        return []


def commit_subject(command: str, commit_start: int) -> Optional[str]:
    """Extracts the subject of the message passed to the `git commit` that starts at commit_start.

    Handles `-m "..."`, `-m "$(cat <<'EOF' ... EOF)"`, `--message=...` and `-F -` with a heredoc. Returns None when the
    message comes from an editor or a file, so it cannot be checked here.
    """
    segment = command[commit_start:]
    tokens = tokens_of(segment)
    for index, token in enumerate(tokens):
        if token in COMMAND_SEPARATORS:
            break
        message = None
        if token in ("-m", "--message") and index + 1 < len(tokens):
            message = tokens[index + 1]
        elif token.startswith("--message="):
            message = token[len("--message="):]
        elif token.startswith("-m") and len(token) > 2 and not token.startswith("--"):
            message = token[2:]
        elif token in ("-F", "--file") and index + 1 < len(tokens) and tokens[index + 1] == "-":
            return first_line_after_heredoc(segment)
        elif token in ("-F-", "--file=-"):
            return first_line_after_heredoc(segment)
        if message is not None:
            from_heredoc = first_line_after_heredoc(message)
            if from_heredoc is not None:
                return from_heredoc
            lines = [line.strip() for line in message.split("\n") if line.strip()]
            return lines[0] if lines else ""
    return None


def push_targets(command: str, push_start: int) -> List[str]:
    """The branch names a `git push` writes to, taken from its refspecs (`main`, `HEAD:main`, `+develop`)."""
    tokens = tokens_of(command[push_start:])[1:]  # skip "push"
    positional = []
    for token in tokens:
        if token in COMMAND_SEPARATORS:
            break
        if token.startswith("-"):
            continue
        positional.append(token)
    refspecs = positional[1:]  # the first positional argument is the remote
    targets = []
    for refspec in refspecs:
        destination = refspec.lstrip("+").split(":")[-1]
        targets.append(destination.replace("refs/heads/", ""))
    return targets


def check(command: str, repo_dir: str) -> Optional[str]:
    """Returns the reason to block the command, or None to let it run."""
    for match in GIT_SUBCOMMAND.finditer(command):
        target_dir = hook_io.native_path((match.group("dir") or "").strip("\"'")) or repo_dir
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


def check_push(command: str, push_start: int, repo_dir: str) -> Optional[str]:
    segment_tokens = tokens_of(command[push_start:])
    if "--tags" in segment_tokens:
        return None
    targets = push_targets(command, push_start)
    if not targets:
        current = hook_io.git(repo_dir, "rev-parse", "--abbrev-ref", "HEAD")
        targets = [current] if current else []
    protected = [target for target in targets if target in PROTECTED_BRANCHES]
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
