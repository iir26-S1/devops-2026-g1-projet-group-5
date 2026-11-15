# SkillGap Wireframes: Administrative Workspace

<!-- intent:wireframe 1 -->

## 1. Overview & Architectural Scope

This document specifies the low-fidelity wireframes, structural zoning, information hierarchy, and interaction patterns for the **SkillGap Administrative Workspace**. It covers the approved administrative capabilities:

1. **Administrative Gateway Hub** (`/admin`)
2. **Role Framework & Benchmark Administration** (`/admin/roles`)
3. **Role Competency Target Calibration** (`/admin/roles/:id`)
4. **Question Bank Curation Workspace** (`/admin/questions`)
5. **Question Item Authoring & Editing** (`/admin/questions/new` & `/admin/questions/:id`)
6. **User Access Governance** (`/admin/users`)

### Core Architectural & Scope Boundaries
- **Strict Exclusion of Deferred Features:**
  - Dedicated Angular interface for competency dependency graph maintenance (`/admin/competencies`) is deferred to P1; graph validation and cycle detection remain backend-enforced.
  - Learning resource catalog management UI (US-14, `/admin/resources`) is deferred to P1; resources are pre-seeded via idempotent startup loaders, and the underlying backend administration endpoints are already available under `/api/v1/resources` and `/api/v1/admin/resources`.
  - Platform analytics dashboards (US-13) and telemetry counters are deferred to P1.
  - US-15 is limited to assignment of the fixed `LEARNER` and `ADMIN` roles plus immutable role-change audit history. Dynamic roles and permission matrices remain deferred.
  - Candidate directories and recruiter tools are excluded from the MVP.
- **Uncluttered Admin Gateway:** `/admin` serves as a clean navigation portal to framework, resource, question, and access governance.
- **Structural Integrity Enforcement:** The question authoring environment strictly enforces the 4-option single-correct-answer model with mandatory diagnostic rationales.

---

## 2. Screen 1: Administrative Gateway Hub (`/admin`)

### 2.1 Screen Specifications
- **Purpose:** Serve as the authenticated entry point for platform administrators, providing direct navigation to core governance workflows.
- **Access Tier:** Authenticated Administrator (`ROLE_ADMIN`).
- **Shell Mode:** Mode C (Administrative Shell).
- **Entry Points:** Post-login redirect for admin users, or direct navigation to `/admin`.
- **Exit Points:**
  - "Manage Roles & Benchmarks" -> `/admin/roles`.
  - "Curate Question Bank" -> `/admin/questions`.
  - "Users & Access" -> `/admin/users`.
  - "Sign Out" -> Account menu.

### 2.2 Content Hierarchy & Zoning
1. **Admin Header Zone:** Brand mark ("SkillGap Admin"), primary links ("Roles & Benchmarks", "Question Bank", "Users & Access"), Administrator Account menu.
2. **Wayfinding Zone:** Simple breadcrumb (`Admin`).
3. **Welcome & Role Context Zone:** Administrative identity confirmation and governance scope summary.
4. **Governance Portals Zone:** Three primary functional gateways:
   - **Role Frameworks & Competency Baselines:** Curate official engineering roles, tracks, and target mastery levels (L1–L5).
   - **Scenario Question Bank:** Author, review, and validate practical scenario questions, code artifacts, and diagnostic rationales.
   - **Users & Access:** Assign fixed roles to other accounts and review immutable role-change history.
5. **Reference Documentation Zone:** References to verified OpenAPI contracts and competency taxonomy blueprints.

