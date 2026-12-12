import io
import json
import subprocess
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import hook_io  # noqa: E402


class NativePathTest(unittest.TestCase):
    def test_converts_git_bash_paths_on_windows(self):
        self.assertEqual("C:/dev/repos/Shelf", hook_io.native_path("/c/dev/repos/Shelf", "win32"))
        self.assertEqual("D:/", hook_io.native_path("/d", "win32"))

    def test_keeps_windows_paths(self):
        self.assertEqual("C:\\dev\\Shelf", hook_io.native_path("C:\\dev\\Shelf", "win32"))

    def test_keeps_posix_paths_on_other_platforms(self):
        self.assertEqual("/c/dev/Shelf", hook_io.native_path("/c/dev/Shelf", "linux"))
        self.assertEqual("/home/me/Shelf", hook_io.native_path("/home/me/Shelf", "darwin"))


class Utf8Test(unittest.TestCase):
    """Claude Code talks UTF-8; the hooks must not depend on the console code page (cp1252 on Windows)."""

    def test_read_input_decodes_utf8_whatever_the_locale(self):
        payload = json.dumps({"tool_input": {"command": "git commit -m \"\u00cdndice versi\u00f3n\""}}, ensure_ascii=False)
        original = sys.stdin
        sys.stdin = io.TextIOWrapper(io.BytesIO(payload.encode("utf-8")), encoding="cp1252")
        try:
            data = hook_io.read_input()
        finally:
            sys.stdin = original
        self.assertEqual('git commit -m "\u00cdndice versi\u00f3n"', data["tool_input"]["command"])

    def test_block_messages_reach_claude_as_utf8(self):
        script = "import sys; sys.path.insert(0, sys.argv[1]); import hook_io; hook_io.block('\u00cdndice \u2192 versi\u00f3n')"
        result = subprocess.run(
            [sys.executable, "-c", script, str(Path(__file__).resolve().parents[1])],
            capture_output=True, env={**__import__("os").environ, "PYTHONIOENCODING": "cp1252"},
        )
        self.assertEqual(2, result.returncode)
        self.assertEqual("\u00cdndice \u2192 versi\u00f3n", result.stderr.decode("utf-8").strip())


class BashCommandTest(unittest.TestCase):
    def test_returns_the_command_of_bash_calls_only(self):
        self.assertEqual("ls", hook_io.bash_command({"tool_name": "Bash", "tool_input": {"command": "ls"}}))
        self.assertEqual("", hook_io.bash_command({"tool_name": "Edit", "tool_input": {"file_path": "a.kt"}}))
        self.assertEqual("", hook_io.bash_command({}))


if __name__ == "__main__":
    unittest.main()
