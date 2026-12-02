"""Feature-contract verification: ordered, versioned, and enforced before scoring.

Covers the gap that motivated the contract: a model fitted on plain NumPy arrays has no
``feature_names_in_``, so scikit-learn silently accepts permuted columns.
"""

from __future__ import annotations

import json
from pathlib import Path

import joblib
import numpy as np
import pandas as pd
import pytest
from sklearn.ensemble import RandomForestClassifier

from conftest import (
    APPROVED_MODEL,
    BASELINE_MODEL,
    EVALUATION_CSV,
    FEATURE_CONTRACT,
    WEAK_MODEL,
)
from skillgap_evaluation import (
    EvaluationRequest,
    FeatureContract,
    FeatureContractError,
    FeatureSpec,
    RecordingRegistryPublisher,
    assert_contract_matches_dataset,
    load_evaluation_dataset,
    load_joblib_model,
    resolve_contract,
    run_evaluation,
    wrap_model,
)

FEATURE_ORDER = ("current_level", "target_level", "deficit", "exercise_minutes", "prior_completions")


def _numpy_model(estimators: int = 20) -> RandomForestClassifier:
    """Fit on a plain array: no feature_names_in_, the risky case."""

    frame = pd.read_csv(EVALUATION_CSV)
    features = frame[list(FEATURE_ORDER)].to_numpy(dtype=np.float64)
    return RandomForestClassifier(n_estimators=estimators, random_state=5, n_jobs=1).fit(
        features, frame["label"].to_numpy()
    )


def _frame_model() -> RandomForestClassifier:
    """Fit on a named DataFrame: scikit-learn records feature_names_in_."""

    frame = pd.read_csv(EVALUATION_CSV)
    return RandomForestClassifier(n_estimators=20, random_state=5, n_jobs=1).fit(
        frame[list(FEATURE_ORDER)], frame["label"].to_numpy()
    )


# --- contract parsing and validation -------------------------------------------------


def test_committed_contract_is_valid_and_ordered() -> None:
    contract = FeatureContract.from_file(FEATURE_CONTRACT)

    assert contract.schema_id == "skillgap.synthetic.evaluation.features"
    assert contract.schema_version == 1
    assert contract.feature_names == FEATURE_ORDER
    assert contract.target is not None
    assert contract.target.name == "label"


def test_contract_round_trips_through_json(tmp_path: Path) -> None:
    original = FeatureContract.from_file(FEATURE_CONTRACT)
    path = tmp_path / "contract.json"
    path.write_text(json.dumps(original.to_record()), encoding="utf-8")

    assert FeatureContract.from_file(path) == original


def test_contract_accepts_bare_feature_names() -> None:
    contract = FeatureContract.from_mapping(
        {"schemaId": "x", "schemaVersion": 2, "features": ["a", "b"]}
    )
    assert contract.feature_names == ("a", "b")
    assert contract.features[0].dtype is None


@pytest.mark.parametrize(
    "payload, message",
    [
        ({"schemaVersion": 1, "features": ["a"]}, "missing required fields"),
        ({"schemaId": "x", "features": ["a"]}, "missing required fields"),
        ({"schemaId": "x", "schemaVersion": 1}, "missing required fields"),
        ({"schemaId": "", "schemaVersion": 1, "features": ["a"]}, "schemaId"),
        ({"schemaId": 123, "schemaVersion": 1, "features": ["a"]}, "schemaId"),
        ({"schemaId": "x", "schemaVersion": 0, "features": ["a"]}, "schemaVersion must be >= 1"),
        ({"schemaId": "x", "schemaVersion": "one", "features": ["a"]}, "positive integer"),
        ({"schemaId": "x", "schemaVersion": True, "features": ["a"]}, "boolean"),
        ({"schemaId": "x", "schemaVersion": 1, "features": []}, "at least one feature"),
        ({"schemaId": "x", "schemaVersion": 1, "features": ["a", "a"]}, "Duplicate feature"),
        ({"schemaId": "x", "schemaVersion": 1, "features": [{"dtype": "integer"}]}, "missing 'name'"),
        ({"schemaId": "x", "schemaVersion": 1, "features": [{"name": None}]}, "non-empty string"),
        (
            {"schemaId": "x", "schemaVersion": 1, "features": [{"name": "a", "dtype": "float32"}]},
            "unsupported dtype",
        ),
        ({"schemaId": "x", "schemaVersion": 1, "features": "a,b"}, "must be a list"),
    ],
)
def test_invalid_contracts_are_rejected(payload: dict, message: str) -> None:
    with pytest.raises(FeatureContractError, match=message):
        FeatureContract.from_mapping(payload)


