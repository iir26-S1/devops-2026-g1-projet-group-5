# SkillGap

SkillGap is organized as a full-stack application with an Angular frontend, a
Spring Boot backend, and a FastAPI/scikit-learn machine-learning service.

## Repository layout

```text
frontend/                 Angular application
backend/                  Spring Boot application
ml-service/               FastAPI and scikit-learn service
mlops/
├── skillgap_mlops/       Reusable MLflow experiment tracking library (US-16)
├── training/             Model training workflows and reference pipeline (US-16)
├── evaluation/           Candidate evaluation and baseline gatekeeping (US-17)
├── experiments/          Reproducible experiments
└── README.md             MLOps setup, tracking, registry and reproduction guide
datasets/
├── README.md             Dataset documentation and usage
└── schemas/              Dataset schemas
infrastructure/
├── docker/               Container-related files
├── kubernetes/           Kubernetes manifests
└── monitoring/           Monitoring configuration
docs/
├── specifications/      Functional and technical specifications (Cahier des charges)
├── backlog/             Product backlog and user stories
├── architecture/        Architecture documentation, including [UML diagrams](docs/architecture/uml.md)
├── api-contracts/       OpenAPI 3.0 service contracts
└── decisions/           Architecture decision records (ADRs)
compose.yaml              Local service orchestration
```

## Getting started

Copy the environment template and replace the JWT secret with a Base64-encoded
value that decodes to at least 32 bytes:

```bash
cp .env.example .env
openssl rand -base64 32
```

Set the generated value as `SKILLGAP_JWT_SECRET` in `.env`, then start the
local stack:

```bash
docker compose up --build
```

The ML service requires `REDIS_URL`, `CATALOG_PATH`, and `MODEL_ONNX_PATH`.
Docker Compose supplies these for the local stack. When running the service
directly, set them to the Redis URL and the paths of the catalog CSV and ONNX
model in your environment before starting it.

The local Compose stack activates the `local` Spring profile and seeds demo
assessment questions for each active competency. These questions are for local
development only; production deployments should activate a production profile.

See the README in [datasets](datasets/README.md) for dataset conventions.

### CI test and coverage reports

The GitHub Actions CI workflow uploads test reports for the components selected by
its path filters. Open a CI run and download the corresponding `*-test-reports`
artifact. Backend reports include Surefire results and JaCoCo coverage; frontend
reports include JUnit results and HTML/LCOV coverage. ML service, MLOps and model
evaluation reports include JUnit results and HTML/XML coverage. Upload steps run
after test failures when report files were produced. A job skipped by its path
filter does not produce an artifact.

Backend SonarQube Cloud analysis uses the repository `SONAR_TOKEN` secret and
the `SONAR_ORGANIZATION` and `SONAR_PROJECT_KEY` variables. The latest analysis
can be inspected in the team's [SonarQube dashboard](https://sonarcloud.io/dashboard?id=skillgap-team-5_skillgap-team-5).
The scanner analyzes the backend; the other component reports are CI artifacts.

### MLOps experiment tracking (US-16)

Model training runs, hyperparameters, dataset digests, evaluation metrics and model
versions are tracked with MLflow. See the [MLOps guide](mlops/README.md) for setup,
environment variables, the reference training command and the reproduction procedure.

```bash
pip install -r mlops/requirements.txt
python mlops/training/run_reference_training.py --semantic-version v1.0.0
python mlops/training/run_reference_training.py --reproduce <run_id>
```

### Verify saved question answers (US-05)

If you used an earlier US-05 build, stop the backend and run the [migration SQL](backend/migrations/001-question-option-correctness.sql) against `skillgap` before restarting. Hibernate creates the schema on fresh databases.

Run this query in VS Code on `skillgap`. Replace `2` with the question ID and compare the true flags with the editor.

```sql
SELECT option_index, chr(65 + option_index) AS choice, option_text, is_correct
FROM public.assessment_question_options WHERE question_id = 2 ORDER BY option_index;
```

### Model evaluation gate (US-17)

Candidate models are evaluated against a baseline before packaging. See the
[evaluation guide](mlops/evaluation/README.md) for the acceptance rule, exit codes and
US-16 integration status.

```bash
cd mlops/evaluation
python -m pytest
python run_candidate_evaluation.py --candidate fixtures/candidate_approved.joblib \
  --baseline fixtures/baseline.joblib --training-data fixtures/synthetic_training_split.csv
```
