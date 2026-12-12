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


class BashCommandTest(unittest.TestCase):
    def test_returns_the_command_of_bash_calls_only(self):
        self.assertEqual("ls", hook_io.bash_command({"tool_name": "Bash", "tool_input": {"command": "ls"}}))
        self.assertEqual("", hook_io.bash_command({"tool_name": "Edit", "tool_input": {"file_path": "a.kt"}}))
        self.assertEqual("", hook_io.bash_command({}))


if __name__ == "__main__":
    unittest.main()
