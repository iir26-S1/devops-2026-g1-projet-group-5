# SkillGap Wireframes: Public Experience

<!-- intent:wireframe 1 -->

## 1. Overview & Architectural Scope

This document specifies the low-fidelity wireframes, structural zoning, information hierarchy, and interaction patterns for the **SkillGap Public Experience**. It covers:

1. **Public Landing View** (`/`)
2. **Public Role Exploration Catalog** (`/jobs`)
3. **Role Competency Detail View** (`/jobs/:id`)
4. **Authentication: Sign In** (`/login`)
5. **Authentication: Account Registration** (`/register`)

### Core Behavioral & Access Invariants
- **Open Exploration Without Registration:** Public visitors can freely explore engineering role profiles and inspect detailed competency expectations without creating an account.
- **Authentication Gate on Assessment Initiation:** Committing to an assessment session requires authenticated candidate identity (`ROLE_LEARNER`). If an unauthenticated visitor initiates an assessment from `/jobs/:id`, they are routed to authentication with redirect context (`/login?redirect=/jobs/:id`).
- **Shared Exploration Architecture:** The role catalog (`/jobs`) and detail (`/jobs/:id`) serve both public visitors and authenticated candidates seamlessly.
- **Strict Anti-Slop & Zero Emojis:** Content represents production engineering concepts; no marketing gimmicks, no pastel pill badges, and no generic stock illustrations.

---

## 2. Screen 1: Public Landing View (`/`)

### 2.1 Screen Specifications
- **Purpose:** Communicate SkillGap's core value proposition, demonstrate granular capability measurement (L1–L5) vs trivia screening, and provide direct pathways to explore role benchmarks.
- **Access Tier:** Public (Unauthenticated).
- **Shell Mode:** Mode A (Public Shell).
- **Entry Points:** Direct URL access (`/`) or search referrals.
- **Exit Points:**
  - "Explore Engineering Roles" -> `/jobs`.
  - "Sign In" -> `/login`.
  - "Register" -> `/register`.

### 2.2 Content Hierarchy & Zoning
1. **Global Header Zone:** Logo mark ("SkillGap"), navigation link ("Roles"), authentication actions ("Sign In", "Register").
2. **Hero Value Proposition Zone:** Clear engineering statement: capability diagnostics over trivia screening; Granular L1–L5 measurement; Directed Acyclic Graph (DAG) remediation.
3. **Interactive Benchmark Preview Zone:** Tabbed role switcher (DevOps, Full-Stack, Cloud Architect, MLOps) demonstrating real competency expectations.
4. **Pedagogical Methodology Zone:** Explanation of the 5-tier mastery rubric (L1 Novice to L5 Expert).
5. **Call-to-Action Zone:** Direct gateway to browse role profiles.
6. **Technical Footer:** Platform documentation links, OpenAPI contract references, and version identifier.

