"""Acceptance policy for candidate models (US-17).

The threshold is a product decision recorded in issue #25, not a value derived from
observed performance. Changing it requires a product decision, never a results tweak.
"""

from __future__ import annotations

from dataclasses import dataclass

DEFAULT_ACCURACY_THRESHOLD = 0.82

MINIMUM_BASELINE_IMPROVEMENT = 0.0

APPROVED_STATUS = "candidate-approved"

WITHDRAWN_STATUS = "approval-withdrawn"

APPROVAL_STATUS_TAG = "skillgap.candidate_status"

APPROVAL_MODEL_NAME_TAG = "skillgap.evaluation.model_name"
APPROVAL_SEMANTIC_VERSION_TAG = "skillgap.evaluation.semantic_version"
APPROVAL_DATASET_SHA_TAG = "skillgap.evaluation.dataset_sha256"
APPROVAL_CANDIDATE_ACCURACY_TAG = "skillgap.evaluation.candidate_accuracy"
APPROVAL_BASELINE_ACCURACY_TAG = "skillgap.evaluation.baseline_accuracy"
APPROVAL_FEATURE_CONTRACT_TAG = "skillgap.evaluation.feature_contract"
APPROVAL_FEATURE_CONTRACT_ORIGIN_TAG = "skillgap.evaluation.feature_contract_origin"
APPROVAL_MODEL_FINGERPRINT_TAG = "skillgap.evaluation.model_fingerprint"

EVALUATION_RECORD_KIND = "model-evaluation"


@dataclass(frozen=True)
class AcceptancePolicy:
    """Two explicit conditions a candidate must satisfy on the same held-out split."""

    accuracy_threshold: float = DEFAULT_ACCURACY_THRESHOLD
    minimum_baseline_improvement: float = MINIMUM_BASELINE_IMPROVEMENT

    def __post_init__(self) -> None:
        if not 0.0 < self.accuracy_threshold <= 1.0:
            raise ValueError(
                f"Accuracy threshold must be within (0, 1], received {self.accuracy_threshold}"
            )
        if self.minimum_baseline_improvement < 0.0:
            raise ValueError(
                f"Minimum baseline improvement must be non-negative, "
                f"received {self.minimum_baseline_improvement}"
            )
