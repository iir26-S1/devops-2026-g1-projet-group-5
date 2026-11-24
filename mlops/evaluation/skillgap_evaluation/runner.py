"""End-to-end candidate evaluation used by the CLI and by the CI job (US-17).

Evaluation order is fixed so a rejection can never reach the registry:

1. load and validate the held-out dataset;
2. optionally prove the split is disjoint from the training data;
3. load the baseline and the candidate, then resolve a verifiable feature contract for each;
4. require both contracts to match the dataset's columns and order;
5. score both models on the same rows;
6. apply the acceptance policy;
7. publish the outcome through the injected publisher.

Registry publication additionally refuses any approval whose feature order could not be
verified, so an unverifiable candidate can never be tagged `candidate-approved`.
"""

from __future__ import annotations

from collections.abc import Mapping
from dataclasses import dataclass
from pathlib import Path
from typing import Any

from .candidate_source import (
    CANDIDATE_SOURCE_LOCAL,
    ResolvedCandidate,
    load_registry_candidate,
)
from .dataset import EvaluationDataset, assert_split_is_disjoint, load_evaluation_dataset
from .errors import (
    EvaluationError,
    FeatureContractError,
    ModelLoadError,
)
from .feature_contract import FeatureContract, ResolvedFeatureContract
from .gate import CandidateEvaluation, GateDecision, evaluate_gate
from .identity import build_probe, fingerprint_predictions
from .metrics import EvaluationMetrics
from .models import LoadedModel, load_joblib_model
from .policy import AcceptancePolicy
from .publisher import EvaluationPublisher, RegistryPublisher


@dataclass(frozen=True)
class EvaluationRequest:
    baseline_path: Path
    dataset_path: Path
    candidate_path: Path | None = None
    registry_model_name: str | None = None
    registry_semantic_version: str | None = None
    mlflow_client: Any | None = None
    training_path: Path | None = None
    policy: AcceptancePolicy = AcceptancePolicy()
    model_name: str | None = None
    semantic_version: str | None = None
    candidate_contract: FeatureContract | None = None
    baseline_contract: FeatureContract | None = None

    def __post_init__(self) -> None:
        registry_mode = self.registry_model_name is not None or self.registry_semantic_version is not None
        if registry_mode:
            if not self.registry_model_name or not self.registry_semantic_version:
                raise ValueError(
                    "Registry evaluation requires both registry_model_name and registry_semantic_version"
                )
            if self.candidate_path is not None:
                raise ValueError(
                    "Provide either candidate_path or the registry model/version, not both: "
                    "a registry approval must score the registry artifact"
                )
            if self.mlflow_client is None:
                raise ValueError("Registry evaluation requires an mlflow_client")
        elif self.candidate_path is None:
            raise ValueError("Provide candidate_path or a registry model and semantic version")

    @property
    def uses_registry_candidate(self) -> bool:
        return self.registry_model_name is not None


@dataclass(frozen=True)
class EvaluationOutcome:
    decision: GateDecision
    candidate_metrics: EvaluationMetrics
    baseline_metrics: EvaluationMetrics
    dataset: EvaluationDataset
    candidate_contract: ResolvedFeatureContract
    baseline_contract: ResolvedFeatureContract
    published_to: str
    record: dict[str, Any]

    @property
    def exit_code(self) -> int:
        return 0 if self.decision.approved else 1

    @property
    def feature_contract_verified(self) -> bool:
        """Both models' feature order is known before scoring (explicit or artifact)."""

        return self.candidate_contract.verified and self.baseline_contract.verified

    @property
    def feature_contract_artifact_verified(self) -> bool:
        """Both artifacts declare their own column order, enabling registry approval."""

        return self.candidate_contract.artifact_verified and self.baseline_contract.artifact_verified


