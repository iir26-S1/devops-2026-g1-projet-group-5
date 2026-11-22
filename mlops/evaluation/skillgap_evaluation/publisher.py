"""Where an approved candidate status is persisted (US-17).

US-16 owns the MLflow Model Registry. This module defines the contract only, so the gate
stays testable before that PR lands:

* ``EvaluationPublisher`` is the seam the runner writes to.
* ``JsonRecordPublisher`` persists an auditable JSON evidence file. It never touches the
  registry, so a rejected candidate cannot modify a production model.
* ``MlflowRegistryPublisher`` is the deferred US-16 adapter. Importing it requires
  ``skillgap_mlops`` from the US-16 branch; activation is blocked until that PR merges.
"""

from __future__ import annotations

import json
import os
import tempfile
from collections.abc import Mapping
from pathlib import Path
from typing import Any, Protocol

from .errors import PublisherError
from .gate import GateDecision
from .policy import APPROVAL_STATUS_TAG, APPROVED_STATUS, EVALUATION_RECORD_KIND


class EvaluationPublisher(Protocol):
    """Persist an evaluation outcome. Implementations must be idempotent."""

    def publish(self, record: Mapping[str, Any], decision: GateDecision) -> str: ...


class RegistryPublisher:
    """Marker base class for publishers that write into the model registry.

    The runner refuses to approve any candidate whose feature order could not be verified
    when the publisher writes to the registry. Inheriting this class opts into that guard,
    so the protection is structural rather than based on a class name.
    """

    writes_to_registry: bool = True

    def publish(self, record: Mapping[str, Any], decision: GateDecision) -> str:
        raise NotImplementedError


class JsonRecordPublisher:
    """Write the evaluation evidence next to the caller-chosen report directory."""

    def __init__(self, report_path: str | Path) -> None:
        self._report_path = Path(report_path)

    def publish(self, record: Mapping[str, Any], decision: GateDecision) -> str:
        payload = {
            "kind": EVALUATION_RECORD_KIND,
            **record,
            "gate": decision.to_record(),
        }
        target = self._report_path
        target.parent.mkdir(parents=True, exist_ok=True)
        try:
            with tempfile.NamedTemporaryFile(
                "w",
                encoding="utf-8",
                dir=target.parent,
                prefix=f".{target.name}.",
                suffix=".tmp",
                delete=False,
            ) as handle:
                json.dump(payload, handle, indent=2, sort_keys=True)
                handle.write("\n")
                temporary = Path(handle.name)
            os.replace(temporary, target)
        except OSError as error:
            raise PublisherError(f"Unable to write evaluation record {target}: {error}") from error
        return str(target)


class MlflowRegistryPublisher(RegistryPublisher):
    """Deferred US-16 adapter: tags the registered candidate version as ``candidate-approved``.

    Blocked by US-16 (PR #65). US-16 owns registration, semantic versions and lookup, so
    this adapter only resolves the version through
    ``ModelArtifactRegistry.find_by_semantic_version`` and records approval tags. No
    registry logic is duplicated. Rejections never reach the registry, so production
    versions and aliases stay untouched by construction.

    Registered as a ``RegistryPublisher`` so the runner applies its feature-contract guard
    before any approval reaches MLflow.
    """

    def __init__(self, model_name: str, semantic_version: str, tracking_uri: str | None = None) -> None:
        if not model_name.strip():
            raise PublisherError("A registered model name is required")
        if not semantic_version.strip():
            raise PublisherError("A semantic version is required")
        self._model_name = model_name
        self._semantic_version = semantic_version
        self._tracking_uri = tracking_uri

    def publish(self, record: Mapping[str, Any], decision: GateDecision) -> str:
        if not decision.approved:
            raise PublisherError(
                "MlflowRegistryPublisher refuses to publish a rejected candidate; "
                "production versions and aliases must remain untouched"
            )

        try:
            from skillgap_mlops import ModelArtifactRegistry
            from skillgap_mlops.errors import SkillGapMlopsError
        except ImportError as error:
            raise PublisherError(
                "MLflow publication requires the US-16 package (skillgap_mlops) from PR #65; "
                "it is not present on this branch"
            ) from error

        from mlflow.tracking import MlflowClient

        try:
            client = MlflowClient(tracking_uri=self._tracking_uri)
            artifact = ModelArtifactRegistry(client).find_by_semantic_version(
                self._model_name, self._semantic_version
            )
            client.set_model_version_tag(
                self._model_name, artifact.registry_version, APPROVAL_STATUS_TAG, APPROVED_STATUS
            )
            client.set_model_version_tag(
                self._model_name,
                artifact.registry_version,
                "skillgap.evaluation.dataset_sha256",
                str(record["dataset"]["sha256"]),
            )
            client.set_model_version_tag(
                self._model_name,
                artifact.registry_version,
                "skillgap.evaluation.candidate_accuracy",
                f"{decision.candidate_accuracy:.6f}",
            )
            client.set_model_version_tag(
                self._model_name,
                artifact.registry_version,
                "skillgap.evaluation.baseline_accuracy",
                f"{decision.baseline_accuracy:.6f}",
            )
        except SkillGapMlopsError as error:
            raise PublisherError(
                f"Unable to publish approval for {self._model_name} {self._semantic_version}: {error}"
            ) from error
        return f"{self._model_name}/{artifact.registry_version}"


class NullPublisher:
    """Used by tests and dry runs that must not persist anything."""

    def __init__(self) -> None:
        self.published: list[Mapping[str, Any]] = []

    def publish(self, record: Mapping[str, Any], decision: GateDecision) -> str:
        self.published.append({"record": dict(record), "gate": decision.to_record()})
        return "null"


class RecordingRegistryPublisher(RegistryPublisher):
    """Test double that behaves like a registry publisher without touching MLflow."""

    def __init__(self) -> None:
        self.published: list[Mapping[str, Any]] = []

    def publish(self, record: Mapping[str, Any], decision: GateDecision) -> str:
        self.published.append({"record": dict(record), "gate": decision.to_record()})
        return "recording-registry"