def test_missing_contract_file_is_reported(tmp_path: Path) -> None:
    with pytest.raises(FeatureContractError, match="not found"):
        FeatureContract.from_file(tmp_path / "absent.json")


def test_malformed_contract_json_is_reported(tmp_path: Path) -> None:
    broken = tmp_path / "broken.json"
    broken.write_text("{not json", encoding="utf-8")

    with pytest.raises(FeatureContractError, match="Unable to read"):
        FeatureContract.from_file(broken)


def test_feature_spec_rejects_blank_name() -> None:
    with pytest.raises(FeatureContractError, match="non-empty string"):
        FeatureSpec(name="   ")


# --- resolution: explicit contract vs artifact metadata ------------------------------


def test_numpy_model_without_contract_raises_explicitly() -> None:
    model = wrap_model(_numpy_model(), "numpy-model")

    assert model.declared_feature_names is None
    with pytest.raises(FeatureContractError, match="does not expose feature metadata"):
        model.resolve(None)


def test_numpy_model_resolves_with_explicit_contract() -> None:
    model = wrap_model(_numpy_model(), "numpy-model")
    contract = FeatureContract.from_file(FEATURE_CONTRACT)

    resolved = model.resolve(contract)

    assert resolved.origin == "explicit-contract"
    assert resolved.verified is True
    assert resolved.artifact_verified is False
    assert resolved.feature_names == FEATURE_ORDER


def test_frame_model_resolves_from_artifact_metadata() -> None:
    model = wrap_model(_frame_model(), "frame-model")

    resolved = model.resolve(None)

    assert resolved.origin == "model-metadata"
    assert resolved.artifact_verified is True
    assert resolved.feature_names == FEATURE_ORDER


def test_explicit_contract_conflicting_with_model_metadata_is_rejected() -> None:
    model = wrap_model(_frame_model(), "frame-model")
    conflicting = FeatureContract.from_mapping(
        {"schemaId": "x", "schemaVersion": 1, "features": list(reversed(FEATURE_ORDER))}
    )

    with pytest.raises(FeatureContractError, match="does not match the columns"):
        model.resolve(conflicting)


def test_explicit_contract_matching_model_metadata_is_accepted() -> None:
    model = wrap_model(_frame_model(), "frame-model")
    resolved = model.resolve(FeatureContract.from_file(FEATURE_CONTRACT))

    assert resolved.origin == "explicit-contract"


def test_resolve_contract_with_empty_declared_names_is_rejected() -> None:
    with pytest.raises(FeatureContractError, match="empty feature name list"):
        resolve_contract(None, (), "empty-model")


# --- contract vs dataset -------------------------------------------------------------


def test_dataset_matches_contract_in_order() -> None:
    dataset = load_evaluation_dataset(EVALUATION_CSV)
    resolved = wrap_model(_numpy_model(), "m").resolve(FeatureContract.from_file(FEATURE_CONTRACT))

    assert_contract_matches_dataset(resolved, dataset.feature_columns, dataset.dtypes)