### 2.3 Desktop Wireframe Layout (1440px)

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap [Admin]              Roles & Benchmarks       Question Bank            [Admin: admin@skillgap] |
+----------------------------------------------------------------------------------------------------+
| Admin                                                                                              |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    ADMINISTRATIVE MANAGEMENT PORTAL                                                                |
|    Select a governance domain to configure role competency benchmarks or curate assessment items.  |
|    --------------------------------------------------------------------------------------------    |
|                                                                                                    |
|    +------------------------------------------------------------------------------------------+    |
|    | ROLE FRAMEWORKS & COMPETENCY BENCHMARKS                                                   |    |
|    | Define standardized engineering roles, configure track taxonomies, and calibrate target  |    |
|    | mastery levels (L1 Novice to L5 Expert) across configured competency domains.            |    |
|    |                                                                                          |    |
|    | Supported Tracks: Platform, Infrastructure, Application, Data/ML                         |    |
|    |                                                                                          |    |
|    | [ Manage Roles & Benchmarks -> ]                                                         |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    +------------------------------------------------------------------------------------------+    |
|    | SCENARIO QUESTION BANK CURATION                                                          |    |
|    | Author, review, and categorize practical scenario-based assessment questions. Enforce   |    |
|    | structural validity: code artifacts, 4 options, single verified solution, and diagnostic |    |
|    | rationales.                                                                              |    |
|    |                                                                                          |    |
|    | Item Classifications: Baseline (2 per skill) and Adaptive Diagnostic Follow-Ups          |    |
|    |                                                                                          |    |
|    | [ Curate Question Bank -> ]                                                              |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    USERS & ACCESS: Assign LEARNER or ADMIN roles and review immutable role-change history.         |
|    [ Open Users & Access -> ]                                                                       |
|                                                                                                    |
|    --------------------------------------------------------------------------------------------    |
|    ADMINISTRATIVE GOVERNANCE REFERENCES                                                            |
|    - OpenAPI Backend Contract: docs/api-contracts/backend-api.yaml                                |
|    - Competency Dependency Graph: Maintained via backend configuration & seed fixtures (P0)       |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

### 2.4 Mobile Wireframe Layout (390px)

```text
+---------------------------------------+
| SkillGap [Admin]                  [=] |
+---------------------------------------+
| Admin                                 |
+---------------------------------------+
| ADMINISTRATIVE PORTAL                 |
| Select governance domain.             |
| ------------------------------------- |
|                                       |
| +-----------------------------------+ |
| | ROLES & BENCHMARKS                | |
| | Calibrate target mastery levels   | |
| | across engineering tracks.        | |
| |                                   | |
| | [ Manage Roles -> ]               | |
| +-----------------------------------+ |
|                                       |
| +-----------------------------------+ |
| | QUESTION BANK                     | |
| | Author and review scenario items, | |
| | manifests, and rationales.        | |
| |                                   | |
| | [ Curate Question Bank -> ]       | |
| +-----------------------------------+ |
|                                       |
| USERS & ACCESS                        |
| Assign fixed roles and inspect audit. |
| [ Open Users & Access -> ]            |
+---------------------------------------+
```

---

## 3. Screen 2: Role Framework & Benchmark Administration (`/admin/roles`)

### 3.1 Screen Specifications
- **Purpose:** Manage the inventory of official engineering roles, inspect configured competency allocations, and trigger calibration or creation workflows.
- **Access Tier:** Authenticated Administrator (`ROLE_ADMIN`).
- **Entry Points:** Admin Hub (`/admin`) or header navigation link.
- **Exit Points:** Role target calibration (`/admin/roles/:id`) or role creation modal.

### 3.2 Content Hierarchy & Zoning
1. **Header & Wayfinding Zone:** Breadcrumbs (`Admin > Roles & Benchmarks`).
2. **Action Bar Zone:** Search input, track filter dropdown, and `[ + Create New Role ]` trigger.
3. **Role Inventory Zone:** Structured table listing active role profiles:
   - Role Title & Identifier (`devops-engineer`, `cloud-architect`).
   - Track Domain (`PLATFORM`, `INFRASTRUCTURE`, `APPLICATION`, `DATA_ML`).
   - Configured Competency Count (e.g., `7 Competencies`).
   - Overall Benchmark Level (`L4 Proficient`).
   - Status (`ACTIVE`, `DRAFT`).
   - Action triggers: `[ Calibrate Benchmarks ]` and `[ Archive ]`.

