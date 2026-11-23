from __future__ import annotations

import logging
from collections.abc import Mapping
from dataclasses import dataclass

import mlflow
from mlflow.entities.model_registry import ModelVersion
from mlflow.exceptions import MlflowException
from mlflow.tracking import MlflowClient

from .dataset_fingerprint import DatasetFingerprint
from .errors import ModelRegistrationError
from .semantic_version import validate_semantic_version
from .tags import (
    ALGORITHM_TAG,
    DATASET_HASH_TAG,
    DATASET_VERSION_TAG,
    METRIC_TAG_PRECISION,
    MODEL_NAME_TAG,
    SEMANTIC_VERSION_TAG,
    SOURCE_RUN_TAG,
)

LOGGER = logging.getLogger(__name__)

_RESOURCE_DOES_NOT_EXIST = "RESOURCE_DOES_NOT_EXIST"
_RESOURCE_ALREADY_EXISTS = "RESOURCE_ALREADY_EXISTS"


@dataclass(frozen=True)
class TrainedModelArtifact:
    """A model logged inside an MLflow run, before registry registration.

    ``model_id`` must be forwarded to ``MlflowClient.create_model_version``: a plain
    ``models:/<logged-model-id>`` source is rejected when the pipeline talks to an
    MLflow tracking server, even though it works against a local SQLite store.
    """

    model_uri: str
    model_id: str | None


@dataclass(frozen=True)
class RegisteredModelArtifact:
    """A registry entry: MLflow internal version plus the explicit semantic version tag."""

    model_name: str
    registry_version: str
    semantic_version: str
    run_id: str
    model_uri: str
    source: str

    @property
    def registry_uri(self) -> str:
        return f"models:/{self.model_name}/{self.registry_version}"


