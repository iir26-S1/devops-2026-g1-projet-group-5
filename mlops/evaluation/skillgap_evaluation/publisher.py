"""Where an approved candidate status is persisted (US-17).

US-16 owns the MLflow Model Registry, including registration and semantic-version
lookup. This module only *writes an approval decision* onto an existing version:

* ``EvaluationPublisher`` is the seam the runner writes to.
* ``JsonRecordPublisher`` persists an auditable JSON evidence file and never touches the
  registry, so a rejected candidate cannot modify a production model.
* ``RegistryPublisher`` marks publishers that write into the registry. The runner uses it
  to apply the feature-contract guard before any approval is persisted.
* ``MlflowRegistryPublisher`` tags one specific registered version as
  ``candidate-approved`` and verifies the tag by reading it back.

Production safety invariants, enforced here rather than by convention:

1. a rejected decision raises before any registry call;
2. only ``set_model_version_tag`` is used: no alias, stage, delete or archive operation;
3. the target version is resolved from the requested semantic version, never "latest";
4. a failed write or an unreadable tag raises ``EvaluationRegistryError``;
5. the tag is read back so a silently dropped write cannot report success.
"""

from __future__ import annotations

import json
import os
import tempfile
from collections.abc import Mapping
from pathlib import Path
from typing import Any, Protocol

import numpy as np

from .candidate_source import CANDIDATE_SOURCE_REGISTRY, load_registered_artifact
from .errors import EvaluationRegistryError, PublisherError
from .gate import GateDecision
from .identity import (
    ModelIdentity,
    assert_same_model,
    fingerprint_model,
)
from .models import _declared_feature_names
from .policy import (
    APPROVAL_BASELINE_ACCURACY_TAG,
    APPROVAL_CANDIDATE_ACCURACY_TAG,
    APPROVAL_DATASET_SHA_TAG,
    APPROVAL_FEATURE_CONTRACT_ORIGIN_TAG,
    APPROVAL_FEATURE_CONTRACT_TAG,
    APPROVAL_MODEL_FINGERPRINT_TAG,
    APPROVAL_MODEL_NAME_TAG,
    APPROVAL_SEMANTIC_VERSION_TAG,
    APPROVAL_STATUS_TAG,
    APPROVED_STATUS,
    EVALUATION_RECORD_KIND,
    WITHDRAWN_STATUS,
)

