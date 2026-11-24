# Model evaluation and baseline gatekeeping (US-17)

This directory evaluates a candidate model against a reference baseline on a held-out
split and decides whether it may move to the packaging stage. It is the quality gate
between training (US-08) and deployment.

## Status

| Capability | Status |
|---|---|
| Evaluation logic, gate rule, exit codes, leakage and feature-order checks | **Operational** |
| JSON evidence of every decision | **Operational** |
| CI job that fails on a rejected candidate | **Operational** (synthetic self-test) |
| Tagging the exact candidate version `candidate-approved` in MLflow | **Operational** (US-16 merged) |
| Reading the approval tag back to verify the write | **Operational** |
| Validating the real US-08 candidate against a real baseline | **Pending US-08** |

Scope: **US-17 only**. US-16 owns registration and semantic versions; US-17 writes the
approval decision onto an existing version. Nothing here registers, promotes, deploys or
archives a model.

> The CI gate and every committed fixture are **synthetic**. They exercise the acceptance
> mechanism and its MLflow wiring; their accuracy numbers are **not** SkillGap
> recommendation-model performance. A green run does not certify the business model.

```text
mlops/evaluation/
├── skillgap_evaluation/           Reusable evaluation library
│   ├── candidate_source.py        MLflow registry candidate resolution and loading
│   ├── dataset.py                 Held-out split loading, digest, leakage detection
│   ├── feature_contract.py        Versioned feature schema validation
│   ├── identity.py                Behavioural prediction probe fingerprinting
│   ├── metrics.py                 accuracy, F1, precision, recall with validation
│   ├── models.py                  joblib candidate/baseline loading
│   ├── gate.py                    Acceptance decision and rejection reasons
│   ├── policy.py                  Threshold (0.82) and approval status constants
│   ├── publisher.py               Evidence publisher + MLflow approval adapter
│   ├── runner.py                  Orchestration of one evaluation
│   └── errors.py                  Explicit error hierarchy
├── run_candidate_evaluation.py    CLI with CI exit codes
├── fixtures/
│   ├── build_fixtures.py          Deterministic fixture generator (seeded)
│   ├── synthetic_training_split.csv
│   ├── synthetic_evaluation_split.csv
│   ├── synthetic_leaky_evaluation.csv
│   ├── synthetic_feature_contract.json
│   ├── candidate_approved.joblib
│   ├── candidate_below_threshold.joblib
│   └── baseline.joblib
├── tests/                         Deterministic unit, contract, CLI, and MLflow tests
└── requirements.txt
```

## 1. Acceptance rule

A candidate is approved only when **both** conditions hold on the same held-out split:

