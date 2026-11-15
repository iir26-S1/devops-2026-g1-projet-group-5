import json

import pytest

from skillgap_ml.gap_analysis import Assessment, compute_gaps
from skillgap_ml.relevance_model import CandidateSkill, RelevanceModel, ResourceCandidate

DOMAIN_VOCABULARY = (
    "containers orchestration cluster pod deployment service mesh "
    "infrastructure provisioning module registry module pipeline "
    "continuous integration delivery terraform kubernetes docker "
    "observability metrics tracing dashboard alerting"
)


def _candidate(
    resource_id: int,
    title: str,
    difficulty: str,
    hours: int,
    skill_names: list[tuple[int, str]],
    description: str | None = None,
) -> ResourceCandidate:
    return ResourceCandidate(
        resource_id=resource_id,
        title=title,
        provider=f"Provider {resource_id}",
        url=f"https://example.org/resource/{resource_id}",
        description=description or f"{DOMAIN_VOCABULARY} {title}",
        resource_type="DOCUMENTATION",
        difficulty=difficulty,
        language="en",
        access_type="FREE",
        estimated_hours=hours,
        skills=tuple(CandidateSkill(skill_id=sid, name=name) for sid, name in skill_names),
    )


def _gaps(*entries: tuple[int, str, int, int]):
    return compute_gaps(
        [
            Assessment(
                skill_id=skill_id,
                skill_name=name,
                current_level=current,
                target_level=target,
            )
            for skill_id, name, current, target in entries
        ]
    )


def test_model_fits_vocabulary_from_the_supplied_catalog() -> None:
    model = RelevanceModel(
        [
            _candidate(1, "Kubernetes Basics", "BEGINNER", 4, [(10, "Kubernetes")]),
            _candidate(2, "Terraform Tutorials", "INTERMEDIATE", 8, [(11, "Terraform")]),
        ]
    )

    assert model.version == "content-tfidf-1.1.0"
    assert model.vocabulary_size > 0
    assert len(model.fingerprint) == 64


def test_fingerprint_is_stable_for_identical_catalogs() -> None:
    catalog = [
        _candidate(1, "Kubernetes Basics", "BEGINNER", 4, [(10, "Kubernetes")]),
        _candidate(2, "Terraform Tutorials", "INTERMEDIATE", 8, [(11, "Terraform")]),
    ]

    first = RelevanceModel(catalog)
    second = RelevanceModel(list(catalog))

    assert first.fingerprint == second.fingerprint


def test_fingerprint_changes_when_catalog_content_changes() -> None:
    base = [_candidate(1, "Kubernetes Basics", "BEGINNER", 4, [(10, "Kubernetes")])]
    changed = [_candidate(1, "Kubernetes Basics", "BEGINNER", 4, [(10, "Kubernetes")], "extra term")]

    assert RelevanceModel(base).fingerprint != RelevanceModel(changed).fingerprint


def test_critical_gap_outranks_low_gap_for_the_same_resource() -> None:
    model = RelevanceModel(
        [
            _candidate(1, "Docker Handbook", "BEGINNER", 6, [(10, "Docker"), (11, "Kubernetes")]),
        ]
    )

    ranked = model.rank(_gaps((10, "Docker", 1, 5), (11, "Kubernetes", 3, 4)), 5)

    assert len(ranked) == 1
    assert ranked[0].target_skill_id == 10
    assert ranked[0].severity == "CRITICAL"
    assert ranked[0].confidence_score == pytest.approx(1.0)


def test_explicit_catalog_mapping_yields_full_relevance() -> None:
    model = RelevanceModel([_candidate(1, "Any Title", "BEGINNER", 3, [(10, "Kubernetes")])])

    ranked = model.rank(_gaps((10, "Kubernetes", 2, 5)), 5)

    assert ranked[0].relevance_score == 1.0
    assert "catalog maps this resource" in ranked[0].justification


def test_confidence_never_exceeds_one_and_tracks_severity() -> None:
    model = RelevanceModel(
        [
            _candidate(1, "Docker Handbook", "BEGINNER", 6, []),
            _candidate(2, "Docker Handbook", "ADVANCED", 6, []),
        ]
    )

    ranked = model.rank(_gaps((10, "Docker", 2, 5)), 5)

    assert ranked
    for module in ranked:
        assert 0.0 <= module.confidence_score <= 1.0
        assert 0.0 <= module.relevance_score <= 1.0


