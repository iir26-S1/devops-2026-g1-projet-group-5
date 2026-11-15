# SkillGap

SkillGap is organized as a full-stack application with an Angular frontend, a
Spring Boot backend, and a FastAPI/scikit-learn machine-learning service.

## Repository layout

```text
frontend/                 Angular application
backend/                  Spring Boot application
ml-service/               FastAPI and scikit-learn service
mlops/
├── training/             Model training workflows
├── evaluation/           Model evaluation workflows
└── experiments/          Reproducible experiments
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

See the README in [datasets](datasets/README.md) for dataset conventions.

### Verify saved question answers (US-05)

If your local PostgreSQL database already has questions from an earlier US-05
build, stop the backend and run the full
[migration script](backend/migrations/001-question-option-correctness.sql) once
in VS Code's PostgreSQL extension before restarting. It moves saved answers to
`assessment_question_options.is_correct`. On a fresh database, Hibernate
creates the table when the backend starts.

In VS Code's PostgreSQL extension, open a new query on the local `skillgap`
database. Replace `2` with the question ID from the edit page URL. The rows
with `is_correct = true` should match the choices marked **Correct** in the editor.

```sql
SELECT option_index, chr(65 + option_index) AS choice, option_text, is_correct
FROM public.assessment_question_options
WHERE question_id = 2
ORDER BY option_index;
```
