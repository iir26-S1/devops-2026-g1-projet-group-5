from __future__ import annotations

from mlflow.exceptions import MlflowException
from mlflow.tracking import MlflowClient

from .errors import ExperimentTrackingError


def list_run_artifact_paths(client: MlflowClient, run_id: str) -> list[str]:
    """Top level artifacts stored directly on an MLflow run (for example the dataset manifest)."""

    try:
        return [artifact.path for artifact in client.list_artifacts(run_id)]
    except MlflowException as error:
        raise ExperimentTrackingError(f"Unable to list artifacts of run {run_id}: {error}") from error


def find_logged_model_id(client: MlflowClient, run_id: str) -> str:
    """Resolve the LoggedModel created by ``mlflow.sklearn.log_model`` for a run.

    MLflow 3 persists sklearn models as LoggedModels rather than run artifacts, so the
    model files are not returned by ``list_artifacts(run_id)``.
    """

    try:
        run = client.get_run(run_id)
    except MlflowException as error:
        raise ExperimentTrackingError(f"Unable to read run {run_id}: {error}") from error

    outputs = run.outputs
    if outputs is None or not outputs.model_outputs:
        raise ExperimentTrackingError(f"Run {run_id} has no logged model output")
    return outputs.model_outputs[0].model_id


def list_logged_model_artifact_paths(client: MlflowClient, model_id: str) -> list[str]:
    """Files that make up a logged model (MLmodel, model.pkl, requirements.txt, ...)."""

    try:
        return [artifact.path for artifact in client.list_logged_model_artifacts(model_id)]
    except MlflowException as error:
        raise ExperimentTrackingError(
            f"Unable to list artifacts of logged model {model_id}: {error}"
        ) from error
