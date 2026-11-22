"""Held-out evaluation dataset loading and integrity checks (US-17).

The digest helper is deliberately small and local. US-16 ships a fuller
``skillgap_mlops.dataset_fingerprint`` module; once that PR is merged this helper is
replaced by it so both stories publish the same ``dataset.sha256`` value.
"""

from __future__ import annotations

import hashlib
from collections.abc import Iterable, Mapping
from dataclasses import dataclass
from pathlib import Path

import numpy as np
import pandas as pd

from .errors import DatasetValidationError
from .feature_contract import classify_numeric_dtype

DEFAULT_TARGET_COLUMN = "label"
DEFAULT_CHUNK_SIZE = 1024 * 1024


@dataclass(frozen=True)
class EvaluationDataset:
    path: Path
    sha256: str
    row_count: int
    target_column: str
    feature_columns: tuple[str, ...]
    features: np.ndarray
    labels: np.ndarray
    dtypes: Mapping[str, str]

    def to_record(self) -> dict[str, object]:
        return {
            "path": self.path.name,
            "sha256": self.sha256,
            "rows": self.row_count,
            "targetColumn": self.target_column,
            "featureColumns": list(self.feature_columns),
            "featureDtypes": dict(self.dtypes),
        }


def compute_dataset_digest(path: str | Path) -> str:
    """Stream the dataset through SHA-256 so large files stay memory bounded."""

    dataset_path = Path(path)
    digest = hashlib.sha256()
    try:
        with dataset_path.open("rb") as stream:
            while chunk := stream.read(DEFAULT_CHUNK_SIZE):
                digest.update(chunk)
    except OSError as error:
        raise DatasetValidationError(f"Unable to read dataset {dataset_path}: {error}") from error
    return digest.hexdigest()


def load_evaluation_dataset(
    path: str | Path,
    target_column: str = DEFAULT_TARGET_COLUMN,
) -> EvaluationDataset:
    """Load a held-out split and fail explicitly on any integrity problem."""

    dataset_path = Path(path).expanduser()
    if not dataset_path.exists():
        raise DatasetValidationError(f"Evaluation dataset not found: {dataset_path}")
    if not dataset_path.is_file():
        raise DatasetValidationError(f"Evaluation dataset is not a regular file: {dataset_path}")

    frame = _read_frame(dataset_path)
    if target_column not in frame.columns:
        raise DatasetValidationError(
            f"Evaluation dataset {dataset_path} must contain a '{target_column}' column"
        )

    feature_columns = tuple(column for column in frame.columns if column != target_column)
    if not feature_columns:
        raise DatasetValidationError(
            f"Evaluation dataset {dataset_path} must contain at least one feature column"
        )

    non_numeric = [
        column for column in feature_columns if not pd.api.types.is_numeric_dtype(frame[column])
    ]
    if non_numeric:
        raise DatasetValidationError(
            f"Evaluation features must be numeric; unsupported columns: {', '.join(non_numeric)}"
        )

    labels = frame[target_column]
    distinct = np.unique(labels.to_numpy())
    if distinct.size != 2:
        raise DatasetValidationError(
            f"Evaluation target '{target_column}' must be binary, found classes: "
            f"{', '.join(str(value) for value in distinct)}"
        )

    return EvaluationDataset(
        path=dataset_path.resolve(),
        sha256=compute_dataset_digest(dataset_path),
        row_count=int(frame.shape[0]),
        target_column=target_column,
        feature_columns=feature_columns,
        features=frame.loc[:, feature_columns].to_numpy(dtype=np.float64),
        labels=labels.to_numpy(dtype=np.int64),
            dtypes={
                column: classify_numeric_dtype(frame[column].dtype) for column in feature_columns
            },
    )


def assert_split_is_disjoint(
    evaluation: EvaluationDataset,
    training_path: str | Path,
    target_column: str = DEFAULT_TARGET_COLUMN,
) -> None:
    """Refuse to evaluate on rows that already exist in the training split."""

    training_dataset = Path(training_path).expanduser()
    if not training_dataset.exists():
        raise DatasetValidationError(f"Training dataset not found: {training_dataset}")

    training_frame = _read_frame(training_dataset)
    missing = [
        column
        for column in (evaluation.feature_columns + (target_column,))
        if column not in training_frame.columns
    ]
    if missing:
        raise DatasetValidationError(
            f"Training dataset {training_dataset} lacks the evaluation columns: {', '.join(missing)}"
        )

    evaluation_rows = _row_signatures(
        evaluation.features, evaluation.labels, evaluation.feature_columns
    )
    training_rows = _row_signatures(
        training_frame.loc[:, list(evaluation.feature_columns)].to_numpy(dtype=np.float64),
        training_frame[target_column].to_numpy(dtype=np.int64),
        evaluation.feature_columns,
    )

    overlap = evaluation_rows & training_rows
    if overlap:
        raise DatasetValidationError(
            f"Data leakage: {len(overlap)} evaluation rows also appear in the training split "
            f"{training_dataset}; the evaluation split must be disjoint"
        )


def _read_frame(path: Path) -> pd.DataFrame:
    try:
        frame = pd.read_csv(path)
    except (OSError, pd.errors.ParserError, pd.errors.EmptyDataError) as error:
        raise DatasetValidationError(f"Unable to parse dataset {path}: {error}") from error
    if frame.empty:
        raise DatasetValidationError(f"Dataset {path} contains no rows")
    return frame


def _row_signatures(
    features: np.ndarray,
    labels: np.ndarray,
    feature_columns: Iterable[str],
) -> set[tuple[float, ...]]:
    width = len(tuple(feature_columns))
    signatures: set[tuple[float, ...]] = set()
    for index in range(features.shape[0]):
        row = tuple(float(value) for value in features[index, :width])
        signatures.add((*row, float(labels[index])))
    return signatures
