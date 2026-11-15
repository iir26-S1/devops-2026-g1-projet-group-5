# SkillGap MVP User Journeys

<!-- intent:journey 1 -->

## 1. Executive Summary & Journey Scope

This document specifies the user journeys for the initial SkillGap MVP release. In accordance with the approved product discovery report ([product-discovery-report.md](file:///home/yassineamjad/skillgap/docs/specifications/product-discovery-report.md)) and product strategy ([product-strategy.md](file:///home/yassineamjad/skillgap/docs/strategy/product-strategy.md)), the user experience is designed around two explicit user groups:

1. **Learners and Candidates:** Primary end-users who benchmark technical capabilities against industry role expectations, diagnose specific competency deficits, and follow prerequisite-ordered remediation curricula.
2. **Platform Administrators:** Pedagogical and curriculum administrators who manage job taxonomies, curate scenario-based question banks, and maintain role competency baselines.

### Scope Boundaries and Stakeholder Delineation
- **Internal MLOps and DevOps Operators:** Excluded from application UI journeys. Their responsibilities center on infrastructure reliability, CI/CD pipelines, container orchestration ([compose.yaml](file:///home/yassineamjad/skillgap/compose.yaml)), MLflow tracking, and telemetry suites.
- **Technical Recruiters:** Excluded from the MVP scope. Employer-facing candidate directories, public credential sharing, and recruiter call-to-actions are removed from the approved MVP homepage scope.
- **Administrative Interface Scope Governance:**
  - Role and competency management (US-03, US-04) and question bank curation (US-05) are committed P0 administrative capabilities.
  - The competency dependency graph remains a required backend capability (canonical source of truth, DAG validation, and cycle detection). For the MVP, dependency relationships are maintained directly through backend configuration and seed fixtures. A dedicated Angular dependency management interface (`/admin/competencies`) is deferred to P1.
  - Fixed-role user access governance and administrative audit history (US-15, `/admin/users`) are approved P1 capabilities.
  - Dynamic role creation and permission matrices remain outside US-15 scope.

### Note on Application Routing
The current Angular router implements the landing, authentication, dashboard, profession catalog/detail, and framework administration routes. Assessment and learning-path routes referenced below remain proposed MVP destinations.

### Core Experience Invariants
- **No Countdown Timer:** Assessments are untimed to eliminate artificial cognitive anxiety and support deliberate architectural analysis.
- **Autosave State Transparency:** Explicit differentiation between client-side pending changes and server-confirmed persistence (`Saving`, `Saved`, `Save failed`). Cross-device and session recovery relies strictly on server-persisted answers.
- **Session Inactivity Expiration (30 Days):** Unsubmitted active or paused assessment sessions expire after 30 days of inactivity. The system provides advance expiration notice, never silently deletes server-confirmed answers, and provides a clear restart path. This is an initial operational policy subject to pilot review.
- **Reassessment Flexibility:** No mandatory cooldown in the MVP. Candidates may retake completed assessments; the platform preserves historical assessment results, recommends completing learning activities before retaking, and prefers alternative questions when supported by the question bank.
- **Dynamic Question Budget:** Two baseline questions per configured competency with adaptive follow-ups allocated up to an absolute session ceiling of 24 questions.
- **Adaptive Allocation Logic:** Follow-up questions prioritize diagnostic uncertainty and expected information gain, rather than biasing coverage based on dependency graphs.
- **Prerequisite-Governed Remediation:** The competency dependency graph primarily organizes learning recommendations, ensuring foundational competencies precede advanced topics.
- **Observable ML Fallback:** Recommendation serving includes a deterministic business-rule fallback returning a successful HTTP 200 response with transparent provenance metadata (`recommendationSource`, `modelStatus`).

---

## 2. Candidate Journey

### Flow Overview

```mermaid
flowchart TD
    Discovery["1. Discovery & Value Understanding\n(Proposed: /)"] --> Auth["2. Registration & Authentication\n(Proposed: /register, /login)"]
    Auth --> RoleSelect["3. Target Role Selection\n(Existing: /jobs)"]
    RoleSelect --> PreFlight["4. Assessment Pre-Flight Briefing\n(Proposed: /assessments/intro)"]
    PreFlight --> Assessment["5. Scenario QCM Assessment\n(Untimed, Autosaved Workspace)"]
    Assessment --> BranchDecision{"Adaptive Follow-up\nTriggered?"}
    BranchDecision -- "Diagnostic Uncertainty" --> AdaptiveQs["Adaptive Follow-ups\n(Within 24 Q Max Budget)"]
    BranchDecision -- "Sufficient Information" --> Submit["6. Assessment Submission"]
    AdaptiveQs --> Submit
    Assessment -. "Session Interrupted / Paused" .-> PauseResume["Interruption & Resumption\n(Restores from Last Confirmed State)"]
    PauseResume -. "User Returns (Within 30 Days)" .-> Assessment
    PauseResume -. "Inactivity > 30 Days" .-> SessionExpired["Advance Warning & Restart Path\n(Server Answers Preserved)"]
    SessionExpired -. "Start Fresh" .-> RoleSelect
    Submit --> DiagnosticReport["7. Competency Delta Diagnostic\n(Proposed: /assessments/:id/results)"]
    DiagnosticReport --> RemediationPath["8. Prerequisite-Ordered Remediation\n(Proposed: /learning-path)"]
    RemediationPath --> StepTracking["9. Step Progress Tracking\n(Milestone Completion)"]
    DiagnosticReport -. "Candidate Initiates Retake" .-> Reassessment["10. Reassessment Workflow\n(No Cooldown, Preserves History)"]
    Reassessment --> Assessment
```

---

### Step-by-Step Experience

#### Step 1: Discovery & Value Understanding
- **User Goal:** Understand what SkillGap offers, evaluate whether the platform addresses their professional development needs, and explore engineering role expectations.
- **Entry Point:** Platform landing view (existing route `/`).
- **User Actions:**
  - Review platform value proposition and engineering competency focus.
  - Explore interactive role benchmark matrix to observe how competencies map to levels (L1 Novice to L5 Expert).
  - Inspect sample role expectations across different technical tracks.
  - Trigger primary call-to-action to begin assessment or authenticate.
- **System Responses:**
  - Presents role benchmarks and proficiency definitions clearly without layout delays.
  - Dynamically updates active role profiles upon user interaction.
- **Application States:**
  - *Default:* Displays primary role baseline and high-level platform introduction.
  - *Interactive:* Updates displayed competency expectations when switching between role tabs.
- **Potential Friction:** Candidate assumes the assessment will be a high-stress, timed coding quiz.
- **Mitigation:** Clear introductory copy clarifies that assessments evaluate operational judgment through untimed, practical engineering scenarios.

#### Step 2: Account Registration & Authentication
- **User Goal:** Establish a persistent user profile to retain diagnostic results, track assessment attempts, and access personalized learning recommendations.
- **Entry Point:** Header sign-in trigger or landing call-to-action (proposed routes `/register`, `/login`).
- **User Actions:**
  - Input account credentials (email, name, password) to register, or authenticate with existing credentials.
  - Submit authentication form.
- **System Responses:**
  - Validates input format inline.
  - Dispatches authentication request to backend service (`/auth/register` or `/auth/login` per verified [backend-api.yaml:L11-52](file:///home/yassineamjad/skillgap/docs/api-contracts/backend-api.yaml#L11-L52)).
  - Stores issued JWT session token securely in client storage.
  - Directs authenticated candidates to the target profession catalog.
- **Application States:**
  - *Loading:* Disables submission triggers and indicates ongoing authentication.
  - *Error:* Displays standard problem details directly adjacent to input fields upon validation or credential failure.
  - *Success:* Transitions immediately to role selection.

#### Step 3: Target Role Selection & Competency Inspection
- **User Goal:** Choose the engineering role they wish to benchmark against and inspect the required competencies.
- **Entry Point:** Role selection view (existing route `/jobs`).
- **User Actions:**
  - Browse available standardized role profiles (e.g., DevOps Engineer, Full-Stack Developer, Cloud Solutions Architect, MLOps Engineer).
  - Inspect the specific competencies and expected target levels configured for the role.
  - Select the target profession and confirm replacement when another target is already stored.
- **System Responses:**
  - Retrieves active role taxonomies through `GET /jobs` and `GET /jobs/{id}`.
  - Persists the learner's selected target through `PUT /users/me/target-job`.
  - Updates the authenticated profile and routes the candidate to the dashboard.
- **Application States:**
  - *Empty:* In the event no role taxonomies are returned, displays an administrative contact notice.
  - *Loaded:* Displays role summaries and links to detailed competency expectations.

#### Step 4: Assessment Instructions & Pre-Flight Briefing
- **User Goal:** Review session expectations, format guidelines, and operational mechanics prior to starting questions.
- **Entry Point:** Pre-flight briefing view (proposed route `/assessments/intro`).
- **User Actions:**
  - Read session operational parameters:
    - Baseline question volume: two questions per configured competency for the role (e.g., 14 questions for 7 competencies; 16 questions for 8 competencies).
    - Adaptive follow-up policy: additional questions may be administered to clarify diagnostic uncertainty, up to an absolute session maximum of 24 questions.
    - Untimed format: no countdown clock; candidates may deliberate on architectural and operational decisions.
    - Autosave mechanics: responses are automatically saved upon selection, with status indicators reflecting server persistence.
    - Session resumption and expiration: progress can be safely resumed across devices; unsubmitted sessions remain active for 30 days before expiration.
  - Click confirmation trigger to begin assessment.
- **System Responses:**
  - Loads initial question set for the session.
  - Opens active assessment workspace.

#### Step 5: Scenario-Based QCM Assessment Execution
- **User Goal:** Demonstrate practical engineering judgment and problem-solving across scenario-based technical questions.
- **Entry Point:** Active assessment workspace (proposed route `/assessments/:id`).
- **User Actions:**
  - Read realistic technical problem scenarios (e.g., diagnosing container build cache invalidation, evaluating Kubernetes service routing failures, resolving database lock contention).
  - Review four distinct solution options representing realistic technical alternatives.
  - Select an option via pointer or keyboard input.
  - Observe autosave status transition.
  - Advance to the next question.
- **Autosave & Persistence Lifecycle:**
  - `Saving`: Option selection immediately triggers background asynchronous transmission to the server. The UI indicates an ongoing save.
  - `Saved`: Server successfully confirms answer persistence with an updated timestamp. The UI confirms server-confirmed persistence.
  - `Save failed`: If server communication fails (e.g., network timeout), the UI explicitly alerts the user that changes are pending locally and have not yet been confirmed by the server. Background retries continue automatically until confirmed or connection is re-established.
- **Adaptive Question Allocation:**
  - As baseline questions are answered, the adaptive engine evaluates response patterns.
  - Allocation is driven primarily by **diagnostic uncertainty and expected information gain** (such as contradictory baseline answers or performance near a proficiency boundary).
  - Potential gap severity is considered only where supported by approved scoring indications.
  - The competency dependency graph does **not** bias assessment coverage; it is reserved for ordering learning recommendations.
  - Under no circumstances does the session exceed the 24-question maximum ceiling.
  - Exact psychometric parameters remain subject to empirical pilot validation.
- **Session Resumption & Expiration Handling:**
  - Candidates may pause their session explicitly via a "Pause & Exit" action.
  - If a candidate exits without an explicit pause action (e.g., browser crash, power loss, closing the tab), the platform does not rely on browser-close events (`beforeunload`) to persist data.
  - **Restoration Guarantee:** Resumed sessions restore strictly from the *last server-confirmed state*. Any selection that remained in a `Save failed` or unconfirmed client-side state prior to sudden closure must be re-answered.
  - **Inactivity Expiration Policy (30 Days):** Unsubmitted active or paused assessment sessions expire after 30 days of inactivity. The system provides advance expiration notice (e.g., warning banner on dashboard), never silently deletes server-confirmed answers, and offers a clear restart path if a session expires.

#### Step 6: Assessment Submission & Evaluation
- **User Goal:** Submit completed assessment responses and generate objective capability diagnostics.
- **Entry Point:** Final question in the active session.
- **User Actions:**
  - Confirm completion of all administered questions.
  - Submit assessment for final evaluation.
- **System Responses:**
  - Submits assessment answers (referencing verified endpoint `POST /assessments/{id}/submit` per [backend-api.yaml:L125-154](file:///home/yassineamjad/skillgap/docs/api-contracts/backend-api.yaml#L125-L154)).
  - Renders processing state while capability deltas and remediation paths are generated.
  - Evaluates observed proficiency level (L1–L5) for each competency against role targets.
  - Communicates with the ML recommendation service (`POST /recommend-learning-path` per verified [ml-service-api.yaml:L43-62](file:///home/yassineamjad/skillgap/docs/api-contracts/ml-service-api.yaml#L43-L62)).
  - *Recommendation Serving & Fallback Handling:*
    - If ML inference succeeds within acceptable latency limits: Returns personalized curriculum with `recommendationSource: ML_MODEL`.
    - If ML inference is unavailable, times out, or encounters degradation: Executes deterministic business-rule fallback, returning an HTTP 200 response with `recommendationSource: RULE_ENGINE` and `modelStatus: DEGRADED`.
  - Transitions user directly to diagnostic results view.

#### Step 7: Competency Delta Diagnostic & Results Review
- **User Goal:** Review observed capability levels, understand specific competency deficits relative to target role expectations, and identify priority remediation areas.
- **Entry Point:** Diagnostic results view (proposed route `/assessments/:id/results`).
- **User Actions:**
  - Review overall capability summary.
  - Inspect granular competency breakdown:
    - Observed mastery level (L1 Novice to L5 Expert) versus role target level.
    - Explicit gap severity categorization:
      - `CRITICAL`: Observed level $\ge 2$ levels below target expectation.
      - `MODERATE`: Observed level $= 1$ level below target expectation.
      - `ROLE READY` / `PROFICIENT`: Observed level meets or exceeds target expectation.
  - Review diagnostic rationale explaining observed levels.
  - Proceed to personalized remediation roadmap or choose to reassess.
- **System Responses:**
  - Displays computed delta matrix and gap classifications clearly, ensuring information hierarchy highlights critical deficits before moderate gaps.

#### Step 8: Prerequisite-Ordered Remediation & Learning Progress
- **User Goal:** Access a sequenced learning path that resolves competency gaps in proper pedagogical order and track progress toward role readiness.
- **Entry Point:** Learning path view (proposed route `/learning-path`).
- **User Actions:**
  - Inspect recommended curriculum structured according to the backend competency dependency graph: foundational prerequisites precede dependent advanced topics.
  - Review learning resource details for each milestone: provider, topic, difficulty level (`BEGINNER`, `INTERMEDIATE`, `ADVANCED`), language, and access information (`FREE`, `OPEN_ACCESS`, `PAID`).
  - Access external learning resources via outbound links.
  - Mark completed modules to record learning progress.
- **System Responses:**
  - Displays recommendation provenance transparently (`recommendationSource` and `modelStatus` metadata).
  - *Broken Link Handling:* If an external learning resource link is reported broken or inaccessible, the platform flags the resource for administrative review. A broken link does **not** automatically count as a completed learning activity; the candidate must engage with verified alternative content or continue with adjacent modules.
  - When steps are marked complete, updates overall progress indicator and unlocks subsequent dependent curriculum milestones.
- **Application States:**
  - *Active:* Structured view displaying active learning milestones, prerequisite sequencing, and completion status.

#### Step 9: Reassessment Workflow
- **User Goal:** Retake an assessment to measure capability advancement following learning activities.
- **Entry Point:** Reassessment trigger on diagnostic results view or role dashboard.
- **Operational Policy:**
  - **No Mandatory Cooldown:** Candidates may retake completed assessments at any time.
  - **Pedagogical Recommendation:** The system displays a constructive recommendation encouraging the candidate to complete recommended learning milestones prior to re-testing to maximize capability gain.
  - **Historical Preservation:** All prior assessment attempts, proficiency scores, and deltas are permanently preserved in the candidate's history.
  - **Item Variation:** The assessment engine prioritizes alternative scenario questions from the question bank for the role's competencies where question bank inventory supports them, minimizing immediate item recall bias.

---

## 3. Platform Administrator Journey

### Flow Overview

```mermaid
flowchart TD
    AdminLogin["1. Administrator Authentication\n(Proposed: /login - ROLE_ADMIN)"] --> AdminWorkspace["2. Administrative Management Hub"]
    AdminWorkspace --> RoleManagement["3. Role & Competency Administration\n(US-03, US-04: Targets & Baselines)"]
    AdminWorkspace --> QuestionManagement["4. Question Bank Curation\n(US-05: Authoring & Rationale)"]
    AdminWorkspace --> AccessGovernance["5. Users & Access Governance\n(US-15: Fixed Roles & Audit History)"]
    AdminWorkspace -. "Maintained via Backend Config & Seed Fixtures\n(DAG Validation & Cycle Detection Active; UI Deferred to P1)" .-> DependencyBackend["Competency Dependency Graph\n(Canonical Backend Source of Truth)"]
```

---

### Step-by-Step Experience

#### Step 1: Administrative Authentication & Access Control
- **User Goal:** Authenticate securely to access protected administrative management functions.
- **Entry Point:** Administrative authentication view (proposed route `/login`).
- **User Actions:**
  - Submit administrative credentials.
- **System Responses:**
  - Verifies credentials and evaluates administrative authority (`ROLE_ADMIN`).
  - Grants access to administrative views.
  - Enforces route protection on the frontend and backend authorization (`@PreAuthorize("hasRole('ADMIN')")`).
- **Application States:**
  - *Unauthorized:* Non-administrative users attempting access receive standard HTTP 403 Forbidden problem details and are redirected away from administrative areas.

#### Step 2: Role Framework & Competency Expectation Administration (US-03, US-04)
- **User Goal:** Define standardized engineering role profiles and calibrate required L1–L5 competency expectations.
- **Entry Point:** Administrative role management view (proposed route `/admin/roles`).
- **User Actions:**
  - View existing role profiles (e.g., DevOps, Full-Stack, Cloud Architect, MLOps).
  - Create new role profiles or edit existing profiles.
  - Define role descriptions and assign required competencies.
  - Calibrate required proficiency targets (L1 Novice to L5 Expert) for each competency.
  - Save role configuration.
- **System Responses:**
  - Validates that target proficiency levels are valid integers within the 1–5 range.
  - Persists updated role benchmarks in the canonical database.
  - Updates active role taxonomy available to candidates.

#### Step 3: Question Bank Curation (US-05)
- **User Goal:** Author, review, and maintain scenario-based QCM assessment items.
- **Entry Point:** Administrative question bank view (proposed route `/admin/questions`).
- **User Actions:**
  - Filter question repository by target competency and difficulty tier.
  - Create a new question item:
    - Input practical scenario prompt describing an engineering context or incident.
    - Provide optional code or configuration context snippet.
    - Input four distinct answer choices.
    - Designate exactly one choice as the verified correct answer.
    - Provide an explanatory rationale explaining why the correct choice is valid and why alternatives are flawed.
    - Tag question for baseline evaluation or adaptive follow-up use.
  - Save question item.
- **System Responses:**
  - Enforces question authoring integrity: validates that scenario text, four options, exactly one correct answer, and an explanation are present.
  - Persists question in canonical database.

#### Step 4: User Access Governance (US-15)
- **User Goal:** Assign the fixed `LEARNER` and `ADMIN` roles to other accounts and review a durable record of role changes.
- **Entry Point:** Users and access view (`/admin/users`).
- **User Actions:**
  - Search and filter user accounts by name, email, and role.
  - Review the current role without exposing credentials or password hashes.
  - Confirm a role replacement for another user.
  - Review immutable, human-readable role-change audit history ordered newest first.
- **System Responses:**
  - Rejects unauthenticated requests and non-administrator access.
  - Rejects self-role changes before any mutation.
  - Atomically persists each effective role change with administrator and target IDs, their name/email snapshots, previous role, new role, and timestamp.
  - Invalidates the target account's existing sessions after an effective role change.
- **Application States:**
  - *Loading:* Flat table skeletons preserve the user and audit ledger structure.
  - *Empty:* A clear no-results state distinguishes an empty directory from active filters.
  - *Success:* The updated role appears with `Role updated. Existing sessions for this user have been invalidated.` and a refreshed, human-readable audit row.
  - *Conflict:* Concurrent updates return HTTP 409 and prompt the administrator to reload.
  - *Affected User Re-entry:* The next request with a pre-change token returns HTTP 401 with `/problems/session-invalidated`; the client ends the session, redirects to sign-in, and displays `Your access permissions changed. Sign in again to continue.`

#### Step 5: Competency Dependency Maintenance (Backend Requirement; UI Deferred to P1)
- **Status:** Approved backend requirement (DAG validation & cycle detection); dedicated Angular dependency management interface (`/admin/competencies`) is **deferred to P1**.
- **MVP Operational Reality:** For the MVP, dependency relationships between competencies are defined and maintained directly through backend configuration and seed fixtures. The backend enforces Directed Acyclic Graph (DAG) validation and cycle detection as the canonical source of truth, rejecting circular dependencies to prevent prerequisite deadlocks.
- **Interface Boundary:** **No dedicated `/admin/competencies` interface is committed as an MVP screen.**

#### Step 6: Learning Resource Catalog Handling (Backend Seed Fixtures; UI Deferred to P1)
- **Status:** Pre-seeded learning resources are an approved P0 startup fixture mechanism; administrative catalog management UI (US-14) is **deferred to P1**.
- **MVP Operational Reality:** Learning resources are pre-seeded on application startup via an idempotent data loader. Seed fixtures include provider, URL, competency mapping, difficulty, language, access information, and verification date.
- **Interface Boundary:** **No dedicated `/admin/resources` interface is committed as an MVP screen.** Auditing and updating resource seed fixtures is managed via structured data fixtures by engineering and administrative personnel prior to deployment.

---

## 4. Journey States, Friction Points, and Failure Recovery

| Journey Phase | User Group | User Goal | Primary User Actions | System Response & Validation | Friction Points & Mitigations | Failure & Recovery Scenarios |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Discovery** | Candidate | Understand platform purpose and role benchmarks | Explore interactive role matrix; review competency levels. | Renders role baselines and competency descriptions dynamically. | *Friction:* Candidate fears high-stress timed quiz.<br>*Mitigation:* Clear copy highlights untimed, scenario-based format. | Network failure on initial load: displays browser offline fallback. |
| **Auth** | Candidate | Authenticate to persist progress | Submit registration or login credentials. | Validates input; issues JWT; stores session token; directs to role selection. | *Friction:* Registration fatigue.<br>*Mitigation:* Minimal required fields; immediate inline format validation. | Existing email: returns standard conflict error; prompts user to sign in. |
| **Role Select** | Candidate | Select target role to benchmark | Browse role profiles; inspect competencies; initiate assessment. | Fetches roles; initializes assessment draft session; routes to pre-flight. | *Friction:* Uncertainty over which role fits.<br>*Mitigation:* Detailed breakdown of competencies per role. | Empty taxonomy: displays clear administrative contact state. |
| **Pre-Flight** | Candidate | Understand assessment format and rules | Read session briefing; confirm readiness. | Outlines 2 baseline Qs/competency, 24 Q max cap, untimed format, autosave, and pause/resume. | *Friction:* Surprised by variable question counts.<br>*Mitigation:* Explicitly explains adaptive allocation up to 24 max cap. | Stale session: if session was already completed, routes to existing results. |
| **Assessment** | Candidate | Demonstrate practical engineering judgment | Read scenarios; select options; advance through questions. | Autosaves selection; displays `Saving`/`Saved` status; queues adaptive follow-ups if uncertain. | *Friction:* Cognitive fatigue.<br>*Mitigation:* Untimed format; pause/resume supported; maximum 24 questions. | Network loss: selection marked `Save failed`; cached locally; retries on reconnection; restores from last server-confirmed state. |
| **Pause/Resume** | Candidate | Pause session and resume later | Click "Pause & Exit" or close browser; return later. | Session preserved in server state; on re-login, prominent banner prompts resumption. | *Friction:* Fear of lost answers or expiration.<br>*Mitigation:* Explicit `Saved` indicators; restoration from server-confirmed state; 30-day inactivity policy with advance notice. | Browser crash: unconfirmed client state is lost; session resumes cleanly from last server-confirmed answer. Inactivity > 30 days: server answers preserved; clear restart path offered. |
| **Submission** | Candidate | Submit assessment and generate evaluation | Confirm completion; submit answers. | Calculates L1-L5 deltas; requests ML recommendations; triggers fallback if degraded. | *Friction:* Anxiety during processing.<br>*Mitigation:* Clear, reassurance-oriented loading state. | ML service timeout: backend executes deterministic fallback; returns HTTP 200 with metadata. |
| **Diagnostics** | Candidate | Inspect competency levels and gaps | Review observed vs. target levels and gap severity. | Displays gap matrix (`CRITICAL`, `MODERATE`, `ROLE READY`) and diagnostic rationale. | *Friction:* Discouraged by critical gaps.<br>*Mitigation:* Gaps framed constructively as targeted learning milestones. | Incomplete assessment: prompts candidate to complete missing questions. |
| **Remediation** | Candidate | Follow sequenced learning curriculum | Review ordered modules; access resources; mark steps complete. | Enforces DAG order (prerequisites first); tracks step completion; updates progress. | *Friction:* Broken external resource links.<br>*Mitigation:* Candidate reports broken link; broken link does **not** count as completed; alternative modules available. | External site down: candidate continues with other active modules in path. |
| **Reassessment** | Candidate | Retake assessment after learning | Trigger retake from results or dashboard. | Preserves historical results; recommends completing learning steps; administers assessment preferring alternative items. | *Friction:* Immediate re-test recall bias.<br>*Mitigation:* Recommends completing learning milestones; selects alternative question bank items where available. | High question reuse: if question bank inventory is low, re-uses vetted items with notification. |
| **Admin Auth** | Administrator | Access administrative functions | Submit administrative credentials. | Verifies `ROLE_ADMIN`; directs to admin workspace; sets route guards. | *Friction:* Unauthorized access confusion.<br>*Mitigation:* Clear separation of candidate and admin paths. | Non-admin user: returns HTTP 403 Forbidden; redirects to candidate home. |
| **Role Admin** | Administrator | Maintain role competency baselines | Edit role targets (L1-L5) and competency assignments. | Validates 1-5 integer range; persists updates in database. | *Friction:* Accidental misconfiguration.<br>*Mitigation:* Validation blocks out-of-range proficiency values. | Network drop on save: form retains inputs; displays clear retry notification. |
| **Question Admin**| Administrator | Curate scenario question items | Author scenario, options, correct answer, and rationale. | Validates 4 options, 1 correct choice, non-empty scenario and explanation. | *Friction:* Incomplete authoring.<br>*Mitigation:* Form blocks submission until all 4 options and correct answer are set. | Incomplete item: highlights missing fields directly on form. |
| **Access Governance** | Administrator | Govern fixed user roles and monitor changes | Search accounts, confirm a role replacement, and review human-readable audit history. | Rejects self-changes and learner access; atomically persists the role and identity-snapshot audit entry; invalidates stale sessions. | *Friction:* Risk of accidental privilege changes.<br>*Mitigation:* Explicit old/new-role confirmation, session-impact warning, and disabled self-action. | Concurrent change: returns HTTP 409 and reloads current account state. Affected user's stale session: signs out and explains that permissions changed. |
| **DAG Backend** | Administrator | Maintain prerequisite relationships | Defined via backend configuration and seed fixtures in MVP. | Backend validates DAG acyclicity; rejects circular dependencies; dedicated UI deferred to P1. | *Friction:* Configuration complexity.<br>*Mitigation:* Pre-commit test suites validate seed DAG acyclicity. | Seed cycle detected: application startup loader fails fast with detailed cycle trace. |

---

## 5. Dynamic Question Budget & Adaptive Allocation Model

The assessment session operates on a calibrated question budget scaled dynamically to the number of configured competencies for the target role:

### Question Budget Formula
- **Baseline Questions:** Exactly two baseline questions per configured competency:
  $$\text{Baseline Questions} = 2 \times C$$
  *(where $C$ is the number of competencies configured for the target role)*.
- **Adaptive Capacity:** Remaining session capacity up to the approved session ceiling:
  $$\text{Adaptive Capacity} = 24 - (2 \times C)$$
- **Session Hard Cap:** An absolute ceiling of **24 questions maximum** per assessment session.

### Illustrative Allocations
- **Role with 7 Competencies:**
  - 14 baseline questions ($2 \times 7$).
  - Up to 10 adaptive follow-up questions allocated as needed.
  - Maximum session length: 24 questions.
- **Role with 8 Competencies:**
  - 16 baseline questions ($2 \times 8$).
  - Up to 8 adaptive follow-up questions allocated as needed.
  - Maximum session length: 24 questions.

```
[Target Role Configured with C Competencies]
                    │
                    ▼
[Phase 1: Baseline Administration (Mandatory)]
- Exactly 2 questions per competency (Total = 2 * C questions)
                    │
                    ▼
[Interim Performance Evaluation]
- Evaluate baseline responses across all C competencies
                    │
                    ├───────────────────────────────────────────┐
                    │                                           │
                    ▼                                           ▼
[High Diagnostic Certainty]                    [Diagnostic Uncertainty Detected]
- Consistent high mastery                      - Contradictory baseline answers
- OR consistent low baseline                   - Performance near proficiency boundary
- No adaptive follow-ups needed                - Potential critical gap ambiguity
                    │                                           │
                    │                                           ▼
                    │                         [Phase 2: Adaptive Allocation]
                    │                         - Follow-up Qs allocated from capacity (24 - 2*C)
                    │                         - Prioritized by expected information gain
                    │                                           │
                    └─────────────────────┬─────────────────────┘
                                          │
                                          ▼
                      [Session Hard Cap: Maximum 24 Questions]
                                          │
                                          ▼
                             [Submission & Delta Analysis]
```

### Adaptive Follow-Up Allocation Principles
When multiple competencies warrant further diagnostic evaluation, the adaptive engine allocates available question capacity based on:

1. **Diagnostic Uncertainty & Expected Information Gain:** Competencies with contradictory baseline responses (e.g., answering a complex scenario correctly while missing a fundamental scenario) or performance directly on the boundary between two proficiency tiers are prioritized.
2. **Potential Gap Severity Consideration:** Where supported by scoring indications, competencies showing potential for a critical gap ($\ge 2$ levels below target role expectations) are prioritized over moderate gaps to ensure high-impact deficits are clearly identified.
3. **Decoupling from Dependency Graph:** The competency dependency graph primarily organizes learning path remediation, **not** assessment question allocation. Assessment allocation focuses strictly on measuring capability accurately across all configured competencies without coverage bias.
4. **Enforcement of Session Ceiling:** The session terminates deterministically once the 24-question cap is reached, regardless of remaining borderline competencies.
5. **Pilot Assumption Status:** Question counts, scoring thresholds, and adaptive allocation parameters are initial pilot assumptions requiring empirical calibration during cohort trials. Exact psychometric algorithms remain subject to validation.

---

## 6. Cross-Journey Analysis & System Touchpoints

### Shared Workflows and Common Infrastructure
- **Unified Authentication Pipeline:** Both candidates and administrators authenticate through the same entry mechanism. JWT claims (`ROLE_LEARNER` vs. `ROLE_ADMIN`) govern route access, application shell navigation, and backend endpoint security.
- **Shared Taxonomy Models:** Role definitions, competency benchmarks, and L1–L5 proficiency criteria curated by administrators directly drive candidate assessment question selection, delta diagnostic evaluations, and learning path structures.

### Journey Dependencies
- **Candidate Assessment relies on Administrative Question Curation:** Active assessment sessions require administrators to maintain a validated question bank with at least two baseline questions per competency.
- **Candidate Learning Path relies on Backend Dependency Graph:** The prerequisite sequencing of candidate remediation modules depends directly on the acyclic competency graph maintained in the backend via configuration and seed fixtures.

### Candidate Friction Points & Cognitive Mitigations
- **Variable Session Lengths:** Addressed through upfront pre-flight briefing copy explaining that sessions consist of baseline questions plus potential adaptive follow-ups up to a maximum of 24 questions.
- **Prerequisite Sequencing Rationale:** Addressed through pedagogical messaging in learning paths explaining why foundational competencies (e.g., Docker fundamentals) precede advanced dependent skills (e.g., Kubernetes orchestration).
- **Anxiety Over Lost Work:** Addressed through explicit autosave status indicators (`Saving`, `Saved`, `Save failed`), prominent resumption prompts on re-login, and a 30-day inactivity window with advance warning.

### Trust and Transparency Invariants
- **Recommendation Provenance:** The learning path transparently communicates recommendation source metadata (`recommendationSource: ML_MODEL` vs. `recommendationSource: RULE_ENGINE`), providing clarity without exposing technical failure details.
- **Behavioral Descriptors:** Diagnostic results link observed levels directly to concrete L1–L5 behavioral descriptions, ensuring candidates understand the practical capabilities associated with their scores.

### API Contract Alignment and Identified Requirements

To separate UX journey design from implementation assumptions, journey requirements are cross-referenced against current OpenAPI contracts:

#### 1. Verified Existing Endpoints
- User Registration: `POST /auth/register` ([backend-api.yaml:L11-32](file:///home/yassineamjad/skillgap/docs/api-contracts/backend-api.yaml#L11-L32))
- User Authentication: `POST /auth/login` ([backend-api.yaml:L33-52](file:///home/yassineamjad/skillgap/docs/api-contracts/backend-api.yaml#L33-L52))
- Current User Profile: `GET /users/me` ([backend-api.yaml:L53-68](file:///home/yassineamjad/skillgap/docs/api-contracts/backend-api.yaml#L53-L68))
- Administrative User Directory: `GET /admin/users`
- Administrative Role Replacement: `PUT /admin/users/{id}/role`
- Administrative Audit History: `GET /admin/audit-logs`
- Role Taxonomy Listing: `GET /jobs` ([backend-api.yaml:L69-82](file:///home/yassineamjad/skillgap/docs/api-contracts/backend-api.yaml#L69-L82))
- Role Competency Expectations: `GET /jobs/{id}` ([backend-api.yaml:L83-102](file:///home/yassineamjad/skillgap/docs/api-contracts/backend-api.yaml#L83-L102))
- Assessment Initialization: `POST /assessments/start` ([backend-api.yaml:L103-124](file:///home/yassineamjad/skillgap/docs/api-contracts/backend-api.yaml#L103-L124))
- Assessment Submission: `POST /assessments/{id}/submit` ([backend-api.yaml:L125-154](file:///home/yassineamjad/skillgap/docs/api-contracts/backend-api.yaml#L125-L154))
- ML Gap Prediction: `POST /predict-gaps` ([ml-service-api.yaml:L23-42](file:///home/yassineamjad/skillgap/docs/api-contracts/ml-service-api.yaml#L23-L42))
- ML Learning Path Recommendations: `POST /recommend-learning-path` ([ml-service-api.yaml:L43-62](file:///home/yassineamjad/skillgap/docs/api-contracts/ml-service-api.yaml#L43-L62))

#### 2. Identified API Contract Requirements & Gaps
The following contracts are required to support the specified user journeys but are not yet formalized in OpenAPI definitions:
- **Incremental Question Retrieval:** An endpoint to fetch question batches or individual questions for an initialized assessment session (e.g., retrieving baseline questions and dynamically retrieving queued adaptive questions).
- **Answer Autosave & Session State Persistence:** An endpoint to record intermediate answer selections asynchronously and persist session state for pause/resume without submitting the assessment.
- **Session Resumption & State Retrieval:** An endpoint to query active, in-progress assessment drafts for the authenticated user and restore server-confirmed answers.
- **Administrative Question Curation:** REST endpoints for creating, updating, and filtering scenario-based question bank items (US-05).
- **Learning Path Step Progress:** An endpoint allowing learners to record module completion milestones (US-11).

---

## 7. UX Opportunity List

The following UX opportunities are noted for exploration during upcoming wireframing and interface design phases:

1. **Pre-Flight Clarity Checklist:** A concise, distraction-free briefing view confirming session format, autosave behavior, and untimed conditions.
2. **Accessible Keyboard Navigation:** Keyboard shortcuts (`1`, `2`, `3`, `4`) for answer selection and question advancement, catering to developer productivity preferences.
3. **Discrete Autosave Telemetry:** A subtle, reassuring status indicator displaying `Saving`, `Saved`, or `Save failed` without shifting content layout.
4. **Structured Remediation Phasing:** Grouping learning path milestones into pedagogical stages (e.g., Foundational Prerequisites -> Core Deficits -> Advanced Topics) rather than an unstructured list.
5. **Session Interruption Recovery Prompt:** A prominent, non-intrusive re-entry banner guiding returning candidates directly back to their active assessment.
6. **Reassessment Learning Milestone Prompt:** A constructive reminder on reassessment dialogs highlighting uncompleted learning steps to encourage remediation before retaking.

---

## 8. Resolved Product Policies & Operational Governance

The following operational policies are formally resolved and integrated into the MVP user journeys:

1. **Competency Dependency Management Scope:**
   - The competency dependency graph remains a required backend capability with automated DAG validation and cycle detection.
   - For the MVP, dependency relationships are maintained through backend configuration and seed fixtures.
   - A dedicated Angular dependency management interface (`/admin/competencies`) is formally deferred to P1.
   - Neither `/admin/competencies` nor `/admin/resources` is represented as a committed MVP screen.

2. **Assessment Session Expiration Policy:**
   - Unsubmitted active or paused assessment sessions expire after an initial threshold of **30 days** of inactivity.
   - The system displays an advance expiration notice to the candidate prior to session timeout.
   - The platform never silently deletes server-confirmed answers.
   - Expired sessions provide a clear, one-click restart path allowing the candidate to initiate a fresh assessment session.
   - This 30-day window is an initial operational policy subject to empirical review during pilot cohort deployments.

3. **Reassessment Policy:**
   - There is no mandatory cooldown period in the MVP; candidates may retake completed assessments at their discretion.
   - The platform constructively recommends completing recommended learning path milestones prior to reassessment.
   - Historical assessment results, scores, and deltas are permanently preserved for candidate review.
   - The assessment engine prefers alternative scenario questions from the question bank for the role's competencies whenever question bank inventory supports them.