def test_permuted_dataset_columns_are_rejected() -> None:
    dataset = load_evaluation_dataset(EVALUATION_CSV)
    resolved = wrap_model(_numpy_model(), "m").resolve(FeatureContract.from_file(FEATURE_CONTRACT))

    with pytest.raises(FeatureContractError, match="Feature order mismatch"):
        assert_contract_matches_dataset(resolved, tuple(reversed(FEATURE_ORDER)), dataset.dtypes)


def test_missing_dataset_column_is_rejected() -> None:
    dataset = load_evaluation_dataset(EVALUATION_CSV)
    resolved = wrap_model(_numpy_model(), "m").resolve(FeatureContract.from_file(FEATURE_CONTRACT))
    reduced = FEATURE_ORDER[:-1] + ("extra_column",)

    with pytest.raises(FeatureContractError, match="missing contracted features"):
        assert_contract_matches_dataset(resolved, reduced, dataset.dtypes)


def test_feature_count_mismatch_is_rejected() -> None:
    dataset = load_evaluation_dataset(EVALUATION_CSV)
    resolved = wrap_model(_numpy_model(), "m").resolve(FeatureContract.from_file(FEATURE_CONTRACT))

    with pytest.raises(FeatureContractError, match="Feature count mismatch"):
        assert_contract_matches_dataset(resolved, FEATURE_ORDER[:3], dataset.dtypes)


def test_declared_dtype_mismatch_is_rejected() -> None:
    contract = FeatureContract.from_mapping(
        {
            "schemaId": "x",
            "schemaVersion": 1,
            "features": [
                {"name": "current_level", "dtype": "string"},
                {"name": "target_level"},
                {"name": "deficit"},
                {"name": "exercise_minutes"},
                {"name": "prior_completions"},
            ],
        }
    )
    resolved = wrap_model(_numpy_model(), "m").resolve(contract)
    dataset = load_evaluation_dataset(EVALUATION_CSV)

    with pytest.raises(FeatureContractError, match="dtype mismatch"):
        assert_contract_matches_dataset(resolved, dataset.feature_columns, dataset.dtypes)


def test_numeric_contract_accepts_integer_column() -> None:
    contract = FeatureContract.from_mapping(
        {
            "schemaId": "x",
            "schemaVersion": 1,
            "features": [{"name": name, "dtype": "number"} for name in FEATURE_ORDER],
        }
    )
    resolved = wrap_model(_numpy_model(), "m").resolve(contract)
    dataset = load_evaluation_dataset(EVALUATION_CSV)

    assert_contract_matches_dataset(resolved, dataset.feature_columns, dataset.dtypes)


def test_target_column_mismatch_is_rejected() -> None:
    contract = FeatureContract.from_mapping(
        {
            "schemaId": "x",
            "schemaVersion": 1,
            "features": list(FEATURE_ORDER),
            "target": {"name": "wrong_target", "dtype": "integer"},
        }
    )
    resolved = wrap_model(_numpy_model(), "m").resolve(contract)
    dataset = load_evaluation_dataset(EVALUATION_CSV)

    with pytest.raises(FeatureContractError, match="Target column mismatch"):
        assert_contract_matches_dataset(
            resolved,
            dataset.feature_columns,
            dataset.dtypes,
            target_column=dataset.target_column,
            target_dtype=dataset.target_dtype,
        )


# --- end-to-end enforcement ---------------------------------------------------------


def test_numpy_candidate_with_contract_evaluates_correctly(fixture_contract) -> None:
    from skillgap_evaluation import NullPublisher

    outcome = run_evaluation(
        EvaluationRequest(
            candidate_path=APPROVED_MODEL,
            baseline_path=BASELINE_MODEL,
            dataset_path=EVALUATION_CSV,
            candidate_contract=fixture_contract,
            baseline_contract=fixture_contract,
        ),
        NullPublisher(),
    )
    assert outcome.candidate_metrics.accuracy >= 0.82
    assert outcome.feature_contract_verified is True
    assert outcome.feature_contract_artifact_verified is False


