"""Candidate acceptance decision (US-17).

Both conditions are evaluated on the same held-out split:
1. candidate accuracy must reach the configured threshold (0.82 by default);
2. candidate accuracy must strictly exceed the baseline accuracy.
"""

from __future__ import annotations

from dataclasses import dataclass, field

from .metrics import EvaluationMetrics
from .policy import APPROVED_STATUS, AcceptancePolicy

DECISION_APPROVED = "APPROVED"
DECISION_REJECTED = "REJECTED"

REASON_THRESHOLD_BELOW = "accuracy_below_threshold"
REASON_BASELINE_NOT_BEATEN = "baseline_not_exceeded"


@dataclass(frozen=True)
class CandidateEvaluation:
    candidate_metrics: EvaluationMetrics
    baseline_metrics: EvaluationMetrics
    policy: AcceptancePolicy


@dataclass(frozen=True)
class GateDecision:
    approved: bool
    status: str
    reasons: tuple[str, ...]
    detail: str
    accuracy_threshold: float
    candidate_accuracy: float
    baseline_accuracy: float
    baseline_improvement: float
    conditions: dict[str, bool] = field(default_factory=dict)

    @property
    def decision(self) -> str:
        return DECISION_APPROVED if self.approved else DECISION_REJECTED

    def to_record(self) -> dict[str, object]:
        return {
            "decision": self.decision,
            "status": self.status,
            "approved": self.approved,
            "reasons": list(self.reasons),
            "detail": self.detail,
            "accuracyThreshold": self.accuracy_threshold,
            "candidateAccuracy": self.candidate_accuracy,
            "baselineAccuracy": self.baseline_accuracy,
            "baselineImprovement": self.baseline_improvement,
            "conditions": dict(self.conditions),
        }


def evaluate_gate(evaluation: CandidateEvaluation) -> GateDecision:
    policy = evaluation.policy
    candidate_accuracy = evaluation.candidate_metrics.accuracy
    baseline_accuracy = evaluation.baseline_metrics.accuracy
    improvement = candidate_accuracy - baseline_accuracy

    meets_threshold = candidate_accuracy >= policy.accuracy_threshold
    beats_baseline = improvement > policy.minimum_baseline_improvement

    reasons: list[str] = []
    details: list[str] = []
    if not meets_threshold:
        reasons.append(REASON_THRESHOLD_BELOW)
        details.append(
            f"candidate accuracy {candidate_accuracy:.6f} is below the required "
            f"threshold {policy.accuracy_threshold:.6f}"
        )
    if not beats_baseline:
        reasons.append(REASON_BASELINE_NOT_BEATEN)
        details.append(
            f"candidate accuracy {candidate_accuracy:.6f} does not exceed the baseline "
            f"accuracy {baseline_accuracy:.6f}"
        )

    approved = meets_threshold and beats_baseline
    if approved:
        detail = (
            f"candidate accuracy {candidate_accuracy:.6f} meets the threshold "
            f"{policy.accuracy_threshold:.6f} and exceeds the baseline "
            f"{baseline_accuracy:.6f} by {improvement:.6f}"
        )
    else:
        detail = "; ".join(details)

    return GateDecision(
        approved=approved,
        status=APPROVED_STATUS if approved else "rejected",
        reasons=tuple(reasons),
        detail=detail,
        accuracy_threshold=policy.accuracy_threshold,
        candidate_accuracy=candidate_accuracy,
        baseline_accuracy=baseline_accuracy,
        baseline_improvement=improvement,
        conditions={
            "meetsAccuracyThreshold": meets_threshold,
            "exceedsBaseline": beats_baseline,
        },
    )