class ModelArtifactRegistry:
    """Registers trained models in the MLflow Model Registry and tags them with a semantic version."""

    def __init__(self, client: MlflowClient) -> None:
        self._client = client

    def register(
        self,
        model_artifact: TrainedModelArtifact,
        model_name: str,
        semantic_version: str,
        run_id: str,
        algorithm: str,
        dataset: DatasetFingerprint,
        metrics: Mapping[str, float],
    ) -> RegisteredModelArtifact:
        version = validate_semantic_version(semantic_version)
        self._ensure_registered_model(model_name)
        self._ensure_semantic_version_is_available(model_name, version)

        try:
            registered: ModelVersion = self._client.create_model_version(
                name=model_name,
                source=model_artifact.model_uri,
                run_id=run_id,
                model_id=model_artifact.model_id,
            )
        except MlflowException as error:
            raise ModelRegistrationError(
                f"Unable to register model '{model_name}' (semantic version {version}): {error}"
            ) from error

        tags = {
            SEMANTIC_VERSION_TAG: version,
            SOURCE_RUN_TAG: run_id,
            MODEL_NAME_TAG: model_name,
            ALGORITHM_TAG: algorithm,
            DATASET_HASH_TAG: dataset.sha256,
            DATASET_VERSION_TAG: dataset.dataset_version,
            "metrics.f1": f"{metrics['f1']:.{METRIC_TAG_PRECISION}f}",
            "metrics.precision": f"{metrics['precision']:.{METRIC_TAG_PRECISION}f}",
            "metrics.recall": f"{metrics['recall']:.{METRIC_TAG_PRECISION}f}",
        }
        try:
            for tag_name, tag_value in tags.items():
                self._client.set_model_version_tag(
                    model_name, str(registered.version), tag_name, tag_value
                )
        except MlflowException as error:
            self._rollback_version(model_name, str(registered.version))
            raise ModelRegistrationError(
                f"Unable to tag model version '{model_name}' v{registered.version}: {error}"
            ) from error

        return RegisteredModelArtifact(
            model_name=model_name,
            registry_version=str(registered.version),
            semantic_version=version,
            run_id=run_id,
            model_uri=registered.source,
            source=registered.source,
        )

    def find_by_semantic_version(self, model_name: str, semantic_version: str) -> RegisteredModelArtifact:
        version = validate_semantic_version(semantic_version)
        try:
            matches = self._client.search_model_versions(
                f"name = '{_escape(model_name)}' and tags.`{SEMANTIC_VERSION_TAG}` = '{version}'"
            )
        except MlflowException as error:
            raise ModelRegistrationError(
                f"Unable to search model '{model_name}' for semantic version {version}: {error}"
            ) from error

        if not matches:
            raise ModelRegistrationError(
                f"No model version registered for model '{model_name}' with semantic version {version}"
            )
        return self._to_artifact(model_name, matches[0], version)

    def list_versions(self, model_name: str) -> list[RegisteredModelArtifact]:
        try:
            versions = self._client.search_model_versions(f"name = '{_escape(model_name)}'")
        except MlflowException as error:
            raise ModelRegistrationError(
                f"Unable to list versions for model '{model_name}': {error}"
            ) from error
        return [
            self._to_artifact(model_name, version, version.tags.get(SEMANTIC_VERSION_TAG))
            for version in sorted(versions, key=lambda item: int(item.version))
        ]

    def load(self, model_name: str, semantic_version: str) -> object:
        artifact = self.find_by_semantic_version(model_name, semantic_version)
        try:
            return mlflow.sklearn.load_model(artifact.registry_uri)
        except MlflowException as error:
            raise ModelRegistrationError(
                f"Unable to load model '{model_name}' {semantic_version}: {error}"
            ) from error

    def _rollback_version(self, model_name: str, version: str) -> None:
        """Remove a partially tagged version so an untagged artifact never blocks its semantic version."""

        try:
            self._client.delete_model_version(model_name, version)
        except MlflowException as error:
            LOGGER.warning(
                "Unable to roll back model version %s of '%s' after tagging failure: %s",
                version,
                model_name,
                error,
            )

    def _ensure_registered_model(self, model_name: str) -> None:
        try:
            self._client.get_registered_model(model_name)
            return
        except MlflowException as error:
            if error.error_code != _RESOURCE_DOES_NOT_EXIST:
                raise ModelRegistrationError(
                    f"Unable to inspect registered model '{model_name}': {error}"
                ) from error

        try:
            self._client.create_registered_model(model_name)
        except MlflowException as error:
            if error.error_code != _RESOURCE_ALREADY_EXISTS:
                raise ModelRegistrationError(
                    f"Unable to create registered model '{model_name}': {error}"
                ) from error

    def _ensure_semantic_version_is_available(self, model_name: str, semantic_version: str) -> None:
        try:
            existing = self._client.search_model_versions(
                f"name = '{_escape(model_name)}' and tags.`{SEMANTIC_VERSION_TAG}` = '{semantic_version}'"
            )
        except MlflowException as error:
            raise ModelRegistrationError(
                f"Unable to inspect existing versions of model '{model_name}': {error}"
            ) from error
        if existing:
            raise ModelRegistrationError(
                f"Semantic version {semantic_version} is already registered for model '{model_name}' "
                f"(MLflow version {existing[0].version}); semantic versions must be unique"
            )

    def _to_artifact(
        self,
        model_name: str,
        version: ModelVersion,
        semantic_version: str | None,
    ) -> RegisteredModelArtifact:
        if not semantic_version:
            raise ModelRegistrationError(
                f"Model '{model_name}' version {version.version} has no {SEMANTIC_VERSION_TAG} tag"
            )
        return RegisteredModelArtifact(
            model_name=model_name,
            registry_version=str(version.version),
            semantic_version=validate_semantic_version(semantic_version),
            run_id=version.run_id or "",
            model_uri=version.source,
            source=version.source,
        )


def _escape(value: str) -> str:
    return value.replace("\\", "\\\\").replace("'", "\\'")
