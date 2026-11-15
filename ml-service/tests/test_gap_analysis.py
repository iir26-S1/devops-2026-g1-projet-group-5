from skillgap_ml.gap_analysis import (
    Assessment,
    compute_gaps,
    readiness_index,
    severity_for_deficit,
)


def _assessment(skill_id: int, current: int, target: int, name: str | None = None) -> Assessment:
    return Assessment(
        skill_id=skill_id,
        skill_name=name,
        current_level=current,
        target_level=target,
    )


def test_severity_thresholds_follow_deficit_size() -> None:
    assert severity_for_deficit(1) == "MODERATE"
    assert severity_for_deficit(2) == "CRITICAL"
    assert severity_for_deficit(4) == "CRITICAL"


def test_gaps_are_ordered_by_descending_deficit_then_identifier() -> None:
    gaps = compute_gaps(
        [
            _assessment(30, 3, 4, "Moderate"),
            _assessment(10, 1, 5, "Critical first"),
            _assessment(20, 2, 5, "Critical second"),
            _assessment(40, 3, 3, "Reached target"),
            _assessment(50, 5, 3, "Above target"),
        ]
    )

    assert [gap.skill_id for gap in gaps] == [10, 20, 30]
    assert [gap.deficit for gap in gaps] == [4, 3, 1]


def test_gap_score_normalizes_the_deficit_against_the_level_scale() -> None:
    gaps = compute_gaps([_assessment(1, 3, 5, "Kubernetes")])

    assert len(gaps) == 1
    assert gaps[0].severity == "CRITICAL"
    assert gaps[0].gap_score == 0.5


def test_readiness_index_does_not_let_exceeding_skills_compensate_gaps() -> None:
    assessments = [
        _assessment(1, 5, 3),
        _assessment(2, 1, 5),
    ]

    assert readiness_index(assessments) == round((3 + 1) / (3 + 5), 4)


def test_readiness_index_is_zero_without_input() -> None:
    assert readiness_index([]) == 0.0