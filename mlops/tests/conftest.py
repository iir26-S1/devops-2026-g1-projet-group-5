from __future__ import annotations

import sys
from pathlib import Path

import pytest

MLOPS_ROOT = Path(__file__).resolve().parents[1]
if str(MLOPS_ROOT) not in sys.path:
    sys.path.insert(0, str(MLOPS_ROOT))

REPOSITORY_ROOT = MLOPS_ROOT.parent
FIXTURE_DATASET = MLOPS_ROOT / "fixtures" / "reference_training_dataset.csv"


@pytest.fixture(autouse=True)
def isolate_mlflow_environment(monkeypatch: pytest.MonkeyPatch, tmp_path: Path) -> None:
    """Guarantee tests never inherit a developer MLflow configuration or write to the repository."""

    monkeypatch.delenv("SKILLGAP_MLFLOW_TRACKING_URI", raising=False)
    monkeypatch.delenv("SKILLGAP_MLFLOW_ARTIFACT_ROOT", raising=False)
    monkeypatch.delenv("SKILLGAP_MLFLOW_EXPERIMENT", raising=False)
    monkeypatch.setenv("MLFLOW_TRACKING_URI", f"sqlite:///{(tmp_path / 'safety.db').as_posix()}")
    monkeypatch.chdir(tmp_path)


@pytest.fixture()
def mlflow_store(tmp_path: Path) -> Path:
    """Isolated SQLite tracking store so tests never touch a developer's local MLflow home."""

    database = tmp_path / "mlflow" / "mlflow.db"
    database.parent.mkdir(parents=True, exist_ok=True)
    return tmp_path / "mlflow"


@pytest.fixture()
def dataset_copy(tmp_path: Path) -> Path:
    target = tmp_path / "dataset.csv"
    target.write_bytes(FIXTURE_DATASET.read_bytes())
    return target