### 3.3 Desktop Wireframe Layout (1440px)

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap [Admin]              Roles & Benchmarks       Question Bank            [Admin: admin@skillgap] |
+----------------------------------------------------------------------------------------------------+
| Admin > Roles & Benchmarks                                                                         |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    ENGINEERING ROLE FRAMEWORKS                                                                     |
|    Configure standardized role taxonomies and maintain target competency baselines.                |
|                                                                                                    |
|    Filter: [ Search roles...        ]   Track: [ All Tracks v ]               [ + Create New Role ]|
|    --------------------------------------------------------------------------------------------    |
|                                                                                                    |
|    +------------------------------------------------------------------------------------------+    |
|    | Role Title               | Track          | Skills | Target | Status | Actions           |    |
|    |--------------------------+----------------+--------+--------+--------+-------------------|    |
|    | DevOps Engineer          | PLATFORM       | 7      | L4     | ACTIVE | [ Edit ] [Archive]|    |
|    | Cloud Architect          | INFRASTRUCTURE | 8      | L4     | ACTIVE | [ Edit ] [Archive]|    |
|    | Full-Stack Developer     | APPLICATION    | 7      | L3     | ACTIVE | [ Edit ] [Archive]|    |
|    | MLOps Engineer           | DATA_ML        | 8      | L4     | ACTIVE | [ Edit ] [Archive]|    |
|    | Site Reliability Eng.    | PLATFORM       | 8      | L4     | DRAFT  | [ Edit ] [Archive]|    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

---

## 4. Screen 3: Role Competency Target Calibration (`/admin/roles/:id`)

### 4.1 Screen Specifications
- **Purpose:** Configure target proficiency expectations (L1–L5) for each competency assigned to a specific role profile.
- **Access Tier:** Authenticated Administrator (`ROLE_ADMIN`).
- **Entry Points:** Role inventory list (`/admin/roles`).
- **Exit Points:** Save -> commits changes and returns to `/admin/roles`; Cancel -> returns without saving.

### 4.2 Content Hierarchy & Zoning
1. **Wayfinding Zone:** Breadcrumbs (`Admin > Roles & Benchmarks > DevOps Engineer`).
2. **Metadata Form Zone:** Role title, technical track selector, role description textarea.
3. **Assigned Competency Calibration Zone:**
   - Table of competencies currently mapped to the role.
   - For each competency: Competency Title, Target Level Selector (`L1`, `L2`, `L3`, `L4`, `L5`), Benchmark Description summary.
   - Add competency trigger: `[ + Assign Competency ]`.
4. **Action Bar Zone:** `[ Save Role Configuration ]` and `[ Cancel ]`.

### 4.3 Desktop Wireframe Layout (1440px)

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap [Admin]              Roles & Benchmarks       Question Bank            [Admin: admin@skillgap] |
+----------------------------------------------------------------------------------------------------+
| Admin > Roles & Benchmarks > DevOps Engineer                                                       |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    CALIBRATE ROLE BENCHMARK: DevOps Engineer                                                       |
|                                                                                                    |
|    ROLE METADATA                                                                                   |
|    Role Title: [ DevOps Engineer                                                         ]         |
|    Track:      [ Platform & SRE                                                          v]        |
|    Description:[ Architects automated delivery pipelines, manages container clusters,    ]        |
|                [ and enforces infrastructure as code standards.                          ]         |
|                                                                                                    |
|    COMPETENCY BENCHMARK TARGETS (7 Configured)                                                     |
|    +------------------------------------------------------------------------------------------+    |
|    | Competency Name               | Target Level | Benchmark Expectation Descriptors         |    |
|    |-------------------------------+--------------+-------------------------------------------|    |
|    | Container Orchestration       | [ L4 v ]     | Production pod lifecycles, zero-downtime  |    |
|    | Infrastructure as Code (IaC)  | [ L4 v ]     | State architecture, locking, drift repair |    |
|    | CI/CD Pipeline Automation     | [ L4 v ]     | Caching, automated canary gates           |    |
|    | Cloud Networking              | [ L4 v ]     | Transit gateways, private peering         |    |
|    | Linux & Shell Scripting       | [ L4 v ]     | eBPF tracing, systemd IPC isolation       |    |
|    | Observability & Telemetry     | [ L4 v ]     | PromQL quantile rates, SLO rules          |    |
|    | Secret Governance             | [ L3 v ]     | Vault dynamic leases, RBAC accounts       |    |
|    +------------------------------------------------------------------------------------------+    |
|    [ + Assign Another Competency ]                                                                 |
|                                                                                                    |
|    --------------------------------------------------------------------------------------------    |
|    [ Save Role Configuration ]                         [ Cancel & Return to Roles ]                |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

