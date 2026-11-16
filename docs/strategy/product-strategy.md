# SkillGap Product Strategy

<!-- intent:product-strategy 1 -->

## 1. Product Vision

SkillGap is focused on practical engineering competency assessment, skill-gap identification, and structured professional development. In a technical hiring and career development landscape where capability is often obscured by resume buzzwords, syntactical trivia tests, or uncalibrated interview processes, SkillGap provides an objective platform that evaluates practical engineering reasoning against documented industry role expectations and translates deficits into structured, prerequisite-aware learning paths.

### Long-Term Product Direction
As SkillGap's assessment methodology and competency models are iteratively refined and empirically calibrated, the long-term direction focuses on:
- Providing software and infrastructure practitioners with trusted self-diagnostic assessments that clearly articulate their observed capabilities relative to target role profiles.
- Delivering targeted, prerequisite-governed learning pathways that eliminate guesswork in professional development and skill acquisition.
- Exploring future post-MVP directions—such as verified candidate reports for technical recruiters and institutional benchmarking—strictly after the core diagnostic engine, assessment reliability, and benchmark validity have been established through empirical evidence.

---

## 2. Value Proposition

### The Problems SkillGap Solves

1. **The Academic and Self-Taught Production Chasm:**
   Contemporary engineering education often emphasizes isolated language syntax and algorithmic puzzles, leaving significant deficits in production-grade disciplines: infrastructure as code, container orchestration, distributed system observability, automated testing topologies, and failure-mode recovery. Candidates graduate with theoretical awareness but lack calibrated operational competence ([cahier-des-charges.md](file:///home/yassineamjad/skillgap/docs/specifications/cahier-des-charges.md#L22-L29)).

2. **Superficial Trivia-Based Screening:**
   Mainstream screening platforms rely on binary recall questions (e.g., memorizing CLI flags or syntax quirks) or synthetic coding puzzles that correlate poorly with on-the-job engineering judgment. They fail to test architectural reasoning, configuration diagnosis, or system-level debugging ([PRODUCT.md](file:///home/yassineamjad/skillgap/PRODUCT.md#L18-L23)).

3. **Unstructured, Prerequisite-Blind Remediation:**
   When an engineer identifies a skill deficiency, generic educational platforms offer linear, monolithic course catalogs that ignore individual starting baselines and prerequisite dependencies. Learners either waste time re-learning familiar concepts or attempt advanced topics before mastering critical foundational prerequisites ([user-stories.md](file:///home/yassineamjad/skillgap/docs/backlog/user-stories.md#L205-L224)).

### Why Engineers and Candidates Choose SkillGap

| Dimension | Generic Assessment Platforms | SkillGap Strategy |
| :--- | :--- | :--- |
| **Measurement Granularity** | Single percentage score or percentile rank. | Granular L1-L5 mastery level per competency with explicit delta calculation against target role baselines. |
| **Assessment Methodology** | Syntax trivia or isolated algorithmic puzzles. | Scenario-based multiple-choice questions (QCM) measuring architectural trade-offs, configuration triage, and incident debugging. |
| **Remediation Structure** | Unfiltered catalogs of multi-hour video courses. | Prioritized, prerequisite-aware learning curriculum governed by a backend-validated Directed Acyclic Graph (DAG). |
| **Intelligence & Fallback** | Opaque scoring algorithms or silent degradation on server errors. | Machine-learning recommendation engine with an observable deterministic fallback that returns HTTP 200 with explicit provenance metadata (`recommendationSource`, `modelStatus`). |
| **Session Experience** | High-anxiety countdown timers with punitive single-session constraints. | Untimed, focused diagnostic session with real-time progress tracking, autosave, and pause/resume session persistence. |

---

## 3. Target Users

SkillGap strictly delineates functional product personas from internal infrastructure operators to maintain a clear separation of concerns in product design and access control.

### Primary Product Users

#### 1. Learner and Candidate (Core MVP User)
- **Profile:** Engineering students, bootcamp graduates, junior-to-mid software developers, and infrastructure specialists (DevOps engineers, Cloud architects, Full-Stack developers, MLOps engineers) preparing for specific technical roles.
- **Operating Context:** Focused desktop workstation sessions during technical preparation, skills auditing, and interview readiness, with mobile accessibility for progress monitoring.
- **Jobs to be Done:**
  - Select a target engineering role and inspect standardized benchmark requirements across core competencies.
  - Complete an untimed, practical diagnostic assessment without artificial timer friction.
  - Review an exact capability profile highlighting critical gaps ($\ge 2$ levels below target), moderate gaps ($1$ level below target), and proficient skills.
  - Receive an ordered, prerequisite-respecting remediation roadmap.
  - Track learning progress as milestones are completed.

#### 2. Platform Administrator (Administrative User)
- **Profile:** Pedagogical coordinators, program directors, and curriculum administrators.
- **Operating Context:** Desktop administrative consoles for curating job frameworks and assessment content.
- **Jobs to be Done:**
  - Manage job roles and competency expectation levels across industry tracks.
  - Author, review, and curate scenario-based question banks.
  - Review and maintain the pre-seeded learning resource catalog.
- **Access Control:** Secured via Basic Administrative Authorization (P0) utilizing JWT role verification (`ROLE_ADMIN`).

### Internal Infrastructure Operators (Excluded from Product User Experience)

#### Internal MLOps / DevOps Operators
- **Profile:** Platform reliability engineers, systems architects, and machine learning infrastructure engineers.
- **Distinct Operational Boundaries:** These operators are not product end-users. They interact with the platform through infrastructure tooling, automated CI/CD pipelines, container orchestration ([compose.yaml](file:///home/yassineamjad/skillgap/compose.yaml)), MLflow experiment tracking, and system observability suites (Prometheus, Grafana, structured log collectors). They do not have dedicated UI workspaces within the application.

---

## 4. Product Principles

The following five principles govern architectural, scoping, and product decisions across SkillGap:

### 1. Objective Capability Over Trivia Recall
- **Definition:** Assessments must probe practical engineering judgment, architectural decision-making, and diagnostic reasoning rather than memorized syntax or library trivia.
- **Practical Example:** Rather than asking for the specific CLI flag to enable quiet mode in Docker build, present a candidate with a multi-stage Dockerfile exhibiting excessive build context transfer and cache invalidation, asking them to identify the structural reordering that minimizes image size and build duration.

### 2. Granular Determinism Over Vague Scoring
- **Definition:** Feedback must be delivered as explicit, level-based competency deltas (L1 to L5) mapped to observable technical capabilities, avoiding opaque percentages or arbitrary grades.
- **Practical Example:** Instead of displaying an overall score of "78% Ready", the system displays: `Docker: L3 (Target L3, Role Ready)`, `Kubernetes: L2 (Target L4, Critical Gap: -2)`, and `Terraform: L1 (Target L3, Critical Gap: -2)`. The candidate immediately understands their exact operational deficit.

### 3. Prerequisite-Aware Remediation Over Unsorted Catalogs
- **Definition:** Curricula recommendations must respect foundational domain dependencies, ensuring prerequisite competencies are reinforced before dependent advanced concepts are introduced.
- **Practical Example:** If an assessment reveals critical gaps in both basic Linux networking and Kubernetes ingress routing, the platform's recommendation engine topologically sequences the Linux socket and networking fundamentals sprint before the Kubernetes ingress controller module, preventing cognitive overload and prerequisite failure.

### 4. Technical Clarity and Scannability Over Visual Clutter
- **Definition:** Technical information must be presented clearly, accurately, and without unnecessary visual clutter, decorative marketing containers, or distracting embellishments, prioritizing scannability and cognitive focus for engineering practitioners.
- **Practical Example:** Presenting diagnostic results prioritizes direct, scannable data layouts showing observed proficiency levels, benchmark targets, and gap severity directly adjacent to each competency, avoiding decorative marketing cards, redundant wrapper containers, or distracting decorative graphics.

### 5. Observable Fail-Fast Transparency Over Silent Degradation
- **Definition:** System degradations, model timeouts, and fallbacks must remain transparently observable to users and telemetry systems alike, never masking underlying issues with silent mock data.
- **Practical Example:** If the ML inference engine times out, the backend executes a deterministic rule engine and returns an HTTP 200 response containing explicit metadata (`recommendationSource: RULE_ENGINE`, `modelStatus: DEGRADED`). The client remains functional, while backend telemetry increments Prometheus counters (`ml_recommendation_fallback_total`) and emits structured audit logs.

---

## 5. MVP Strategy

### Essential Capabilities (Approved P0 Scope)

The MVP delivers a complete, end-to-end diagnostic and remediation loop for technical candidates:

1. **User Authentication & Identity (US-01, US-02):**
   - User registration and JWT-based session management.
   - Foundation for associating assessment history, scores, and learning progress with a verified user identity.

2. **Basic Administrative Authorization (P0):**
   - Role-based security guard (`ROLE_ADMIN`) protecting administrative endpoints (framework management, question bank curation, resource verification).

3. **Target Profession Selection & Framework Inspection (US-03, US-04):**
   - Exploration and selection of standardized role profiles (DevOps, Full-Stack, Cloud Solutions, MLOps).
   - Clear inspection of required role competencies across levels L1 to L5.

4. **Question Bank Administration (US-05):**
   - Authoring and maintaining structured, scenario-based QCM items linked to specific competencies and difficulty levels.

5. **Scenario-Based QCM Assessment Engine (US-06):**
   - Focused assessment session configured with 2 baseline questions per competency and 1 to 2 adaptive follow-up questions where needed.
   - Initial maximum session length is capped strictly at 24 questions (including all baseline and adaptive follow-up questions) for standard role profiles with 7 to 8 competencies (~14 to 24 questions).
   - **Adaptive Follow-Up Prioritization:** When multiple competencies exhibit borderline scores or response patterns warranting follow-up, the adaptive engine allocates the remaining question budget (up to the 24-question cap) by prioritizing:
     1. Foundational competencies that serve as prerequisites in the competency dependency DAG.
     2. Competencies with potential critical gaps ($\ge 2$ levels below target role expectations).
     3. Competencies with highest diagnostic ambiguity between adjacent proficiency levels.
   - Untimed execution to support deliberate technical analysis.
   - Session resilience: real-time progress tracking, automatic per-question answer autosave, and pause/resume capability.
   - Explicitly designated as pilot assumptions requiring empirical calibration.

6. **Competency Delta Calculation (US-07):**
   - Evaluation of completed assessment responses to determine observed proficiency levels (L1-L5) and compute precise deltas against role targets (`CRITICAL`, `MODERATE`, `PROFICIENT`).

7. **ML Gap Prediction & Recommendation Serving (US-08, US-10):**
   - Machine learning inference generating personalized, prerequisite-respecting learning paths.
   - Recommendations topologically ordered using the backend's canonical competency dependency graph.

8. **Observable Deterministic Fallback Engine (US-09):**
   - Deterministic rule-based ranking invoked automatically upon ML model timeout or failure.
   - Returns a successful HTTP 200 response with `recommendationSource: RULE_ENGINE` and `modelStatus: DEGRADED` metadata.
   - Emits structured JSON logs and Prometheus metrics. RFC 7807 problem details reserved strictly for actual request failures.

9. **Basic Progress & Step Completion Tracking (US-11):**
   - Lightweight state management allowing candidates to mark recommended learning modules as complete.

10. **Pre-Seeded Learning Resource Catalog:**
    - High-quality educational resources seeded via an idempotent application startup loader outside database schema migrations.
    - Fields: provider, URL, competency mapping, difficulty, language, access information, verification date.

11. **MLOps Model Tracking Baseline (US-16, US-17):**
    - Operational MLflow experiment tracking and deployment validation gates.

### Capability Dependency Flow

```
[Role Taxonomy & Benchmarks (US-03, US-04)] ──┬──> [Question Bank Admin (US-05)]
                                              │
                                              └──> [Pre-Seeded Resource Catalog]
                                                            │
[User Auth (US-01, US-02)]                                  │
          │                                                 │
          ▼                                                 │
[Role Selection (US-03)]                                    │
          │                                                 │
          ▼                                                 │
[Scenario-Based QCM Assessment (US-06)]                     │
- 2 baseline questions per competency                       │
- 1-2 adaptive follow-ups (Hard cap: 24 Qs)                 │
          │                                                 │
          ▼                                                 │
[Competency Delta Calculation (US-07)]                      │
          │                                                 │
          ▼                                                 │
[ML Recommendation (US-08, 10)] ◄─── [Competency DAG] ──────┘
    OR [Deterministic Fallback (US-09)]
          │
          ▼
[Prerequisite-Ordered Learning Path (US-10)]
          │
          ▼
[Step Completion & Progress Tracking (US-11)]
```

### Post-MVP Evolution (Approved P1 Scope)

The following capabilities are approved for subsequent iterations following MVP validation:
- **US-12 (Assessment History & Skill Evolution):** Longitudinal comparison of repeated assessments to demonstrate capability growth over time.
- **US-13 (Learner Analytics Dashboard):** Visual dashboard summarizing observed skill levels, identified gaps, and recommended next steps (per US-13 backlog specification).
- **US-14 (Learning Resource Catalog Management UI):** Administrative interface for editing, deprecating, and adding learning resources.
- **US-15 (Fixed-Role User Access Governance):** Dedicated administrative interface for assigning the fixed `LEARNER` and `ADMIN` roles, invalidating stale sessions, and reviewing immutable role-change audit history. Custom roles and permission matrices are not included.

### Proposed Future Directions (Distinct from Approved Scope)

The following concepts represent potential future roadmap directions, distinct from approved P0/P1 scope:
- **Recruiter-Facing Portal & Verified Candidate Screening:** Employer-facing candidate directories, verified skill reports, and screening workflows are deferred to future roadmap phases. The recruiter section and call-to-action are removed from the approved MVP homepage scope.
- **Terminal Execution & Live Sandboxes:** Live coding sandboxes and interactive terminal environments are excluded from the product roadmap due to infrastructure complexity, container breakout security risks, and high operational overhead.

---

## 6. Success Criteria and Measurement Framework

To rigorously assess product performance and validate the assessment experience, SkillGap defines a structured measurement framework. In accordance with strict engineering standards, metrics are categorized by operational feasibility, distinguishing direct MVP telemetry from metrics requiring future longitudinal functionality or empirical psychometric calibration.

### 1. MVP Measurement Capabilities (Direct Operational Telemetry)

These metrics are instrumented directly within the core MVP release:

- **Assessment Completion:**
  - *Definition:* The proportion of initiated assessment sessions that are completed and submitted.
  - *Measurement:* Submitted assessment sessions divided by created assessment sessions.
  - *Purpose:* Evaluates session length feasibility and candidate friction.
- **Question Abandonment:**
  - *Definition:* The rate and distribution of candidate drop-offs during an assessment session.
  - *Measurement:* Telemetry logging of the question index, competency domain, and elapsed time at the moment a session is abandoned without resuming.
  - *Purpose:* Pinpoints specific questions or competencies causing fatigue, cognitive overload, or drop-out.
- **Learning Resource Engagement:**
  - *Definition:* Candidate interaction with recommended remediation content following assessment completion.
  - *Measurement:* Click-through events, outbound link tracking, and unique candidate visits to recommended resource URLs.
  - *Purpose:* Measures whether generated learning paths prompt immediate candidate action.
- **Learning Progress:**
  - *Definition:* Candidate advancement through the recommended remediation curriculum.
  - *Measurement:* Count and proportion of recommended learning steps marked complete via US-11 progress tracking.
  - *Purpose:* Verifies that candidates actively utilize the curriculum to address identified gaps.

### 2. Metrics Requiring Future Functionality or Empirical Validation

These metrics cannot be established in the initial MVP telemetry alone and depend on accumulated cohort data, psychometric item analysis, or post-MVP features:

- **Item Difficulty:**
  - *Definition:* The statistical difficulty level of each assessment question across candidate cohorts.
  - *Measurement Requirement:* Requires aggregated cohort response data ($p$-value: proportion of candidates answering correctly) to identify items that are excessively simple or excessively punitive.
- **Item Discrimination:**
  - *Definition:* The ability of a specific question to effectively differentiate between candidates with high overall proficiency and those with low proficiency.
  - *Measurement Requirement:* Requires psychometric item analysis (e.g., point-biserial correlation between item scores and overall competency scores across sample cohorts).
- **Assessment Reliability:**
  - *Definition:* The internal consistency and stability of the diagnostic assessment.
  - *Measurement Requirement:* Requires standard psychometric evaluation (e.g., Cronbach's alpha across competency sub-scales and test-retest reliability studies) across calibrated candidate populations.
- **Actual Competency Improvement:**
  - *Definition:* Verified skill advancement demonstrated by reduced competency deltas upon re-assessment after completing recommended remediation.
  - *Measurement Requirement:* Requires longitudinal assessment history tracking (US-12, deferred to P1) and repeat assessment cohort data over time.

*Standard-Setting Notice:* Numerical performance targets for these metrics are deliberately omitted at this stage. Targets will be established empirically following pilot cohort data collection.

---

## 7. Product Trade-offs

To guarantee delivery of a focused, reliable, and high-quality MVP, SkillGap has made explicit strategic exclusions:

### 1. Deferral of Recruiter Portal & Verified Candidate Screening
- **Decision:** Recruiter-facing workflows, candidate search directories, and institutional employer portals are excluded from the MVP and preserved in the post-MVP roadmap. The recruiter section and call-to-action are removed from the approved MVP homepage scope.
- **Strategic Rationale:** Introducing employer-facing hiring features before the assessment engine, psychometric reliability, and competency baselines are validated would risk exposing uncalibrated candidate evaluations. The MVP must prioritize candidate trust and diagnostic validity first.

### 2. Exclusion of Live Coding Sandboxes and Terminal Environments
- **Decision:** Assessments rely exclusively on scenario-based multiple-choice questions (QCM); live coding playgrounds and terminal execution sandboxes are explicitly excluded from the MVP.
- **Strategic Rationale:** Browser-based terminal sandboxes introduce severe infrastructural complexity, latency, security attack surfaces (container breakouts, arbitrary code execution), and high operational cost. Scenario-based QCM effectively measures architectural reasoning, configuration diagnosis, and troubleshooting logic at a fraction of the complexity.

### 3. Basic Admin Authorization (P0) Over Dynamic RBAC Management (P1)
- **Decision:** Endpoint security is enforced via basic JWT role checks (`ROLE_ADMIN`), deferring custom role creation and dynamic permission matrix UIs.
- **Strategic Rationale:** Securing administrative surfaces is a mandatory operational requirement (P0), but building a complex administrative RBAC configuration interface adds unnecessary overhead during the pilot phase when administrator personas are limited in number.

### 4. Pre-Seeded Resource Catalog (P0) Over Resource Management UI (P1)
- **Decision:** Learning resources are pre-seeded via an idempotent data loader outside database migrations, deferring the administrative resource management UI.
- **Strategic Rationale:** Candidates need immediate access to verified remediation content upon completing an assessment. Curating high-quality seed fixtures guarantees instant value, whereas an administrative UI is unnecessary until the catalog scales significantly.

---

## 8. Product Risks and Mitigations

| Risk Area | Specific Failure Mode | Severity | Strategic Mitigation |
| :--- | :--- | :--- | :--- |
| **Assessment Reliability** | Small item counts (2 baseline + 1-2 adaptive questions, max 24 questions) may suffer from item noise, candidate guessing, or insufficient psychometric discrimination. | High | Treat initial question counts and adaptive prioritization rules as pilot assumptions; track question abandonment and item-level response data; expand question banks iteratively with validated scenario items. |
| **Benchmark Validity** | Static role baselines synthesized from industry frameworks may diverge from specific employer requirements or rapidly evolving tech stacks. | Medium | Explicitly label baselines as framework-aligned reference profiles rather than universal standards; document traceable source references (CNCF, SRE, AWS/Azure, SFIA); plan empirical calibration studies. |
| **ML Recommendation Drift & Latency** | The ML inference service may experience cold-start delays, latency spikes, or distribution drift on novel competency profiles. | High | Mandate the observable deterministic fallback returning HTTP 200 with `recommendationSource` and `modelStatus` metadata; log structured execution context; monitor latency and fallback frequency via Prometheus metrics. |
| **Learning Resource Degradation** | External links in the pre-seeded catalog may suffer from link rot, content paywalls, or documentation obsolescence. | Medium | Decouple resource content from database schema migrations; record `verificationDate` on all seed items; implement automated link validation and periodic administrative reviews. |

---

## 9. Strategic Recommendations for Next Development Stages

1. **Conduct Empirical Calibration During Pilot Deployments:**
   Use the initial candidate cohort data to empirically calibrate question difficulty, item discrimination, session completion rates, and adaptive prioritization thresholds before formalizing psychometric standards.

2. **Formalize the Competency Dependency Schema:**
   Implement the dedicated `CompetencyDependency` relationship entity in the backend database with cycle detection algorithms (topological sort) before finalizing the ML recommendation service integration.

3. **Curate and Verify Seed Content:**
   Thoroughly audit the initial catalog of pre-seeded learning resources to ensure all external links, provider information, and difficulty ratings are active, accessible, and accurately mapped to competency levels.

4. **Prepare Seamless Handoff to UX Journey Mapping (Phase 3):**
   Structure Phase 3 (User Journey Mapping) around the candidate-first MVP flow, establishing clear screen states for role selection, untimed assessments, competency diagnostics, and learning path progress.
