from __future__ import annotations

from pathlib import Path

import pandas as pd
import pytest

from conftest import EVALUATION_CSV, LEAKY_CSV, TRAINING_CSV
from skillgap_evaluation import (
    DatasetValidationError,
    assert_split_is_disjoint,
    compute_dataset_digest,
    load_evaluation_dataset,
)


def test_loads_held_out_split_with_digest_and_shape() -> None:
    dataset = load_evaluation_dataset(EVALUATION_CSV)

    assert dataset.row_count == 200
    assert len(dataset.feature_columns) == 5
    assert dataset.features.shape == (200, 5)
    assert dataset.labels.shape == (200,)
    assert len(dataset.sha256) == 64
    assert dataset.target_column == "label"


def test_digest_is_stable_across_calls() -> None:
    assert compute_dataset_digest(EVALUATION_CSV) == compute_dataset_digest(EVALUATION_CSV)


def test_missing_dataset_fails_explicitly(tmp_path: Path) -> None:
    with pytest.raises(DatasetValidationError, match="not found"):
        load_evaluation_dataset(tmp_path / "absent.csv")


def test_directory_is_rejected(tmp_path: Path) -> None:
    with pytest.raises(DatasetValidationError, match="not a regular file"):
        load_evaluation_dataset(tmp_path)


def test_missing_target_column_is_rejected(tmp_path: Path) -> None:
    frame = pd.read_csv(EVALUATION_CSV).drop(columns=["label"])
    target = tmp_path / "no_target.csv"
    frame.to_csv(target, index=False)

    with pytest.raises(DatasetValidationError, match="must contain a 'label' column"):
        load_evaluation_dataset(target)


def test_non_numeric_feature_is_rejected(tmp_path: Path) -> None:
    frame = pd.read_csv(EVALUATION_CSV)
    frame["deficit"] = "not-a-number"
    target = tmp_path / "text_feature.csv"
    frame.to_csv(target, index=False)

    with pytest.raises(DatasetValidationError, match="must be numeric"):
        load_evaluation_dataset(target)


def test_non_binary_target_is_rejected(tmp_path: Path) -> None:
    frame = pd.read_csv(EVALUATION_CSV)
    frame.loc[0, "label"] = 2
    target = tmp_path / "three_class.csv"
    frame.to_csv(target, index=False)

    with pytest.raises(DatasetValidationError, match="must be binary"):
        load_evaluation_dataset(target)


def test_empty_dataset_is_rejected(tmp_path: Path) -> None:
    target = tmp_path / "empty.csv"
    target.write_text("current_level,target_level,deficit,label\n", encoding="utf-8")

    with pytest.raises(DatasetValidationError, match="no rows"):
        load_evaluation_dataset(target)


def test_disjoint_split_is_accepted() -> None:
    dataset = load_evaluation_dataset(EVALUATION_CSV)
    assert_split_is_disjoint(dataset, TRAINING_CSV)


def test_overlapping_split_is_rejected_as_leakage() -> None:
    leaky = load_evaluation_dataset(LEAKY_CSV)
    with pytest.raises(DatasetValidationError, match="Data leakage"):
        assert_split_is_disjoint(leaky, TRAINING_CSV)


def test_missing_training_file_is_reported(tmp_path: Path) -> None:
    dataset = load_evaluation_dataset(EVALUATION_CSV)
    with pytest.raises(DatasetValidationError, match="Training dataset not found"):
        assert_split_is_disjoint(dataset, tmp_path / "absent.csv")


def test_modified_dataset_changes_the_digest(tmp_path: Path) -> None:
    original = compute_dataset_digest(EVALUATION_CSV)
    frame = pd.read_csv(EVALUATION_CSV)
    frame.loc[0, "label"] = 1 - int(frame.loc[0, "label"])
    modified = tmp_path / "modified.csv"
    frame.to_csv(modified, index=False)

    assert compute_dataset_digest(modified) != original


def test_nan_feature_values_are_rejected(tmp_path: Path) -> None:
    frame = pd.read_csv(EVALUATION_CSV)
    frame.loc[0, "deficit"] = float("nan")
    target = tmp_path / "nan_feature.csv"
    frame.to_csv(target, index=False)

    with pytest.raises(DatasetValidationError, match="missing or non-finite"):
        load_evaluation_dataset(target)


def test_non_zero_one_binary_labels_are_rejected(tmp_path: Path) -> None:
    frame = pd.read_csv(EVALUATION_CSV)
    frame["label"] = frame["label"].replace({0: 2, 1: 5})
    target = tmp_path / "shifted_labels.csv"
    frame.to_csv(target, index=False)

    with pytest.raises(DatasetValidationError, match="must be binary"):
        load_evaluation_dataset(target)
