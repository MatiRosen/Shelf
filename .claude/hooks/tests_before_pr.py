"""PreToolUse hook (Bash): runs the tests before `gh pr create`.

Runs the hook tests and `./gradlew testDebugUnitTest` (unit, Robolectric, Compose UI, screenshot and architecture
tests). If any of them fails, the PR is not opened and Claude gets the end of the output.

Tests run here instead of after every task because a full Gradle run takes minutes; a PR is the point where the
change has to be green.
"""

import re
import subprocess
import sys
from pathlib import Path
from typing import Callable, List, Optional, Tuple

sys.path.insert(0, str(Path(__file__).resolve().parent))
import hook_io  # noqa: E402

PR_CREATE = re.compile(r"\bgh\s+pr\s+create\b")
OUTPUT_TAIL_LINES = 40
TIMEOUT_SECONDS = 25 * 60

Runner = Callable[[List[str], str], Tuple[int, str]]


def opens_pull_request(command: str) -> bool:
    return bool(PR_CREATE.search(command))


def gradle_command(root: str, platform: str) -> List[str]:
    """The Gradle wrapper call, by absolute path: some shells do not look up executables in the current directory."""
    task = ["testDebugUnitTest", "--console=plain"]
    if platform.startswith("win"):
        return ["cmd", "/c", str(Path(root) / "gradlew.bat"), *task]
    return [str(Path(root) / "gradlew"), *task]


def checks(root: str, platform: str, python: str) -> List[Tuple[str, List[str]]]:
    return [
        ("hook tests", [python, "-m", "unittest", "discover", "-s", ".claude/hooks/tests", "-q"]),
        ("./gradlew testDebugUnitTest", gradle_command(root, platform)),
    ]


def run_process(command: List[str], cwd: str) -> Tuple[int, str]:
    try:
        result = subprocess.run(
            command, cwd=cwd, capture_output=True, text=True, timeout=TIMEOUT_SECONDS, errors="replace"
        )
    except subprocess.TimeoutExpired:
        return 1, f"Timed out after {TIMEOUT_SECONDS // 60} minutes."
    except OSError as error:
        return 1, str(error)
    return result.returncode, (result.stdout or "") + (result.stderr or "")


def first_failure(root: str, runner: Runner, platform: str, python: str) -> Optional[str]:
    """Runs every check in order and describes the first one that fails, or returns None when all pass."""
    for name, command in checks(root, platform, python):
        code, output = runner(command, root)
        if code != 0:
            tail = "\n".join(output.strip().splitlines()[-OUTPUT_TAIL_LINES:])
            return f"Not opening the PR: {name} failed (exit {code}). Fix it first.\n\n{tail}"
    return None


def main() -> None:
    data = hook_io.read_input()
    command = hook_io.bash_command(data)
    if not opens_pull_request(command):
        return
    root = hook_io.git(hook_io.working_dir(data), "rev-parse", "--show-toplevel")
    if not root:
        return
    problem = first_failure(root, run_process, sys.platform, sys.executable)
    if problem:
        hook_io.block(problem)


if __name__ == "__main__":
    main()
