"""Dataset and semantic version tags shared by tracking and registry modules."""

from __future__ import annotations

REQUIRED_METRICS: tuple[str, ...] = ("f1", "precision", "recall")

MODEL_PARAMETER_NAME = "model_type"
RANDOM_SEED_PARAMETER = "random_seed"

SEMANTIC_VERSION_TAG = "skillgap.semantic_version"
ALGORITHM_TAG = "skillgap.algorithm"
RUN_KIND_TAG = "skillgap.run_kind"
SOURCE_RUN_TAG = "skillgap.source_run_id"
MODEL_NAME_TAG = "skillgap.model_name"

DATASET_NAME_TAG = "dataset.name"
DATASET_PATH_TAG = "dataset.path"
DATASET_HASH_TAG = "dataset.sha256"
DATASET_VERSION_TAG = "dataset.version"
DATASET_SIZE_TAG = "dataset.size_bytes"

TRAINING_RUN_KIND = "training"
REPRODUCTION_RUN_KIND = "reproduction"

DATASET_MANIFEST_ARTIFACT = "dataset"
DATASET_MANIFEST_FILE = "dataset.json"
MODEL_ARTIFACT_NAME = "model"

METRIC_TAG_PRECISION = 6