1. `candidate.accuracy >= accuracy_threshold`, default **0.82** (product decision from
   issue #25, not derived from observed results);
2. `candidate.accuracy > baseline.accuracy` (strictly greater).

Both are implemented in `skillgap_evaluation.gate.evaluate_gate`. Failing either
condition produces a rejection with explicit machine-readable reasons:
`accuracy_below_threshold` and/or `baseline_not_exceeded`.

Candidate and baseline are scored on **the same arrays in the same order**: the runner
passes one `dataset.features` / `dataset.labels` pair to both models.

## 1.1 Feature contract (mandatory)

Column order is the highest-risk silent failure: scikit-learn only checks the **number**
of columns for NumPy input, so permuted columns score without any error. A model fitted on
plain arrays also has no `feature_names_in_`, so its expected order is unknowable from the
artifact and it is scored in **dataset order**:

```
accuracy with the correct column order : 1.000
accuracy with permuted columns         : 0.365     <- no error, silently wrong
```

Every evaluation therefore requires a **versioned feature contract**. It is a JSON
document describing the ordered features:

```json
{
  "schemaId": "skillgap.recommender.features",
  "schemaVersion": 1,
  "features": [
    { "name": "current_level", "dtype": "integer" },
    { "name": "target_level", "dtype": "integer" },
    { "name": "deficit", "dtype": "integer" },
    { "name": "exercise_minutes", "dtype": "integer" },
    { "name": "prior_completions", "dtype": "integer" }
  ],
  "target": { "name": "label", "dtype": "integer" }
}
```

- `schemaId` names the feature semantics; `schemaVersion` is bumped whenever the layout changes.
- The ordered `features` list is authoritative. Dtypes are optional (`integer`, `number`,
  `boolean`, `string`) and validated against the dataset when declared.
- Entry may be a bare string (`"features": ["a", "b"]`) when dtype checks are not needed.

Verification applied before scoring:

1. the contract must be well formed (schema id, version >= 1, no duplicate or blank names);
2. if the artifact declares `feature_names_in_`, it must match the contract exactly;
3. the dataset must expose **exactly** the contracted features, in that order, with
   compatible dtypes;
4. both the candidate and the baseline are verified independently.

Failure at any step aborts the run with `FeatureContractError`; no metrics are produced,
so an unverifiable model can never be approved by accident.

## 2. Running an evaluation against a real candidate

```powershell
python mlops/evaluation/run_candidate_evaluation.py `
  --candidate <candidate.joblib> `
  --baseline <baseline.joblib> `
  --dataset <held-out.csv> `
  --feature-contract <contract.json> `
  --training-data <training.csv> `
  --report mlops/evaluation/reports/candidate-evaluation.json
```

```bash
python mlops/evaluation/run_candidate_evaluation.py \
  --candidate <candidate.joblib> \
  --baseline <baseline.joblib> \
  --dataset <held-out.csv> \
  --feature-contract <contract.json> \
  --training-data <training.csv> \
  --report mlops/evaluation/reports/candidate-evaluation.json
```

Options: `--threshold`, `--min-improvement`, `--model-name`, `--semantic-version`,
`--publish-registry`, `--tracking-uri`.

Feature contract options:

| Flag | Purpose |
|---|---|
| `--feature-contract` | Shared contract applied to baseline and candidate |
| `--candidate-feature-contract` | Candidate-specific contract (overrides the shared one) |
| `--baseline-feature-contract` | Baseline-specific contract (overrides the shared one) |

`--training-data` is optional but recommended: it proves the evaluation split is disjoint
from the training rows and blocks data leakage. `--feature-contract` is **not** optional
for an artifact that does not embed `feature_names_in_`.

## 3. Exit codes (CI contract)

| Code | Meaning |
|---|---|
| `0` | Approved, ready for the packaging stage |
| `1` | Rejected (threshold and/or baseline condition failed) |
| `2` | Evaluation could not run (missing artifact, invalid data, bad configuration) |

The JSON summary is emitted as the last stdout line, so a job can parse it while the
process exit code still controls the CI result.

## 4. Evidence written

`--report` writes a JSON document with `kind: model-evaluation`, the dataset digest and
row count, candidate and baseline metrics, the applied policy, and the gate decision with
its reasons. This is the audit trail for why a candidate was approved or rejected.

## 5. Fixtures are synthetic and reserved for technical tests

`fixtures/build_fixtures.py` regenerates everything from a fixed seed. The synthetic
target rule makes the split learnable but keeps a simple baseline weaker, so the three
committed models exercise all three outcomes:

| Fixture | Measured accuracy | Outcome |
|---|---|---|
| `candidate_approved.joblib` | 0.980 | approved (>= 0.82 and > baseline) |
| `baseline.joblib` | 0.695 | reference |
| `candidate_below_threshold.joblib` | 0.695 | rejected (< 0.82) |

These numbers validate the mechanism only. They are not comparable to the SkillGap
recommendation task, whose target, features and class balance differ. Do not quote them
as model performance.

Regenerate with:

```bash
python mlops/evaluation/fixtures/build_fixtures.py
```

The evaluation split is filtered to be row-disjoint from the training split by
construction; `assert_split_is_disjoint` still verifies it at runtime.

## 6. Tests

```bash
cd mlops/evaluation
python -m pytest
python -m ruff check --select E,F,W,I,UP,B,SIM,ARG,RET,PIE,C4 --line-length 110 .
```

Coverage includes: approval, below-threshold rejection, baseline-not-beaten rejection,
missing model/dataset, invalid metrics, corrupt artifact, leakage detection, publisher
refusal on rejection, CI failure exit code, reproducibility across runs, and preservation
of the production model (rejections never reach the registry).

## 7. US-16 integration (implemented)

US-16 owns the MLflow Model Registry: registration, semantic versions and lookup.
US-17 only *writes an approval decision* onto a version that already exists. No registry
logic is duplicated.

### Two evaluation modes

| Mode | When | What is scored | Registry approval |
|---|---|---|---|
| **Registry** (`--registry-model` + `--registry-semantic-version`) | before packaging | the artifact loaded from that exact version | **allowed** |
| **Local file** (`--candidate`) | offline review, ad-hoc checks | the local joblib file | **refused** |

In registry mode the version is resolved once and the loaded estimator is scored directly,
so the tagged version is the evaluated version by construction rather than by inference.
A local file cannot authorize a registry approval: its content is not provably the stored
artifact.

`MlflowRegistryPublisher` then performs, on approval only:

1. resolve the registry version from the requested semantic version through
   `ModelArtifactRegistry.find_by_semantic_version`;
2. verify the loaded artifact matches the evaluated candidate (behavioural fingerprint);
3. write the proof tags, then `candidate-approved` **last**;
4. read the status back; on mismatch, withdraw it and report if withdrawal fails.

Tags written on the targeted version:

| Tag | Value |
|---|---|
| `skillgap.candidate_status` | `candidate-approved` |
| `skillgap.evaluation.model_name` | registered model name |
| `skillgap.evaluation.semantic_version` | reviewed semantic version |
| `skillgap.evaluation.dataset_sha256` | digest used for the decision |
| `skillgap.evaluation.candidate_accuracy` | approved candidate accuracy |
| `skillgap.evaluation.baseline_accuracy` | baseline accuracy on the same split |
| `skillgap.evaluation.feature_contract` | `<schemaId>@<schemaVersion>` verified |
| `skillgap.evaluation.feature_contract_origin` | `model-metadata` or `explicit-contract` |
| `skillgap.evaluation.model_fingerprint` | SHA-256 of the identity probe predictions |

### Model identity: the evaluated model must BE the registered model

In local-file mode the evaluation scores a local joblib file, while a registry tag lands on
a registered MLflow model version. Those are different objects, so a local evaluation can
never authorize a registry approval.

The strongest guarantee comes from registry mode itself: `--registry-model` and
`--registry-semantic-version` load and score the artifact from the resolved version, so
the approval applies directly to the artifact it measured.

A behavioural fingerprint is kept as a secondary check. It hashes predictions on a fixed
probe (the first 128 rows of the evaluation split) for the scored model and for the
artifact loaded from the registry. This detects divergence, but it is **not** cryptographic
identity: two different models that agree on the probe would agree here too, which is why
it is never the sole basis for an approval. Byte-level comparison is unusable because
MLflow re-serializes scikit-learn models.


### Production safety invariants

| Invariant | How it is enforced |
|---|---|
| A rejected candidate is never tagged | `publish()` raises `PublisherError` before any registry call |
| The tagged version is the evaluated model | registry mode scores the artifact it will tag |
| A local file cannot authorize a tag | `_require_verifiable_contract` refuses non-registry sources |
| Production versions are never replaced, deleted or archived | only `set_model_version_tag` is used; no alias/stage/delete API appears |
| The tag targets the right version | resolved once from the semantic version, never "latest" |
| A write failure fails explicitly | registry errors raise `EvaluationRegistryError` |
| A crash cannot leave a bare approval | proof tags written first, `candidate-approved` last |
| A lost approval write is withdrawn | status read back; on mismatch the status is overwritten and re-checked |
| A failed withdrawal is never silent | the error states the version may still read approved |

MLflow offers no multi-tag transaction. These guarantees are ordered writes plus
verification, not atomicity; the code never claims otherwise.

### Feature contract and registry approval

Verification means the dataset columns were checked against a declared order. The order may
come from the artifact (`feature_names_in_`) or from a **versioned external contract**.
Either way the provenance is stored in the approval tags, so an approval backed by an
external contract stays traceable to that exact schema and version.

| Contract origin | Evaluation | Registry approval |
|---|---|---|
| `model-metadata` (`feature_names_in_` on the artifact) | yes | **yes** |
| `explicit-contract` (CLI `--feature-contract` or request) | yes | **yes** (origin tagged) |
| none available | **no** (aborts before scoring) | no |

An approval whose order could not be verified at all is impossible: `resolve_contract`
raises before any metric exists.

### Local registry for tests and demos

Integration tests run against an isolated SQLite store created in `tmp_path`. To reproduce
the flow manually, register a model first (US-16), then evaluate that registry version:

```bash
export SKILLGAP_MLFLOW_TRACKING_URI="sqlite:///$(pwd)/mlops/evaluation/reports/local.db"

# Registry mode: scores the stored artifact and may publish the approval
python run_candidate_evaluation.py \
  --registry-model <registered-name> --registry-semantic-version v1.0.0 \
  --baseline <baseline.joblib> --dataset <held-out.csv> \
  --feature-contract <contract.json> \
  --publish-registry --tracking-uri "$SKILLGAP_MLFLOW_TRACKING_URI"

# Local-file mode: evaluation only, never publishes
python run_candidate_evaluation.py \
  --candidate <candidate.joblib> --baseline <baseline.joblib> --dataset <held-out.csv> \
  --feature-contract <contract.json>
```

`--publish-registry` requires registry mode (`--registry-model` and
`--registry-semantic-version`); the version must already be registered by US-16. If
`--model-name` or `--semantic-version` are also provided, they must match the registry
flags.

## 8. CI integration

The `evaluation-check` job runs only when `mlops/evaluation/**` changes, so it cannot
disturb other pipelines. It installs dependencies, audits them, lints, runs the test
suite, then runs the gate on the approved fixture. A rejected candidate would exit `1`
and fail the job.

## 9. Connecting the real US-08 model

Once US-08 merges, pass its exported artifacts instead of the fixtures:

```bash
python mlops/evaluation/run_candidate_evaluation.py \
  --candidate ../ml-service/model.joblib \
  --baseline fixtures/baseline.joblib \
  --dataset <real held-out split> \
  --feature-contract <candidate-feature-contract.json> \
  --training-data datasets/training_data.csv \
  --model-name skillgap-recommender \
  --semantic-version v1.0.0
```

### What the US-08 pipeline must provide

US-08 exports `ml-service/model.joblib`. That artifact is trained from a NumPy feature
matrix (`FEATURE_NAMES` in `mlops/training/train_recommender.py`), so it carries **no**
`feature_names_in_` and needs an explicit contract. US-08 must therefore deliver:

1. **A committed, versioned contract** next to the artifact, describing the exact ordered
   features used at fit time. For the current US-08 pipeline that is:

   ```json
   {
     "schemaId": "skillgap.recommender.features",
     "schemaVersion": 1,
     "features": [
       "current_level",
       "target_level",
       "deficit",
       "difficulty_num",
       "bloom_num",
       "prerequisite_met",
       "level_diff_gap",
       "bloom_deficit_ratio"
     ]
   }
   ```

   `schemaVersion` must be incremented whenever `FEATURE_NAMES` changes, so an evaluation
   pinned to an old contract fails loudly instead of scoring a drifted model.

2. **A held-out evaluation split** produced by the same deterministic split as training
   (`test_size=0.20`, `random_state=42`, stratified) and exported separately. It must not
   overlap the training rows; pass it as `--training-data` so leakage is verified.

3. **A stronger option, preferred**: fit with a named DataFrame
   (`pandas.DataFrame(features, columns=FEATURE_NAMES)`) so scikit-learn records
   `feature_names_in_`. The contract then matches automatically and registry approval
   becomes possible without an external declaration.

If US-08 only supplies `model.joblib` and no contract, every evaluation aborts with
`does not expose feature metadata`, which is the intended fail-fast behaviour: the model
cannot be verified, so it cannot be scored or approved.

The baseline for the real model must be agreed with the product owner; it is not invented
here.