from __future__ import annotations

import logging
import platform
import subprocess
from importlib import metadata
from pathlib import Path

LOGGER = logging.getLogger(__name__)

REPOSITORY_ROOT = Path(__file__).resolve().parents[2]

_TRACKED_DISTRIBUTIONS: dict[str, str] = {
    "mlflow": "mlflow",
    "scikit-learn": "scikit_learn",
    "numpy": "numpy",
    "pandas": "pandas",
}

_GIT_TIMEOUT_SECONDS = 10


def collect_environment_metadata(repository_root: Path | None = None) -> dict[str, str]:
    """Capture runtime versions and the Git reference used to produce a training run."""

    environment: dict[str, str] = {"env.python": platform.python_version()}
    for distribution, key in _TRACKED_DISTRIBUTIONS.items():
        version = _distribution_version(distribution)
        if distribution == "mlflow" and version is None:
            version = _distribution_version("mlflow-skinny")
        if version is not None:
            environment[f"env.{key}"] = version

    commit = _git_commit(repository_root or REPOSITORY_ROOT)
    if commit is not None:
        environment["env.git_commit"] = commit
    return environment


def _distribution_version(distribution: str) -> str | None:
    try:
        return metadata.version(distribution)
    except metadata.PackageNotFoundError:
        return None


def _git_commit(root: Path) -> str | None:
    try:
        completed = subprocess.run(
            ["git", "rev-parse", "HEAD"],
            cwd=root,
            capture_output=True,
            text=True,
            timeout=_GIT_TIMEOUT_SECONDS,
            check=True,
        )
    except (OSError, subprocess.SubprocessError) as error:
        LOGGER.warning("Git commit metadata unavailable for %s: %s", root, error)
        return None

    commit = completed.stdout.strip()
    if not commit:
        LOGGER.warning("Git returned an empty commit hash for %s", root)
        return None
    return commit
