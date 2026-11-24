# SkillGap Wireframes: Candidate Workspace

<!-- intent:wireframe 1 -->

## 1. Overview & Architectural Scope

This document defines the low-fidelity wireframes, structural anatomy, information hierarchy, and interaction states for the **SkillGap Candidate Workspace**. It covers the end-to-end candidate workflow:

1. **Assessment Pre-Flight Briefing** (`/assessments/:id/intro`)
2. **Active Assessment Workspace** (`/assessments/:id`) - Focus Mode
3. **Assessment Interaction & Resilience States** (Autosave, Pause, Resume, Expiration)
4. **Assessment Submission & Processing Transition**
5. **Competency Diagnostic Results** (`/assessments/:id/results`)
6. **Reassessment Advisory Flow**
7. **Personalized Learning Path & Progress** (`/learning-path`)

All wireframes strictly follow approved product invariants:
- Untimed assessment (zero countdown timers).
- Dynamic question volume: 2 baseline questions per configured competency ($2 \times C$, e.g., 7 competencies = 14 baseline questions; 8 competencies = 16 baseline questions) with adaptive follow-ups up to an absolute session ceiling of 24 questions.
- Adaptive allocation prioritizing diagnostic uncertainty and expected information gain.
- Transparent autosave states (`Saving`, `Saved`, `Save failed` with retry).
- Session restoration strictly from the last server-confirmed state.
- Inactivity expiration policy: 30-day inactivity threshold with a 7-day advance warning (pilot policy subject to empirical review).
- Data preservation principle: Expiration closes the unsubmitted assessment session but must not silently delete server-confirmed answers. Formal retention schedules and deletion periods remain subject to a separate policy decision.
- Prerequisite ordering of learning paths governed by backend DAG validation.
- Transparent recommendation provenance metadata (`recommendationSource`, `modelStatus`).
- Zero emojis, no arbitrary styling or decorative graphics.

---

## 2. Screen 1: Assessment Pre-Flight Briefing (`/assessments/:id/intro`)

### 2.1 Screen Specifications
- **Purpose:** Prepare candidate mentally for the diagnostic session, confirm operational parameters, eliminate test anxiety, and set transparent expectations regarding autosave and timing.
- **Access Tier:** Authenticated Candidate (`ROLE_LEARNER`).
- **Shell Mode:** Mode B (Candidate Shell) with minimal distractions.
- **Entry Points:** Role detail page (`/jobs/:id`) upon clicking "Start Diagnostic Assessment" (which dispatches `POST /assessments/start` to generate session `:id`).
- **Exit Points:** Active assessment workspace (`/assessments/:id`) on "Begin Assessment", or role catalog (`/jobs`) on "Exit & Return Later".

### 2.2 Content Hierarchy & Zoning
1. **Header Zone:** Global candidate navigation (Logo, Roles, Learning Path, Account).
2. **Wayfinding Zone:** Breadcrumb trail (`Roles > DevOps Engineer > Assessment Briefing`).
3. **Session Header Zone:** Role benchmark identity, target level, and session identifier.
4. **Core Rules Zone:** Four structured briefing parameters:
   - Untimed format confirmation (no timer, thoughtful reflection encouraged).
   - Dynamic question budget: 2 baseline questions per configured competency ($2 \times C$, e.g., 7 competencies = 14 baseline questions; 8 competencies = 16 baseline questions) + adaptive follow-ups up to an absolute session maximum of 24 questions.
   - Autosave & pilot expiration policy: automatic persistence on every selection, 30-day inactivity window with 7-day advance notice (pilot policy); session expiration must not silently delete server-confirmed answers, with formal retention periods governed by separate policy.
   - Diagnostic scoring purpose: measuring operational judgment, not memorized syntax.
5. **Format Instructions Zone:** Scenario question structure, code/config artifact context, single correct answer per item.
6. **Action Zone:** Primary action "Begin Assessment" and secondary action "Exit & Return Later".