---

## 5. Screen 4: Question Bank Curation Workspace (`/admin/questions`)

### 5.1 Screen Specifications
- **Purpose:** Searchable and filterable repository management view for inspecting, filtering, and authoring scenario-based multiple-choice assessment questions.
- **Access Tier:** Authenticated Administrator (`ROLE_ADMIN`).
- **Entry Points:** Admin Hub (`/admin`) or header navigation link.
- **Exit Points:** Question authoring view (`/admin/questions/new`) or question editor (`/admin/questions/:id`).

### 5.2 Content Hierarchy & Zoning
1. **Header & Wayfinding Zone:** Breadcrumbs (`Admin > Question Bank`).
2. **Filter Controls Zone:**
   - Search input (scenario text / keywords).
   - Competency domain filter dropdown (Container Orchestration, IaC, CI/CD, etc.).
   - Target level filter dropdown (L1 to L5).
   - Item category filter dropdown (All, Baseline, Adaptive).
   - Primary action: `[ + Author New Question ]`.
3. **Question Repository Table Zone:**
   - ID & Scenario title excerpt.
   - Competency domain tag.
   - Evaluated mastery level (L1–L5).
   - Usage classification (`BASELINE`, `ADAPTIVE`).
   - Validation status (`VERIFIED`, `DRAFT`).
   - Row actions: `[ Edit ]` and `[ Archive ]`.

### 5.3 Desktop Wireframe Layout (1440px)

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap [Admin]              Roles & Benchmarks       Question Bank            [Admin: admin@skillgap] |
+----------------------------------------------------------------------------------------------------+
| Admin > Question Bank                                                                              |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    SCENARIO QUESTION BANK REPOSITORY                                                               |
|    Curate and maintain scenario items for baseline and adaptive assessment execution.              |
|                                                                                                    |
|    Filters:                                                                                        |
|    [ Search scenarios...     ] Skill: [ Container Orch v ] Level: [ L4 v ] Type: [ All v ]         |
|                                                                           [ + Author New Question ]|
|    --------------------------------------------------------------------------------------------    |
|                                                                                                    |
|    +------------------------------------------------------------------------------------------+    |
|    | Item ID   | Scenario Excerpt                 | Skill Domain   | Level | Usage    | Actions   |    |
|    |-----------+----------------------------------+----------------+-------+----------+-----------|    |
|    | q-k8s-042 | Pod Eviction During Rolling Upd  | Container Orch | L4    | BASELINE | [ Edit ]  |    |
|    | q-k8s-089 | Ingress TLS Termination Latency  | Container Orch | L4    | ADAPTIVE | [ Edit ]  |    |
|    | q-iac-015 | Terraform Remote State Locking   | IaC            | L4    | BASELINE | [ Edit ]  |    |
|    | q-iac-067 | Workspace Module Refactoring     | IaC            | L3    | BASELINE | [ Edit ]  |    |
|    | q-cicd-02 | Pipeline Build Cache Invalidation| CI/CD          | L3    | BASELINE | [ Edit ]  |    |
|    | q-cicd-09 | Automated Canary Promotion Gates | CI/CD          | L4    | ADAPTIVE | [ Edit ]  |    |
|    +------------------------------------------------------------------------------------------+    |
|    Showing 6 of 84 Curated Questions                                                               |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

---

## 6. Screen 5: Question Authoring & Editing Workspace (`/admin/questions/new` & `/admin/questions/:id`)

### 6.1 Screen Specifications
- **Purpose:** Enforce structural validity and pedagogical rigor during the creation or modification of scenario-based assessment items.
- **Access Tier:** Authenticated Administrator (`ROLE_ADMIN`).
- **Entry Points:** Question bank inventory (`/admin/questions`).
- **Exit Points:** Save -> validates and returns to `/admin/questions`; Discard -> returns to inventory without saving.

