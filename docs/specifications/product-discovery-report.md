# SkillGap Product Discovery Report

<!-- intent:product-discovery 1 -->

## 1. Product Overview

### What is SkillGap?
SkillGap is a full-stack technical competency assessment and career readiness platform designed to objectively evaluate practical software and infrastructure engineering capabilities against verified industry role baselines. It measures specific proficiency deficits across an L1 to L5 mastery scale and uses a dedicated Machine Learning service to generate prioritized, prerequisite-aware learning curricula.

### The Problem Space
- **Academic vs. Industry Disconnect:** Rapid technological shifts in cloud infrastructure, container orchestration, and full-stack software development create a gap between academic education and production expectations ([cahier-des-charges.md](file:///home/yassineamjad/skillgap/docs/specifications/cahier-des-charges.md#L22-L29)).
- **Trivia Quizzes vs. Practical Capability:** Conventional technical screening relies on resume buzzwords or syntactical trivia tests that fail to assess architectural judgment, debugging capability, and system reliability ([PRODUCT.md](file:///home/yassineamjad/skillgap/PRODUCT.md#L19-L22)).
- **Unstructured Remediation:** When candidates identify skill gaps, generic course platforms lack prerequisite sequencing, forcing learners to waste time on familiar concepts rather than targeting their specific delta ([user-stories.md](file:///home/yassineamjad/skillgap/docs/backlog/user-stories.md#L205-L224)).

### Core Value Proposition
Deterministic evaluation over trivia. SkillGap diagnoses exact proficiency levels (e.g., `Terraform: L2 observed against L4 role requirement`) and outputs an ordered, prerequisite-respecting remediation sprint accompanied by verifiable technical proof ([PRODUCT.md](file:///home/yassineamjad/skillgap/PRODUCT.md#L15-L22)).

---

## 2. Target Users and Their Needs

| Persona | Role Scope | Primary Goals & Jobs to be Done | Needs & Pain Points Addressed |
| :--- | :--- | :--- | :--- |
| **Learner / Candidate** (Students, Junior-to-Mid Developers, Career Changers) | **Core MVP User** ([cahier-des-charges.md:L52-56](file:///home/yassineamjad/skillgap/docs/specifications/cahier-des-charges.md#L52-L56)) | Benchmark current skill levels against target role requirements; identify specific gaps; receive sequenced learning steps; track progress toward verified role readiness. | Resume rejection without technical feedback; uncertainty about required industry standards; tutorial overload. |
| **Platform Administrator** (Pedagogical & Program Admins) | **Core Administrative User** ([user-stories.md:L79-119](file:///home/yassineamjad/skillgap/docs/backlog/user-stories.md#L79-L119)) | Manage job taxonomies and required competency levels; curate assessment question banks; maintain learning resource catalog. Basic administrative authorization (P0) secures these administrative endpoints. | Outdated curricula; manual scoring; lack of visibility into cohort skill distribution. |
| **Internal MLOps / DevOps Operator** | **Operational Role** ([cahier-des-charges.md:L61-64](file:///home/yassineamjad/skillgap/docs/specifications/cahier-des-charges.md#L61-L64)) | Track recommendation model training runs, version model artifacts, automate deployment gates, supervise infrastructure metrics and logging. | Model drift; silent recommendation failures; deployment regressions. |
| **Technical Recruiter / Hiring Manager** | **Deferred from MVP** (Post-MVP Roadmap) | Access objective, verified skill proof reports for candidates; reduce technical interview cycles; eliminate resume inflation. Recruiter workflows and homepage CTA are removed from the approved MVP scope. | Uncalibrated candidate resumes; costly multi-round technical interview loops for unqualified applicants. |

---

## 3. Core Product Capabilities & Priority Tiers

### Priority Matrix (MVP P0 vs. P1)

| Priority | Backlog ID | Capability | API Contract Status | Implementation Status |
| :--- | :--- | :--- | :--- | :--- |
| **P0 (MVP)** | US-01, US-02 | User Registration & JWT Authentication | Defined ([backend-api.yaml:L11-68](file:///home/yassineamjad/skillgap/docs/api-contracts/backend-api.yaml#L11-L68)) | Spring Security skeleton; frontend UI pending |
| **P0 (MVP)** | Admin Auth | Basic Administrative Authorization (Role Guard) | Defined in Spring Security | Admin endpoint role check (`ROLE_ADMIN`); P0 core requirement |
| **P0 (MVP)** | US-03, US-04 | Target Profession Selection & Framework Admin | Defined ([backend-api.yaml:L69-101](file:///home/yassineamjad/skillgap/docs/api-contracts/backend-api.yaml#L69-L101)) | Simulated benchmark table on landing page |
| **P0 (MVP)** | US-05 | Question Bank Administration | Backlog specification | Contract schema defined; UI pending |
| **P0 (MVP)** | US-06 | Scenario-Based QCM Assessment Engine (14-24 Qs, Untimed, Autosave) | Defined ([backend-api.yaml:L103-154](file:///home/yassineamjad/skillgap/docs/api-contracts/backend-api.yaml#L103-L154)) | Backend endpoints defined; UI pending; marked as pilot calibration |
| **P0 (MVP)** | US-07 | Competency Delta Calculation | Defined ([backend-api.yaml:L143-150](file:///home/yassineamjad/skillgap/docs/api-contracts/backend-api.yaml#L143-L150)) | Client-side simulation active on landing page |
| **P0 (MVP)** | US-08, US-18 | ML Gap Prediction & Serving | Defined ([ml-service-api.yaml:L23-42](file:///home/yassineamjad/skillgap/docs/api-contracts/ml-service-api.yaml#L23-L42)) | FastAPI scaffolding pending |
| **P0 (MVP)** | US-09 | Observable Deterministic Fallback Engine (HTTP 200 + Metadata) | Backlog specification | Fallback rule-set, structured logs, and Prometheus metrics |
| **P0 (MVP)** | US-10 | Prerequisite-Aware Learning Curriculum (Dedicated DAG Entity) | Defined ([ml-service-api.yaml:L43-62](file:///home/yassineamjad/skillgap/docs/api-contracts/ml-service-api.yaml#L43-L62)) | Backend canonical DAG with cycle detection; consumed by ML |
| **P0 (MVP)** | US-11 | Basic Progress & Step Completion Tracking | Backlog specification | Data model pending |
| **P0 (MVP)** | Seed Catalog | Pre-Seeded Learning Resource Catalog (Idempotent Loader) | Backlog specification | Startup fixture loader; no mutable content in DDL migrations |
| **P0 (MVP)** | US-16, US-17 | MLOps Model Tracking & Validation Gates | Backlog specification | MLflow tracking setup pending |
| **P1** | US-12 | Assessment History & Skill Evolution Comparison | Backlog specification | Deferred to post-MVP |
| **P1** | US-13 | Learner Analytics Dashboard | Backlog specification | Deferred to post-MVP |
| **P1** | US-14 | Learning Resource Catalog Management UI | Backlog specification | Deferred to post-MVP (catalog is pre-seeded via P0 loader) |
| **P1** | US-15 | Fixed-Role User Access Governance & Audit | Defined in `backend-api.yaml` | Contract prepared; backend and Angular implementation pending contract approval |
| **Deferred** | - | Recruiter Portal & Verified Candidate Screening | Not in backlog | Post-MVP roadmap; removed from approved MVP homepage scope |
| **Deferred** | - | Live Code Execution & Terminal Sandboxes | Out of scope | Excluded in favor of scenario-based QCM |

---

## 4. Current Application Structure

### Routing Architecture ([app.routes.ts](file:///home/yassineamjad/skillgap/frontend/src/app/app.routes.ts))
Only the root landing page route is currently registered:
```typescript
export const routes: Routes = [
  { path: '', component: HomeComponent, pathMatch: 'full' }
];
```

### Global Shell Navigation ([app.component.ts](file:///home/yassineamjad/skillgap/frontend/src/app/app.component.ts#L18-L25))
The menubar declares target destinations for candidate workflows:
- `/` (`Home`) - Implemented
- `/jobs` (`Careers`) - Unregistered target route
- `/assessments` (`Assessments`) - Unregistered target route
- `/learning-path` (`Learning Path`) - Unregistered target route

### Service Composition ([compose.yaml](file:///home/yassineamjad/skillgap/compose.yaml), [ADR 001](file:///home/yassineamjad/skillgap/docs/decisions/001-api-design-and-standards.md))
- **Frontend Container:** Angular 18 Single Page Application on port 4200.
- **Backend Service:** Spring Boot 3 on port 8080 (`/api/v1`).
- **Database Service:** PostgreSQL 16 on port 5432 (`skillgap`).
- **ML Engine Service:** FastAPI on port 8000 (`/api/v1`).
- **Architecture Invariant:** Contract-first REST interfaces governed by OpenAPI 3.0 specs in `docs/api-contracts/` with RFC 7807 problem details reserved strictly for actual request failures.

---

## 5. Candidate Journey Overview

### As-Is (Landing Page Sandbox)
1. The candidate visits `http://localhost:4200/`.
2. Inspects value proposition and switches between simulated roles (`DevOps`, `Full-Stack`, `Cloud Solutions`, `MLOps`).
3. Observes the reactive SVG radar chart and level tracks showing observed vs. target competencies.
4. Triggers currently end without route transitions because assessment and auth pages are not yet wired.

### To-Be (End-to-End MVP Flow)
```
[Landing Page (Candidate-Focused)]
      │
      ▼
[Registration / Login] (US-01, US-02)
      │
      ▼
[Target Role Selection] (US-03: /jobs)
      │
      ▼
[Scenario-Based QCM Assessment] (US-06: /assessments)
- 2 baseline questions per competency + 1-2 adaptive follow-ups (~14-24 questions)
- Untimed, autosaved, pause/resumable
      │
      ▼
[Competency Delta Diagnostic] (US-07: L1-L5 Scores & Radar)
      │
      ▼
[ML Inference or Deterministic Fallback] (US-08, US-09, US-18)
- Returns HTTP 200 with recommendationSource and modelStatus metadata
      │
      ▼
[Prerequisite-Ordered Learning Path] (US-10: /learning-path)
- Governed by backend-validated competency DAG
      │
      ▼
[Progress Tracking] (US-11)
```

---

## 6. Recruiter Experience: Deferred MVP Status

1. **Strategic Decision:** Recruiter workflows, candidate search directories, and institutional employer portals are officially deferred from the MVP scope and preserved in the post-MVP roadmap.
2. **Homepage Scope Exclusion:** The recruiter section on the landing page ([home.component.html:L403-453](file:///home/yassineamjad/skillgap/frontend/src/app/pages/home/home.component.html#L403-L453)) and its "Request Recruiter Access" CTA are removed from the approved MVP homepage scope. The MVP landing page focuses exclusively on primary learners and technical candidates.
3. **Roadmap Intent:** Candidate skill proof reports will be formatted for export or verified external sharing in post-MVP iterations once candidate assessment history and validation pipelines stabilize.

---

## 7. Business Rules and Technical Constraints

### Assessment Configuration & Rules
- **Scenario-Based Multiple-Choice Questions (QCM):** Assessments evaluate architectural judgment, code interpretation, and infrastructure troubleshooting through structured questions with validated options ([backend-api.yaml:L283-325](file:///home/yassineamjad/skillgap/docs/api-contracts/backend-api.yaml#L283-L325)). Live code execution sandboxes are excluded from the MVP.
- **Question Composition:** Each competency is assessed using 2 baseline questions, with 1 to 2 adaptive follow-up questions triggered when needed for diagnostic precision.
- **Assessment Session Length:** For standard target role profiles containing 7 to 8 core competencies, the assessment session consists of approximately 14 to 24 questions in total.
- **Session Mechanics:**
  - No countdown timer is imposed, eliminating artificial cognitive anxiety and enabling realistic architectural evaluation.
  - Granular progress tracking displays completion state (e.g., question index and current competency).
  - Continuous autosave persists candidate answers on selection to safeguard against accidental session interruptions.
  - Pause and resume capabilities allow candidates to safely pause their assessment and resume at a later time.
- **Pilot Calibration Notice:** These question counts and session parameters are explicitly designated as initial pilot assumptions requiring calibration based on completion telemetry, psychometric item discrimination, and candidate feedback.
- **Granular Proficiency Levels (L1 to L5):**
  - L1: Novice (Fundamental definitions, terminology, conceptual awareness).
  - L2: Advanced Beginner (Basic syntax, routine operations, standard workflows with docs).
  - L3: Competent (Independent implementation, configuration, and troubleshooting).
  - L4: Proficient (Production-ready mastery, scaling, resilience, edge cases).
  - L5: Expert (Architectural strategy, governance, optimization, complex incident leadership).
- **Gap Categorization:**
  - `CRITICAL`: Delta $\ge 2$ levels below role target.
  - `MODERATE`: Delta $= 1$ level below role target.
  - `PROFICIENT` / `ROLE READY`: Observed level $\ge$ Target level.

### Competency Dependencies & Graph Architecture
- **Dedicated Relationship Entity:** Competency prerequisite dependencies are modeled as a dedicated relationship entity (e.g., `CompetencyDependency`) linking source and target competencies with explicit dependency semantics.
- **Decoupled from Role Expectations:** Do not assume `prerequisiteSkillIds` belongs inside `SkillExpectation`. `SkillExpectation` defines a role's target proficiency requirement for a skill; prerequisite dependencies exist as structural, domain-level relationships between competencies independently of specific role definitions.
- **Backend as Canonical Source of Truth:** The backend relational database and domain service layer serve as the canonical source of truth for the competency catalog and dependency graph.
- **DAG Validation & Cycle Detection:** The backend enforces Directed Acyclic Graph (DAG) validation using cycle detection algorithms (e.g., Kahn's algorithm or DFS back-edge detection) upon dependency edge creation or update, preventing circular prerequisite deadlocks.
- **ML Service Consumption:** The FastAPI ML recommendation service consumes this validated graph structure (retrieved from the backend via API or structured payload during inference) to topologically sequence recommended learning modules, ensuring foundational prerequisites precede advanced skills.

### Learning Resource Catalog Seeding
- **Pre-Seeded Resource Catalog:** The MVP catalog is pre-seeded with high-quality, verified educational resources to support immediate post-assessment remediation.
- **Idempotent Seed Mechanism:** Seed loading is executed through an idempotent mechanism (e.g., Spring Boot application startup loader or database fixture script using conflict-safe upserts) that executes safely on application initialization without duplicating records.
- **Decoupled from Schema Migrations:** Mutable educational content, URLs, and external links must not be stored in database schema migrations (Flyway/Liquibase). Schema migrations manage DDL structure; resource content is managed via seed loaders to avoid brittle migration histories when external URLs or content evolve.
- **Required Resource Schema:**
  - Provider (e.g., official documentation, cloud vendor academies, accredited educational platforms).
  - URL (direct link to the specific tutorial or documentation module).
  - Competency Mapping (foreign key reference to the competency and target mastery level).
  - Difficulty Level (`BEGINNER`, `INTERMEDIATE`, `ADVANCED`).
  - Language (e.g., `en`, `fr`).
  - Access Information (e.g., `FREE`, `OPEN_ACCESS`, `REGISTRATION_REQUIRED`, `PAID`).
  - Verification Date (timestamp recording when the link and content validity were last verified).

### Observable ML Fallback Constraint
- **Successful Deterministic Fallback:** When the ML recommendation service times out, is unreachable, or encounters inference issues, the backend executes an explicit deterministic business-rule ranking fallback ([user-stories.md:US-09](file:///home/yassineamjad/skillgap/docs/backlog/user-stories.md#L185-L204)).
- **Appropriate Successful API Response (HTTP 200):** When the deterministic fallback completes successfully, the backend returns an appropriate successful API response (HTTP 200 OK) containing the sequenced learning steps.
- **Response Metadata:** The payload transparently conveys fallback status via response metadata:
  - `recommendationSource`: Indicates the engine source (`RULE_ENGINE` vs `ML_MODEL`).
  - `modelStatus`: Indicates operational model state (`DEGRADED`, `UNAVAILABLE`, or `ONLINE`).
- **Telemetry & Logging:** Fallback execution triggers structured JSON logging with error details and increments operational Prometheus metrics (e.g., `ml_recommendation_fallback_total`).
- **RFC 7807 Applicability:** RFC 7807 problem details apply strictly to actual request failures (e.g., HTTP 4xx client errors or HTTP 5xx unrecoverable system failures where neither ML nor the fallback rule engine can fulfill the request), not to successful fallback responses.

### Authorization Architecture
- **Basic Administrative Authorization (P0):** Securing administrative REST endpoints (question bank management, job framework updates, resource verification) using JWT role checks (e.g., `@PreAuthorize("hasRole('ADMIN')")`) is a P0 core MVP requirement.
- **Fixed-Role Access Governance (P1, US-15):** Administrators may assign the existing `LEARNER` and `ADMIN` roles to other accounts. Effective changes invalidate prior sessions and create immutable audit entries. Self-role changes are rejected by the server.
- **Dynamic RBAC (Deferred):** Custom roles, permission matrices, and policy-authoring interfaces remain outside US-15 scope.

### Engineering & Styling Invariants
- **Strict Typing:** No `any` in TypeScript; Bean Validation records in Java; Pydantic models in Python.
- **Zero Emojis:** Prohibited in source code, commits, and documentation ([AGENTS.md:L12](file:///home/yassineamjad/skillgap/AGENTS.md#L12)).
- **Aura Tokens & Zero Ad-hoc CSS:** Component styling governed strictly by PrimeUI tokens and Tailwind utilities ([SKILL.md:L35-39](file:///home/yassineamjad/skillgap/.agents/skills/angular-primeng-standards/SKILL.md#L35-L39)).

---

## 8. Evidence and Benchmark Methodology

### Traceable Source References
Role competency benchmarks are formulated by cross-referencing traceable industry standards:
1. **Cloud Native Computing Foundation (CNCF):** Curricula and exam blueprints for Certified Kubernetes Administrator (CKA), Certified Kubernetes Application Developer (CKAD), and Certified Kubernetes Security Specialist (CKS), establishing competencies in container runtime, networking, and orchestration.
2. **Google Site Reliability Engineering (SRE):** SRE principles and DevOps engineering competencies covering incident management, observability, SLI/SLO definition, and infrastructure automation.
3. **Cloud Provider Architect Blueprints:** AWS Certified Solutions Architect (Professional) and Azure Solutions Architect (Expert) certification blueprints establishing cloud networking, high availability, storage, and security baselines.
4. **Standard Competency Frameworks:** European e-Competence Framework (e-CF EN 16234) and Skills Framework for the Information Age (SFIA) for standardized software engineering and systems architecture role mappings.

### Concrete L1-L5 Proficiency Descriptors
- **L1 (Novice):** Understands fundamental definitions, basic terminology, and high-level architectural concepts; requires continuous supervision and step-by-step guidance.
- **L2 (Advanced Beginner):** Demonstrates basic syntax familiarity, common CLI workflows, and routine operational tasks; handles standard scenarios with reference documentation.
- **L3 (Competent):** Independently builds, configures, and debugs standard production services; diagnoses common incidents, writes reliable integration scripts, and identifies configuration drift.
- **L4 (Proficient):** Deep production mastery; designs scalable systems, resolves complex edge cases, implements automated resilience patterns, and optimizes performance and security posture.
- **L5 (Expert):** Sets architectural strategy, authors platform governance standards, leads incident post-mortems, evaluates novel paradigms, and mentors engineering teams.

### Framework Alignment vs. Independent Validation Distinction
- **Framework-Aligned Baselines:** Current SkillGap role profiles and target competency levels represent *framework-aligned baseline profiles* synthesized from official industry curricula and engineering certification blueprints.
- **Independent Validation Distinction:** These profiles are distinct from *independently psychometrically validated benchmarks*, which require formal standard-setting studies, item response theory (IRT) calibration, and empirical norming across broad candidate population cohorts. The pilot phase will collect empirical assessment data to begin this calibration process.

---

## 9. Resolved Product Decisions & Implementation Guidance

The following core product decisions are formally resolved for MVP implementation:

1. **Competency Dependencies:** Prerequisite relationships are modeled as a dedicated dependency entity in the backend schema, distinct from `SkillExpectation`. The backend enforces DAG validation and cycle detection as the canonical source of truth; the ML recommendation service consumes this graph to order learning paths.
2. **Recruiter Scope:** Recruiter-facing functionality is fully deferred to the post-MVP roadmap. The recruiter section and call-to-action are removed from the approved MVP homepage scope.
3. **Assessment Configuration:** Assessments feature 2 baseline questions per competency plus 1 to 2 adaptive follow-up questions where needed (~14 to 24 questions for 7-8 competencies), untimed, with progress tracking, autosave, and pause/resume. These are explicitly marked as initial pilot assumptions requiring empirical calibration.
4. **Learning Resource Catalog:** Pre-seeded via an idempotent startup mechanism outside database schema migrations, capturing provider, URL, competency mapping, difficulty, language, access information, and verification date.
5. **Authorization Tiering:** Basic administrative authorization via JWT role guards (`ROLE_ADMIN`) is classified as P0. US-15 adds P1 governance for fixed-role assignment, stale-session invalidation, and immutable audit history; dynamic RBAC remains deferred.
6. **Observable ML Fallback:** Successful deterministic fallback returns an appropriate successful API response (HTTP 200 OK) with `recommendationSource` and `modelStatus` metadata, structured logs, and Prometheus metrics. RFC 7807 problem details apply strictly to actual request failures.
7. **Benchmark Methodology:** Formulated using traceable sources (CNCF, Google SRE, AWS/Azure, SFIA/e-CF), concrete L1-L5 proficiency descriptors, and an explicit distinction between framework alignment and psychometrically validated benchmarks.