### 2.3 Desktop Wireframe Layout (1440px)

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap                                  Roles       Learning Path                    [User: amjad] |
+----------------------------------------------------------------------------------------------------+
| Roles > DevOps Engineer > Assessment Briefing                                                       |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    ASSESSMENT PRE-FLIGHT BRIEFING                                                                   |
|    Target Role: DevOps Engineer (L4 Benchmark)                                                     |
|    Session ID: asmt-7f89b1c2                                                                       |
|    --------------------------------------------------------------------------------------------    |
|                                                                                                    |
|    [!] OPERATIONAL PARAMETERS                                                                      |
|    +------------------------------------------------------------------------------------------+    |
|    | UNTIMED EVALUATION                                                                       |    |
|    | There is no countdown timer. Take the time necessary to analyze architectural and        |    |
|    | configuration trade-offs thoroughly. Deep operational reasoning is evaluated.             |    |
|    +------------------------------------------------------------------------------------------+    |
|    | QUESTION VOLUME & ADAPTIVE ALLOCATION                                                    |    |
|    | - Dynamic Baseline Budget: 2 questions per configured competency ($2 x C$).              |    |
|    |   * 7 configured competencies (e.g., DevOps Engineer) = 14 baseline questions.           |    |
|    |   * 8 configured competencies (e.g., Cloud Architect) = 16 baseline questions.           |    |
|    | - Adaptive Follow-Ups: Allocated based on diagnostic uncertainty up to 24 max questions.    |    |
|    +------------------------------------------------------------------------------------------+    |
|    | AUTOSAVE & PILOT EXPIRATION POLICY                                                       |    |
|    | Your responses are saved to the server immediately upon selection. You can pause at any  |    |
|    | time. Inactive unsubmitted sessions expire after 30 days (pilot policy). Server-confirmed|    |
|    | answers are preserved upon expiration and not silently deleted (retention by policy).     |    |
|    +------------------------------------------------------------------------------------------+    |
|    | QUESTION FORMAT                                                                          |    |
|    | Each question presents a realistic engineering scenario, accompanying configuration      |    |
|    | manifests or code snippets, and 4 structured solution options. Exactly one is valid.     |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    [ Start Assessment Now -> ]                 [ Exit & Return Later ]                             |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

### 2.4 Mobile Wireframe Layout (390px)

```text
+---------------------------------------+
| SkillGap                          [=] |
+---------------------------------------+
| Roles > DevOps > Briefing             |
+---------------------------------------+
| PRE-FLIGHT BRIEFING                   |
| Role: DevOps Engineer (L4)            |
| ID: asmt-7f89b1c2                     |
| ------------------------------------- |
|                                       |
| [!] OPERATIONAL RULES                 |
|                                       |
| UNTIMED FORMAT                        |
| No countdown clock. Analyze trade-offs|
| with deliberate care.                 |
|                                       |
| QUESTION BUDGET                       |
| 2 baseline questions per skill:       |
| * 7 skills = 14 baseline questions    |
| * 8 skills = 16 baseline questions    |
| Adaptive follow-ups up to 24 max.     |
|                                       |
| AUTOSAVE & PILOT EXPIRATION           |
| Answers saved upon selection.         |
| 30-day pilot inactivity expiration.   |
| Confirmed answers preserved (no wipe).|
|                                       |
| FORMAT                                |
| Scenario + code artifact + 4 choices. |
|                                       |
| +-----------------------------------+ |
| | [ Start Assessment Now ]          | |
| +-----------------------------------+ |
| [ Exit & Return Later ]               |
+---------------------------------------+
```

---

## 3. Screen 2: Active Assessment Workspace (`/assessments/:id`) - Focus Mode

### 3.1 Screen Specifications
- **Purpose:** Distraction-free, single-task console for reading engineering scenarios, inspecting technical configuration snippets, and selecting solutions.
- **Access Tier:** Authenticated Candidate (`ROLE_LEARNER`).
- **Shell Mode:** Mode D (Focus Mode) - Global navigation is completely suppressed.
- **Entry Points:** Pre-flight briefing (`/assessments/:id/intro`) or contextual resume banner.
- **Exit Points:** 
  - Submitting final question -> Transition to Diagnostic Results (`/assessments/:id/results`).
  - Clicking "Pause & Exit" -> Confirmation modal -> Return to Role Catalog (`/jobs`).

### 3.2 Content Hierarchy & Zoning
1. **Focus Header Zone:**
   - Brand anchor (static, non-navigable).
   - Progress Counter: Current question index, estimated total (`Question 7 of ~16–24`).
   - Domain Context Tag: Active competency domain (e.g., `Competency: Container Orchestration`).
   - Telemetry Indicators: Live autosave status badge (`Saving...`, `Saved`, `Save failed`).
   - Secondary Trigger: "Pause & Exit" button.
2. **Scenario Problem Statement Zone:** Concise description of a real-world engineering incident or architectural requirement.
3. **Technical Artifact Zone:** Monospaced configuration or code snippet (YAML, Dockerfile, Terraform, shell, or log excerpt) formatted for technical review.
4. **Response Options Zone:** Four mutually exclusive structured answer options with distinct radio indicators and hotkey hints (`[1]`, `[2]`, `[3]`, `[4]`).
5. **Action Bar Zone:**
   - Left: Hotkey instruction text (`Use keys 1-4 to select, Enter to advance`).
   - Right: Primary action button `[ Next Question -> ]` (or `[ Submit Assessment ]` on final question).