### 6.2 Structural Validation Checklist
The authoring interface strictly enforces the following validation criteria before saving:
- [x] Scenario problem description is non-empty.
- [x] Exactly 4 structured options are provided.
- [x] Exactly 1 option is designated as the verified correct solution.
- [x] Diagnostic rationale is provided explaining why the correct choice is valid and why alternatives are flawed.
- [x] Item is mapped to a valid competency and difficulty level (L1–L5).
- [x] Usage type is designated (`BASELINE` or `ADAPTIVE`).

### 6.3 Desktop Wireframe Layout (1440px)

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap [Admin]              Roles & Benchmarks       Question Bank            [Admin: admin@skillgap] |
+----------------------------------------------------------------------------------------------------+
| Admin > Question Bank > Author New Question                                                        |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    AUTHOR SCENARIO ASSESSMENT ITEM                                                                 |
|                                                                                                    |
|    TAXONOMY CLASSIFICATION                                                                         |
|    Target Competency: [ Container Orchestration v ]    Difficulty Tier: [ Level 4 (Proficient) v ] |
|    Item Usage Role:   [ Baseline Question (2 per competency)                                   v ] |
|                                                                                                    |
|    SCENARIO PROBLEM STATEMENT                                                                      |
|    +------------------------------------------------------------------------------------------+    |
|    | You are investigating a production incident where an ingress-facing microservice        |    |
|    | deployment experiences 502 Bad Gateway errors during rolling updates on an EKS cluster.  |    |
|    | Pods are transitioning directly to Terminating status before in-flight requests complete.|    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    TECHNICAL ARTIFACT SNIPPET (Code / Manifest / Log)                                              |
|    +------------------------------------------------------------------------------------------+    |
|    | apiVersion: apps/v1                                                                      |    |
|    | kind: Deployment                                                                         |    |
|    | spec:                                                                                    |    |
|    |   strategy:                                                                              |    |
|    |     type: RollingUpdate                                                                  |    |
|    |     rollingUpdate:                                                                       |    |
|    |       maxUnavailable: 0                                                                  |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    RESPONSE OPTIONS (Select radio button for single correct answer)                                |
|    ( ) Option A:                                                                                  |
|    +------------------------------------------------------------------------------------------+    |
|    | Increase initialDelaySeconds to 30 to give upstream endpoints time to deregister.       |    |
|    +------------------------------------------------------------------------------------------+    |
|    (*) Option B (CORRECT):                                                                        |
|    +------------------------------------------------------------------------------------------+    |
|    | Configure a preStop lifecycle hook with a sleep buffer and handle SIGTERM in the app.   |    |
|    +------------------------------------------------------------------------------------------+    |
|    ( ) Option C:                                                                                  |
|    +------------------------------------------------------------------------------------------+    |
|    | Set strategy.rollingUpdate.maxSurge to 100% to instantiate replacement pods first.       |    |
|    +------------------------------------------------------------------------------------------+    |
|    ( ) Option D:                                                                                  |
|    +------------------------------------------------------------------------------------------+    |
|    | Replace the readiness probe with a liveness probe on port 8080.                          |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    DIAGNOSTIC RATIONALE (Pedagogical explanation for delta reporting)                              |
|    +------------------------------------------------------------------------------------------+    |
|    | Option B is correct because Kubernetes removes the terminating pod from service         |    |
|    | endpoints asynchronously while issuing SIGTERM. Without a preStop hook sleep buffer,     |    |
|    | the application terminates before ingress proxies update their routing tables.           |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    VALIDATION STATUS: [o All 6 Structural Validation Criteria Satisfied]                          |
|                                                                                                    |
|    [ Save Question Item -> ]                                 [ Discard Changes ]                   |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

---

## 7. Screen 6: User Access Governance (`/admin/users`)

### 7.1 Screen Specifications
- **Purpose:** Allow authenticated administrators to review user accounts, replace another user's fixed role, and monitor immutable role-change history.
- **Access Tier:** Authenticated Administrator (`ROLE_ADMIN`).
- **Entry Points:** Administrative navigation link "Users & Access".
- **Exit Points:** Framework administration, resource administration, account menu, or sign out.
- **Security Constraints:** The current administrator cannot change their own role. Learners cannot invoke the API even if they manipulate the client. Dynamic roles and permission matrices are not presented.

