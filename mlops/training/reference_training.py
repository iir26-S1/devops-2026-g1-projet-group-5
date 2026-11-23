"""Deterministic reference training pipeline used to validate the US-16 MLOps stack.

This module is deliberately a technical verification pipeline: it proves that
experiment tracking, artifact registration and reproduction work end to end.
The SkillGap recommendation model itself is delivered by US-08.
"""

from __future__ import annotations

import sys
from collections.abc import Mapping
from pathlib import Path
from typing import Any

import numpy as np
import pandas as pd
from sklearn.ensemble import RandomForestClassifier
from sklearn.metrics import f1_score, precision_score, recall_score
from sklearn.model_selection import train_test_split

if __package__ in (None, ""):
    sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from skillgap_mlops.execution import TrainingExecution

TARGET_COLUMN = "label"
TEST_SIZE = 0.25

REFERENCE_ALGORITHM = "sklearn.RandomForestClassifier"
REFERENCE_HYPERPARAMETERS: dict[str, Any] = {
    "n_estimators": 80,
    "max_depth": 6,
    "min_samples_leaf": 2,
}


def load_dataset(dataset_path: Path) -> tuple[np.ndarray, np.ndarray, list[str]]:
    if not dataset_path.is_file():
        raise FileNotFoundError(f"Reference dataset not found: {dataset_path}")

    frame = pd.read_csv(dataset_path)
    if TARGET_COLUMN not in frame.columns:
        raise ValueError(f"Reference dataset {dataset_path} must contain a '{TARGET_COLUMN}' column")

    feature_columns = [column for column in frame.columns if column != TARGET_COLUMN]
    if not feature_columns:
        raise ValueError(f"Reference dataset {dataset_path} must contain at least one feature column")

    features = frame[feature_columns].to_numpy(dtype=np.float64)
    labels = frame[TARGET_COLUMN].to_numpy(dtype=np.int64)
    return features, labels, feature_columns


def evaluate(model: RandomForestClassifier, features: np.ndarray, labels: np.ndarray) -> dict[str, float]:
    predictions = model.predict(features)
    return {
        "f1": float(f1_score(labels, predictions, zero_division=0)),
        "precision": float(precision_score(labels, predictions, zero_division=0)),
        "recall": float(recall_score(labels, predictions, zero_division=0)),
    }


def train_reference_model(
    dataset_path: Path,
    hyperparameters: Mapping[str, Any],
    random_seed: int,
) -> TrainingExecution:
    """Train a small deterministic classifier and evaluate it on a held-out split."""

    features, labels, _ = load_dataset(dataset_path)
    settings = {**REFERENCE_HYPERPARAMETERS, **dict(hyperparameters)}

    features_train, features_test, labels_train, labels_test = train_test_split(
        features,
        labels,
        test_size=TEST_SIZE,
        random_state=random_seed,
        stratify=labels,
    )

    model = RandomForestClassifier(
        n_estimators=int(settings["n_estimators"]),
        max_depth=int(settings["max_depth"]),
        min_samples_leaf=int(settings["min_samples_leaf"]),
        random_state=random_seed,
        n_jobs=1,
    )
    model.fit(features_train, labels_train)

    return TrainingExecution(
        model=model,
        metrics=evaluate(model, features_test, labels_test),
        input_example=features_test[:5],
    )
