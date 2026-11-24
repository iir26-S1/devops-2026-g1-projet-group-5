import csv
import sys
from pathlib import Path
from typing import Any

import joblib
import numpy as np
from skl2onnx import convert_sklearn
from skl2onnx.common.data_types import FloatTensorType
from sklearn.ensemble import GradientBoostingClassifier
from sklearn.metrics import accuracy_score, f1_score, precision_score, recall_score, roc_auc_score
from sklearn.model_selection import train_test_split

BASE_DIR = Path(__file__).resolve().parent.parent.parent
DATA_PATH = BASE_DIR / "datasets" / "training_data.csv"
ML_SERVICE_DIR = BASE_DIR / "ml-service"
MODEL_JOBLIB_PATH = ML_SERVICE_DIR / "model.joblib"
MODEL_ONNX_PATH = ML_SERVICE_DIR / "model.onnx"

DIFFICULTY_MAP = {"BEGINNER": 1.0, "INTERMEDIATE": 2.0, "ADVANCED": 3.0}
BLOOM_MAP = {
    "L1_REMEMBER": 1.0,
    "L2_UNDERSTAND": 2.0,
    "L3_APPLY": 3.0,
    "L4_ANALYZE": 4.0,
    "L5_EVALUATE": 5.0,
}

FEATURE_NAMES = [
    "current_level",
    "target_level",
    "deficit",
    "difficulty_num",
    "bloom_num",
    "prerequisite_met",
    "level_diff_gap",
    "bloom_deficit_ratio",
]


def load_dataset() -> tuple[np.ndarray, np.ndarray, list[dict[str, Any]]]:
    if not DATA_PATH.exists():
        print(f"Error: {DATA_PATH} not found", file=sys.stderr)
        sys.exit(1)

    features: list[list[float]] = []
    labels: list[int] = []
    metadata: list[dict[str, Any]] = []

    with DATA_PATH.open("r", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
            cur = float(row["current_level"])
            tgt = float(row["target_level"])
            deficit = float(row["deficit"])
            diff = DIFFICULTY_MAP.get(row["course_difficulty"], 2.0)
            bloom = BLOOM_MAP.get(row["course_bloom_level"], 2.0)
            prereq = float(row["prerequisite_met"])

            gap = abs(cur - diff)
            ratio = bloom / max(1.0, deficit)

            feat = [cur, tgt, deficit, diff, bloom, prereq, gap, ratio]
            features.append(feat)
            labels.append(int(row["fit_label"]))
            metadata.append({
                "learner_id": int(row["learner_id"]),
                "course_id": int(row["course_id"]),
                "fit_score": float(row["fit_score"]),
            })

    return np.array(features, dtype=np.float32), np.array(labels, dtype=np.int32), metadata


def calculate_precision_at_k(
    y_true: np.ndarray,
    y_scores: np.ndarray,
    metadata: list[dict[str, Any]],
    k: int = 3,
) -> float:
    from collections import defaultdict

    learner_groups: defaultdict[int, list[tuple[float, int]]] = defaultdict(list)
    for idx, meta in enumerate(metadata):
        lid = meta["learner_id"]
        learner_groups[lid].append((float(y_scores[idx]), int(y_true[idx])))

    precisions: list[float] = []
    for _lid, items in learner_groups.items():
        if len(items) < k:
            continue
        items.sort(key=lambda x: x[0], reverse=True)
        top_k = items[:k]
        hits = sum(1 for _, label in top_k if label == 1)
        precisions.append(hits / k)

    return float(np.mean(precisions)) if precisions else 0.0


def train() -> None:
    X, y, metadata = load_dataset()
    print(f"Loaded dataset: {X.shape[0]} rows, {X.shape[1]} features. Positive ratio: {np.mean(y):.3f}")

    indices = np.arange(len(y))
    train_idx, test_idx = train_test_split(indices, test_size=0.20, random_state=42, stratify=y)

    X_train, X_test = X[train_idx], X[test_idx]
    y_train, y_test = y[train_idx], y[test_idx]
    meta_test = [metadata[i] for i in test_idx]

    model = GradientBoostingClassifier(
        n_estimators=120,
        learning_rate=0.08,
        max_depth=4,
        min_samples_leaf=15,
        random_state=42,
    )
    model.fit(X_train, y_train)

    y_pred = model.predict(X_test)
    y_prob = model.predict_proba(X_test)[:, 1]

    acc = accuracy_score(y_test, y_pred)
    prec = precision_score(y_test, y_pred, zero_division=0)
    rec = recall_score(y_test, y_pred, zero_division=0)
    f1 = f1_score(y_test, y_pred, zero_division=0)
    auc = roc_auc_score(y_test, y_prob)
    p_at_3 = calculate_precision_at_k(y_test, y_prob, meta_test, k=3)

    print("--- Model Evaluation Metrics ---")
    print(f"Accuracy:      {acc:.4f}")
    print(f"Precision:     {prec:.4f}")
    print(f"Recall:        {rec:.4f}")
    print(f"F1-Score:      {f1:.4f}")
    print(f"ROC-AUC:       {auc:.4f}")
    print(f"Precision@3:   {p_at_3:.4f}")

    joblib.dump(model, MODEL_JOBLIB_PATH)
    print(f"Exported joblib model to {MODEL_JOBLIB_PATH} ({MODEL_JOBLIB_PATH.stat().st_size / 1024:.1f} KB)")

    initial_type = [("float_input", FloatTensorType([None, len(FEATURE_NAMES)]))]
    onnx_model = convert_sklearn(model, initial_types=initial_type, target_opset=17)
    with MODEL_ONNX_PATH.open("wb") as f:
        f.write(onnx_model.SerializeToString())
    print(f"Exported ONNX model to {MODEL_ONNX_PATH} ({MODEL_ONNX_PATH.stat().st_size / 1024:.1f} KB)")


if __name__ == "__main__":
    train()
