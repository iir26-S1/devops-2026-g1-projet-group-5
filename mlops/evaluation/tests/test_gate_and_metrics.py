from __future__ import annotations

import numpy as np
import pytest

from skillgap_evaluation import (
    DECISION_APPROVED,
    DECISION_REJECTED,
    REASON_BASELINE_NOT_BEATEN,
    REASON_THRESHOLD_BELOW,
    AcceptancePolicy,
    CandidateEvaluation,
    EvaluationMetrics,
    MetricsValidationError,
    compute_metrics,
    evaluate_gate,
    validate_metrics,
)


def _metrics(
    accuracy: float, f1: float = 0.9, precision: float = 0.9, recall: float = 0.9
) -> EvaluationMetrics:
    return EvaluationMetrics(accuracy=accuracy, f1=f1, precision=precision, recall=recall)


def test_default_policy_matches_issue_threshold() -> None:
    assert AcceptancePolicy().accuracy_threshold == pytest.approx(0.82)
    assert AcceptancePolicy().minimum_baseline_improvement == 0.0


@pytest.mark.parametrize("threshold", [0.0, -0.1, 1.01, 2.0])
def test_policy_rejects_impossible_thresholds(threshold: float) -> None:
    with pytest.raises(ValueError):
        AcceptancePolicy(accuracy_threshold=threshold)


def test_policy_rejects_negative_improvement() -> None:
    with pytest.raises(ValueError, match="non-negative"):
        AcceptancePolicy(minimum_baseline_improvement=-0.01)


def test_candidate_above_threshold_and_baseline_is_approved() -> None:
    decision = evaluate_gate(
        CandidateEvaluation(
            candidate_metrics=_metrics(0.90),
            baseline_metrics=_metrics(0.80),
            policy=AcceptancePolicy(),
        )
    )

    assert decision.approved is True
    assert decision.decision == DECISION_APPROVED
    assert decision.status == "candidate-approved"
    assert decision.reasons == ()
    assert decision.baseline_improvement == pytest.approx(0.10)
    assert decision.conditions == {"meetsAccuracyThreshold": True, "exceedsBaseline": True}


def test_candidate_below_threshold_is_rejected() -> None:
    decision = evaluate_gate(
        CandidateEvaluation(
            candidate_metrics=_metrics(0.75),
            baseline_metrics=_metrics(0.60),
            policy=AcceptancePolicy(),
        )
    )

    assert decision.approved is False
    assert decision.decision == DECISION_REJECTED
    assert decision.status == "rejected"
    assert REASON_THRESHOLD_BELOW in decision.reasons
    assert REASON_BASELINE_NOT_BEATEN not in decision.reasons
    assert "below the required threshold" in decision.detail


def test_candidate_equal_to_threshold_is_approved_when_baseline_is_lower() -> None:
    decision = evaluate_gate(
        CandidateEvaluation(
            candidate_metrics=_metrics(0.82),
            baseline_metrics=_metrics(0.70),
            policy=AcceptancePolicy(),
        )
    )

    assert decision.approved is True


def test_candidate_that_does_not_beat_baseline_is_rejected() -> None:
    decision = evaluate_gate(
        CandidateEvaluation(
            candidate_metrics=_metrics(0.90),
            baseline_metrics=_metrics(0.90),
            policy=AcceptancePolicy(),
        )
    )

    assert decision.approved is False
    assert REASON_BASELINE_NOT_BEATEN in decision.reasons
    assert REASON_THRESHOLD_BELOW not in decision.reasons
    assert "does not exceed the baseline" in decision.detail


def test_candidate_below_baseline_is_rejected_on_both_conditions() -> None:
    decision = evaluate_gate(
        CandidateEvaluation(
            candidate_metrics=_metrics(0.70),
            baseline_metrics=_metrics(0.85),
            policy=AcceptancePolicy(),
        )
    )

    assert set(decision.reasons) == {REASON_THRESHOLD_BELOW, REASON_BASELINE_NOT_BEATEN}
    assert decision.baseline_improvement < 0


def test_custom_improvement_margin_is_enforced() -> None:
    strict = AcceptancePolicy(accuracy_threshold=0.82, minimum_baseline_improvement=0.05)
    decision = evaluate_gate(
        CandidateEvaluation(
            candidate_metrics=_metrics(0.86),
            baseline_metrics=_metrics(0.83),
            policy=strict,
        )
    )

    assert decision.approved is False
    assert REASON_BASELINE_NOT_BEATEN in decision.reasons


def test_gate_record_is_serialisable_and_complete() -> None:
    decision = evaluate_gate(
        CandidateEvaluation(
            candidate_metrics=_metrics(0.91),
            baseline_metrics=_metrics(0.77),
            policy=AcceptancePolicy(),
        )
    )
    record = decision.to_record()

    assert record["decision"] == DECISION_APPROVED
    assert record["status"] == "candidate-approved"
    assert record["accuracyThreshold"] == pytest.approx(0.82)
    assert record["candidateAccuracy"] == pytest.approx(0.91)
    assert record["baselineAccuracy"] == pytest.approx(0.77)
    assert record["conditions"] == {"meetsAccuracyThreshold": True, "exceedsBaseline": True}


def test_compute_metrics_returns_all_four_values() -> None:
    y_true = np.array([1, 1, 0, 0, 1, 0])
    y_pred = np.array([1, 0, 0, 0, 1, 1])
    metrics = compute_metrics(y_true, y_pred)

    assert set(metrics.to_dict()) == {"accuracy", "f1", "precision", "recall"}
    assert metrics.accuracy == pytest.approx(4 / 6)
    assert 0.0 <= metrics.f1 <= 1.0


@pytest.mark.parametrize(
    "bad",
    [
        {"accuracy": 0.9, "f1": 0.9, "precision": 0.9},
        {"accuracy": "high", "f1": 0.9, "precision": 0.9, "recall": 0.9},
        {"accuracy": 1.4, "f1": 0.9, "precision": 0.9, "recall": 0.9},
        {"accuracy": -0.1, "f1": 0.9, "precision": 0.9, "recall": 0.9},
        {"accuracy": True, "f1": 0.9, "precision": 0.9, "recall": 0.9},
        {"accuracy": float("nan"), "f1": 0.9, "precision": 0.9, "recall": 0.9},
    ],
)
def test_invalid_metrics_are_rejected(bad: dict) -> None:
    with pytest.raises(MetricsValidationError):
        validate_metrics(bad)


def test_compute_metrics_rejects_multiclass_target() -> None:
    with pytest.raises(MetricsValidationError, match="binary"):
        compute_metrics(np.array([0, 1, 2, 0]), np.array([0, 1, 2, 0]))


def test_compute_metrics_rejects_shape_mismatch() -> None:
    with pytest.raises(MetricsValidationError, match="shapes differ"):
        compute_metrics(np.array([0, 1]), np.array([0, 1, 0]))


def test_compute_metrics_rejects_empty_input() -> None:
    with pytest.raises(MetricsValidationError, match="empty"):
        compute_metrics(np.array([]), np.array([]))
