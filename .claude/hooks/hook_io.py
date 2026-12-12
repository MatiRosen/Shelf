"""Shared helpers for the Shelf Claude Code hooks.

Claude Code sends the hook input as JSON on stdin. A hook blocks the tool call (PreToolUse) or sends feedback to
Claude (PostToolUse) by exiting with code 2; whatever it writes to stderr is shown to Claude.
"""

import json
import re
import subprocess
import sys
from typing import NoReturn, Optional

BLOCK_EXIT_CODE = 2


def read_input() -> dict:
    """Reads the hook input from stdin as UTF-8, whatever the console code page is (cp1252 on Windows).

    Returns an empty dict when there is none or it is not valid JSON.
    """
    stream = getattr(sys.stdin, "buffer", None)
    raw = stream.read() if stream is not None else sys.stdin.read().encode("utf-8")
    try:
        data = json.loads(raw.decode("utf-8", errors="replace"))
    except ValueError:
        return {}
    return data if isinstance(data, dict) else {}


def native_path(path: str, platform: str = sys.platform) -> str:
    """Turns a Git Bash path (`/c/dev/repo`) into a Windows one (`C:/dev/repo`) on Windows; other paths pass through."""
    match = re.match(r"^/([a-zA-Z])(/.*)?$", path)
    if platform.startswith("win") and match:
        return f"{match.group(1).upper()}:{match.group(2) or '/'}"
    return path


def working_dir(data: dict) -> str:
    """The directory the tool call runs in, as a path this platform's programs understand."""
    return native_path(str(data.get("cwd") or "."))


def bash_command(data: dict) -> str:
    """The command of a Bash tool call, or an empty string for any other tool."""
    if data.get("tool_name") != "Bash":
        return ""
    return str(data.get("tool_input", {}).get("command", ""))


def block(message: str) -> NoReturn:
    """Stops the tool call (or flags the edit) and tells Claude why, in UTF-8."""
    stream = getattr(sys.stderr, "buffer", None)
    if stream is not None:
        stream.write((message + "\n").encode("utf-8"))
        stream.flush()
    else:
        print(message, file=sys.stderr)
    sys.exit(BLOCK_EXIT_CODE)


def git(repo_dir: str, *args: str) -> Optional[str]:
    """Runs a git command in repo_dir and returns its stripped stdout, or None when it fails."""
    try:
        result = subprocess.run(
            ["git", "-C", repo_dir, *args],
            capture_output=True,
            text=True,
            timeout=15,
        )
    except (OSError, subprocess.TimeoutExpired):
        return None
    if result.returncode != 0:
        return None
    return result.stdout.strip()
