# User Story Dependency Graph and Critical Path Analysis

## 1. Overview

This document formalizes the dependency graph (Directed Acyclic Graph) for the 17 User Stories of SkillGap. It identifies the critical path, defines prerequisites between features, and establishes engineering guidelines for parallel team development without blocking or mock pollution.

---

## 2. Dependency Architecture Graph

```mermaid
flowchart TD
    %% Track 1: Identity & Access
    US01[US-01: User registration] --> US02[US-02: Authentication & session]
    
    %% Track 2: Taxonomy & Framework
    US04[US-04: Profession & skill framework] --> US03[US-03: Target profession selection]
    US02 --> US03
    US04 --> US05[US-05: Question bank administration]
    US04 --> US14[US-14: Learning resource catalog]
    
    %% Track 3: Assessment & Evaluation Flow
    US03 --> US06[US-06: Interactive assessment]
    US05 --> US06
    US06 --> US07[US-07: Skill gap calculation]
    
    %% Track 4: MLOps Foundation
    US16[US-16: Model experiment tracking] --> US17[US-17: Automated model evaluation]
    
    %% Track 5: Recommendation Engine
    US07 --> US08[US-08: Personalized recommendations ML]
    US17 --> US08
    US08 --> US09[US-09: Resilient fallback handling]
    US08 --> US10[US-10: Learning curriculum pathway]
    US14 --> US10
    
    %% Track 6: Tracking & Dashboards
    US10 --> US11[US-11: Progress & completion tracking]
    US07 --> US12[US-12: Assessment history comparison]
    US11 --> US13[US-13: Learner analytics dashboard]
    US12 --> US13
    
    %% Track 7: Security Governance
    US02 --> US15[US-15: Role-based user governance]
```

---

## 3. Detailed Dependency Matrix

| User Story | Issue | Prerequisites (Blocked by) | Successors (Blocks) | Parallelism Category |
| :--- | :--- | :--- | :--- | :--- |
| **US-01** | #9 | None | US-02 | Autonomous Core |
| **US-02** | #10 | US-01 | US-03, US-15 | Autonomous Core |
| **US-03** | #11 | US-02, US-04 | US-06 | Critical Path |
| **US-04** | #12 | None (Seedable) | US-03, US-05, US-14 | Framework Enabler |
| **US-05** | #13 | US-04 | US-06 | Content Enabler |
| **US-06** | #14 | US-03, US-05 | US-07 | Critical Path |
| **US-07** | #15 | US-06 | US-08, US-12 | Critical Path |
| **US-08** | #16 | US-07, US-17 | US-09, US-10 | ML Integration |
| **US-09** | #17 | US-08 | None | Resilience |
| **US-10** | #18 | US-08, US-14 | US-11 | Critical Path |
| **US-11** | #19 | US-10 | US-13 | Learner Journey |
| **US-12** | #20 | US-07 | US-13 | Analytics |
| **US-13** | #21 | US-11, US-12 | None | Presentation |
| **US-14** | #22 | US-04 | US-10 | Content Enabler |
| **US-15** | #23 | US-02 | None | Administration |
| **US-16** | #24 | None | US-17 | MLOps Track |
| **US-17** | #25 | US-16 | US-08 | MLOps Track |

---

## 4. Critical Path & Sprint Sequencing

The critical path represents the longest chain of dependent events required to deliver the core business promise of SkillGap:

```text
[US-04: Skill Framework] ──> [US-05: Question Bank] ──> [US-06: QCM Exam] ──> [US-07: Diagnostic] ──> [US-08: ML Recommendation] ──> [US-10: Learning Path]
```

### Sprint Distribution Strategy
- **Sprint 1 (Foundational Frameworks & Access)**:
  - Developer 1: US-01 & US-02 (Registration, Login, JWT security).
  - Developer 2: US-04 (Jobs and Skills database entities & endpoints).
  - Developer 3: US-14 (Resource catalog entity and repository).
  - Developer 4: US-16 (MLOps pipeline setup in `mlops/training/`).
  - Developer 5: Angular project initialization & layout shell.
- **Sprint 2 (Assessment & Diagnostics)**:
  - Developer 1: US-03 (Job selection view & API).
  - Developer 2: US-05 (Question bank service).
  - Developer 3: US-06 (QCM exam runner and frontend component).
  - Developer 4: US-17 (ML model evaluation benchmark in `mlops/evaluation/`).
  - Developer 5: US-07 (Skill gap scoring engine).
- **Sprint 3 (ML Integration, Resilience & Dashboards)**:
  - Developer 1: US-08 & US-09 (FastAPI ML inference integration & fallback).
  - Developer 2: US-10 & US-11 (Curriculum roadmap & progress persistence).
  - Developer 3: US-12 & US-13 (Analytics dashboard and readiness ledger).
  - Developer 4: US-15 (User role administration).
  - Developer 5: CI/CD, Docker Compose, Kubernetes, and Observability.

---

## 5. Engineering Guidelines for Parallel Development

To prevent developers from being blocked by upstream dependencies without polluting the codebase with temporary mocks:

1. **Database Baseline Seeding (`V1__seed_data.sql`)**:
   Instead of waiting for an administrative UI (e.g., US-05 to input questions or US-04 to input jobs), database migrations provide fixed baseline data. Downstream developers (e.g., US-06 taking assessments) test immediately against real PostgreSQL data.
2. **Contract-First Stability**:
   Both backend controllers and frontend services strictly adhere to schemas in `docs/api-contracts/backend-api.yaml` and `docs/api-contracts/ml-service-api.yaml`. Integration succeeds without changes once both sides implement the contract.
3. **Short-Lived Incremental Pull Requests**:
   Upstream features are delivered in small, mergeable units (entities and migrations first), merged to `main`, unblocking downstream tracks within 24 to 48 hours.

---

## 6. US-13 Delivery Notes

US-13 is delivered ahead of US-10 and US-11. The dashboard therefore derives every analytics figure from persisted assessment data (`AssessmentDiagnosticReport`) and reports the learning path as explicitly unavailable rather than fabricating progress:

- `GET /api/v1/learners/me/dashboard` aggregates the learner profile, target profession status, active assessment session, latest diagnostic report, readiness delta against the previous report for the same target profession, priority skills (`gap < 0`), and the five most recent assessments.
- `DashboardLearningPathSummary.availability` is `UNAVAILABLE` with a `statusDetail` naming US-10 and US-11 until those stories land. `activeModules` and `nextMilestones` stay empty.
- `DashboardOnboardingState` drives the empty states: `SELECT_TARGET_PROFESSION`, `START_FIRST_ASSESSMENT`, `RESUME_FIRST_ASSESSMENT`, `ACTIVE_ANALYTICS`.
- No radar charts are rendered; readiness is presented as a numeric ledger with signed deltas per `DESIGN.md`.