REGISTRY_RESOLUTION_FAILED = "unresolved"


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
    """Tag one specific registered version as ``candidate-approved``.

    US-16 owns registration, semantic versions and lookup, so this adapter resolves the
    version through ``ModelArtifactRegistry.find_by_semantic_version`` and records approval
    tags. No registry logic is duplicated: there is no registration, no version creation,
    and no alias or stage transition anywhere in this class.
    """

    def __init__(
        self,
        model_name: str,
        semantic_version: str,
        tracking_uri: str | None = None,
        client: Any | None = None,
    ) -> None:
        if not model_name.strip():
            raise PublisherError("A registered model name is required")
        if not semantic_version.strip():
            raise PublisherError("A semantic version is required")
        self._model_name = model_name
        self._semantic_version = semantic_version
        self._tracking_uri = tracking_uri
        self._client = client

    @property
    def model_name(self) -> str:
        return self._model_name

    @property
    def semantic_version(self) -> str:
        return self._semantic_version

    def publish(self, record: Mapping[str, Any], decision: GateDecision) -> str:
        if not decision.approved:
            raise PublisherError(
                "MlflowRegistryPublisher refuses to publish a rejected candidate; "
                "production versions and aliases must remain untouched"
            )

        provenance = record.get("candidate", {}).get("provenance", {})
        if provenance.get("source") == CANDIDATE_SOURCE_REGISTRY:
            evaluated_name = provenance.get("modelName")
            evaluated_version = provenance.get("semanticVersion")
            if evaluated_name != self._model_name or evaluated_version != self._semantic_version:
                raise EvaluationRegistryError(
                    f"Evaluation record provenance '{evaluated_name}' {evaluated_version} "
                    f"does not match target '{self._model_name}' {self._semantic_version}"
                )

        client = self._mlflow_client()
        registry_version = resolve_registry_version(client, self._model_name, self._semantic_version)

        if provenance.get("source") != CANDIDATE_SOURCE_REGISTRY:
            raise EvaluationRegistryError(
                "Registry approval requires evaluating the registered artifact directly; "
                "refusing to publish a local-file evaluation"
            )

        # Identity gate: the artifact about to be tagged must be the evaluated model.
        # Runs before any tag write, so a mismatch leaves the version untouched.
        identity = _verify_registered_identity(
            client,
            record=record,
            model_name=self._model_name,
            semantic_version=self._semantic_version,
        )

        contract = record["candidate"]["featureContract"]

        # MLflow has no multi-tag transaction. Ordered writes make the window explicit:
        # every proof tag lands first, and the approval status is written last so a crash
        # mid-way can never leave a version marked approved without its evidence.
        proof_tags = {
            APPROVAL_MODEL_NAME_TAG: self._model_name,
            APPROVAL_SEMANTIC_VERSION_TAG: self._semantic_version,
            APPROVAL_DATASET_SHA_TAG: str(record["dataset"]["sha256"]),
            APPROVAL_CANDIDATE_ACCURACY_TAG: f"{decision.candidate_accuracy:.6f}",
            APPROVAL_BASELINE_ACCURACY_TAG: f"{decision.baseline_accuracy:.6f}",
            APPROVAL_FEATURE_CONTRACT_TAG: f"{contract['schemaId']}@{contract['schemaVersion']}",
            APPROVAL_FEATURE_CONTRACT_ORIGIN_TAG: str(contract["origin"]),
            APPROVAL_MODEL_FINGERPRINT_TAG: identity.fingerprint,
        }
        for tag, value in proof_tags.items():
            _write_tag(client, self._model_name, registry_version, tag, value)

        _write_tag(client, self._model_name, registry_version, APPROVAL_STATUS_TAG, APPROVED_STATUS)

        try:
            verify_approval_tag(
                client, self._model_name, registry_version, expected=APPROVED_STATUS
            )
        except EvaluationRegistryError:
            _withdraw_approval(client, self._model_name, registry_version)
            raise

        return f"{self._model_name}/{registry_version}"

    def _mlflow_client(self) -> Any:
        if self._client is not None:
            return self._client

        try:
            from mlflow.tracking import MlflowClient
        except ImportError as error:
            raise EvaluationRegistryError(
                "MLflow is not installed; registry publication is unavailable"
            ) from error

        try:
            return MlflowClient(tracking_uri=self._tracking_uri)
        except Exception as error:
            raise EvaluationRegistryError(f"Unable to create an MLflow client: {error}") from error


def _verify_registered_identity(
    client: Any,
    record: Mapping[str, Any],
    model_name: str,
    semantic_version: str,
) -> ModelIdentity:
    """Prove the registry artifact is the model that was evaluated.

    The registry artifact is loaded through US-16's ``ModelArtifactRegistry`` so no
    resolution logic is duplicated here. Its predictions on the recorded identity probe are
    compared with the fingerprint captured during evaluation. A mismatch raises before any
    tag is written, so an approved-but-different version is impossible.
    """

    probe, evaluated = _recorded_identity(record)
    _, registered_model = load_registered_artifact(client, model_name, semantic_version)

    probe_input: Any = probe
    declared = _declared_feature_names(registered_model)
    if declared is not None:
        import pandas as pd

        contract_features = tuple(
            feature["name"]
            for feature in record.get("candidate", {}).get("featureContract", {}).get("features", [])
        )
        columns = contract_features or declared
        if declared != columns:
            raise EvaluationRegistryError(
                f"Registered model '{model_name}' {semantic_version} feature names "
                f"{list(declared)} do not match evaluated contract {list(columns)}"
            )
        probe_input = pd.DataFrame(probe, columns=list(columns))

    registered = fingerprint_model(
        registered_model, probe_input, origin=f"{model_name}/{semantic_version}"
    )
    assert_same_model(evaluated, registered, model_name, semantic_version)
    return evaluated