### 3.3 Desktop Wireframe Layout (1440px)

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap [Focus]   Question 7 of ~16-24 | Competency: Container Orchestration   [o Saved] [Pause & Exit] |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    SCENARIO INCIDENT: Pod Eviction During Rolling Deployment                                       |
|                                                                                                    |
|    You are investigating a production incident where an ingress-facing microservice deployment     |
|    experiences 502 Bad Gateway errors during rolling updates on an EKS cluster. Pods are           |
|    transitioning directly to Terminating status before in-flight requests complete.                |
|                                                                                                    |
|    Review the current Kubernetes Deployment resource manifest:                                     |
|    +------------------------------------------------------------------------------------------+    |
|    | apiVersion: apps/v1                                                                      |    |
|    | kind: Deployment                                                                         |    |
|    | metadata:                                                                                |    |
|    |   name: payments-api                                                                     |    |
|    | spec:                                                                                    |    |
|    |   replicas: 6                                                                            |    |
|    |   strategy:                                                                              |    |
|    |     type: RollingUpdate                                                                  |    |
|    |     rollingUpdate:                                                                       |    |
|    |       maxSurge: 25%                                                                      |    |
|    |       maxUnavailable: 0                                                                  |    |
|    |   template:                                                                              |    |
|    |     spec:                                                                                |    |
|    |       containers:                                                                        |    |
|    |       - name: api                                                                        |    |
|    |         image: payments-api:v2.4.1                                                       |    |
|    |         ports:                                                                           |    |
|    |         - containerPort: 8080                                                            |    |
|    |         readinessProbe:                                                                  |    |
|    |           httpGet:                                                                       |    |
|    |             path: /healthz                                                               |    |
|    |             port: 8080                                                                   |    |
|    |           initialDelaySeconds: 5                                                         |    |
|    |           periodSeconds: 10                                                              |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    What architectural modification prevents 502 dropped connections during the update?            |
|                                                                                                    |
|    ( ) [1] Increase initialDelaySeconds to 30 to give upstream endpoints time to deregister.       |
|    --------------------------------------------------------------------------------------------    |
|    (*) [2] Configure a preStop lifecycle hook with a sleep buffer and handle SIGTERM in the app.   |
|    --------------------------------------------------------------------------------------------    |
|    ( ) [3] Set strategy.rollingUpdate.maxSurge to 100% to instantiate all replacement pods first. |
|    --------------------------------------------------------------------------------------------    |
|    ( ) [4] Replace the readiness probe with a liveness probe on port 8080.                         |
|                                                                                                    |
|    --------------------------------------------------------------------------------------------    |
|    Hotkey hints: Keys 1-4 select option | Enter advances                   [ Next Question -> ]    |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

### 3.4 Mobile Wireframe Layout (390px)

```text
+---------------------------------------+
| SkillGap [Locked]        [Pause/Exit] |
| Q7 of ~16-24 | Skill: Container Orch  |
| Status: [o Saved]                     |
+---------------------------------------+
| SCENARIO                              |
| Pod Eviction During Rolling Update    |
|                                       |
| Ingress-facing service encounters 502 |
| errors during rolling deployment.     |
|                                       |
| MANIFEST EXCERPT                      |
| +-----------------------------------+ |
| | strategy:                         | |
| |   type: RollingUpdate             | |
| |   rollingUpdate:                  | |
| |     maxUnavailable: 0             | |
| | readinessProbe:                   | |
| |   httpGet: {path: /healthz}       | |
| +-----------------------------------+ |
|                                       |
| SELECT SOLUTION                       |
|                                       |
| [ ] 1. Increase initialDelaySeconds   |
| ------------------------------------- |
| [*] 2. Configure preStop hook with    |
|        sleep buffer and handle        |
|        SIGTERM gracefully.            |
| ------------------------------------- |
| [ ] 3. Set maxSurge to 100%.          |
| ------------------------------------- |
| [ ] 4. Replace with liveness probe.   |
|                                       |
| +-----------------------------------+ |
| | [ Next Question -> ]              | |
| +-----------------------------------+ |
+---------------------------------------+
```

---

## 4. Assessment Resilience & Interaction States

### 4.1 Autosave State Machine
The active assessment workspace provides continuous visual telemetry regarding server persistence:

```text
State 1: Idle / Unmodified
[ o Saved at 14:32:05 UTC ]

State 2: Transition Triggered (Candidate taps Option 2)
[ ~ Saving response... ]  <-- Input temporarily locked, asynchronous transmission active

State 3A: Server Confirmed (HTTP 200 from POST /assessments/:id/answers)
[ o Saved at 14:32:12 UTC ] <-- Timestamp updated, green dot indicator, input unlocked

State 3B: Network Timeout / Server Failure (Save Failed)
[ ! Save failed - Answer pending locally ]  [ Retry Now ]
Candidate alert: "Your latest selection has not been confirmed by the server. Retrying automatically..."
```

