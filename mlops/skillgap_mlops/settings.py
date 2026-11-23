from __future__ import annotations

import os
from dataclasses import dataclass
from pathlib import Path

MLOPS_ROOT = Path(__file__).resolve().parents[1]

TRACKING_URI_ENV = "SKILLGAP_MLFLOW_TRACKING_URI"
ARTIFACT_ROOT_ENV = "SKILLGAP_MLFLOW_ARTIFACT_ROOT"
EXPERIMENT_NAME_ENV = "SKILLGAP_MLFLOW_EXPERIMENT"

DEFAULT_EXPERIMENT_NAME = "skillgap-model-training"
DEFAULT_LOCAL_STORE = MLOPS_ROOT / "mlruns"
DEFAULT_TRACKING_DATABASE = DEFAULT_LOCAL_STORE / "mlflow.db"
DEFAULT_ARTIFACT_ROOT = DEFAULT_LOCAL_STORE / "artifacts"


@dataclass(frozen=True)
class MlflowSettings:
    tracking_uri: str
    artifact_root: Path
    experiment_name: str

    def __post_init__(self) -> None:
        if not self.tracking_uri.strip():
            raise ValueError("MLflow tracking URI must not be empty")
        if not self.experiment_name.strip():
            raise ValueError("MLflow experiment name must not be empty")
        if not Path(self.artifact_root).is_absolute():
            raise ValueError(f"MLflow artifact root must be an absolute path: {self.artifact_root}")


def default_tracking_uri() -> str:
    return f"sqlite:///{DEFAULT_TRACKING_DATABASE.as_posix()}"


def load_settings(
    tracking_uri: str | None = None,
    artifact_root: str | Path | None = None,
    experiment_name: str | None = None,
) -> MlflowSettings:
    """Resolve MLflow settings, explicit arguments taking precedence over environment variables."""

    resolved_tracking_uri = tracking_uri or os.environ.get(TRACKING_URI_ENV) or default_tracking_uri()
    raw_artifact_root = artifact_root or os.environ.get(ARTIFACT_ROOT_ENV) or DEFAULT_ARTIFACT_ROOT
    resolved_artifact_root = Path(raw_artifact_root).expanduser()
    if not resolved_artifact_root.is_absolute():
        raise ValueError(
            f"MLflow artifact root must be an absolute path, received '{raw_artifact_root}'. "
            f"Set {ARTIFACT_ROOT_ENV} to an absolute directory."
        )
    resolved_experiment = experiment_name or os.environ.get(EXPERIMENT_NAME_ENV) or DEFAULT_EXPERIMENT_NAME
    return MlflowSettings(
        tracking_uri=resolved_tracking_uri,
        artifact_root=resolved_artifact_root.resolve(),
        experiment_name=resolved_experiment.strip(),
    )