### 2.3 Desktop Wireframe Layout (1440px)

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap                                  Roles                                  [Sign In] [Register] |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    OBJECTIVE ENGINEERING CAPABILITY MEASUREMENT                                                    |
|    Diagnose skill deficits against production standards. Bridge the gap to role readiness.         |
|                                                                                                    |
|    SkillGap evaluates practical architectural judgment through scenario-based assessments,        |
|    identifies granular capability deltas (L1 to L5), and generates prerequisite-ordered            |
|    remediation paths powered by machine learning.                                                  |
|                                                                                                    |
|    [ Explore Engineering Roles -> ]                [ Sign In to Account ]                          |
|                                                                                                    |
|    --------------------------------------------------------------------------------------------    |
|    ROLE BENCHMARK TAXONOMY PREVIEW                                                                 |
|    [ DevOps Engineer (Active) ]   [ Full-Stack Developer ]   [ Cloud Architect ]   [ MLOps ]       |
|                                                                                                    |
|    Target Profile: DevOps Engineer | Benchmark Level: L4 (Proficient)                              |
|    Configured Competencies: 7 Core Domains                                                         |
|                                                                                                    |
|    +------------------------------------------------------------------------------------------+    |
|    | Domain Competency                   | Target Level | Benchmark Descriptor                |    |
|    |-------------------------------------+--------------+-------------------------------------|    |
|    | Container Orchestration             | L4           | Production routing, pod lifecycles  |    |
|    | Infrastructure as Code (IaC)        | L4           | State architecture, drift recovery  |    |
|    | Continuous Integration (CI/CD)      | L4           | Pipeline caching, automated gates   |    |
|    | Cloud Architecture & Networking     | L4           | VPC transit routing, subnet peering |    |
|    | Linux & Shell Scripting             | L4           | eBPF tracing, systemd IPC isolation |    |
|    | Observability & Telemetry           | L4           | PromQL quantile rates, SLO alerts   |    |
|    | Security & Secret Governance        | L3           | Dynamic Vault leases, RBAC bounds   |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    --------------------------------------------------------------------------------------------    |
|    HOW SKILLGAP EVALUATES CAPABILITY                                                               |
|    +------------------------+ +-------------------------+ +-----------------------------------+    |
|    | SCENARIO ASSESSMENTS   | | GRANULAR DELTAS         | | PREREQUISITE CURRICULUM           |    |
|    | Untimed, practical     | | Pinpoint exact gaps     | | Remediation ordered strictly by   |    |
|    | incident analysis and  | | between observed L1-L5  | | backend competency dependency     |    |
|    | manifest review.       | | and target benchmarks.  | | graph (DAG).                      |    |
|    +------------------------+ +-------------------------+ +-----------------------------------+    |
|                                                                                                    |
|    [ Browse All Role Profiles -> ]                                                                 |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
| SkillGap Platform v1.0.0 | API Contracts | System Status: Operational                              |
+----------------------------------------------------------------------------------------------------+
```

### 2.4 Mobile Wireframe Layout (390px)

```text
+---------------------------------------+
| SkillGap                          [=] |
+---------------------------------------+
| OBJECTIVE CAPABILITY MEASUREMENT      |
| Diagnose deficits against production  |
| role expectations.                    |
|                                       |
| [ Explore Engineering Roles -> ]      |
| [ Sign In to Account ]                |
| ------------------------------------- |
| ROLE BENCHMARK PREVIEW                |
| Active: DevOps Engineer (L4)          |
|                                       |
| Competencies (7 domains):             |
| * Container Orchestration (L4)        |
| * Infrastructure as Code (L4)         |
| * CI/CD Automation (L4)               |
| * Cloud Networking (L4)               |
| * Linux & Systemd (L4)                |
| * Observability & Telemetry (L4)      |
| * Secret Governance (L3)              |
| ------------------------------------- |
| HOW IT WORKS                          |
| 1. Untimed Scenario Assessments       |
| 2. Granular L1-L5 Delta Diagnostic    |
| 3. Prerequisite Learning Roadmaps     |
|                                       |
| +-----------------------------------+ |
| | [ Browse Role Catalog -> ]        | |
| +-----------------------------------+ |
+---------------------------------------+
```

---

## 3. Screen 2: Role Exploration Catalog (`/jobs`)

### 3.1 Screen Specifications
- **Purpose:** Central catalog displaying standardized engineering role benchmarks available for evaluation.
- **Access Tier:** Shared (Unauthenticated Public Visitors & Authenticated Candidates).
- **Shell Mode:** Mode A (Public) or Mode B (Candidate).
- **Entry Points:** Landing page CTA, global navigation menu.
- **Exit Points:** Role competency detail view (`/jobs/:id`).

### 3.2 Content Hierarchy & Zoning
1. **Header & Wayfinding Zone:** Breadcrumbs (`SkillGap > Roles`).
2. **Page Introduction Zone:** Title and summary explaining standardized role benchmarks.
3. **Role Inventory Zone:** Grid/list of official engineering profiles:
   - Role Title & Primary Track (Infrastructure, Platform, Application, Data/ML).
   - Expected Target Mastery Tier (e.g., `Benchmark Level: L4 Proficient`).
   - Domain Summary: Count of configured competencies and core technical stack domains.
   - Primary Action: `[ View Competency Expectations -> ]`.
4. **Callout Zone:** Note stating that candidate assessment sessions are untimed and save progress automatically.

### 3.3 Desktop Wireframe Layout (1440px)

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap                                  Roles                                  [Sign In] [Register] |
+----------------------------------------------------------------------------------------------------+
| SkillGap > Roles                                                                                   |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    STANDARDIZED ENGINEERING ROLE BENCHMARKS                                                        |
|    Select a profession profile to inspect competency benchmarks or begin a diagnostic assessment.   |
|                                                                                                    |
|    +------------------------------------------------------------------------------------------+    |
|    | DEVOPS ENGINEER                                                       [ TRACK: PLATFORM ]|    |
|    | Benchmark Level: L4 (Proficient) | 7 Configured Competencies                             |    |
|    | Focus: Container orchestration, declarative IaC, automated deployment gates, and SRE     |    |
|    | observability.                                                                           |    |
|    | Key Competencies: Kubernetes, Terraform, GitHub Actions, Prometheus, Linux Kernel        |    |
|    |                                                                                          |    |
|    | [ View Competency Expectations -> ]                                                      |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    +------------------------------------------------------------------------------------------+    |
|    | CLOUD SOLUTIONS ARCHITECT                                        [ TRACK: INFRASTRUCTURE]|    |
|    | Benchmark Level: L4 (Proficient) | 8 Configured Competencies                             |    |
|    | Focus: Multi-region cloud topology, high availability, cost optimization, and networking.|    |
|    | Key Competencies: AWS/GCP Networking, Transit Gateways, IAM Security, Cost Governance    |    |
|    |                                                                                          |    |
|    | [ View Competency Expectations -> ]                                                      |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    +------------------------------------------------------------------------------------------+    |
|    | FULL-STACK DEVELOPER                                              [ TRACK: APPLICATION ] |    |
|    | Benchmark Level: L3 (Competent)  | 7 Configured Competencies                             |    |
|    | Focus: Modern web architecture, backend APIs, data persistence, and security hygiene.     |    |
|    | Key Competencies: Angular/React, Spring Boot, PostgreSQL, REST/OpenAPI, Docker           |    |
|    |                                                                                          |    |
|    | [ View Competency Expectations -> ]                                                      |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    +------------------------------------------------------------------------------------------+    |
|    | MLOPS ENGINEER                                                          [ TRACK: ML/DATA ]|    |
|    | Benchmark Level: L4 (Proficient) | 8 Configured Competencies                             |    |
|    | Focus: Model pipeline orchestration, feature storage, inference serving, and telemetry.  |    |
|    | Key Competencies: Kubeflow, MLflow, Triton Inference, Feature Stores, Data Drift        |    |
|    |                                                                                          |    |
|    | [ View Competency Expectations -> ]                                                      |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

### 3.4 Mobile Wireframe Layout (390px)

```text
+---------------------------------------+
| SkillGap                          [=] |
+---------------------------------------+
| Roles                                 |
+---------------------------------------+
| ENGINEERING ROLES                     |
| Select a role to evaluate benchmarks. |
|                                       |
| +-----------------------------------+ |
| | DEVOPS ENGINEER                   | |
| | Track: Platform | Target: L4      | |
| | 7 Competencies (K8s, IaC, CI/CD)  | |
| | [ View Expectations -> ]          | |
| +-----------------------------------+ |
|                                       |
| +-----------------------------------+ |
| | CLOUD ARCHITECT                   | |
| | Track: Infrastructure | Target: L4| |
| | 8 Competencies (VPC, IAM, Cloud)  | |
| | [ View Expectations -> ]          | |
| +-----------------------------------+ |
|                                       |
| +-----------------------------------+ |
| | FULL-STACK DEVELOPER              | |
| | Track: Application | Target: L3   | |
| | 7 Competencies (Web, APIs, SQL)   | |
| | [ View Expectations -> ]          | |
| +-----------------------------------+ |
+---------------------------------------+
```

---

## 4. Screen 3: Role Competency Detail View (`/jobs/:id`)

### 4.1 Screen Specifications
- **Purpose:** Display the exhaustive list of competencies, target proficiency tiers (L1–L5), and benchmark criteria for a chosen role, and provide the entry trigger for diagnostic evaluation.
- **Access Tier:** Shared (Unauthenticated Public Visitors & Authenticated Candidates).
- **Entry Points:** Role exploration catalog (`/jobs`).
- **Exit Points:**
  - *Unauthenticated Visitor:* "Sign In to Start Assessment" -> `/login?redirect=/jobs/:id`.
  - *Authenticated Candidate:* "Start Diagnostic Assessment" -> Dispatches `POST /assessments/start` -> `/assessments/:id/intro`.
  - *Both:* "Back to Roles" -> `/jobs`.

### 4.2 Content Hierarchy & Zoning
1. **Wayfinding Zone:** Breadcrumbs (`Roles > DevOps Engineer`).
2. **Role Overview Zone:** Role title, track description, and summary of operational duties.
3. **Competency Benchmark Matrix Zone:** Granular breakdown of each configured competency:
   - Competency name and domain.
   - Required target mastery level (L1 Novice to L5 Expert).
   - Descriptive proficiency rubric explaining expectations at that level.
4. **Action Zone:**
   - Unauthenticated: Notice stating authentication is required to save progress, plus button `[ Sign In to Start Assessment -> ]`.
   - Authenticated: Prominent button `[ Start Diagnostic Assessment -> ]` and secondary `[ Back to Roles ]`.

### 4.3 Desktop Wireframe Layout (1440px)

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap                                  Roles                                  [Sign In] [Register] |
+----------------------------------------------------------------------------------------------------+
| Roles > DevOps Engineer                                                                            |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    DEVOPS ENGINEER COMPETENCY BENCHMARK                                                            |
|    Track: Platform & Infrastructure | Overall Benchmark: L4 (Proficient)                           |
|    --------------------------------------------------------------------------------------------    |
|    DevOps Engineers architect automated delivery pipelines, manage container orchestration,       |
|    enforce declarative infrastructure as code, and maintain production system reliability.        |
|                                                                                                    |
|    COMPETENCY EXPECTATION MATRIX (7 Configured Domains)                                            |
|    +------------------------------------------------------------------------------------------+    |
|    | Competency Domain             | Target | Operational Benchmark Expectation               |    |
|    |-------------------------------+--------+-------------------------------------------------|    |
|    | Container Orchestration       | L4     | Troubleshoots production pod lifecycles,        |    |
|    |                               |        | ingress routing, resource quotas, and zero-loss |    |
|    |                               |        | rolling update configurations.                  |    |
|    |-------------------------------+--------+-------------------------------------------------|    |
|    | Infrastructure as Code (IaC)  | L4     | Designs modular Terraform architectures, remote |    |
|    |                               |        | state locking, drift detection, and automated   |    |
|    |                               |        | migration plans.                                |    |
|    |-------------------------------+--------+-------------------------------------------------|    |
|    | CI/CD Pipeline Automation     | L4     | Implements automated build caching, canary gate |    |
|    |                               |        | validations, ephemeral test environments, and   |    |
|    |                               |        | supply chain security checks.                   |    |
|    |-------------------------------+--------+-------------------------------------------------|    |
|    | Cloud Architecture & Network  | L4     | Configures multi-AZ transit gateways, private   |    |
|    |                               |        | endpoints, security groups, and egress routing. |    |
|    |-------------------------------+--------+-------------------------------------------------|    |
|    | Linux & Shell Scripting       | L4     | Diagnoses kernel IPC bottlenecks, eBPF tracing, |    |
|    |                               |        | systemd service isolation, and storage I/O.     |    |
|    |-------------------------------+--------+-------------------------------------------------|    |
|    | Observability & Telemetry     | L4     | Formulates PromQL quantile alerting rules,      |    |
|    |                               |        | distributed trace sampling, and SLO dashboards. |    |
|    |-------------------------------+--------+-------------------------------------------------|    |
|    | Secret & Identity Governance  | L3     | Manages HashiCorp Vault dynamic engine leases,  |    |
|    |                               |        | rotation schedules, and cloud IAM role bounds.  |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    --------------------------------------------------------------------------------------------    |
|    [!] PUBLIC VISITOR NOTICE                                                                       |
|    Authentication is required to initialize an assessment session and save progress.               |
|                                                                                                    |
|    [ Sign In to Start Assessment -> ]              [ Register New Account ]     [ Back to Roles ]  |
|                                                                                                    |
|    (Authenticated View State renders: [ Start Diagnostic Assessment -> ])                          |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

### 4.4 Mobile Wireframe Layout (390px)

```text
+---------------------------------------+
| SkillGap                          [=] |
+---------------------------------------+
| Roles > DevOps                        |
+---------------------------------------+
| DEVOPS ENGINEER                       |
| Benchmark: L4 (Proficient)            |
| 7 Configured Competency Domains       |
| ------------------------------------- |
|                                       |
| BENCHMARKS                            |
|                                       |
| 1. Container Orchestration [L4]       |
|    Pod lifecycles, ingress routing,   |
|    and rolling update configs.        |
| ------------------------------------- |
| 2. Infrastructure as Code [L4]        |
|    Terraform state locking, drift     |
|    detection, and module design.      |
| ------------------------------------- |
| 3. CI/CD Pipelines [L4]               |
|    Build caching and canary gates.    |
| ------------------------------------- |
| 4. Cloud Networking [L4]              |
|    Multi-AZ routing and VPC peering.  |
| ------------------------------------- |
| 5. Linux & Shell [L4]                 |
|    eBPF tracing and systemd services. |
| ------------------------------------- |
| 6. Observability [L4]                 |
|    PromQL quantile rate alerting.     |
| ------------------------------------- |
| 7. Secret Governance [L3]             |
|    Vault dynamic leases and IAM.      |
| ------------------------------------- |
|                                       |
| [!] Authentication required to assess |
|                                       |
| +-----------------------------------+ |
| | [ Sign In to Start Assessment ]   | |
| +-----------------------------------+ |
| [ Back to Roles ]                     |
+---------------------------------------+
```

---

## 5. Screen 4: Authentication - Sign In (`/login`)

### 5.1 Screen Specifications
- **Purpose:** Dedicated gateway for returning candidates and administrators to establish an authenticated session.
- **Access Tier:** Public.
- **Shell Mode:** Mode A (Public).
- **Form Controls:** Email input, Password input, Sign In trigger.
- **States:** Default, In-flight Submission (Loading), Credential Error (RFC 7807 problem details inline).

### 5.2 Desktop & Mobile Layout

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap                                  Roles                                  [Sign In] [Register] |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|                                        SIGN IN TO SKILLGAP                                         |
|                                                                                                    |
|                         Authenticate to access assessments and learning paths                      |
|                                                                                                    |
|                         +----------------------------------------------------+                     |
|                         | Work Email Address                                 |                     |
|                         | [ candidate@engineering.org                      ] |                     |
|                         +----------------------------------------------------+                     |
|                         | Password                                           |                     |
|                         | [ ******************                             ] |                     |
|                         +----------------------------------------------------+                     |
|                                                                                                    |
|                         [ Sign In -> ]                                                             |
|                                                                                                    |
|                         Don't have an account? [ Create an account ]                               |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

---

## 6. Screen 5: Authentication - Account Registration (`/register`)

### 6.1 Screen Specifications
- **Purpose:** Enable new candidates to create an account, establish persistence for assessment answers, and record learning paths.
- **Access Tier:** Public.
- **Shell Mode:** Mode A (Public).
- **Form Controls:** Full Name, Email, Password, Password Confirmation.

### 6.2 Desktop & Mobile Layout

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap                                  Roles                                  [Sign In] [Register] |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|                                      CREATE CANDIDATE ACCOUNT                                      |
|                                                                                                    |
|                         Persistent accounts enable progress autosave and custom                    |
|                         prerequisite learning paths.                                               |
|                                                                                                    |
|                         +----------------------------------------------------+                     |
|                         | Full Name                                          |                     |
|                         | [ Yassine Amjad                                  ] |                     |
|                         +----------------------------------------------------+                     |
|                         | Email Address                                      |                     |
|                         | [ candidate@engineering.org                      ] |                     |
|                         +----------------------------------------------------+                     |
|                         | Password (minimum 8 characters)                    |                     |
|                         | [ ******************                             ] |                     |
|                         +----------------------------------------------------+                     |
|                         | Confirm Password                                   |                     |
|                         | [ ******************                             ] |                     |
|                         +----------------------------------------------------+                     |
|                                                                                                    |
|                         [ Create Account -> ]                                                      |
|                                                                                                    |
|                         Already have an account? [ Sign in ]                                       |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```
