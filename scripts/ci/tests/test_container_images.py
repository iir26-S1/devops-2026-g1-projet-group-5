import os
from pathlib import Path
import subprocess
import tempfile
import unittest


ROOT = Path(__file__).resolve().parents[3]
SCRIPT = ROOT / "scripts/ci/container-images.sh"
SHA = "a" * 40


class ContainerImagesTest(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.addCleanup(self.directory.cleanup)
        tmp = Path(self.directory.name)
        self.calls = tmp / "calls"
        docker = tmp / "docker"
        docker.write_text('#!/bin/sh\nprintf "%s\\n" "$*" >> "$DOCKER_CALLS"\n')
        docker.chmod(0o755)
        self.env = {
            **os.environ,
            "PATH": str(tmp) + os.pathsep + os.environ["PATH"],
            "DOCKER_CALLS": str(self.calls),
            "IMAGE_PREFIX": "registry.example/skillgap",
            "IMAGE_TAG": SHA,
        }

    def run_script(self, mode):
        return subprocess.run(
            ["bash", str(SCRIPT), mode], cwd=ROOT, env=self.env,
            text=True, capture_output=True, check=False,
        )

    def test_build_uses_correct_context_and_commit_tag(self):
        result = self.run_script("build")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(self.calls.read_text().splitlines(), [
            f"build --file frontend/Dockerfile --tag registry.example/skillgap/frontend:{SHA} frontend",
            f"build --file backend/Dockerfile --tag registry.example/skillgap/backend:{SHA} backend",
            f"build --file ml-service/Dockerfile --tag registry.example/skillgap/ml-service:{SHA} .",
        ])

    def test_push_uses_the_same_immutable_tag(self):
        result = self.run_script("push")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(self.calls.read_text().splitlines(), [
            f"push registry.example/skillgap/{image}:{SHA}"
            for image in ("frontend", "backend", "ml-service")
        ])

    def test_invalid_tag_is_rejected_before_docker_runs(self):
        self.env["IMAGE_TAG"] = "latest"
        result = self.run_script("push")
        self.assertNotEqual(result.returncode, 0)
        self.assertFalse(self.calls.exists())


if __name__ == "__main__":
    unittest.main()