### 4.2 Pause Confirmation Modal

Triggered when candidate clicks `[ Pause & Exit ]` during an active assessment:

```text
+-----------------------------------------------------------------------------------------+
|                                  PAUSE ASSESSMENT SESSION                               |
|                                                                                         |
|    Your assessment progress is securely saved up to Question 7.                        |
|                                                                                         |
|    - Server-confirmed answers: 7 of 7 recorded.                                         |
|    - Target Role: DevOps Engineer                                                       |
|    - Session Inactivity Window: 30 days (expires Nov 30, 2026 - Pilot Policy).          |
|    - Data Preservation Assurance: Server-confirmed responses are not silently deleted upon |
|      session expiration; formal retention schedules are governed by policy.              |
|                                                                                         |
|    You can resume this assessment from any authorized device via your candidate         |
|    dashboard banner.                                                                    |
|                                                                                         |
|    [ Resume Later & Exit to Roles ]                    [ Keep Answering Questions ]     |
+-----------------------------------------------------------------------------------------+
```

### 4.3 Contextual Resume Notification (Candidate Shell)

Rendered when an authenticated candidate with an unsubmitted assessment visits `/jobs` or `/learning-path`:

```text
+----------------------------------------------------------------------------------------------------+
| [i] ACTIVE ASSESSMENT IN PROGRESS                                                                  |
| You have an in-progress assessment for DevOps Engineer (Question 7 of ~16-24).                     |
| Last saved: Today at 14:32 UTC | Session valid for 29 more days.          [ Resume Assessment -> ] |
+----------------------------------------------------------------------------------------------------+
```

### 4.4 Inactivity Expiration Warning (7-Day Notice - Pilot Policy)

Rendered when an unsubmitted assessment reaches day 23 of the 30-day inactivity window:
- **Pilot Operational Policy:** The 30-day expiration window and 7-day advance notice represent an initial operational pilot policy subject to empirical review.
- **Data Preservation Assurance:** Expiration closes the active unsubmitted draft session and requires restarting fresh if the candidate wishes to complete an evaluation. Expiration must not silently delete server-confirmed answers, with formal retention and deletion periods defined by separate policy.

```text
+----------------------------------------------------------------------------------------------------+
| [!] ASSESSMENT EXPIRING IN 7 DAYS (Pilot Inactivity Policy)                                        |
| Your saved draft for DevOps Engineer will expire on Nov 30, 2026 due to 30 days of inactivity.     |
| Server-confirmed answers (Questions 1-7) are preserved upon expiration and not silently deleted.  |
| Resume now to complete this evaluation, or restart fresh anytime.                                  |
|                                                                           [ Resume Session Now -> ]|
+----------------------------------------------------------------------------------------------------+
```

---

## 5. Screen 3: Assessment Submission & Evaluation Transition

### 5.1 Submission Trigger & Evaluation Screen
When candidate selects an answer on the final question and clicks `[ Submit Assessment ]`, the interface renders a focused progress transition:

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap [Focus]                                                                                   |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|                                  EVALUATING COMPETENCY PROFILE                                     |
|                                                                                                    |
|                        Session asmt-7f89b1c2 | DevOps Engineer Benchmark                           |
|                                                                                                    |
|                            [ ============================>          ]                              |
|                                                                                                    |
|    [o] Recording final answer set (18 questions administered)... Done                              |
|    [o] Computing granular observed proficiency levels (L1 - L5)... Done                            |
|    [o] Comparing observed scores against DevOps Engineer baseline... Done                          |
|    [...] Generating prerequisite-ordered learning recommendations (ML Service)...                  |
|                                                                                                    |
|    Please hold. Your diagnostic delta report is being prepared.                                    |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

### 5.2 Observable ML Fallback Notification (If ML Service is Degraded)
If the FastAPI ML recommendation engine encounters timeout or service degradation, the backend executes the deterministic fallback engine, returning HTTP 200 with fallback metadata. The results screen indicates:

```text
[i] Recommendations generated via deterministic rule engine (ML model service degraded).
    Curriculum strictly ordered according to validated competency prerequisite DAG.
```

---

## 6. Screen 4: Competency Diagnostic Results (`/assessments/:id/results`)

### 6.1 Screen Specifications
- **Purpose:** Provide an objective, granular capability audit comparing the candidate's observed performance (L1–L5) against target role expectations, highlighting exact deficits and providing pedagogical rationales.
- **Access Tier:** Authenticated Candidate (`ROLE_LEARNER`).
- **Shell Mode:** Mode B (Candidate Shell).
- **Entry Points:** Direct transition upon assessment submission; return navigation from Learning Path.
- **Exit Points:**
  - "View Personalized Learning Path" -> `/learning-path`.
  - "Retake Assessment" -> Reassessment guidance dialog.
  - "Explore Other Roles" -> `/jobs`.

