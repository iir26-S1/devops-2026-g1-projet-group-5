# ADR 002: Edge Reverse Proxy Architecture and ML Inference Caching

## Status
Accepted

## Context
SkillGap relies on decoupled microservices comprising an Angular 18 Single Page Application, a Spring Boot 3.3 backend managing business entities and authentication, and a Python FastAPI service executing machine learning models for skill gap diagnostics and prerequisite-ordered learning paths.

In the initial architecture:
1. The public entrypoint was ambiguous, lacking a single reverse proxy gateway between the browser, static SPA files, and backend APIs.
2. The FastAPI ML service was depicted as tightly bound to Spring Boot rather than an autonomous internal microservice.
3. Repetitive model inferences (such as identical candidate skill vectors evaluated against the same standardized job profile) incurred unnecessary CPU cycles and inference latency.

An architectural standard is required to establish edge routing, service boundaries, resilient fallback, and caching strategies.

## Decision
1. **Edge Gateway & Reverse Proxy (Nginx)**:
   - Nginx functions as the single public entrypoint on ports `80` (HTTP) and `443` (HTTPS).
   - Route `/` serves pre-built Angular 18 static production bundles.
   - Route `/api/` reverse-proxies to Spring Boot (`http://backend:8080/api/`), passing client headers (`Host`, `X-Real-IP`, `X-Forwarded-For`, `X-Forwarded-Proto`).
   - Browser clients communicate exclusively with Nginx, eliminating Cross-Origin Resource Sharing (CORS) complexity across environments.

2. **Backend as Application Gateway & Orchestrator (BFF)**:
   - Spring Boot remains the central business orchestrator and identity provider (JWT validation, PostgreSQL persistence).
   - FastAPI is not exposed to the public internet. Spring Boot calls the ML service over the private container network (`http://ml-service:8000/api/v1/`).
   - **Transaction Isolation**: HTTP calls to FastAPI are strictly executed outside active database write transactions to avoid database connection pool (`HikariCP`) starvation during network latency or timeouts.
   - **Resilient Fallback (US-09)**: If FastAPI is unavailable or times out (>2500ms), Spring Boot executes the deterministic rule-engine fallback, returning HTTP 200 with provenance metadata:
     - `recommendationSource: "RULE_ENGINE"`
     - `modelStatus: "DEGRADED"`

3. **In-Memory Inference Caching (Redis 7)**:
   - Redis 7 (`redis:7-alpine`) is introduced as an internal service on the `skillgap-net` bridge network.
   - FastAPI queries Redis before executing inference.
   - **Cache Key Specification**:
     - Gap Prediction: `ml:gaps:{targetJobId}:{sha256(canonicalSkillScores)}:{modelVersion}`
     - Learning Path: `ml:rec:{targetJobId}:{sha256(prioritySkillIds)}:{maxRecommendations}:{modelVersion}`
   - **TTL & Invalidation**:
     - Cache entries expire after 24 hours (`SETEX`).
     - Including `modelVersion` guarantees automatic cache eviction whenever a newly trained model is registered in MLflow without requiring manual cache flushes.
     - Only successful `ML_MODEL` inference results are cached; degraded fallback responses are never written to Redis.

## Consequences
- Single public entrypoint with zero CORS friction for web clients.
- Sub-2ms response latency for repeated diagnostic queries and common curriculum paths.
- FastAPI CPU saturation is mitigated during concurrent cohort assessments.
- Clean layer separation with Spring Boot orchestrating persistence and fail-fast fallback.
- Added dependency on Redis container in local development and cluster deployments.

