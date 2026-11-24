"""Held-out evaluation dataset loading and integrity checks (US-17).

The streaming SHA-256 digest helper matches ``skillgap_mlops.dataset_fingerprint`` byte for
byte without importing ``skillgap_mlops.__init__`` (which eagerly imports ``mlflow``), so
local offline evaluations remain runnable without MLflow installed.
"""

from __future__ import annotations

import hashlib
from collections.abc import Mapping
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
    target_dtype: str = "integer"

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

    features = frame.loc[:, feature_columns].to_numpy(dtype=np.float64)
    if not np.all(np.isfinite(features)):
        raise DatasetValidationError(
            f"Evaluation dataset {dataset_path} contains missing or non-finite feature values"
        )

    labels_series = frame[target_column]
    if not pd.api.types.is_numeric_dtype(labels_series) or pd.api.types.is_bool_dtype(labels_series):
        raise DatasetValidationError(
            f"Evaluation target '{target_column}' must be numeric binary (0/1)"
        )
    if labels_series.isna().any():
        raise DatasetValidationError(
            f"Evaluation target '{target_column}' contains missing values"
        )

    label_values = labels_series.to_numpy(dtype=np.float64)
    if not np.all(np.isfinite(label_values)):
        raise DatasetValidationError(
            f"Evaluation target '{target_column}' contains non-finite values"
        )
    distinct = np.unique(label_values)
    if set(distinct.tolist()) != {0.0, 1.0}:
        raise DatasetValidationError(
            f"Evaluation target '{target_column}' must be binary (0/1), found classes: "
            f"{', '.join(str(value) for value in distinct)}"
        )

    return EvaluationDataset(
        path=dataset_path.resolve(),
        sha256=compute_dataset_digest(dataset_path),
        row_count=int(frame.shape[0]),
        target_column=target_column,
        feature_columns=feature_columns,
        features=features,
        labels=label_values.astype(np.int64),
        dtypes={
            column: classify_numeric_dtype(frame[column].dtype) for column in feature_columns
        },
        target_dtype=classify_numeric_dtype(labels_series.dtype),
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

    try:
        training_features = training_frame.loc[:, list(evaluation.feature_columns)].to_numpy(
            dtype=np.float64
        )
        training_labels = training_frame[target_column].to_numpy(dtype=np.float64)
    except (TypeError, ValueError) as error:
        raise DatasetValidationError(
            f"Training dataset {training_dataset} contains non-numeric values: {error}"
        ) from error

    if not np.all(np.isfinite(training_features)) or not np.all(np.isfinite(training_labels)):
        raise DatasetValidationError(
            f"Training dataset {training_dataset} contains missing or non-finite values"
        )

    evaluation_rows = _row_signatures(evaluation.features, evaluation.labels.astype(np.float64))
    training_rows = _row_signatures(training_features, training_labels)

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


def _row_signatures(features: np.ndarray, labels: np.ndarray) -> set[tuple[float, ...]]:
    width = features.shape[1]
    signatures: set[tuple[float, ...]] = set()
    for index in range(features.shape[0]):
        row = tuple(float(value) for value in features[index, :width])
        signatures.add((*row, float(labels[index])))
    return signatures
