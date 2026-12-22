# MLOps experiment tracking (US-16)

This directory contains the reusable MLOps foundation for SkillGap. It records model
training runs, their hyperparameters, the dataset digest and evaluation metrics, and
registers trained artifacts with an explicit semantic version so any experiment can be
reproduced later.

Scope: **US-16 only**. The SkillGap recommendation model, the ML inference API and the
resilient fallback are delivered by US-08, US-09, US-10 and US-17. This package is
designed to host them later without rework.

> The `mlops/training/` pipeline is a **technical verification harness, not the SkillGap
> product model**. It trains a small `RandomForestClassifier` on a synthetic fixture whose
> only purpose is to prove that tracking, registration and reproduction work end to end.
> The real recommendation engine (GradientBoosting, ONNX/Joblib export, gap analysis) is
> delivered by US-08 and is **not** integrated here. Any metric printed by this pipeline
> has no business meaning.

```text
mlops/
├── skillgap_mlops/              Reusable library
│   ├── dataset_fingerprint.py   Streaming SHA-256, dataset version, digest verification
│   ├── experiment_tracking.py   MLflow run logging (params, metrics, tags, model)
│   ├── model_registry.py        Model Registry registration with semantic version tags
│   ├── reproducibility.py       Rerun a recorded experiment and compare metrics
│   ├── artifacts.py             Helpers to inspect run artifacts and logged models
│   ├── environment.py           Python/library versions and Git commit metadata
│   ├── execution.py             TrainingExecutor contract (model + metrics)
│   ├── semantic_version.py      MAJOR.MINOR.PATCH validation (v1.0.0)
│   ├── settings.py              MLflow URI, artifact root and experiment resolution
│   ├── tags.py                  Shared MLflow tag and parameter names
│   └── errors.py                Explicit error hierarchy (no silent fallback)
├── training/                    Technical verification harness (NOT the US-08 model)
│   ├── reference_training.py    Deterministic RandomForest trainer for MLOps checks
│   └── run_reference_training.py CLI: track a run or reproduce one
├── fixtures/                    Small committed CSV used by tests and demos
├── tests/                       pytest suite covering every US-16 criterion
└── requirements.txt             Pinned MLOps dependencies
```

## 1. Environment setup

Python 3.11 is required (the repository targets Python 3.11 for the ML service).

```bash
conda create -n skillgap-mlops python=3.11 -y
conda activate skillgap-mlops
pip install -r mlops/requirements.txt
```

For CLI-only work, use `mlops/requirements-ci.txt`. It includes the MLflow client
and SQLite dependencies used by both CI jobs. The full install above includes
the web UI and pulls Pillow through matplotlib. The Pillow fix for
CVE-2026-137940 was unpublished when this dependency split was made.

## 2. Environment variables

| Variable | Required | Purpose |
|---|---|---|
| `SKILLGAP_MLFLOW_TRACKING_URI` | No | MLflow tracking URI. Defaults to the local SQLite store `mlops/mlruns/mlflow.db`. |
| `SKILLGAP_MLFLOW_ARTIFACT_ROOT` | No | Absolute artifact directory. Defaults to `mlops/mlruns/artifacts`. Relative paths are rejected. |
| `SKILLGAP_MLFLOW_EXPERIMENT` | No | Experiment name. Defaults to `skillgap-model-training`. |

Explicit function arguments always take precedence over environment variables, and
environment variables take precedence over the defaults. No personal path is hardcoded.

The default local store is SQLite rather than the legacy `./mlruns` file store because
MLflow 3 deprecates the filesystem tracking backend.

## 3. Starting a local MLflow server (optional)

The library works without a server. To browse runs in a UI, point both stores at absolute
URIs. On Windows use a forward-slash absolute path, as shown below in PowerShell. The
`mlflow server` command selects the store through `--backend-store-uri`; it has no
`--tracking-uri` flag.

```powershell
python -m mlflow server `
  --backend-store-uri "sqlite:///C:/absolute/path/to/mlops/mlruns/mlflow.db" `
  --default-artifact-root "file:///C:/absolute/path/to/mlops/mlruns/artifacts" `
  --host 127.0.0.1 --port 5000
```

```bash
# Bash equivalent, from the repository root
python -m mlflow server \
  --backend-store-uri "sqlite:///$(pwd)/mlops/mlruns/mlflow.db" \
  --default-artifact-root "file://$(pwd)/mlops/mlruns/artifacts" \
  --host 127.0.0.1 --port 5000
```

The UI is served at `http://127.0.0.1:5000`. This MLflow version does not expose a
`/health` endpoint; a `200` on `/` confirms the server is up. On Windows the server logs a
warning that job execution is unsupported. It is harmless: SkillGap only records runs.

Then point the pipeline at the server:

```powershell
$env:SKILLGAP_MLFLOW_TRACKING_URI = "http://127.0.0.1:5000"   # PowerShell
```

```bash
export SKILLGAP_MLFLOW_TRACKING_URI=http://127.0.0.1:5000      # Bash
```

## 4. Running a tracked experiment

```bash
python mlops/training/run_reference_training.py \
  --semantic-version v1.0.0 \
  --seed 42 \
  --run-name baseline-reference
```

The command prints the run id, the dataset SHA-256 (full digest plus a 12 character
version prefix), the F1/precision/recall metrics, the registered model name, the MLflow
registry version and the semantic version tag.

The result is emitted as a single JSON document on the last line of stdout. When the
pipeline talks to an MLflow server, MLflow prints its own progress lines (including the
run URL) before that line, so read the last non-empty line to parse the result.