### 7.2 Content Hierarchy & Interaction
1. **Page Context:** Governance scope, fixed-role limitation, and audit-retention notice.
2. **User Ledger:** Server-paginated account list with name, email, target profession identifier, current role, and role-change action.
3. **Filters:** Search by name or email and filter by `LEARNER` or `ADMIN`.
4. **Confirmation:** Explicitly states the target account, previous role, requested role, and that existing sessions will be invalidated.
5. **Status Message:** After success, confirms `Role updated. Existing sessions for this user have been invalidated.` without obscuring the ledger.
6. **Audit Ledger:** Newest-first list showing administrator and target names/emails, stable IDs, timestamp, action, previous role, and new role.
7. **Affected User Recovery:** A pre-change token routes to sign-in with `Your access permissions changed. Sign in again to continue.`
8. **Secondary States:** Skeleton rows, no-results messaging, RFC 9457 error recovery, and concise success confirmation.

### 7.3 Desktop Wireframe Layout (1440px)

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap [Admin]        Framework        Resources        Users & Access        [Admin Account]    |
+----------------------------------------------------------------------------------------------------+
| Admin > Users & Access                                                                             |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    USER ACCESS GOVERNANCE                                                                          |
|    Assign fixed platform roles and review immutable administrative activity.                       |
|                                                                                                    |
|    [ Search name or email...                 ]  Role: [ All Roles v ]                              |
|    --------------------------------------------------------------------------------------------    |
|    USER ACCOUNTS                                                                                   |
|    +------------------------------------------------------------------------------------------+    |
|    | User              | Email                     | Role     | Target Job | Action             |    |
|    |-------------------+---------------------------+----------+------------+--------------------|    |
|    | Candidate User    | candidate@skillgap.io     | LEARNER  | 1          | [ Change Role ]    |    |
|    | Program Admin     | admin@skillgap.io         | ADMIN    | -          | Current account    |    |
|    +------------------------------------------------------------------------------------------+    |
|    Page 1 of 4                                                        [ Previous ] [ Next ]         |
|                                                                                                    |
|    Role updated. Existing sessions for Candidate User have been invalidated.                       |
|                                                                                                    |
|    ADMINISTRATIVE ACTIVITY                                                                         |
|    +------------------------------------------------------------------------------------------+    |
|    | Timestamp (UTC)       | Administrator               | Target User               | Change       |    |
|    |-----------------------+-----------------------------+---------------------------+--------------|    |
|    | 2026-11-15 18:42:09   | Program Admin               | Candidate User            | LEARNER ->  |    |
|    |                       | admin@skillgap.io (ID 2)    | candidate@skillgap.io     | ADMIN        |    |
|    |                       |                             | (ID 17)                   |              |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

### 7.4 Mobile Behavior (390px)
- Filters stack vertically and preserve 44px touch targets.
- User rows collapse into flat vertical records separated by hairline dividers.
- Email and user IDs remain selectable text; no value is truncated without an accessible full label.
- Role-change action spans the row width and remains disabled for the current administrator.
- Audit rows display timestamp first, followed by human-readable actor and target identities with their IDs, then the explicit role transition.

### 7.5 Role Change Confirmation

```text
+--------------------------------------------------------------+
| Change Candidate User's role?                                |
| candidate@skillgap.io                                        |
|                                                              |
| Current role: LEARNER                                        |
| New role:     ADMIN                                          |
|                                                              |
| Existing sessions for this user will be invalidated.         |
|                                                              |
| [ Confirm Role Change ]                         [ Cancel ]    |
+--------------------------------------------------------------+
```

### 7.6 Affected User Sign-In State

```text
+--------------------------------------------------------------+
| Sign in                                                      |
|                                                              |
| Your access permissions changed. Sign in again to continue.  |
|                                                              |
| Email                                                        |
| [ candidate@skillgap.io                                  ]   |
| Password                                                     |
| [                                                       ]    |
|                                                              |
| [ Sign In ]                                                  |
+--------------------------------------------------------------+
```
