# SkillGap PlantUML Diagram Catalog

This directory contains the main UML and architecture views for the SkillGap target MVP. The diagrams are derived from `PRODUCT.md`, the product specifications, user stories, UX journeys, OpenAPI contracts, current source code and `compose.yaml`.

The repository is an early implementation. Registration and shared Angular components exist, while most assessment, recommendation, MLOps and Kubernetes behavior remains target architecture. Each diagram marks important implementation or contract gaps instead of presenting them as completed work.

## Diagram index

| File | View | Purpose |
| --- | --- | --- |
| `01-system-context.puml` | System context | Users, external systems and MVP boundary |
| `02-container-architecture.puml` | Container/component architecture | Angular, Spring Boot, FastAPI, PostgreSQL, fallback and observability |
| `03-deployment-kubernetes.puml` | Deployment | Target Kubernetes runtime topology |
| `04-local-compose-deployment.puml` | Deployment | Current local Docker Compose topology |
| `05-use-cases.puml` | Use case | Main P0 actor goals and explicitly separated P1 goals |
| `06-domain-class-model.puml` | Class/domain model | Core entities, cardinalities and competency dependency DAG |
| `07-application-components.puml` | Component/package | Frontend, backend and ML module boundaries |
| `08-registration-sequence.puml` | Sequence | Implemented registration flow and enumeration-resistant behavior |
| `09-assessment-recommendation-sequence.puml` | Sequence | Target assessment, ML recommendation and deterministic fallback flow |
| `10-assessment-activity.puml` | Activity | End-to-end learner assessment journey |
| `11-assessment-state-machine.puml` | State machine | Assessment lifecycle, pause/resume, expiry and evaluation |
| `12-devops-mlops-pipeline.puml` | Activity/architecture | CI/CD and model promotion lifecycle |

## Rendering

Every diagram includes `_theme.puml` through a relative include. Run PlantUML from this directory so the shared theme resolves correctly:

```bash
cd docs/architecture/uml
plantuml -checkonly *.puml
plantuml -tsvg *.puml
```

Generated SVG or PNG files should only be committed if the team decides to maintain rendered artifacts alongside the PlantUML source.

## Source-of-truth rules

- REST operations and payloads are governed by `docs/api-contracts/backend-api.yaml` and `docs/api-contracts/ml-service-api.yaml`.
- A diagram does not authorize an API change. Contract gaps shown in notes must be resolved contract-first through a reviewed pull request.
- `06-domain-class-model.puml` is a conceptual target model, not a claim that all classes already exist.
- `04-local-compose-deployment.puml` represents the current `compose.yaml`; `03-deployment-kubernetes.puml` represents the specified target deployment.
- When source code, contracts or accepted architecture decisions change, update the affected diagram in the same change set.
