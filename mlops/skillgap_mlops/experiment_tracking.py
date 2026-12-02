from __future__ import annotations

import logging
from collections.abc import Mapping, Sequence
from dataclasses import dataclass, field
from importlib import metadata
from pathlib import Path
from typing import Any

import mlflow
from mlflow.exceptions import MlflowException
from mlflow.models.model import ModelInfo
from mlflow.tracking import MlflowClient

from .dataset_fingerprint import DatasetFingerprint, compute_fingerprint
from .environment import collect_environment_metadata
from .errors import ExperimentTrackingError, ModelRegistrationError
from .model_registry import ModelArtifactRegistry, RegisteredModelArtifact, TrainedModelArtifact
from .semantic_version import validate_semantic_version
from .settings import MlflowSettings, load_settings
from .tags import (
    ALGORITHM_TAG,
    DATASET_HASH_TAG,
    DATASET_MANIFEST_ARTIFACT,
    DATASET_MANIFEST_FILE,
    DATASET_NAME_TAG,
    DATASET_PATH_TAG,
    DATASET_SIZE_TAG,
    DATASET_VERSION_TAG,
    MODEL_ARTIFACT_NAME,
    MODEL_NAME_TAG,
    MODEL_PARAMETER_NAME,
    RANDOM_SEED_PARAMETER,
    REQUIRED_METRICS,
    RUN_KIND_TAG,
    SEMANTIC_VERSION_TAG,
    TRAINING_RUN_KIND,
)

LOGGER = logging.getLogger(__name__)

# MLflow 3.17 defaults sklearn serialization to skops, which refuses to load tree-based
# models unless their internal types are trusted. SkillGap only loads artifacts it produced
# itself, so cloudpickle keeps every registered model loadable without per-estimator trust lists.
MODEL_SERIALIZATION_FORMAT = "cloudpickle"


@dataclass(frozen=True)
class TrainingRunDefinition:
    """Everything a single training execution must record for later reproduction."""

    dataset_path: Path
    algorithm: str
    hyperparameters: Mapping[str, Any]
    random_seed: int
    metrics: Mapping[str, float]
    model_name: str
    semantic_version: str
    run_name: str | None = None
    run_kind: str = TRAINING_RUN_KIND
    extra_tags: Mapping[str, str] = field(default_factory=dict)


@dataclass(frozen=True)
class TrainingRunHandle:
    experiment_id: str
    experiment_name: str
    run_id: str
    dataset: DatasetFingerprint
    metrics: dict[str, float]
    model: TrainedModelArtifact
    registered: RegisteredModelArtifact | None


def validate_evaluation_metrics(metrics: Mapping[str, Any]) -> dict[str, float]:
    """Validate that F1, precision and recall are present, numeric and within [0, 1]."""

    if not isinstance(metrics, Mapping):
        raise ExperimentTrackingError(f"Metrics must be a mapping, received {type(metrics).__name__}")
    if not metrics:
        raise ExperimentTrackingError("At least one evaluation metric is required")

    missing = [name for name in REQUIRED_METRICS if name not in metrics]
    if missing:
        raise ExperimentTrackingError(
            f"Missing required evaluation metrics: {', '.join(missing)} "
            f"(required: {', '.join(REQUIRED_METRICS)})"
        )

    validated: dict[str, float] = {}
    for name, raw_value in metrics.items():
        if isinstance(raw_value, bool) or not isinstance(raw_value, (int, float)):
            raise ExperimentTrackingError(
                f"Metric '{name}' must be numeric, received {type(raw_value).__name__}"
            )
        value = float(raw_value)
        if name in REQUIRED_METRICS and not 0.0 <= value <= 1.0:
            raise ExperimentTrackingError(f"Metric '{name}' must be within [0, 1], received {value}")
        validated[name] = value
    return validated