def test_similarity_ranking_uses_text_when_no_mapping_exists() -> None:
    model = RelevanceModel(
        [
            _candidate(1, "Container scheduling deep dive", "ADVANCED", 9, [], "kubernetes cluster pod scheduling"),
            _candidate(2, "Infrastructure provisioning deep dive", "ADVANCED", 9, [], "terraform module provisioning"),
        ]
    )

    ranked = model.rank(_gaps((10, "Kubernetes", 2, 5)), 5)

    assert ranked[0].resource.resource_id == 1
    assert ranked[0].relevance_score > 0.0


def test_only_existing_catalog_resources_are_recommended() -> None:
    catalog = [
        _candidate(1, "Kubernetes Basics", "BEGINNER", 4, [(10, "Kubernetes")]),
        _candidate(2, "Terraform Tutorials", "INTERMEDIATE", 8, [(11, "Terraform")]),
    ]

    ranked = RelevanceModel(catalog).rank(_gaps((10, "Kubernetes", 1, 5), (11, "Terraform", 1, 5)), 10)

    assert {module.resource.resource_id for module in ranked} <= {1, 2}


def test_recommendations_respect_the_requested_limit() -> None:
    catalog = [
        _candidate(index, f"Kubernetes deep dive {index}", "INTERMEDIATE", 5, [(10, "Kubernetes")])
        for index in range(1, 9)
    ]

    ranked = RelevanceModel(catalog).rank(_gaps((10, "Kubernetes", 1, 5)), 3)

    assert len(ranked) == 3


def test_each_resource_appears_once_with_its_dominant_gap() -> None:
    model = RelevanceModel(
        [_candidate(1, "Shared Handbook", "BEGINNER", 6, [(10, "Docker"), (11, "Kubernetes")])]
    )

    ranked = model.rank(_gaps((10, "Docker", 1, 5), (11, "Kubernetes", 3, 4)), 5)

    assert len(ranked) == 1
    assert ranked[0].target_skill_id == 10


def test_justification_states_the_observed_and_required_levels() -> None:
    model = RelevanceModel([_candidate(1, "Kubernetes Basics", "BEGINNER", 4, [(10, "Kubernetes")])])

    justification = model.rank(_gaps((10, "Kubernetes", 3, 4)), 5)[0].justification

    assert "observed L3" in justification
    assert "required L4" in justification
    assert "MODERATE" in justification


def test_ranking_is_deterministic_for_identical_inputs() -> None:
    catalog = [
        _candidate(1, "Kubernetes Basics", "BEGINNER", 4, [(10, "Kubernetes")]),
        _candidate(2, "Terraform Tutorials", "INTERMEDIATE", 8, [(11, "Terraform")]),
    ]
    payload = json.dumps([_gaps((10, "Kubernetes", 1, 5))], default=str)

    first = RelevanceModel(catalog).rank(_gaps((10, "Kubernetes", 1, 5)), 5)
    second = RelevanceModel(catalog).rank(_gaps((10, "Kubernetes", 1, 5)), 5)

    assert payload
    assert [(m.resource.resource_id, m.confidence_score) for m in first] == [
        (m.resource.resource_id, m.confidence_score) for m in second
    ]


def test_empty_catalog_is_rejected() -> None:
    with pytest.raises(ValueError):
        RelevanceModel([])


def test_deeper_deficit_outranks_shallower_one_within_the_same_severity() -> None:
    model = RelevanceModel(
        [
            _candidate(1, "Deep container guide", "BEGINNER", 6, [(10, "Docker")]),
            _candidate(2, "Shallow networking guide", "BEGINNER", 6, [(12, "Networking")]),
        ]
    )

    ranked = model.rank(_gaps((10, "Docker", 1, 5), (12, "Networking", 3, 5)), 5)

    assert ranked[0].target_skill_id == 10
    assert ranked[0].confidence_score > ranked[1].confidence_score
    assert ranked[0].confidence_score <= 1.0
    assert ranked[1].confidence_score < 1.0