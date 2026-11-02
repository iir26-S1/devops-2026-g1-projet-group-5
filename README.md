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

The application services are scaffolded but not implemented yet. Once service
images are available, start the local stack with:

```bash
docker compose up --build
```

See the README in [datasets](datasets/README.md) for dataset conventions.