### 6.2 Content Hierarchy & Zoning
1. **Wayfinding Zone:** Breadcrumbs (`Professions > DevOps Engineer > Diagnostic Results`) and primary `Download report` trigger.
2. **Readiness Summary Banner:**
   - Role Title & Target Benchmark (e.g., `DevOps Engineer diagnostic`).
   - High-level readiness categorization (e.g., `3 OF 8 COMPETENCIES AT TARGET — 2 critical gaps · 3 moderate gaps · 3 benchmarks met`) paired with "How to read this report" formula guidance (`Delta = observed level - target level`).
   - Session metadata: Completion timestamp, question count, session identifier.
3. **Recommendation Provenance Banner (when US-08 provenance is attached):**
   - Renders `ProvenanceIndicatorComponent` (`ML_MODEL` / `RULE_ENGINE`, `modelStatus`, `modelVersion`, `confidenceScore`) and a concise explanation of how gaps feed the prerequisite-ordered learning path.
4. **Primary Diagnostic Matrix Zone:** Granular competency breakdown ordered strictly by gap severity:
   - **Critical Gaps** ($\ge 2$ levels below target): First in reading order.
   - **Moderate Gaps** ($= 1$ level below target): Second in reading order.
   - **Role Ready** (meets or exceeds target): Third in reading order.
   - Each row details:
     - Competency title and domain classification.
     - Observed Level vs. Target Level with numerical delta (e.g., `Observed: L2 | Target: L4 | Delta: -2 Levels`).
     - Five-level linear micro-stepper: `[■][■][.][.][ ]` distinguishing observed capability (`[■]`), target deficit (`[.]`), and unattained tier (`[ ]`).
     - Explicit signed numerical delta values (`[-2]`, `[-1]`, `[ 0]`).
     - Gap severity classification tag (`[!] CRITICAL GAP`, `[-] MODERATE GAP`, `[o] ROLE READY`).
     - Objective diagnostic rationale explaining why the score was assigned.
5. **Action Zone:**
   - Primary: `[ Review learning path -> ]` (`/learning-path`).
   - Secondary: `[ Retake Assessment ]` and `[ Back to Professions ]`.

### 6.3 Desktop Wireframe Layout (1440px)

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap                                  Roles       Learning Path                    [User: amjad] |
+----------------------------------------------------------------------------------------------------+
| Roles > DevOps Engineer > Diagnostic Results                                                        |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    DIAGNOSTIC COMPETENCY RESULTS                                                                   |
|    Target Role: DevOps Engineer (L4 Benchmark)                                                     |
|    Assessment ID: asmt-7f89b1c2 | Completed: Oct 31, 2026 | Total Questions: 18                     |
|                                                                                                    |
|    +------------------------------------------------------------------------------------------+    |
|    | READINESS AUDIT: ACTION REQUIRED                                                         |    |
|    | Observed Level meets baseline in 2 of 7 competencies. 3 Critical Gaps and 2 Moderate Gaps|    |
|    | identified. Recommended remediation path generated below.                                |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    [!] PRIORITY GAPS REQUIRING REMEDIATION                                                         |
|                                                                                                    |
|    1. Container Orchestration                   Observed: L2 | Target: L4   [!] CRITICAL GAP [-2]  |
|       Proficiency: [■][■][.][.][ ]  (L1-L2 Observed, L3-L4 Gap Deficit, L5 Unattained)             |
|       Rationale: Candidate demonstrated basic Docker syntax familiarity but failed scenario        |
|       evaluations on pod eviction lifecycles, rolling update ingress routing, and resource quotas. |
|       ----------------------------------------------------------------------------------------     |
|    2. Infrastructure as Code (IaC)              Observed: L2 | Target: L4   [!] CRITICAL GAP [-2]  |
|       Proficiency: [■][■][.][.][ ]  (L1-L2 Observed, L3-L4 Gap Deficit, L5 Unattained)             |
|       Rationale: Incorrectly diagnosed Terraform remote state locking mechanisms and state file   |
|       corruption recovery in team workflows. L4 expects modular architecture & drift management.   |
|       ----------------------------------------------------------------------------------------     |
|    3. Continuous Integration & Deployment (CI/CD) Observed: L2 | Target: L4   [!] CRITICAL GAP [-2]  |
|       Proficiency: [■][■][.][.][ ]  (L1-L2 Observed, L3-L4 Gap Deficit, L5 Unattained)             |
|       Rationale: Struggles with pipeline artifact caching, ephemeral test environments, and        |
|       canary rollout gate automation.                                                              |
|                                                                                                    |
|    [-] MODERATE GAPS                                                                               |
|                                                                                                    |
|    4. Cloud Architecture & Networking           Observed: L3 | Target: L4   [-] MODERATE GAP [-1]  |
|       Proficiency: [■][■][■][.][ ]  (L1-L3 Observed, L4 Gap Deficit, L5 Unattained)                 |
|       Rationale: Solid VPC peering and CIDR configuration; missed cross-region transit gateway    |
|       failover scenario under high latency.                                                        |
|       ----------------------------------------------------------------------------------------     |
|    5. Observability & Telemetry                 Observed: L3 | Target: L4   [-] MODERATE GAP [-1]  |
|       Proficiency: [■][■][■][.][ ]  (L1-L3 Observed, L4 Gap Deficit, L5 Unattained)                 |
|       Rationale: Confident with Prometheus scrape configs; missed PromQL histogram quantile rate   |
|       calculation for SLO alerting.                                                                |
|                                                                                                    |
|    [o] COMPETENCIES MEETING BENCHMARK                                                              |
|                                                                                                    |
|    6. Linux & Shell Scripting                   Observed: L4 | Target: L4   [o] ROLE READY   [ 0]  |
|       Proficiency: [■][■][■][■][ ]  (L1-L4 Observed & Required)                                    |
|       Rationale: Accurately resolved eBPF trace analysis, systemd service isolation, and IPC leaks.|
|       ----------------------------------------------------------------------------------------     |
|    7. Security & Secret Management              Observed: L3 | Target: L3   [o] ROLE READY   [ 0]  |
|       Proficiency: [■][■][■][ ][ ]  (L1-L3 Observed & Required)                                    |
|       Rationale: Properly implemented Vault dynamic secret leases and RBAC service account bounds. |
|                                                                                                    |
|    --------------------------------------------------------------------------------------------    |
|    [ View Personalized Learning Path -> ]        [ Retake Assessment ]        [ Explore Other Roles] |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

