"""Resolve the candidate model directly from the MLflow registry (US-17).

Publishing an approval on a registry version requires evaluating *that* version's
artifact, not a local file that merely behaves similarly. This module loads the exact
version through US-16's ``ModelArtifactRegistry`` so the scored model and the tagged model
are the same object resolved once.

A local-file mode remains available for evaluations that publish nothing; the identity
fingerprint in that mode is behavioural evidence, not cryptographic identity, and the
registry publisher refuses it unless the artifact itself declares the feature contract.
"""

from __future__ import annotations

from collections.abc import Iterable
from dataclasses import dataclass
from typing import Any

from .errors import EvaluationRegistryError  # noqa: F401  (re-exported for callers)
from .models import FEATURE_NAMES_ATTRIBUTE, LoadedModel

CANDIDATE_SOURCE_LOCAL = "local-file"
CANDIDATE_SOURCE_REGISTRY = "mlflow-registry"


@dataclass(frozen=True)
class ResolvedCandidate:
    """A candidate together with a description of where it came from."""

    model: LoadedModel
    source: str
    registry_version: str | None = None
    semantic_version: str | None = None
    model_name: str | None = None

    @property
    def from_registry(self) -> bool:
        return self.source == CANDIDATE_SOURCE_REGISTRY

    def to_record(self) -> dict[str, object]:
        record: dict[str, object] = {"source": self.source}
        if self.model_name is not None:
            record["modelName"] = self.model_name
        if self.semantic_version is not None:
            record["semanticVersion"] = self.semantic_version
        if self.registry_version is not None:
            record["registryVersion"] = self.registry_version
        return record


def load_registry_candidate(
    client: Any,
    model_name: str,
    semantic_version: str,
    baseline_feature_names: Iterable[str] | None = None,
) -> ResolvedCandidate:
    """Resolve the registry version once, then load that exact artifact.

    The returned model is the object that will be scored *and* tagged, so identity is a
    fact of provenance rather than an inference from predictions.
    """

    if not model_name or not model_name.strip():
        raise EvaluationRegistryError("A registered model name is required for registry evaluation")
    if not semantic_version or not semantic_version.strip():
        raise EvaluationRegistryError(
            "A semantic version is required for registry evaluation"
        )

    try:
        from skillgap_mlops import ModelArtifactRegistry
        from skillgap_mlops.errors import SkillGapMlopsError
    except ImportError as error:
        raise EvaluationRegistryError(
            "Registry evaluation requires the US-16 package (skillgap_mlops)"
        ) from error

    registry = ModelArtifactRegistry(client)
    try:
        artifact = registry.find_by_semantic_version(model_name, semantic_version)
        estimator = registry.load(model_name, semantic_version)
    except SkillGapMlopsError as error:
        raise EvaluationRegistryError(
            f"Unable to load model '{model_name}' {semantic_version} from the registry: {error}"
        ) from error

    declared = getattr(estimator, FEATURE_NAMES_ATTRIBUTE, None)
    loaded = LoadedModel(
        model=estimator,
        origin=f"{model_name}/{artifact.registry_version}",
        kind=CANDIDATE_SOURCE_REGISTRY,
        declared_feature_names=tuple(str(name) for name in declared) if declared is not None else None,
    )

    if baseline_feature_names is not None and loaded.declared_feature_names is not None:
        expected = tuple(baseline_feature_names)
        if loaded.declared_feature_names != expected:
            raise EvaluationRegistryError(
                f"Registered candidate '{model_name}' {semantic_version} was fitted on "
                f"{list(loaded.declared_feature_names)}, but the evaluation dataset exposes "
                f"{list(expected)}"
            )

    return ResolvedCandidate(
        model=loaded,
        source=CANDIDATE_SOURCE_REGISTRY,
        registry_version=str(artifact.registry_version),
        semantic_version=semantic_version,
        model_name=model_name,
    )
