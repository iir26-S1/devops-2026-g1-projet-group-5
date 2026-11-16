# ADR 001: API Design Standards and Contract-First Architecture

## Status
Accepted

## Context
SkillGap is composed of three primary services:
1. `frontend`: Angular Single Page Application.
2. `backend`: Spring Boot REST application managing authentication, user profiles, job taxonomies, skill frameworks, and assessments.
3. `ml-service`: FastAPI service running machine learning models for skill gap inference and personalized learning recommendations.

To allow autonomous, parallel development across team members and avoid uncoordinated changes or AI-generated payload drift, an explicit API contract standard is required.

## Decision
1. **Contract-First Approach**: All service boundaries are defined in OpenAPI 3.0 specifications stored in `docs/api-contracts/`:
   - `docs/api-contracts/backend-api.yaml`
   - `docs/api-contracts/ml-service-api.yaml`
2. **Versioning**: All public endpoints are prefixed with `/api/v1/`.
3. **Payload Conventions**:
   - Field names use `camelCase` for JSON payloads across both Java and Python services.
   - Resource identifiers use standard integers or UUIDs.
   - Dates and timestamps follow ISO 8601 UTC format (`YYYY-MM-DDTHH:mm:ssZ`).
4. **Standard Error Responses**:
   Errors follow RFC 9457 problem details:
   ```json
   {
     "type": "about:blank",
     "title": "Bad Request",
     "status": 400,
     "detail": "Invalid skill ID provided",
     "instance": "/api/v1/assessments"
   }
   ```
5. **Contract Evolution**: Any API modification must be proposed and reviewed in `docs/api-contracts/` via Pull Request before modifying backend or frontend code.

## Consequences
- Team members can mock external services during local development.
- Automated contract validation can be added to CI pipelines.
- AI coding agents are constrained to real, pre-approved schemas.