def validate_hyperparameters(hyperparameters: Mapping[str, Any]) -> dict[str, Any]:
    if not isinstance(hyperparameters, Mapping) or not hyperparameters:
        raise ExperimentTrackingError("Hyperparameters must be a non-empty mapping")

    validated: dict[str, Any] = {}
    for name, value in hyperparameters.items():
        if not isinstance(name, str) or not name.strip():
            raise ExperimentTrackingError(
                f"Hyperparameter names must be non-empty strings, received {name!r}"
            )
        if isinstance(value, bool):
            validated[name] = str(value).lower()
        elif isinstance(value, (str, int, float)):
            validated[name] = value
        else:
            raise ExperimentTrackingError(
                f"Hyperparameter '{name}' must be a string, integer, float or boolean, "
                f"received {type(value).__name__}"
            )
    return validated


def _pinned_model_requirements() -> list[str]:
    """Pin the inference requirements explicitly so model logging never shells out to pip."""

    requirements = ["mlflow"]
    for distribution in ("scikit-learn", "numpy", "pandas"):
        version = _distribution_version(distribution)
        if version is not None:
            requirements.append(f"{distribution}=={version}")
    return requirements


def _distribution_version(distribution: str) -> str | None:
    try:
        return metadata.version(distribution)
    except metadata.PackageNotFoundError:
        return None


