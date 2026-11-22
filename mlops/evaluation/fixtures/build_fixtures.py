"""Build the deterministic evaluation fixtures used by the US-17 tests and demo.

IMPORTANT: the fixtures are synthetic. Their accuracy numbers validate the evaluation
mechanism only; they are NOT SkillGap recommendation-model performance. The real
candidate comes from the US-08 pipeline.

Three splits are generated with disjoint row signatures:
    synthetic_training_split.csv    used to fit every fixture model
    synthetic_evaluation_split.csv  held-out split used for scoring
    synthetic_leaky_evaluation.csv  deliberately overlaps training, for leak tests
"""

from __future__ import annotations

import json
from pathlib import Path

import joblib
import numpy as np
import pandas as pd
from sklearn.compose import ColumnTransformer
from sklearn.ensemble import RandomForestClassifier
from sklearn.linear_model import LogisticRegression
from sklearn.pipeline import Pipeline
from sklearn.tree import DecisionTreeClassifier

EVALUATION_ROOT = Path(__file__).resolve().parents[1]
FIXTURE_ROOT = EVALUATION_ROOT / "fixtures"

TARGET_COLUMN = "label"
FEATURE_COLUMNS = [
    "current_level",
    "target_level",
    "deficit",
    "exercise_minutes",
    "prior_completions",
]
FIXTURE_SEED = 20261122

TRAINING_ROWS = 600
EVALUATION_ROWS = 200

MODEL_FILES = {
    "candidate_approved.joblib": "candidate",
    "candidate_below_threshold.joblib": "weak_candidate",
    "baseline.joblib": "baseline",
}


def _synthetic_frame(rows: int, seed: int) -> pd.DataFrame:
    """Synthetic split with a clearly learnable, nonlinear decision boundary.

    The boundary is deterministic enough that a flexible learner reaches high accuracy
    while an intentionally simple baseline stays weaker. Selection happens on the
    training split only; the evaluation split is scored once, untouched.
    """

    rng = np.random.default_rng(seed)
    current_level = rng.integers(1, 6, rows)
    target_level = rng.integers(1, 6, rows)
    deficit = np.maximum(target_level - current_level, 0)
    exercise_minutes = rng.integers(5, 240, rows)
    prior_completions = rng.integers(0, 20, rows)

    readiness = ((deficit >= 1) & (prior_completions >= 2)) | ((deficit == 0) & (prior_completions >= 8))
    noise = rng.random(rows) < 0.03
    label = (readiness ^ noise).astype(int)

    return pd.DataFrame(
        {
            "current_level": current_level,
            "target_level": target_level,
            "deficit": deficit,
            "exercise_minutes": exercise_minutes,
            "prior_completions": prior_completions,
            TARGET_COLUMN: label,
        }
    )


def _fit_models(training: pd.DataFrame) -> dict[str, object]:
    features = training.loc[:, FEATURE_COLUMNS].to_numpy(dtype=np.float64)
    labels = training[TARGET_COLUMN].to_numpy(dtype=np.int64)

    candidate = RandomForestClassifier(
        n_estimators=120,
        max_depth=8,
        min_samples_leaf=3,
        random_state=FIXTURE_SEED,
        n_jobs=1,
    )
    candidate.fit(features, labels)

    # Deliberately simple reference baseline: a pipeline that receives the full feature
    # matrix but deliberately uses only the deficit signal, keeping it legitimately
    # weaker than a model exploiting every feature.
    baseline = Pipeline(
        [
            ("select_deficit", ColumnTransformer([("deficit", "passthrough", [2])])),
            ("model", LogisticRegression(max_iter=1000, random_state=FIXTURE_SEED)),
        ]
    )
    baseline.fit(features, labels)

    # A deliberately under-fitted learner: it sees only current_level, which carries no
    # signal in the synthetic rule, so it cannot reach the accuracy threshold.
    weak_candidate = Pipeline(
        [
            ("select_current_level", ColumnTransformer([("current_level", "passthrough", [0])])),
            ("model", DecisionTreeClassifier(max_depth=1, random_state=FIXTURE_SEED)),
        ]
    )
    weak_candidate.fit(features, labels)
    return {
        "candidate": candidate,
        "baseline": baseline,
        "weak_candidate": weak_candidate,
    }


def _disjoint_rows(training: pd.DataFrame, evaluation: pd.DataFrame) -> pd.DataFrame:
    """Drop evaluation rows whose full feature/label signature already exists in training.

    Random draws from a discrete grid can coincide; the held-out split must be provably
    disjoint, so collisions are removed instead of being detected later as leakage.
    """

    key_columns = list(FEATURE_COLUMNS) + [TARGET_COLUMN]
    training_keys = set(map(tuple, training.loc[:, key_columns].to_numpy().tolist()))
    mask = [
        tuple(row) not in training_keys
        for row in evaluation.loc[:, key_columns].to_numpy().tolist()
    ]
    filtered = evaluation.loc[mask].reset_index(drop=True)
    if filtered.shape[0] < EVALUATION_ROWS:
        # Top up with fresh draws until the split reaches the target size.
        extra = _synthetic_frame(EVALUATION_ROWS - filtered.shape[0], FIXTURE_SEED + 2)
        extra_mask = [
            tuple(row) not in training_keys
            for row in extra.loc[:, key_columns].to_numpy().tolist()
        ]
        filtered = pd.concat([filtered, extra.loc[extra_mask]], ignore_index=True)
    return filtered


def _write_feature_contract() -> None:
    """Emit the versioned contract that the synthetic fixtures were trained against."""

    contract = {
        "schemaId": "skillgap.synthetic.evaluation.features",
        "schemaVersion": 1,
        "features": [{"name": name, "dtype": "integer"} for name in FEATURE_COLUMNS],
        "target": {"name": TARGET_COLUMN, "dtype": "integer"},
    }
    path = FIXTURE_ROOT / "synthetic_feature_contract.json"
    path.write_text(json.dumps(contract, indent=2) + "\n", encoding="utf-8")


def build_fixtures() -> dict[str, object]:
    FIXTURE_ROOT.mkdir(parents=True, exist_ok=True)

    training = _synthetic_frame(TRAINING_ROWS, FIXTURE_SEED)
    evaluation = _disjoint_rows(training, _synthetic_frame(EVALUATION_ROWS, FIXTURE_SEED + 1))
    leaky = pd.concat([training.head(40), evaluation.head(EVALUATION_ROWS - 40)], ignore_index=True)

    training.to_csv(FIXTURE_ROOT / "synthetic_training_split.csv", index=False)
    evaluation.to_csv(FIXTURE_ROOT / "synthetic_evaluation_split.csv", index=False)
    leaky.to_csv(FIXTURE_ROOT / "synthetic_leaky_evaluation.csv", index=False)
    _write_feature_contract()

    models = _fit_models(training)
    for filename, key in MODEL_FILES.items():
        joblib.dump(models[key], FIXTURE_ROOT / filename)

    return models


if __name__ == "__main__":
    build_fixtures()
    print(f"Fixtures written to {FIXTURE_ROOT}")
