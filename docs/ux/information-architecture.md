# SkillGap Information Architecture & Navigation

<!-- intent:organize 1 -->

## 1. Executive Summary & Architectural Scope

This document specifies the Information Architecture (IA) and navigation model for the SkillGap MVP. Grounded in the approved discovery report ([product-discovery-report.md](file:///home/yassineamjad/skillgap/docs/specifications/product-discovery-report.md)), product strategy ([product-strategy.md](file:///home/yassineamjad/skillgap/docs/strategy/product-strategy.md)), and user journeys ([user-journeys.md](file:///home/yassineamjad/skillgap/docs/ux/user-journeys.md)), the IA organizes the platform into three structural zones:

1. **Public Experience:** Unauthenticated product discovery, value proposition, public role catalog and competency baseline browsing, and authentication gateways.
2. **Authenticated Candidate Workspace:** Target role selection, session-bound pre-flight assessment briefing, active untimed assessment workspace, diagnostic delta results, and prerequisite-ordered learning paths.
3. **Administrative Workspace:** Protected governance portal for job framework expectations (US-03, US-04), scenario question bank curation (US-05), resource administration (US-14), and fixed-role user access governance (US-15).

### Core IA Invariants & Scope Governance
- **Strict Separation of Existing vs. Proposed Routes:** The current application router implements the public landing, authentication, dashboard, profession catalog/detail, framework administration, and UI showcase routes. Assessment and learning-path destinations remain proposed and are identified as such in the route table.
- **Dual Role Access Model (Public Browsing vs. Authenticated Actions):** Role profiles and competency benchmarks (`/jobs` and `/jobs/:id`) are accessible to unauthenticated visitors for discovery and evaluation. Selecting a target role and initiating an assessment requires authentication (`ROLE_LEARNER`). Authenticated candidates retain full access to browse the catalog and initiate assessments directly.
- **Session-Bound Assessment Introduction:** The pre-flight briefing is explicitly bound to a created session at `/assessments/:id/intro`, maintaining architectural alignment with the session lifecycle and user journeys.
- **Lean Candidate Navigation Hierarchy:** Candidate navigation is strictly limited to three primary destinations: Roles (`/jobs`), Learning Path (`/learning-path`), and Account. In-progress assessments are surfaced exclusively through a contextual resume interaction. Assessment history lists and analytics dashboards (US-12, US-13) remain deferred to P1.
- **Lean Administrative Hub:** The administrative workspace provides direct navigation to framework, resource, question, and user-access governance. Unsupported dashboard statistics, telemetry widgets, and candidate context switchers are excluded.
- **Exclusion of Deferred Capabilities:**
  - Dedicated Angular interface for competency dependency graph maintenance (`/admin/competencies`) is deferred to P1; in MVP, graph relationships are maintained via backend configuration and seed fixtures.
  - Dynamic role creation and permission matrices remain deferred; US-15 governs assignments of the fixed `LEARNER` and `ADMIN` roles only.
  - Recruiter workflows and candidate directories are excluded from the MVP.
- **Visual Design Separation:** This specification defines structural hierarchy, navigational flow, and responsive interaction constraints. Concrete presentation choices (cards, tables, badges, accordions, drawers, sticky toolbars) are deferred to the wireframing and design phases.

---

## 2. Sitemap & System Architecture

```mermaid
flowchart TD
    subgraph PublicZone["1. Public Experience"]
        Home["Landing Page\n(Existing: /)"]
        Login["Sign In\n(Existing: /login)"]
        Register["Register Account\n(Existing: /register)"]
    end

    subgraph SharedBrowsing["Shared Role Exploration (Public & Candidate)"]
        RoleCatalog["Role Exploration Catalog\n(Existing: /jobs)"]
        RoleDetail["Role Competency Detail\n(Existing: /jobs/:id)"]
    end

    subgraph CandidateZone["2. Authenticated Candidate Workspace (ROLE_LEARNER)"]
        PreFlight["Session Briefing\n(Proposed: /assessments/:id/intro)"]
        AssessmentActive["Active Assessment Session\n(Proposed: /assessments/:id)\n[Focus Mode - Global Nav Suppressed]"]
        Results["Diagnostic Delta Results\n(Proposed: /assessments/:id/results)"]
        LearningPath["Prerequisite Learning Path\n(Proposed: /learning-path)"]
    end

    subgraph AdminZone["3. Administrative Workspace (ROLE_ADMIN)"]
        AdminHub["Admin Gateway Hub\n(Proposed: /admin)"]
        RoleAdmin["Role & Competency Admin\n(Proposed: /admin/roles - US-03, US-04)"]
        QuestionAdmin["Question Bank Curation\n(Proposed: /admin/questions - US-05)"]
        AccessAdmin["Users & Access Governance\n(Contracted: /admin/users - US-15)"]
    end

    subgraph BackendManaged["Backend Canonical Governance (No MVP UI)"]
        DependencyConfig["Competency Dependency Graph\n(Maintained via Backend Config / Seed Fixtures)"]
        ResourceSeeds["Learning Resource Catalog\n(Maintained via Idempotent Startup Loader)"]
    end

    Home --> RoleCatalog
    Home --> Login
    Home --> Register
    RoleCatalog --> RoleDetail

    RoleDetail -. "Unauthenticated: Sign In to Start" .-> Login
    RoleDetail --> "Authenticated: Start Assessment\n(POST /assessments/start)" --> PreFlight

    Login --> RoleCatalog
    Register --> RoleCatalog

    PreFlight --> AssessmentActive
    AssessmentActive --> Results
    Results --> LearningPath
    Results -. "Reassessment Retake\n(POST /assessments/start)" .-> PreFlight

    Login --> AdminHub
    AdminHub --> RoleAdmin
    AdminHub --> QuestionAdmin
    AdminHub --> AccessAdmin
    RoleAdmin -. "Enforces DAG Rules" .-> DependencyConfig
```

---

## 3. Navigation Hierarchy & Shell Architecture

The platform employs a context-aware global navigation shell that adapts dynamically based on authentication state, user authority, and task mode.

```mermaid
flowchart LR
    subgraph ShellModes["Application Shell Modes"]
        PublicShell["Mode A: Public Navigation\n- Brand Logo\n- Roles\n- Sign In\n- Register"]
        CandidateShell["Mode B: Candidate Navigation\n- Brand Logo\n- Roles\n- Learning Path\n- Contextual Resume Banner\n- Account (Sign Out)"]
        AdminShell["Mode C: Admin Navigation\n- Brand Logo (Admin)\n- Roles & Benchmarks\n- Resources\n- Users & Access\n- Admin Account (Sign Out)"]
        FocusShell["Mode D: Assessment Focus Mode\n- Brand Mark (Locked)\n- Progress Indicator\n- Autosave Status\n- Pause & Exit Trigger"]
    end
```

### 3.1 Global Navigation Shell Specifications

#### Mode A: Public Navigation (Unauthenticated)
- **Persistent Header:**
  - *Left:* Brand mark ("SkillGap") linking to `/`.
  - *Center / Nav Links:* "Roles" (proposed `/jobs`).
  - *Right:* "Sign In" (proposed `/login`) and "Register" (proposed `/register`).
- **Footer:** Minimal technical footer containing documentation links, version identifier, and platform status notice.

#### Mode B: Candidate Navigation (Authenticated `ROLE_LEARNER`)
- **Persistent Header:**
  - *Left:* Brand mark ("SkillGap") linking to proposed `/jobs`.
  - *Center / Nav Links:*
    - "Roles" (proposed `/jobs`): Browse role baselines and select targets.
    - "Learning Path" (proposed `/learning-path`): Active curriculum when candidate has generated recommendations.
  - *Right:* User account trigger displaying candidate name and menu with "Sign Out".
- **Contextual Resume Interaction (Conditional):** If candidate has an unsubmitted assessment session (active or paused within the 30-day inactivity window), a high-priority contextual notice is anchored directly beneath the header:
  `"You have an assessment in progress for [Role Title] (Last saved: [Timestamp]). [Resume Assessment]"` (navigates directly to `/assessments/:id`).
- **Scope Exclusion:** No "My Assessments" or assessment history listing (US-12 and US-13 remain P1).

#### Mode C: Administrative Navigation (Authenticated `ROLE_ADMIN`)
- **Persistent Header:**
  - *Left:* Brand mark with administrative designation ("SkillGap Admin") linking to proposed `/admin`.
  - *Center / Nav Links:*
    - "Roles & Benchmarks" (proposed `/admin/roles`): Job framework and competency target curation (US-03, US-04).
    - "Question Bank" (proposed `/admin/questions`): Scenario question item authoring and review (US-05).
    - "Users & Access" (`/admin/users`): Fixed-role assignment and immutable administrative activity review (US-15).
  - *Right:* Administrator account trigger with "Sign Out".
- **Scope Exclusion:** No candidate view context switcher; administrator navigates within dedicated administrative scope.

#### Mode D: Assessment Focus Mode (Active Assessment Workspace)
- **Distraction-Free Isolation:** Standard global navigation links (Roles, Learning Path, Admin, Account, Footer) are completely suppressed to maximize cognitive focus and prevent accidental tab navigation.
- **Assessment Header Elements:**
  - *Left:* Minimal brand mark (navigation disabled during active session).
  - *Center:* Active question counter and competency domain context (e.g., `Question 7 of ~16–24 | Competency: Container Orchestration`).
  - *Right:*
    - Live autosave telemetry indicator: dynamically transitions between `Saving`, `Saved` (with timestamp), and `Save failed` (with retry trigger).
    - "Pause & Exit" button: triggers confirmation modal to safely exit without loss of server-confirmed answers.

---

## 4. Breadcrumb & Wayfinding Architecture

Breadcrumbs and contextual links provide clear location awareness across hierarchical workflows without referencing unapproved or nonexistent history views:

| View | Breadcrumb / Wayfinding Trail | Wayfinding Purpose |
| :--- | :--- | :--- |
| **Role Exploration Catalog** | `SkillGap > Roles` | Top-level role exploration |
| **Role Competency Detail** | `Roles > [Role Title]` | Confirming selected profession before commitment |
| **Assessment Pre-Flight Briefing** | `Roles > [Role Title] > Assessment Briefing` | Orientation before entering isolated session |
| **Active Assessment Session** | *None (Suppressed in Focus Mode)* | Prevents accidental step jumping and cognitive distraction |
| **Diagnostic Results** | `Roles > [Role Title] > Diagnostic Results` | Contextual orientation of diagnostic outcome against target role |
| **Learning Path** | `Learning Path` *(with back-link to Results if session active)* | Remedial curriculum workspace |
| **Admin Management Hub** | `Admin` | Administrative top-level gateway |
| **Admin Role Inventory** | `Admin > Roles & Benchmarks` | Administrative role framework inventory |
| **Admin Role Target Calibration** | `Admin > Roles & Benchmarks > [Role Title]` | Editing competency level expectations |
| **Admin Question Bank** | `Admin > Question Bank` | Administrative question repository |
| **Admin Question Authoring** | `Admin > Question Bank > New Question` | Question curation workspace |
| **Admin Question Editing** | `Admin > Question Bank > Edit Question` | Updating existing question item |
| **Admin Users & Access** | `Admin > Users & Access` | Reviewing accounts, changing fixed roles, and monitoring administrative activity |

---

## 5. Screen Hierarchy & Content Organization

### 5.1 Public Experience Screens

#### 1. Public Landing View (Existing Route: `/`)
- **Primary Information:** Core value proposition, practical capability vs. trivia screening, role competency model overview.
- **Secondary Information:** Overview of supported engineering tracks (DevOps, Full-Stack, Cloud Solutions, MLOps) and L1–L5 mastery tiers.
- **Primary User Action:** "Explore Engineering Roles" (routes to `/jobs`).
- **Secondary Actions:** "Sign In" (routes to `/login`) or "Register" (routes to `/register`).
- **Related Content:** Interactive competency demonstration illustrating observed vs. target capability deltas.
- **Entry & Exit Points:** Entry via root URL or external referral; exit via authentication or role exploration.
- **Structural Rationale:** Welcomes prospective candidates, establishes technical credibility, and explains diagnostic methodology without requiring upfront commitment.

#### 2. Authentication: Sign In (Existing Route: `/login`)
- **Primary Information:** Email and password input fields; clear authentication purpose.
- **Secondary Information:** Password reset assistance link; link to registration for new users.
- **Primary User Action:** "Sign In" button dispatching authentication request.
- **Secondary Actions:** "Create an account" (routes to `/register`).
- **Entry & Exit Points:** Entry from header trigger, role selection redirect, or session timeout; exit to return URL (e.g., `/jobs/:id`), `/jobs` on success, or `/admin` if user carries `ROLE_ADMIN`.
- **Structural Rationale:** Clean, dedicated authentication gateway preventing modal congestion on mobile devices.

#### 3. Authentication: Account Registration (Existing Route: `/register`)
- **Primary Information:** Full name, email address, password, password confirmation.
- **Secondary Information:** Notice explaining that account persistence enables saving assessment progress and custom learning paths.
- **Primary User Action:** "Create Account" button dispatching registration request.
- **Secondary Actions:** "Already have an account? Sign In" (routes to `/login`).
- **Entry & Exit Points:** Entry from landing hero or header CTA; exit to `/jobs` upon successful account creation.
- **Structural Rationale:** Minimal required inputs to minimize registration friction while establishing authenticated candidate identity.

---

### 5.2 Role Exploration & Candidate Workspace Screens

#### 4. Role Exploration Catalog (Existing Route: `/jobs`)
*Access Tier: Public & Candidate (Shared Discovery)*
- **Primary Information:** Standardized engineering role entries detailing role titles, categories, and track descriptions.
- **Secondary Information:** Links to each role's configured competency expectations.
- **User Actions:**
  - *Unauthenticated Visitor:* "View Competency Expectations" (routes to `/jobs/:id`).
  - *Authenticated Candidate:* "View Competency Expectations" (routes to `/jobs/:id` to inspect and select the baseline).
- **Entry & Exit Points:** Entry via global navigation or landing CTA; exit to role competency detail view.
- **Structural Rationale:** Central exploration surface allowing visitors and candidates alike to evaluate available engineering benchmarks.

#### 5. Role Competency Detail View (Existing Route: `/jobs/:id`)
*Access Tier: Public & Candidate (Shared Discovery)*
- **Primary Information:** Complete list of all configured competencies for the role with required target levels (L1 Novice to L5 Expert).
- **Secondary Information:** Pedagogical descriptions of target proficiency levels and benchmark criteria.
- **User Actions:**
  - *Unauthenticated Visitor:* "Sign In to Select Target" (routes to `/login?redirect=/jobs/:id`).
  - *Authenticated Candidate:* "Set as Target Profession" (dispatches `PUT /users/me/target-job` and persists the selected baseline in the learner profile).
  - *Authenticated Candidate with Existing Target:* "Change Target to This Profession" after explicit replacement confirmation.
  - *Both:* "Back to Roles" (returns to `/jobs`).
- **Entry & Exit Points:** Entry from role catalog; exit to authentication, the candidate dashboard, or catalog.
- **Structural Rationale:** Provides full transparency into competency expectations before requiring authentication and establishes the persisted baseline consumed by the future assessment workflow.

#### 6. Assessment Pre-Flight Briefing (Proposed Route: `/assessments/:id/intro`)
*Access Tier: Candidate (`ROLE_LEARNER`)*
- **Primary Information:** Session-specific operational parameters:
  - Baseline question count ($2 \times C$, e.g., 14 for 7 skills, 16 for 8 skills).
  - Adaptive allocation ceiling (up to 24 maximum questions total).
  - Untimed format confirmation (thoughtful reflection encouraged, no countdown timer).
  - Autosave guarantees and 30-day session recovery policy.
- **Secondary Information:** Format instructions (scenario-based format, 4 structured options, single correct solution).
- **Primary User Action:** "Begin Assessment" (transitions candidate to active focus workspace `/assessments/:id`).
- **Secondary Actions:** "Exit & Return Later" (returns to `/jobs`, preserving session state).
- **Entry & Exit Points:** Entry upon session initialization (`POST /assessments/start`); exit into active assessment workspace.
- **Structural Rationale:** Mental preparation checkpoint that eliminates procedural anxiety and confirms session readiness.

#### 7. Active Assessment Session (Proposed Route: `/assessments/:id`)
*Access Tier: Candidate (`ROLE_LEARNER`)*
- **Primary Information:**
  - Scenario problem statement (engineering incident description or architectural decision context).
  - Technical artifact snippet (e.g., Dockerfile, Kubernetes YAML manifest, Terraform block, log output).
  - Four distinct, structured answer options.
- **Secondary Information:** Current question progress index (`Question X of ~16–24`), active competency domain context.
- **Primary User Action:** Option selection; "Next Question" trigger or "Submit Assessment" trigger on final item.
- **Secondary Actions:** "Pause & Exit" trigger (saves state and exits to `/jobs`).
- **Related Content:** Real-time autosave status indicator (`Saving`, `Saved`, `Save failed`).
- **Entry & Exit Points:** Entry from pre-flight briefing or contextual resume notification; exit upon submission to results view or pause to candidate catalog.
- **Structural Rationale:** Distraction-free, single-task console optimized for technical reading and deliberate decision-making.

#### 8. Diagnostic Delta Results (Proposed Route: `/assessments/:id/results`)
*Access Tier: Candidate (`ROLE_LEARNER`)*
- **Primary Information:**
  - Overall role readiness diagnostic summary.
  - Granular competency matrix showing observed level (L1–L5) vs. target level for each competency.
  - Gap classification indicators: `CRITICAL` ($\ge 2$ levels below target), `MODERATE` ($= 1$ level below target), `ROLE READY` (meets/exceeds target).
  - Concrete diagnostic rationale for each observed level.
- **Secondary Information:** Assessment session metadata (completion date, role benchmark reference, total questions answered).
- **Primary User Action:** "View Personalized Learning Path" (routes to `/learning-path`).
- **Secondary Actions:** "Retake Assessment" (triggers pedagogical guidance dialog and initiates new session preferring alternative questions).
- **Entry & Exit Points:** Entry upon assessment submission; exit to learning path or role catalog.
- **Structural Rationale:** Central analytical surface that objectively articulates capabilities and motivates remediation.

#### 9. Personalized Learning Path & Progress (Proposed Route: `/learning-path`)
*Access Tier: Candidate (`ROLE_LEARNER`)*
- **Primary Information:**
  - Ordered remedial curriculum structured in strict pedagogical dependency order (foundational prerequisites precede advanced modules, governed by backend DAG).
  - Learning modules detailing competency domain, target proficiency level, and pre-seeded learning resources.
  - Resource details: provider name, external link, difficulty tier (`BEGINNER`, `INTERMEDIATE`, `ADVANCED`), language, and access type (`FREE`, `OPEN_ACCESS`, `PAID`).
- **Secondary Information:**
  - Recommendation provenance indicator (`recommendationSource: ML_MODEL` or `recommendationSource: RULE_ENGINE | modelStatus: DEGRADED`).
  - Pedagogical explanation for prerequisite ordering.
- **Primary User Action:** Outbound external resource link click (opens tutorial or documentation in new tab); milestone completion status toggle.
- **Secondary Actions:** "Report Broken Link" issue trigger; "Retake Assessment" trigger.
- **Entry & Exit Points:** Entry from diagnostic results or candidate navigation menu; exit to external resources or reassessment.
- **Structural Rationale:** Action-oriented remediation workspace translating diagnostic deficits into structured capability acquisition.

---

### 5.3 Administrative Workspace Screens (Approved Administrative Scope)

#### 10. Administrative Management Hub (Proposed Route: `/admin`)
*Access Tier: Admin (`ROLE_ADMIN`)*
- **Primary Information:** Direct navigation access points to approved administrative workflows:
  - Role Framework & Benchmark Management (`/admin/roles`).
  - Question Bank Curation (`/admin/questions`).
  - Learning Resource Catalog (`/admin/resources`).
  - Users & Access Governance (`/admin/users`).
- **Secondary Information:** Role authority confirmation and administrative reference documentation.
- **Primary User Action:** Select the required governance domain.
- **Secondary Actions:** Administrator Sign Out.
- **Scope Exclusion:** No summary statistics, question bank counts, system status indicators, or candidate context switcher.
- **Entry & Exit Points:** Entry upon administrative authentication; exit to role admin or question admin.
- **Structural Rationale:** Simple, uncluttered navigation gateway directing authorized administrators to core governance tools.

#### 11. Role Framework & Benchmark Administration (Proposed Route: `/admin/roles`)
*Access Tier: Admin (`ROLE_ADMIN`)*
- **Primary Information:** Inventory listing of existing role profiles (DevOps, Full-Stack, Cloud Architect, MLOps), status, and assigned competency counts.
- **Secondary Information:** Creation timestamp and last modified date.
- **Primary User Action:** "Edit Role Benchmarks" or "Create New Role" (routes to `/admin/roles/:id` or form modal).
- **Secondary Actions:** Archive role profile.
- **Entry & Exit Points:** Entry from admin hub; exit to role calibration workspace or back to admin hub.
- **Structural Rationale:** Dedicated inventory for managing official engineering role baselines.

#### 12. Role Competency Target Calibration (Proposed Route: `/admin/roles/:id`)
*Access Tier: Admin (`ROLE_ADMIN`)*
- **Primary Information:** Form inputs for role title, track description, and list of assigned competencies with target levels (selection from 1 to 5).
- **Secondary Information:** Validation rules (levels must be between 1 and 5; minimum competency requirements).
- **Primary User Action:** "Save Role Configuration" (commits changes to database).
- **Secondary Actions:** "Cancel" (returns to `/admin/roles`).
- **Entry & Exit Points:** Entry from role inventory; exit to role inventory upon save.
- **Structural Rationale:** Precision tool for calibrating target mastery expectations for each role.

#### 13. Question Bank Curation Workspace (Proposed Route: `/admin/questions`)
*Access Tier: Admin (`ROLE_ADMIN`)*
- **Primary Information:** Searchable, filterable listing of scenario questions filtered by competency, target level, and usage category (baseline vs. adaptive).
- **Secondary Information:** Scenario preview excerpt, authoring date, validation status.
- **Primary User Action:** "Create New Question" (opens question authoring view `/admin/questions/new`).
- **Secondary Actions:** "Edit Question" (routes to `/admin/questions/:id`) or "Archive Question".
- **Entry & Exit Points:** Entry from admin hub; exit to question authoring view.
- **Structural Rationale:** Primary repository management surface for maintaining assessment item inventory.

#### 14. Question Authoring & Editing Workspace (Proposed Route: `/admin/questions/new` & `/admin/questions/:id`)
*Access Tier: Admin (`ROLE_ADMIN`)*
- **Primary Information:**
  - Scenario prompt input.
  - Contextual code/configuration snippet editor.
  - Four option input fields with selection designating the single correct answer.
  - Diagnostic rationale input explaining why the correct answer is valid and why alternatives are flawed.
  - Target competency mapping and difficulty level selectors.
- **Secondary Information:** Validation feedback checklist (enforcing non-empty scenario, exactly 4 options, 1 verified correct choice, non-empty rationale).
- **Primary User Action:** "Save Question Item" (submits to question bank).
- **Secondary Actions:** "Discard Changes" (returns to `/admin/questions`).
- **Entry & Exit Points:** Entry from question inventory; exit to inventory upon save.
- **Structural Rationale:** Authoring environment enforcing structural integrity on all assessment items.

#### 15. User Access Governance (Contracted Route: `/admin/users`)
*Access Tier: Admin (`ROLE_ADMIN`)*
- **Primary Information:** Server-paginated account directory showing full name, email, and current fixed role; immutable role-change audit history ordered newest first.
- **Secondary Information:** Search and role filters, previous and new role values, administrator and target names/emails with their stable IDs, and event timestamp.
- **Primary User Action:** Replace another account's role after explicit old/new-role confirmation.
- **Secondary Actions:** Search accounts, filter by role, change pages, and inspect audit history.
- **Entry & Exit Points:** Entry from the administrative navigation; exit to another administrative workspace or sign out.
- **Safety Constraints:** The current administrator's role action is disabled in the interface and rejected by the server. Effective changes invalidate the target account's existing sessions and confirm that impact to the administrator. Affected users are redirected to sign-in with an explicit permissions-changed message. Concurrent account changes return HTTP 409 and require a refresh.
- **Structural Rationale:** A focused governance ledger keeps high-risk privilege changes reviewable without introducing dynamic role or permission-matrix complexity.

---

## 6. Route Architecture

The table distinguishes routes implemented in the Angular router from remaining MVP proposals:

| Route Path | Associated View | Access Tier | Shell Mode | Route Status |
| :--- | :--- | :--- | :--- | :--- |
| `/` | Public Landing View | Public | Mode A (Public) | **Existing** |
| `/login` | Account Sign In | Public | Mode A (Public) | **Existing** |
| `/register` | Account Registration | Public | Mode A (Public) | **Existing** |
| `/dashboard` | Candidate Profile and Target Profession | Authenticated | Mode B (Candidate) | **Existing** |
| `/jobs` | Role Exploration Catalog | Public & Candidate | Mode A / Mode B | **Existing** |
| `/jobs/:id` | Role Competency Details and Target Selection | Public & Candidate | Mode A / Mode B | **Existing** |
| `/assessments/:id/intro` | Assessment Pre-Flight Briefing | Candidate (`ROLE_LEARNER`) | Mode B (Candidate) | Proposed |
| `/assessments/:id` | Active Assessment Workspace | Candidate (`ROLE_LEARNER`) | Mode D (Focus Mode) | Proposed |
| `/assessments/:id/results`| Diagnostic Results | Candidate (`ROLE_LEARNER`) | Mode B (Candidate) | Proposed |
| `/learning-path` | Personalized Learning Path | Candidate (`ROLE_LEARNER`) | Mode B (Candidate) | Proposed |
| `/admin` | Admin Gateway Hub | Admin (`ROLE_ADMIN`) | Mode C (Admin) | Proposed |
| `/admin/framework` | Role Framework Inventory and Calibration | Admin (`ROLE_ADMIN`) | Mode C (Admin) | **Existing** |
| `/admin/roles` | Redirect to `/admin/framework` | Admin (`ROLE_ADMIN`) | Mode C (Admin) | **Existing** |
| `/admin/roles/:id` | Role Target Calibration | Admin (`ROLE_ADMIN`) | Mode C (Admin) | Proposed |
| `/admin/questions` | Question Bank Inventory | Admin (`ROLE_ADMIN`) | Mode C (Admin) | Proposed |
| `/admin/questions/new` | Question Item Authoring | Admin (`ROLE_ADMIN`) | Mode C (Admin) | Proposed |
| `/admin/questions/:id` | Question Item Editing | Admin (`ROLE_ADMIN`) | Mode C (Admin) | Proposed |
| `/admin/users` | User Access Governance and Audit History | Admin (`ROLE_ADMIN`) | Mode C (Admin) | Contracted (US-15) |

*Note on Guard Architecture:* The dashboard uses the authentication guard and administrative routes use the administrative role guard for immediate client-side navigation control. The backend remains authoritative and validates the JWT role and security version against current account state, so a role change invalidates previously issued tokens. Profession catalog and detail routes remain public; the target-selection mutation is protected by the backend and available only to learners. Future assessment and learning-path routes must add their corresponding guards when implemented.

---

## 7. Navigation Behavior & Inter-Screen Transitions

### 7.1 Assessment Session Lifecycle & Transitions
```mermaid
sequenceDiagram
    autonumber
    actor Candidate
    participant Detail as Role Detail (/jobs/:id)
    participant Briefing as Pre-Flight (/assessments/:id/intro)
    participant Workspace as Assessment Workspace (/assessments/:id)
    participant Backend as Spring Boot API
    participant ML as FastAPI ML Service
    participant Results as Results View (/assessments/:id/results)

    Candidate->>Detail: Clicks "Start Diagnostic Assessment"
    Detail->>Backend: POST /assessments/start { roleId }
    Backend-->>Detail: Returns session { id, roleId, status: "DRAFT" }
    Detail->>Briefing: Navigates to /assessments/:id/intro
    Candidate->>Briefing: Reads guidelines, clicks "Begin Assessment"
    Briefing->>Workspace: Navigates to /assessments/:id (Focus Mode)
    Candidate->>Workspace: Answers scenario questions (Autosaved)
    Candidate->>Workspace: Clicks "Submit Assessment"
    Workspace->>Backend: POST /assessments/:id/submit
    Backend->>Backend: Computes observed L1-L5 levels per competency
    Backend->>ML: POST /ml/recommendations/learning-path
    alt ML Service Available
        ML-->>Backend: Returns model recommendations
    else ML Service Degraded / Timeout
        Backend->>Backend: Triggers deterministic fallback rule engine
        Backend-->>Backend: Generates fallback path (recommendationSource: RULE_ENGINE)
    end
    Backend-->>Workspace: Returns completed diagnostic results & path metadata
    Workspace->>Results: Navigates candidate to /assessments/:id/results
```

### 7.2 Results-to-Learning Path Navigation
- On the Diagnostic Results view, the primary call-to-action is **"View Personalized Learning Path"**.
- Clicking this CTA navigates the candidate directly to `/learning-path`.
- The Learning Path view includes a back-link to `"Review Assessment Results"` (`/assessments/:id/results`), ensuring bidirectional navigation between diagnosis and remediation.

### 7.3 Reassessment Initiation Flow
- When a candidate elects to retake an assessment from the Results view:
  1. Candidate clicks **"Retake Assessment"**.
  2. A pedagogical guidance dialog appears:
     `"Recommendation: Completing your recommended learning path milestones before reassessment maximizes capability improvement. Retaking now will generate a fresh session while preserving your previous results in your history. [Continue to Reassessment] [Return to Learning Path]"`
  3. Confirming retake triggers `POST /assessments/start` for the target role, creating a new session `:id` that prefers alternative question items from the bank, and navigates candidate to `/assessments/:id/intro`.

---

## 8. Responsive & Mobile Navigation Strategy

This section outlines responsive behavior, interaction priority, and layout adaptation without mandating specific visual design treatments:

### Desktop Viewports ($\ge 1024\text{px}$)
- **Shell Layout:** Top horizontal navigation bar spanning full viewport width.
- **Information Hierarchy:** Multi-column layouts supporting side-by-side comparison for role competency targets and diagnostic results; horizontal arrangement of curriculum milestones.
- **Assessment Interactions:** Centered focus workspace with immediate accessibility for option selection via pointer or standard keyboard shortcuts (`1`, `2`, `3`, `4`, `Enter`).

### Tablet Viewports ($768\text{px} - 1023\text{px}$)
- **Shell Layout:** Top navigation bar displaying primary navigation links with secondary utilities in an overflow menu.
- **Information Hierarchy:** Balanced two-column layouts transitioning smoothly to single-column stacking when information density demands clarity.
- **Touch Ergonomics:** Minimum 44px tap targets for all navigation triggers and option selection areas.

### Mobile Viewports ($< 768\text{px}$)
- **Shell Layout:** Collapsible mobile navigation menu accessible from the global header.
- **Header Structure:** Header displays brand mark, contextual status indicator, and mobile menu trigger.
- **Assessment Focus Mode on Mobile:**
  - Progress information and autosave status are prominently anchored at the top of the viewport.
  - Single-column linear layout for scenario description, technical snippet, and response options.
  - Action triggers ("Next Question", "Pause & Exit") remain readily accessible without requiring extensive scrolling.
- **Learning Path on Mobile:**
  - Sequenced modules present milestone summaries linearly.
  - Resource listings and detail metadata expand on demand to maintain readable vertical flow.
- **Interaction Constraints:** All actionable elements preserve touch accessibility, prevent horizontal overflow, and eliminate reliance on hover states.

---

## 9. Remaining Open Questions for Design Phase

The following structural questions are recorded to inform the upcoming wireframing phase (Phase 5):

1. **Learning Path Milestone Chunking:** Should recommended learning path modules be grouped visually into predefined thematic phases (e.g., "Foundational Prerequisites", "Priority Competency Gaps", "Role Readiness") or presented as a single contiguous topological sequence?
2. **Reassessment Accessibility on Role Catalog:** Should the option to retake an assessment live exclusively on the Diagnostic Results view, or should an explicit "Retake Assessment" trigger also appear on the Role Catalog entry once a role has been assessed?
3. **Draft Session Inactivity Warning Window:** At what threshold prior to the 30-day expiration should advance warning notices be rendered to the returning candidate (e.g., starting at 7 days remaining)?
