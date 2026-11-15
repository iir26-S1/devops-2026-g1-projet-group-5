# SkillGap MVP Wireframes Overview

<!-- intent:wireframe 1 -->

## 1. Executive Summary & Wireframing Methodology

This directory contains the low-fidelity wireframes, structural zoning specifications, information hierarchies, and interaction state models for the complete SkillGap MVP. Grounded in the approved discovery report ([product-discovery-report.md](file:///home/yassineamjad/skillgap/docs/specifications/product-discovery-report.md)), product strategy ([product-strategy.md](file:///home/yassineamjad/skillgap/docs/strategy/product-strategy.md)), user journeys ([user-journeys.md](file:///home/yassineamjad/skillgap/docs/ux/user-journeys.md)), and information architecture ([information-architecture.md](file:///home/yassineamjad/skillgap/docs/ux/information-architecture.md)), these wireframes resolve structural layout, navigation flows, and technical content presentation before visual design begins.

**High-fidelity design:** [SkillGap UI Design in Figma](https://www.figma.com/design/OdYsbo7wm7Ui7jj5Mryc0y)

### Design Principles at Wireframe Fidelity
- **Structure Before Surface:** All layouts prioritize information hierarchy, scanability, and functional clarity using layout geometry, spacing, and weight. No brand fonts, color palettes, pastel badges, gradients, or decorative graphics are introduced at this stage.
- **Realistic Production Content:** All wireframes use realistic engineering artifacts (e.g., Kubernetes Deployment manifests, Dockerfile snippets, Terraform state concepts, PromQL alerts) rather than generic placeholder text or dummy lorem ipsum.
- **Focus & Cognitive Load Reduction:** Active assessment workspaces use an isolated focus mode where global navigation links are completely suppressed to maximize focus on technical problem solving.
- **Fail-Safe Persistence:** UI wireframes explicitly accommodate autosave states (`Saving`, `Saved`, `Save failed` with retry) and restore sessions strictly from the last server-confirmed state.
- **Transparent Provenance & Granular Deltas:** Results explicitly display observed versus target proficiency levels (L1–L5) and provide diagnostic rationales. Learning paths communicate topological prerequisite ordering and ML recommendation provenance.

---

## 2. Screen Inventory & Application Area Mapping

The MVP wireframes are organized into three dedicated structural documents:

| Application Area | Document Link | Covered Screens & Views | Primary User Personas |
| :--- | :--- | :--- | :--- |
| **Candidate Workspace** | [candidate-workspace.md](file:///home/yassineamjad/skillgap/docs/ux/wireframes/candidate-workspace.md) | 1. Assessment Pre-Flight Briefing (`/assessments/:id/intro`)<br>2. Active Assessment Workspace (`/assessments/:id`)<br>3. Assessment Resilience & Autosave States<br>4. Assessment Submission Transition<br>5. Competency Diagnostic Results (`/assessments/:id/results`)<br>6. Reassessment Guidance Modal<br>7. Personalized Learning Path & Progress (`/learning-path`) | Primary Learners & Candidates (`ROLE_LEARNER`) |
| **Public Experience** | [public-experience.md](file:///home/yassineamjad/skillgap/docs/ux/wireframes/public-experience.md) | 1. Public Landing View (`/`)<br>2. Role Exploration Catalog (`/jobs`)<br>3. Role Competency Detail View (`/jobs/:id`)<br>4. Authentication: Sign In (`/login`)<br>5. Authentication: Account Registration (`/register`) | Unauthenticated Visitors & Prospective Candidates |
| **Administrative Workspace** | [administrative-workspace.md](file:///home/yassineamjad/skillgap/docs/ux/wireframes/administrative-workspace.md) | 1. Administrative Gateway Hub (`/admin`)<br>2. Role Framework Administration (`/admin/roles`)<br>3. Role Competency Target Calibration (`/admin/roles/:id`)<br>4. Question Bank Curation Workspace (`/admin/questions`)<br>5. Question Item Authoring & Editing (`/admin/questions/new`, `.../:id`)<br>6. User Access Governance (`/admin/users`) | Platform Administrators (`ROLE_ADMIN`) |

---

## 3. End-to-End System Wireflow Architecture

```mermaid
flowchart TD
    subgraph PublicFlow["Public Experience"]
        Landing["Landing Page (/)"] --> RoleCatalog["Role Catalog (/jobs)"]
        Landing --> AuthLogin["Sign In (/login)"]
        Landing --> AuthRegister["Register (/register)"]
        RoleCatalog --> RoleDetail["Role Detail (/jobs/:id)"]
        RoleDetail -. "Unauthenticated: Sign In to Assess" .-> AuthLogin
    end

    subgraph CandidateFlow["Candidate Workspace (ROLE_LEARNER)"]
        RoleDetail --> "Authenticated: Start Assessment\n(POST /assessments/start)" --> PreFlight["Assessment Briefing\n(/assessments/:id/intro)"]
        PreFlight --> AssessmentFocus["Active Assessment Workspace\n(/assessments/:id)\n[Focus Mode - Autosaved]"]
        
        AssessmentFocus -. "Pause & Exit" .-> PauseModal["Pause Confirmation Modal"]
        PauseModal --> CandidateHub["Candidate Shell with Resume Banner\n(/jobs, /learning-path)"]
        CandidateHub -. "Resume Assessment" .-> AssessmentFocus

        AssessmentFocus --> SubmitTransition["Submission & ML Evaluation\nProcessing State"]
        SubmitTransition --> Results["Diagnostic Delta Results\n(/assessments/:id/results)"]
        Results --> LearningPath["Personalized Learning Path\n(/learning-path)\n[DAG Sequenced & Progress Tracking]"]
        Results -. "Retake Assessment" .-> ReassessModal["Reassessment Guidance Modal"]
        ReassessModal -. "Confirm Retake" .-> PreFlight
    end

    subgraph AdminFlow["Administrative Workspace (ROLE_ADMIN)"]
        AuthLogin --> AdminHub["Admin Gateway Hub\n(/admin)"]
        AdminHub --> RoleAdmin["Role Inventory\n(/admin/roles)"]
        RoleAdmin --> RoleCalibrate["Role Benchmark Calibration\n(/admin/roles/:id)"]
        AdminHub --> QuestionAdmin["Question Bank\n(/admin/questions)"]
        QuestionAdmin --> QuestionAuthor["Question Authoring & Edit\n(/admin/questions/new)"]
    end
```

---

## 4. Key Structural Design Decisions

### 4.1 Candidate Assessment Workspace & Focus Mode
- **Navigation Suppression:** When a candidate enters `/assessments/:id`, all global navigation links (Roles, Learning Path, Account, Footer) are completely suppressed. This prevents accidental abandonment and keeps the candidate's cognitive focus on analyzing technical scenarios.
- **Untimed Execution & Dynamic Budget:** No countdown timer or artificial stress mechanisms are present. The session budget allocates 2 baseline questions per configured competency ($2 \times C$, e.g., 14 questions for 7 competencies; 16 questions for 8 competencies) with adaptive follow-ups allocated up to an absolute session ceiling of 24 questions. The header displays structural progress (`Question 7 of ~16–24`), domain context (`Competency: Container Orchestration`), and autosave status.
- **Autosave State Telemetry:** The interface provides continuous, transparent feedback regarding server persistence (`Saving...`, `Saved at [timestamp]`, and `Save failed` with a retry trigger). Unconfirmed answers are visibly marked.
- **Restoration Guarantee & Pilot Expiration Policy:** Resumed sessions restore strictly from the last server-confirmed state. Unsubmitted sessions expire after 30 days of inactivity, with a 7-day advance warning notification (pilot policy subject to empirical review). Crucially, session expiration closes the active draft without silently deleting server-confirmed responses; formal retention and deletion periods remain a separate policy decision.

### 4.2 Diagnostic Delta Results Architecture
- **Objective Capability Over Trivia:** Scores are presented as granular observed levels (L1 Novice to L5 Expert) compared directly against the role target level.
- **Severity-Ordered Hierarchy:** Deficits are prioritized into distinct tiers:
  1. `CRITICAL GAPS`: $\ge 2$ levels below target expectation (e.g., Observed L2 vs. Target L4).
  2. `MODERATE GAPS`: $= 1$ level below target expectation (e.g., Observed L3 vs. Target L4).
  3. `ROLE READY`: Meets or exceeds target expectation.
- **Five-Level Linear Micro-Steppers & Signed Deltas:** Proficiency is displayed using a five-level linear micro-stepper (`[■][■][.][.][ ]`) clearly distinguishing observed proficiency (`[■]`), target delta deficit (`[.]`), and unattained tier (`[ ]`), paired with explicit signed numerical deltas (`[-2]`, `[-1]`, `[ 0]`).
- **Diagnostic Rationales:** Each competency row includes an explicit rationale explaining why the candidate was assigned that level based on scenario choices.

### 4.3 Prerequisite-Ordered Remediation
- **Topological DAG Ordering:** Learning path modules are strictly sequenced so that foundational prerequisites precede dependent advanced topics (e.g., Linux Kernel & Networking precedes Infrastructure as Code, which precedes Kubernetes Orchestration).
- **Recommendation Provenance:** The interface transparently displays whether curriculum recommendations originated from the ML engine (`recommendationSource: ML_MODEL`) or the deterministic rule engine fallback (`recommendationSource: RULE_ENGINE | modelStatus: DEGRADED`).
- **Milestone Progress Tracking:** Candidates can check off completed modules, dynamically recalculating role readiness progress.

### 4.4 Public vs. Authenticated Role Exploration
- **Transparent Public Browsing:** Unauthenticated visitors can view all role benchmark cards on `/jobs` and inspect the complete competency expectation matrix on `/jobs/:id`.
- **Protected Session Creation:** Clicking to initiate an assessment checks candidate authentication. Unauthenticated visitors are directed to sign in with redirect context (`/login?redirect=/jobs/:id`). Authenticated candidates dispatch `POST /assessments/start` and transition directly to the pre-flight briefing.

### 4.5 Uncluttered Administrative Hub
- **Direct Governance Portals:** The administrative landing route (`/admin`) is intentionally kept minimal and focused, providing direct links to role, question, resource, and fixed-role access governance workflows.
- **Scope Discipline:** Unsupported metrics, question bank counts, platform telemetry widgets, and candidate context switchers are omitted to maintain strict MVP alignment.

---

## 5. Scope Verification & Exclusions

In strict accordance with the approved product strategy and discovery report, the following capabilities are confirmed **excluded** from the MVP wireframes:

| Feature / Interface | Status | Architectural Rationale |
| :--- | :--- | :--- |
| **Recruiter Portal & Candidate Search** | Deferred | Post-MVP roadmap. Employer screening workflows and verified candidate directories are excluded from MVP. |
| **Competency Dependency UI (`/admin/competencies`)** | Deferred (P1) | Dependency relationships and cycle detection are enforced directly via backend configuration and seed fixtures in MVP. |
| **Learning Resource Management UI (`/admin/resources`)** | Deferred (P1) | Learning resources are pre-seeded via idempotent startup loaders in the backend. |
| **Platform Analytics Dashboard (US-13)** | Deferred (P1) | Advanced psychometric and learner analytics remain post-MVP. |
| **Dynamic RBAC Management** | Deferred | Custom roles and permission matrices remain outside US-15; the fixed-role assignment and audit workflow is specified in the administrative wireframes. |
| **Live Coding Execution Sandbox** | Deferred | MVP evaluations are strictly scenario-based multiple-choice questions (QCM). |

---

## 6. Next Steps: Transition to Impeccable Visual Design

With the low-fidelity wireframes, structural zoning, and interaction state specifications complete across Public, Candidate, and Administrative workspaces, Phase 5 (Wireframing) is ready for stakeholder review and approval.

Upon approval, the project will transition to **Phase 6: Impeccable Visual Design**, where the approved wireframes will be translated into high-fidelity visual layouts applying SkillGap's precision engineering aesthetic, PrimeNG Aura tokens, Tailwind CSS utility architecture, and high-contrast typographic hierarchy.