def run_evaluation(request: EvaluationRequest, publisher: EvaluationPublisher) -> EvaluationOutcome:
    dataset = load_evaluation_dataset(request.dataset_path)
    if request.training_path is not None:
        assert_split_is_disjoint(dataset, request.training_path, dataset.target_column)

    baseline = load_joblib_model(request.baseline_path)

    if request.uses_registry_candidate:
        resolved = load_registry_candidate(
            request.mlflow_client,
            request.registry_model_name or "",
            request.registry_semantic_version or "",
        )
        candidate = resolved.model
    else:
        candidate = load_joblib_model(request.candidate_path)
        resolved = ResolvedCandidate(model=candidate, source=CANDIDATE_SOURCE_LOCAL)

    if (
        candidate.resolved_path is not None
        and baseline.resolved_path is not None
        and candidate.resolved_path == baseline.resolved_path
    ):
        raise ModelLoadError("Candidate and baseline artifacts resolve to the same file")

    baseline_contract = baseline.resolve(request.baseline_contract)
    candidate_contract = candidate.resolve(request.candidate_contract)

    baseline_metrics = baseline.evaluate(
        dataset.features,
        dataset.labels,
        baseline_contract,
        dataset.feature_columns,
        dataset.dtypes,
        target_column=dataset.target_column,
        target_dtype=dataset.target_dtype,
    )
    candidate_metrics = candidate.evaluate(
        dataset.features,
        dataset.labels,
        candidate_contract,
        dataset.feature_columns,
        dataset.dtypes,
        target_column=dataset.target_column,
        target_dtype=dataset.target_dtype,
    )

    decision = evaluate_gate(
        CandidateEvaluation(
            candidate_metrics=candidate_metrics,
            baseline_metrics=baseline_metrics,
            policy=request.policy,
        )
    )

    record = _build_record(
        request=request,
        dataset=dataset,
        candidate=candidate,
        baseline=baseline,
        candidate_contract=candidate_contract,
        baseline_contract=baseline_contract,
        candidate_metrics=candidate_metrics,
        baseline_metrics=baseline_metrics,
        resolved=resolved,
    )

    if isinstance(publisher, RegistryPublisher) and decision.approved:
        _require_verifiable_contract(resolved)

    published_to = publisher.publish(record, decision)

    return EvaluationOutcome(
        decision=decision,
        candidate_metrics=candidate_metrics,
        baseline_metrics=baseline_metrics,
        dataset=dataset,
        candidate_contract=candidate_contract,
        baseline_contract=baseline_contract,
        published_to=published_to,
        record=record,
    )


def _require_verifiable_contract(resolved: ResolvedCandidate) -> None:
    """Registry approval requires evaluating the registered artifact directly.

    A registry-resolved candidate carries provenance: it *is* the artifact being tagged.
    A local file cannot authorize a registry approval because its content is not provably
    the stored registry artifact.
    """

    if resolved.from_registry:
        return
    raise FeatureContractError(
        "Registry approval refused: a local candidate file was evaluated, so the registry "
        "artifact cannot be proven to be the scored model. Evaluate the registry version "
        "directly (registry_model_name + registry_semantic_version) to publish an approval."
    )


def _build_record(
    request: EvaluationRequest,
    dataset: EvaluationDataset,
    candidate: LoadedModel,
    baseline: LoadedModel,
    candidate_contract: ResolvedFeatureContract,
    baseline_contract: ResolvedFeatureContract,
    candidate_metrics: EvaluationMetrics,
    baseline_metrics: EvaluationMetrics,
    resolved: ResolvedCandidate,
) -> dict[str, Any]:
    record: dict[str, Any] = {
        "dataset": dataset.to_record(),
        "candidate": {
            "artifact": candidate.origin,
            "loader": candidate.kind,
            "featureContract": candidate_contract.to_record(),
            "metrics": candidate_metrics.to_dict(),
            "provenance": resolved.to_record(),
        },
        "baseline": {
            "artifact": baseline.origin,
            "loader": baseline.kind,
            "featureContract": baseline_contract.to_record(),
            "metrics": baseline_metrics.to_dict(),
        },
        "evaluatedFeatureOrder": list(dataset.feature_columns),
        "featureContractVerified": candidate_contract.verified and baseline_contract.verified,
        "featureContractArtifactVerified": (
            candidate_contract.artifact_verified and baseline_contract.artifact_verified
        ),
        "policy": {
            "accuracyThreshold": request.policy.accuracy_threshold,
            "minimumBaselineImprovement": request.policy.minimum_baseline_improvement,
        },
        "trainingSplitChecked": request.training_path is not None,
    }
    if request.model_name:
        record["candidate"]["modelName"] = request.model_name
    if request.semantic_version:
        record["candidate"]["semanticVersion"] = request.semantic_version

    # Identity evidence: lets the publisher prove the registry artifact is this model.
    probe = build_probe(dataset.features)
    probe_predictions = candidate.predict(probe, candidate_contract)
    identity = fingerprint_predictions(probe_predictions)
    record["candidate"]["identity"] = identity.to_record()
    record["candidate"]["identityProbe"] = probe.tolist()

    return record


def ensure_evaluation_errors(error: Exception) -> EvaluationError:
    if isinstance(error, EvaluationError):
        return error
    return EvaluationError(str(error))


def load_outcome_record(path: str | Path) -> Mapping[str, Any]:
    """Read back a persisted record, used by tests to assert the approval status."""

    import json

    return json.loads(Path(path).read_text(encoding="utf-8"))