### 6.4 Mobile Wireframe Layout (390px)

```text
+---------------------------------------+
| SkillGap                          [=] |
+---------------------------------------+
| Roles > DevOps > Results              |
+---------------------------------------+
| DIAGNOSTIC RESULTS                    |
| DevOps Engineer (L4 Benchmark)        |
| Oct 31, 2026 | 18 Questions           |
|                                       |
| STATUS: ACTION REQUIRED               |
| 3 Critical Gaps | 2 Moderate Gaps     |
| 2 Role Ready Competencies             |
| ------------------------------------- |
|                                       |
| CRITICAL GAPS                         |
|                                       |
| 1. Container Orchestration            |
|    Observed: L2 | Target: L4          |
|    Stepper: [■][■][.][.][ ]           |
|    Delta:   [-2 Levels]               |
|    Status:  [!] CRITICAL GAP          |
|    Rationale: Missed pod lifecycle and|
|    rolling update ingress routing.    |
| ------------------------------------- |
| 2. Infrastructure as Code             |
|    Observed: L2 | Target: L4          |
|    Stepper: [■][■][.][.][ ]           |
|    Delta:   [-2 Levels]               |
|    Status:  [!] CRITICAL GAP          |
|    Rationale: State lock and drift    |
|    management errors.                 |
| ------------------------------------- |
| 3. CI/CD Pipelines                    |
|    Observed: L2 | Target: L4          |
|    Stepper: [■][■][.][.][ ]           |
|    Delta:   [-2 Levels]               |
|    Status:  [!] CRITICAL GAP          |
| ------------------------------------- |
|                                       |
| MODERATE GAPS                         |
| 4. Cloud Networking (L3 vs L4)        |
|    Stepper: [■][■][■][.][ ] [-1 Level]|
|    Status:  [-] MODERATE GAP          |
| 5. Observability (L3 vs L4)           |
|    Stepper: [■][■][■][.][ ] [-1 Level]|
|    Status:  [-] MODERATE GAP          |
| ------------------------------------- |
|                                       |
| ROLE READY                            |
| 6. Linux & Shell (L4 vs L4)           |
|    Stepper: [■][■][■][■][ ] [0 Levels]|
|    Status:  [o] ROLE READY            |
| 7. Security & Secrets (L3 vs L3)      |
|    Stepper: [■][■][■][ ][ ] [0 Levels]|
|    Status:  [o] ROLE READY            |
|                                       |
| +-----------------------------------+ |
| | [ View Learning Path -> ]         | |
| +-----------------------------------+ |
| [ Retake Assessment ]                 |
+---------------------------------------+
```

---

## 7. Reassessment Guidance Modal