class ExperimentTracker:
    """MLflow integration that logs parameters, dataset digest, metrics and model artifacts."""

    def __init__(self, settings: MlflowSettings | None = None, repository_root: Path | None = None) -> None:
        self._settings = settings or load_settings()
        self._repository_root = repository_root
        self._configure_tracking()
        self._client = MlflowClient()
        self._experiment_id = self._ensure_experiment()

    @property
    def settings(self) -> MlflowSettings:
        return self._settings

    @property
    def experiment_id(self) -> str:
        return self._experiment_id

    @property
    def experiment_name(self) -> str:
        return self._settings.experiment_name

    @property
    def client(self) -> MlflowClient:
        return self._client

    def registry(self) -> ModelArtifactRegistry:
        return ModelArtifactRegistry(self._client)

    def record_run(
        self,
        definition: TrainingRunDefinition,
        model: Any,
        input_example: Any | None = None,
        extra_artifacts: Sequence[Path] = (),
        register_model: bool = True,
    ) -> TrainingRunHandle:
        """Run one complete MLflow tracking transaction for a trained estimator.

        Reproduction runs set ``register_model=False`` because the semantic version
        already identifies the original artifact; a reproduction must not overwrite it.
        """

        if model is None:
            raise ExperimentTrackingError("A trained model is required to record a training run")
        if not definition.algorithm.strip():
            raise ExperimentTrackingError("A training algorithm identifier is required")
        if not definition.model_name.strip():
            raise ExperimentTrackingError("A registered model name is required")

        metrics = validate_evaluation_metrics(definition.metrics)
        hyperparameters = validate_hyperparameters(definition.hyperparameters)
        semantic_version = validate_semantic_version(definition.semantic_version)
        dataset = compute_fingerprint(definition.dataset_path)
        repository_relative_path = self._relative_dataset_path(dataset.path)

        try:
            with mlflow.start_run(experiment_id=self._experiment_id, run_name=definition.run_name) as run:
                self._log_run_metadata(
                    definition,
                    hyperparameters,
                    semantic_version,
                    dataset,
                    repository_relative_path,
                )
                mlflow.log_metrics(metrics)
                self._log_dataset_manifest(dataset, repository_relative_path)
                self._log_extra_artifacts(extra_artifacts)
                model_artifact = self._log_model(model, input_example)
                registered = (
                    self.registry().register(
                        model_artifact=model_artifact,
                        model_name=definition.model_name,
                        semantic_version=semantic_version,
                        run_id=run.info.run_id,
                        algorithm=definition.algorithm,
                        dataset=dataset,
                        metrics=metrics,
                    )
                    if register_model
                    else None
                )

                return TrainingRunHandle(
                    experiment_id=self._experiment_id,
                    experiment_name=self._settings.experiment_name,
                    run_id=run.info.run_id,
                    dataset=dataset,
                    metrics=metrics,
                    model=model_artifact,
                    registered=registered,
                )
        except MlflowException as error:
            raise ExperimentTrackingError(f"Unable to record MLflow training run: {error}") from error
        except OSError as error:
            raise ExperimentTrackingError(f"Unable to write MLflow artifacts: {error}") from error

    def _log_run_metadata(
        self,
        definition: TrainingRunDefinition,
        hyperparameters: Mapping[str, Any],
        semantic_version: str,
        dataset: DatasetFingerprint,
        repository_relative_path: str,
    ) -> None:
        mlflow.log_params(dict(hyperparameters))
        mlflow.log_params({MODEL_PARAMETER_NAME: definition.algorithm})
        mlflow.log_param(RANDOM_SEED_PARAMETER, definition.random_seed)

        tags: dict[str, str] = {}
        tags.update(collect_environment_metadata(self._repository_root))
        tags.update(dict(definition.extra_tags))
        tags.update(
            {
                ALGORITHM_TAG: definition.algorithm,
                RUN_KIND_TAG: definition.run_kind,
                SEMANTIC_VERSION_TAG: semantic_version,
                MODEL_NAME_TAG: definition.model_name,
                DATASET_NAME_TAG: dataset.path.name,
                DATASET_PATH_TAG: repository_relative_path,
                DATASET_HASH_TAG: dataset.sha256,
                DATASET_VERSION_TAG: dataset.dataset_version,
                DATASET_SIZE_TAG: str(dataset.size_bytes),
            }
        )
        mlflow.set_tags(tags)
        LOGGER.info("Recording training run for dataset version %s", dataset.dataset_version)

    def _log_dataset_manifest(self, dataset: DatasetFingerprint, repository_relative_path: str) -> None:
        manifest = dataset.to_metadata()
        manifest["repository_path"] = repository_relative_path
        mlflow.log_dict(manifest, f"{DATASET_MANIFEST_ARTIFACT}/{DATASET_MANIFEST_FILE}")

    def _log_extra_artifacts(self, extra_artifacts: Sequence[Path]) -> None:
        for artifact in extra_artifacts:
            artifact_path = Path(artifact)
            if not artifact_path.is_file():
                raise ExperimentTrackingError(f"Extra artifact not found: {artifact_path}")
            mlflow.log_artifact(str(artifact_path))

    def _log_model(self, model: Any, input_example: Any | None) -> TrainedModelArtifact:
        try:
            model_info: ModelInfo = mlflow.sklearn.log_model(
                sk_model=model,
                name=MODEL_ARTIFACT_NAME,
                input_example=input_example,
                serialization_format=MODEL_SERIALIZATION_FORMAT,
                pip_requirements=_pinned_model_requirements(),
            )
        except (MlflowException, TypeError) as error:
            raise ModelRegistrationError(f"Unable to log the trained model: {error}") from error
        return TrainedModelArtifact(model_uri=model_info.model_uri, model_id=model_info.model_id)

    def _relative_dataset_path(self, dataset_path: Path) -> str:
        root = (self._repository_root or Path.cwd()).resolve()
        try:
            return dataset_path.relative_to(root).as_posix()
        except ValueError:
            LOGGER.warning("Dataset %s is outside the repository root %s", dataset_path, root)
            return dataset_path.as_posix()

    def _configure_tracking(self) -> None:
        try:
            mlflow.set_tracking_uri(self._settings.tracking_uri)
            self._settings.artifact_root.mkdir(parents=True, exist_ok=True)
        except (OSError, MlflowException) as error:
            raise ExperimentTrackingError(
                f"Unable to configure MLflow tracking at {self._settings.tracking_uri}: {error}"
            ) from error

    def _ensure_experiment(self) -> str:
        experiment_name = self._settings.experiment_name
        try:
            existing = mlflow.get_experiment_by_name(experiment_name)
            if existing is None:
                self._client.create_experiment(
                    experiment_name,
                    artifact_location=self._settings.artifact_root.as_uri(),
                )
            experiment = mlflow.set_experiment(experiment_name)
        except MlflowException as error:
            raise ExperimentTrackingError(
                f"Unable to select MLflow experiment '{experiment_name}': {error}"
            ) from error
        if experiment is None or experiment.experiment_id is None:
            raise ExperimentTrackingError(f"MLflow returned no experiment for '{experiment_name}'")
        return experiment.experiment_id