def test_permuted_dataset_aborts_evaluation(fixture_contract, tmp_path: Path) -> None:
    frame = pd.read_csv(EVALUATION_CSV)
    permuted = tmp_path / "permuted.csv"
    frame[list(reversed(FEATURE_ORDER)) + ["label"]].to_csv(permuted, index=False)

    with pytest.raises(FeatureContractError, match="Feature order mismatch"):
        run_evaluation(
            EvaluationRequest(
                candidate_path=APPROVED_MODEL,
                baseline_path=BASELINE_MODEL,
                dataset_path=permuted,
                candidate_contract=fixture_contract,
                baseline_contract=fixture_contract,
            ),
            RecordingRegistryPublisher(),
        )


def test_candidate_and_baseline_are_both_checked(fixture_contract) -> None:
    """Each model's contract is verified independently against the dataset."""

    weak_without_metadata = wrap_model(_numpy_model(), "candidate")
    frame_model_with_metadata = wrap_model(_frame_model(), "baseline")

    assert weak_without_metadata.resolve(fixture_contract).origin == "explicit-contract"
    assert frame_model_with_metadata.resolve(None).origin == "model-metadata"


def test_registry_approval_refused_for_local_file_with_external_contract(fixture_contract) -> None:
    """An external contract verifies columns, not provenance: local files cannot be approved."""

    publisher = RecordingRegistryPublisher()

    with pytest.raises(FeatureContractError, match="local candidate file was evaluated"):
        run_evaluation(
            EvaluationRequest(
                candidate_path=APPROVED_MODEL,
                baseline_path=BASELINE_MODEL,
                dataset_path=EVALUATION_CSV,
                candidate_contract=fixture_contract,
                baseline_contract=fixture_contract,
            ),
            publisher,
        )

    assert publisher.published == []


def test_artifact_metadata_evaluates_without_external_contract_but_refuses_registry(
    tmp_path: Path,
) -> None:
    from skillgap_evaluation import NullPublisher

    frame = pd.read_csv(EVALUATION_CSV)
    strong = RandomForestClassifier(n_estimators=60, random_state=9, n_jobs=1)
    strong.fit(frame[list(FEATURE_ORDER)], frame["label"])
    weak = RandomForestClassifier(max_depth=1, random_state=9, n_jobs=1)
    weak.fit(frame[list(FEATURE_ORDER)], frame["label"])

    candidate = tmp_path / "strong.joblib"
    baseline = tmp_path / "weak.joblib"
    joblib.dump(strong, candidate)
    joblib.dump(weak, baseline)

    outcome = run_evaluation(
        EvaluationRequest(
            candidate_path=candidate,
            baseline_path=baseline,
            dataset_path=EVALUATION_CSV,
        ),
        NullPublisher(),
    )
    assert outcome.feature_contract_artifact_verified is True

    publisher = RecordingRegistryPublisher()
    with pytest.raises(FeatureContractError, match="local candidate file was evaluated"):
        run_evaluation(
            EvaluationRequest(
                candidate_path=candidate,
                baseline_path=baseline,
                dataset_path=EVALUATION_CSV,
            ),
            publisher,
        )
    assert publisher.published == []


def test_unverifiable_candidate_is_rejected_even_if_accurate() -> None:
    """Without artifact metadata and without a contract, no score is produced at all."""

    with pytest.raises(FeatureContractError, match="does not expose feature metadata"):
        run_evaluation(
            EvaluationRequest(
                candidate_path=APPROVED_MODEL,
                baseline_path=WEAK_MODEL,
                dataset_path=EVALUATION_CSV,
            ),
            RecordingRegistryPublisher(),
        )


def test_dataset_records_feature_dtypes() -> None:
    dataset = load_evaluation_dataset(EVALUATION_CSV)

    assert dataset.dtypes["current_level"] == "integer"
    assert dataset.to_record()["featureDtypes"]["prior_completions"] == "integer"


def test_load_joblib_model_reports_declared_names() -> None:
    assert load_joblib_model(APPROVED_MODEL).declared_feature_names is None