Triggered when candidate clicks `[ Retake Assessment ]` on the Diagnostic Results view:

```text
+-----------------------------------------------------------------------------------------+
|                                RETAKE DIAGNOSTIC ASSESSMENT                             |
|                                                                                         |
|    Target Role: DevOps Engineer                                                         |
|                                                                                         |
|    PEDAGOGICAL RECOMMENDATION                                                           |
|    We recommend engaging with your recommended learning path milestones before          |
|    retaking this assessment. Targeted study significantly improves diagnostic outcomes. |
|                                                                                         |
|    SESSION POLICIES                                                                     |
|    - A new assessment session will be initialized immediately.                          |
|    - Your previous diagnostic results remain archived and preserved in audit history.   |
|    - Where possible, alternative scenario questions will be drawn from the bank.        |
|                                                                                         |
|    [ Start Fresh Assessment Session -> ]              [ Return to Learning Path ]       |
+-----------------------------------------------------------------------------------------+
```

---

## 8. Screen 5: Personalized Learning Path & Progress (`/learning-path`)

### 8.1 Screen Specifications
- **Purpose:** Translate diagnostic deficits into a structured, prerequisite-ordered curriculum where foundational dependencies are resolved prior to advanced topics, with resource access and milestone completion tracking.
- **Access Tier:** Authenticated Candidate (`ROLE_LEARNER`).
- **Shell Mode:** Mode B (Candidate Shell).
- **Entry Points:** Diagnostic results view (`/assessments/:id/results`) or global navigation link (`Learning Path`).
- **Exit Points:** Outbound links to external learning materials (new browser tab); return to results; initiate reassessment.

### 8.2 Content Hierarchy & Zoning
1. **Header & Progress Zone:**
   - Role context: `Remediation Path for DevOps Engineer (L4)`.
   - Completion progress bar: `2 of 6 Milestones Completed (33%)`.
   - Provenance telemetry badge: `[ Recommendation Source: ML Engine | Provenance: DAG Verified ]`.
2. **Pedagogical Prerequisite Banner:** Notice explaining that curriculum modules are strictly sequenced in topological dependency order (governed by backend DAG) to prevent learning bottlenecks.
3. **Sequenced Curriculum Stages:**
   - **Stage 1: Foundational Prerequisites** (e.g., Linux Kernel IPC & Advanced Networking fundamentals).
   - **Stage 2: Core Infrastructure Automation** (e.g., Infrastructure as Code state architecture).
   - **Stage 3: Distributed Orchestration** (e.g., Kubernetes routing, scheduling, and pod lifecycle).
   - **Stage 4: Automated Delivery & Observability** (e.g., CI/CD gating and telemetry analysis).
4. **Milestone Item Anatomy:**
   - Competency name, target mastery level, and gap offset.
   - Prerequisite tag: `Prerequisite for: Container Orchestration, CI/CD`.
   - Resource listing:
     - Provider name (e.g., *Linux Foundation*, *HashiCorp Learn*, *Kubernetes Docs*).
     - Module title & external outbound link icon.
     - Difficulty tag (`BEGINNER`, `INTERMEDIATE`, `ADVANCED`).
     - Language and access classification (`FREE`, `OPEN_ACCESS`, `PAID`).
     - Action: Checkbox `[ ] Mark as Completed`.
     - Issue flag: `[ Report broken link ]`.
5. **Action Bar:** `[ Retake Assessment ]` (enabled once milestones are completed) and `[ Review Assessment Results ]`.