Overridable hyperparameters: `--n-estimators`, `--max-depth`, `--min-samples-leaf`.
Additional flags: `--dataset`, `--model-name`, `--tracking-uri`, `--artifact-root`,
`--experiment`.

## 5. Artifact storage

By default everything stays under `mlops/mlruns/`:

```text
mlops/mlruns/
├── mlflow.db                                          SQLite tracking database
└── artifacts/
    └── <experiment-id>/
        ├── <run-id>/artifacts/dataset/dataset.json     Run artifact (digest manifest)
        └── models/<model-id>/artifacts/                LoggedModel files (MLmodel, model.pkl, ...)
```

The `models/` directory sits at the experiment level, not inside the run directory,
because MLflow 3 logs models as LoggedModels owned by the experiment. MLflow appends its
own `artifacts` subdirectory to both the run and the model location.

MLflow 3 stores scikit-learn models as LoggedModels attached to the run rather than as
plain run artifacts, so `list_artifacts(run_id)` only returns the dataset manifest. Use
`skillgap_mlops.artifacts.find_logged_model_id` and
`list_logged_model_artifact_paths` to inspect model files.

Model serialization is pinned to `cloudpickle`. MLflow 3.17 defaults to `skops`, which
refuses to load tree-based estimators (`sklearn.tree._tree.Tree`) without an explicit
trust list; SkillGap only loads artifacts it produced itself, so `cloudpickle` keeps
every registered model loadable through `MlflowClient`/`mlflow.sklearn.load_model`.

Nothing in `mlops/mlruns/` is committed: it is ignored by `.gitignore`.

## 6. Inspecting results and versions

The MLflow CLI resolves the store from `MLFLOW_TRACKING_URI`, not from a flag. Set it
first, then use the commands below. In this version there is no `mlflow models list` or
`mlflow models describe` and no `mlflow registry` command, so the registry is read through
the Python client.

```powershell
# PowerShell: point the CLI at the local SQLite store
$env:MLFLOW_TRACKING_URI = "sqlite:///C:/absolute/path/to/mlops/mlruns/mlflow.db"

# Experiment metadata (accepts a name or an id)
python -m mlflow experiments get --experiment-name skillgap-model-training

# Runs of that experiment (requires the numeric experiment id)
python -m mlflow runs list --experiment-id 1
```

```bash
# Bash equivalent
export MLFLOW_TRACKING_URI="sqlite:///$(pwd)/mlops/mlruns/mlflow.db"
python -m mlflow experiments get --experiment-name skillgap-model-training
python -m mlflow runs list --experiment-id 1
```

Registered models and semantic versions are read through the Python client, which is
also the portable path on Windows:

```python
from mlflow.tracking import MlflowClient

client = MlflowClient()

run = client.get_run("<run_id>")
print(run.data.params)   # hyperparameters + random_seed + model_type
print(run.data.metrics)  # f1, precision, recall
print(run.data.tags)     # dataset.sha256, dataset.version, skillgap.semantic_version, env.*

versions = client.search_model_versions("name='skillgap-reference-classifier'")
for version in sorted(versions, key=lambda item: int(item.version)):
    print(version.version, version.tags["skillgap.semantic_version"], version.run_id)
```

## 7. Reproducing a recorded experiment

```bash
python mlops/training/run_reference_training.py --reproduce <run_id>
```

The reproduction procedure:

1. reads the recorded dataset digest, hyperparameters, random seed and metrics;
2. re-hashes the dataset on disk and **fails** if the digest differs;
3. reseeds `random`, NumPy and `PYTHONHASHSEED` from the recorded seed;
4. retrains with the recorded hyperparameters and records a new run tagged
   `skillgap.run_kind=reproduction` and `skillgap.source_run_id=<run_id>`;
5. compares F1, precision and recall against the recorded values using an absolute
   tolerance.

The default tolerance is `1e-6` (`DEFAULT_METRIC_TOLERANCE`), overridable with
`--tolerance`. It is strict because the reference pipeline is fully deterministic: the
same data, seed and hyperparameters must reproduce bit-identical metrics. A wider
tolerance is only justified for pipelines with legitimate nondeterminism such as
multi-threaded training or GPU kernels.

Reproduction runs record a model artifact but **do not** re-register a semantic version:
the semantic version identifies the original reviewed artifact, and overwriting it would
destroy traceability.

## 8. Supported metrics

The tracker enforces F1, precision and recall (`REQUIRED_METRICS`), each numeric and
within `[0, 1]`. Additional numeric metrics are recorded as-is. Missing required metrics
raise `ExperimentTrackingError` before any MLflow run is created.

## 9. Tests

```bash
cd mlops
python -m pytest
```

The suite runs against an isolated temporary SQLite store, so it never touches a
developer's local tracking database. Linting uses the same command as CI:

```bash
python -m ruff check --select E,F,W,I,UP,B,SIM,ARG,RET,PIE,C4 --line-length 110 .
```

## 10. Connecting the SkillGap training pipeline (US-08)

The package intentionally knows nothing about the recommendation domain. To track the
US-08 pipeline once it lands on `main`:

1. implement a function matching `skillgap_mlops.TrainingExecutor`:
   `(dataset_path, hyperparameters, random_seed) -> TrainingExecution`;
2. call `ExperimentTracker.record_run(...)` with a `TrainingRunDefinition` carrying the
   algorithm identifier, hyperparameters, seed, metrics, model name and semantic version;
3. reuse `reproduce_run(...)` for reproducibility checks.

No change to this library is required.
