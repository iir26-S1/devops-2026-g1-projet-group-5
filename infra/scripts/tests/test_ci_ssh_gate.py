import os
import pathlib
import subprocess
import tempfile
import unittest


GATE = pathlib.Path(__file__).resolve().parents[1] / "ci-ssh-gate.sh"


class CiSshGateTests(unittest.TestCase):
    def run_gate(self, command):
        with tempfile.TemporaryDirectory() as directory:
            root = pathlib.Path(directory)
            marker = root / "invocation"
            sudo = root / "sudo"
            sudo.write_text('#!/bin/sh\nprintf "%s\\n" "$@" > "$MARKER"\n')
            sudo.chmod(0o755)
            env = os.environ | {
                "PATH": f"{directory}:{os.environ['PATH']}",
                "MARKER": str(marker),
                "SSH_ORIGINAL_COMMAND": command,
            }
            result = subprocess.run(["bash", str(GATE)], env=env, capture_output=True, text=True)
            return result.returncode, marker.read_text().splitlines() if marker.exists() else []

    def test_import_and_exact_commit_are_allowed(self):
        code, args = self.run_gate("import")
        self.assertEqual(0, code)
        self.assertEqual(["-n", "/usr/local/sbin/skillgap-ci-root", "import"], args)
        sha = "a" * 40
        code, args = self.run_gate(f"deploy {sha}")
        self.assertEqual(0, code)
        self.assertEqual(["-n", "/usr/local/sbin/skillgap-ci-root", "deploy", sha], args)

    def test_other_commands_never_reach_sudo(self):
        for command in ("", "bash", "import; id", "deploy latest", "deploy " + "a" * 39,
                        "deploy " + "a" * 40 + "; id", "deploy " + "A" * 40):
            with self.subTest(command=command):
                code, args = self.run_gate(command)
                self.assertEqual(2, code)
                self.assertEqual([], args)


if __name__ == "__main__":
    unittest.main()