### 8.3 Desktop Wireframe Layout (1440px)

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap                                  Roles       Learning Path                    [User: amjad] |
+----------------------------------------------------------------------------------------------------+
| Learning Path > DevOps Engineer                                                                    |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    PERSONALIZED LEARNING CURRICULUM: DevOps Engineer                                               |
|    Curriculum Progress: [ ======>-------------------- ] 2 of 6 Milestones Completed (33%)          |
|    Metadata: [ Source: ML Engine | Graph: DAG Enforced | Last Updated: Oct 31, 2026 ]              |
|                                                                                                    |
|    [i] PREREQUISITE SEQUENCING NOTICE                                                              |
|    This curriculum is topologically sequenced using the verified competency dependency graph.     |
|    Foundational competencies must be mastered before tackling downstream architectural topics.      |
|                                                                                                    |
|    ============================================================================================    |
|    STAGE 1: FOUNDATIONAL PREREQUISITES                                                             |
|    ============================================================================================    |
|                                                                                                    |
|    [x] MILESTONE 1: Advanced Linux Networking & IPC                                                |
|        Competency: Linux & Shell Scripting | Target: L4 | Status: COMPLETED                        |
|        Prerequisite For: Infrastructure as Code, Container Orchestration                           |
|        +--------------------------------------------------------------------------------------+    |
|        | Resource: "Linux Advanced Routing & Traffic Control" (LARTC)                          |    |
|        | Provider: Linux Foundation | Tier: ADVANCED | Access: FREE | Lang: EN                 |    |
|        | [ Open Resource -> ]                                                                 |    |
|        +--------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    ============================================================================================    |
|    STAGE 2: CORE INFRASTRUCTURE AUTOMATION                                                         |
|    ============================================================================================    |
|                                                                                                    |
|    [ ] MILESTONE 2: Terraform State Architecture & Drift Recovery                                  |
|        Competency: Infrastructure as Code | Target: L4 | Deficit: -2 Levels (CRITICAL)             |
|        Prerequisite: Linux & Shell Scripting (Satisfied)                                           |
|        Prerequisite For: Continuous Integration & Deployment                                       |
|        +--------------------------------------------------------------------------------------+    |
|        | Resource: "Managing State in HashiCorp Terraform Enterprise"                         |    |
|        | Provider: HashiCorp Developer | Tier: INTERMEDIATE | Access: FREE | Lang: EN          |    |
|        | Link: https://developer.hashicorp.com/terraform/tutorials/state                       |    |
|        | [ Open Resource -> ]          [ Report broken link ]                                  |    |
|        +--------------------------------------------------------------------------------------+    |
|        | Resource: "Terraform in Production: Locking, Workspaces, and Zero-Downtime Migration" |    |
|        | Provider: Cloud Native Academy | Tier: ADVANCED | Access: OPEN_ACCESS | Lang: EN      |    |
|        | [ Open Resource -> ]          [ Report broken link ]                                  |    |
|        +--------------------------------------------------------------------------------------+    |
|        [ Mark Milestone Complete ]                                                                 |
|                                                                                                    |
|    ============================================================================================    |
|    STAGE 3: CONTAINER ORCHESTRATION & RESILIENCE                                                   |
|    ============================================================================================    |
|                                                                                                    |
|    [ ] MILESTONE 3: Kubernetes Zero-Downtime Deployment & Traffic Management                       |
|        Competency: Container Orchestration | Target: L4 | Deficit: -2 Levels (CRITICAL)            |
|        Prerequisite: Infrastructure as Code (Pending Milestone 2)                                 |
|        +--------------------------------------------------------------------------------------+    |
|        | Resource: "Kubernetes Production Patterns: Pod Graceful Termination & PreStop Hooks"  |    |
|        | Provider: CNCF Official Docs | Tier: ADVANCED | Access: FREE | Lang: EN               |    |
|        | [ Open Resource -> ]          [ Report broken link ]                                  |    |
|        +--------------------------------------------------------------------------------------+    |
|        [ Mark Milestone Complete ]                                                                 |
|                                                                                                    |
|    --------------------------------------------------------------------------------------------    |
|    [ Retake Assessment (Unlocked upon completion) ]               [ Review Assessment Results ]    |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

### 8.4 Mobile Wireframe Layout (390px)

```text
+---------------------------------------+
| SkillGap                          [=] |
+---------------------------------------+
| Learning Path > DevOps Engineer       |
+---------------------------------------+
| LEARNING PATH                         |
| Progress: 2 of 6 Milestones (33%)     |
| [ ======>-------------------- ]       |
| Source: [ML Engine] [DAG Verified]    |
| ------------------------------------- |
|                                       |
| STAGE 1: FOUNDATIONS                  |
|                                       |
| [X] 1. Linux Advanced Networking      |
|     Status: COMPLETED                 |
|     Provider: Linux Foundation (Free) |
| ------------------------------------- |
|                                       |
| STAGE 2: INFRASTRUCTURE AS CODE       |
|                                       |
| [ ] 2. Terraform State Architecture   |
|     Target: L4 | Gap: -2 Levels       |
|     Requires: Linux (Satisfied)       |
|     Resources:                        |
|     * "Managing State in Terraform"   |
|       Provider: HashiCorp (Free)      |
|       [ Open Link -> ] [Report]       |
|     * "Production State Recovery"     |
|       Provider: Cloud Academy         |
|       [ Open Link -> ] [Report]       |
|     +-------------------------------+ |
|     | [ Mark as Complete ]          | |
|     +-------------------------------+ |
| ------------------------------------- |
|                                       |
| STAGE 3: CONTAINER ORCHESTRATION      |
|                                       |
| [ ] 3. Kubernetes Ingress & PreStop   |
|     Target: L4 | Gap: -2 Levels       |
|     Requires: Milestone 2 Pending     |
|     Provider: CNCF Docs               |
|     [ Open Link -> ]                  |
| ------------------------------------- |
|                                       |
| [ Review Assessment Results ]         |
+---------------------------------------+
```