def _recorded_identity(record: Mapping[str, Any]) -> tuple[np.ndarray, ModelIdentity]:
    """Rebuild the identity probe and fingerprint captured during evaluation."""

    candidate = record.get("candidate", {})
    raw_probe = candidate.get("identityProbe")
    recorded = candidate.get("identity")
    if not raw_probe or not recorded:
        raise EvaluationRegistryError(
            "The evaluation record has no model identity fingerprint; "
            "re-run the evaluation so the candidate can be identified"
        )

    probe = np.asarray(raw_probe, dtype=np.float64)
    identity = ModelIdentity(
        fingerprint=str(recorded["fingerprint"]),
        scheme=str(recorded["scheme"]),
        probe_rows=int(recorded["probeRows"]),
    )
    return probe, identity


def resolve_registry_version(client: Any, model_name: str, semantic_version: str) -> str:
    """Resolve the MLflow registry version that carries ``semantic_version``.


    US-16 owns this mapping. Importing the registry here keeps a single implementation and
    guarantees the tag lands on the version that carries the reviewed semantic version.
    """

    try:
        from skillgap_mlops import ModelArtifactRegistry
        from skillgap_mlops.errors import SkillGapMlopsError
    except ImportError as error:
        raise EvaluationRegistryError(
            "Registry integration requires the US-16 package (skillgap_mlops); "
            "it is not importable in this environment"
        ) from error

    try:
        artifact = ModelArtifactRegistry(client).find_by_semantic_version(model_name, semantic_version)
    except SkillGapMlopsError as error:
        raise EvaluationRegistryError(
            f"Unable to resolve model '{model_name}' at semantic version "
            f"{semantic_version}: {error}"
        ) from error

    if not artifact.registry_version:
        raise EvaluationRegistryError(
            f"Model '{model_name}' semantic version {semantic_version} has no registry version"
        )
    return str(artifact.registry_version)


def verify_approval_tag(client: Any, model_name: str, registry_version: str, expected: str) -> None:
    """Read the tag back so a dropped write cannot be reported as success."""

    try:
        version = client.get_model_version(model_name, registry_version)
    except Exception as error:
        raise EvaluationRegistryError(
            f"Unable to read model version '{model_name}' v{registry_version} after tagging: {error}"
        ) from error

    actual = (version.tags or {}).get(APPROVAL_STATUS_TAG)
    if actual != expected:
        raise EvaluationRegistryError(
            f"Approval tag verification failed for '{model_name}' v{registry_version}: "
            f"expected {APPROVAL_STATUS_TAG}={expected!r}, read {actual!r}"
        )


def _withdraw_approval(client: Any, model_name: str, registry_version: str) -> None:
    """Best-effort removal of the approval status after a failed readback.

    MLflow cannot delete a tag, so the status is overwritten with an explicit withdrawal
    marker. This is *not* atomic and cannot be: if the cleanup itself fails, the error is
    raised so the caller never assumes the version is safe.
    """

    try:
        client.set_model_version_tag(
            model_name, registry_version, APPROVAL_STATUS_TAG, WITHDRAWN_STATUS
        )
        version = client.get_model_version(model_name, registry_version)
    except Exception as error:
        raise EvaluationRegistryError(
            f"CRITICAL: approval status could not be withdrawn from '{model_name}' "
            f"v{registry_version} after a failed readback. The version may still appear "
            f"approved and requires manual inspection: {error}"
        ) from error

    remaining = (version.tags or {}).get(APPROVAL_STATUS_TAG)
    if remaining == APPROVED_STATUS:
        raise EvaluationRegistryError(
            f"CRITICAL: withdrawal did not take effect on '{model_name}' v{registry_version}; "
            f"the version still reads '{APPROVED_STATUS}'. Manual inspection required."
        )


def _write_tag(client: Any, model_name: str, registry_version: str, tag: str, value: str) -> None:
    try:
        client.set_model_version_tag(model_name, registry_version, tag, value)
    except Exception as error:
        raise EvaluationRegistryError(
            f"Unable to write tag '{tag}' on '{model_name}' v{registry_version}: {error}"
        ) from error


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
