# SkillGap UML Diagrams

This document collects the UML views that can be derived from the repository's product specification, user journeys, backlog, and OpenAPI contracts.

## Scope and implementation status

These diagrams primarily describe the specified MVP target system. The current implementation includes registration, JWT login, profile lookup, profession and competency administration, public profession catalog/detail views, persisted learner target-profession selection, learning resource catalog management, and ML-driven learning recommendations. Catalog reads are public, while resource create, update, and status changes are restricted to administrators. Assessment, result, and progress flows remain target-state designs. The backend API contract defines the implemented identity, framework, resource catalog, and recommendation operations alongside planned assessment operations and the contracted US-15 user access governance operations; the ML API contract defines health, gap prediction, and learning-path recommendation.

Solid relationships and messages below represent documented domain relationships or specified flows. Notes mark design-level concepts where the repository has no implementation or complete API contract. Recruiter functionality is excluded from MVP. US-15 is limited to administration of the fixed `LEARNER` and `ADMIN` roles, immediate invalidation of stale sessions after an effective role change, and immutable role-change audit history. Dynamic role creation and permission matrices remain outside its scope. Assessment history comparison and analytics remain post-MVP.

## 1. Class diagram

Conceptual domain model for the MVP. It combines API schemas and the documented persistence/domain requirements; it is not a diagram of existing Java entity classes.

```mermaid
classDiagram
    direction LR

    class User {
      +int id
      +string email
      +string passwordHash
      +string fullName
      +UserRole role
      +int securityVersion
      +int version
      +int targetJobId [0..1]
    }
    class UserRole {
      <<enumeration>>
      LEARNER
      ADMIN
    }
    class AdministrativeAuditLog {
      +int id
      +AdministrativeAction action
      +int administratorId
      +string administratorFullName
      +string administratorEmail
      +int targetUserId
      +string targetUserFullName
      +string targetUserEmail
      +UserRole previousRole
      +UserRole newRole
      +datetime occurredAt
    }
    class AdministrativeAction {
      <<enumeration>>
      USER_ROLE_CHANGED
    }
    class Job {
      +int id
      +string title
      +string description
      +string category
    }
    class Skill {
      +int id
      +string name
      +string description
    }
    class SkillExpectation {
      +int targetLevel
    }
    class Question {
      +int id
      +string prompt
      +int difficulty
      +bool active
    }
    class QuestionOption {
      +int id
      +string text
      +bool correct
    }
    class Assessment {
      +int id
      +AssessmentStatus status
      +datetime startedAt
      +datetime submittedAt
    }
    class AssessmentStatus {
      <<enumeration>>
      ACTIVE
      PAUSED
      SUBMITTED
      EXPIRED
    }
    class AssessmentQuestion {
      +int sequence
      +bool adaptiveFollowUp
    }
    class Answer {
      +int id
      +datetime savedAt
    }
    class SkillScore {
      +int currentLevel
      +int targetLevel
      +int gap
    }
    class AssessmentResult {
      +float overallScorePercent
      +datetime calculatedAt
    }
    class LearningResource {
      +string courseId
      +string title
      +string provider
      +string url
      +int estimatedHours
      +Difficulty difficulty
      +string language
      +string accessInformation
      +date verifiedAt
    }
    class Difficulty {
      <<enumeration>>
      BEGINNER
      INTERMEDIATE
      ADVANCED
    }
    class LearningPath {
      +int id
      +string recommendationSource
      +string modelStatus
      +datetime generatedAt
    }
    class LearningPathItem {
      +int position
      +float confidenceScore
      +bool completed
      +datetime completedAt
    }
    class ModelVersion {
      +string version
      +string status
      +datetime promotedAt
    }

    User --> UserRole : has
    AdministrativeAuditLog --> AdministrativeAction : records
    AdministrativeAuditLog --> UserRole : captures role transition
    AdministrativeAuditLog "0..*" --> "1" User : administrator
    AdministrativeAuditLog "0..*" --> "1" User : target account
    User "0..*" --> "0..1" Job : selects target
    Job "1" *-- "1..*" SkillExpectation : defines baseline
    SkillExpectation "0..*" --> "1" Skill : measures
    Skill "0..*" --> "0..*" Skill : requires prerequisite
    Question "0..*" --> "1" Skill : assesses
    Question "1" *-- "2..*" QuestionOption : offers
    User "1" --> "0..*" Assessment : takes
    Assessment "0..*" --> "1" Job : targets
    Assessment "1" *-- "1..*" AssessmentQuestion : contains
    AssessmentQuestion "0..*" --> "1" Question : references
    AssessmentQuestion "1" --> "0..1" Answer : receives
    Answer "0..*" --> "1" QuestionOption : selects
    Assessment "1" *-- "0..1" AssessmentResult : produces
    AssessmentResult "1" *-- "1..*" SkillScore : summarizes
    SkillScore "0..*" --> "1" Skill : scored skill
    User "1" --> "0..*" LearningPath : receives
    LearningPath "0..*" --> "0..1" AssessmentResult : based on
    LearningPath "1" *-- "1..*" LearningPathItem : orders
    LearningPathItem "0..*" --> "1" Skill : develops
    LearningPathItem "0..*" --> "0..*" LearningResource : recommends
    LearningResource "0..*" --> "0..*" Skill : mapped to
    LearningPath "0..*" --> "0..1" ModelVersion : produced by
```

**Modeling notes:** `AssessmentQuestion` captures the selected question set and ordering for an individual session. The product documentation requires server-persisted answers, adaptive follow-up allocation, and an acyclic competency prerequisite graph. Exact persistence fields and scoring formulas are not specified by the current schemas, so they are intentionally not invented here. The ML contract currently returns course recommendations but does not expose every resource-catalog field shown above. The backend resource schemas use `id`, `accessType`, and `verificationDate` where this conceptual diagram still uses `courseId`, `accessInformation`, and `verifiedAt`; the backend contract is authoritative for persistence.

## 2. Use case diagram

This is the target MVP boundary. Internal ML/DevOps operators interact with delivery and operations tooling, not an end-user SkillGap application UI. The ML service is a supporting system actor.

```mermaid
flowchart LR
    learner["Learner / Candidate"]
    admin["Platform Administrator"]
    ml["ML Recommendation Service (System Actor)"]

    subgraph skillgap["SkillGap platform"]
      ucRegister([Register account])
      ucLogin([Sign in and receive JWT])
      ucProfile([View profile])
      ucBrowse([Browse target jobs and skill baselines])
      ucSelect([Select target job])
      ucStart([Start assessment])
      ucAnswer([Answer scenario questions])
      ucSave([Save and resume assessment])
      ucSubmit([Submit assessment])
      ucScore([Calculate skill levels and gaps])
      ucRecommend([Generate prioritized learning path])
      ucTrack([Track learning progress])
      ucRetake([Retake assessment and preserve results])
      ucManageJobs([Manage jobs and competency baselines])
      ucManageQuestions([Manage question bank])
      ucManageResources([Manage learning resources])
      ucManageAccess([Assign fixed user roles])
      ucReviewAudit([Review role-change audit history])
      ucValidateDag([Validate prerequisite graph])
    end

    learner --> ucRegister
    learner --> ucLogin
    learner --> ucProfile
    learner --> ucBrowse
    learner --> ucSelect
    learner --> ucStart
    learner --> ucAnswer
    learner --> ucSave
    learner --> ucSubmit
    learner --> ucRecommend
    learner --> ucTrack
    learner --> ucRetake
    admin --> ucLogin
    admin --> ucManageJobs
    admin --> ucManageQuestions
    admin --> ucManageResources
    admin --> ucManageAccess
    admin --> ucReviewAudit
    admin --> ucValidateDag
    ucRecommend --- ml

    ucStart -. "<<include>>" .-> ucSelect
    ucSubmit -. "<<include>>" .-> ucScore
    ucRecommend -. "<<include>>" .-> ucScore
    ucManageJobs -. "<<include>>" .-> ucValidateDag
    ucManageAccess -. "<<include>>" .-> ucReviewAudit
```

`Save and resume assessment` and `Track learning progress` are explicit product requirements, but their backend operations are absent from the current OpenAPI contract. Resource catalog administration is available through the backend API; only its dedicated Angular management interface remains P1, so it is shown for scope visibility and should not be read as a committed MVP UI.

## 3. Sequence diagrams

### 3.1 Registration and login

```mermaid
sequenceDiagram
    autonumber
    actor Learner
    participant UI as Angular frontend
    participant API as Spring Boot API
    participant DB as PostgreSQL

    Learner->>UI: Submit registration details
    UI->>API: POST /api/v1/auth/register
    API->>API: Validate email and password
    API->>DB: Check email uniqueness
    alt Email already exists
      DB-->>API: Existing account found
      API-->>UI: 409 Conflict (ProblemDetail)
      UI-->>Learner: Show registration error
    else New email
      API->>DB: Create learner account with password hash
      DB-->>API: User created
      API-->>UI: 201 UserResponse
      UI-->>Learner: Registration complete
    end
    Learner->>UI: Submit login credentials
    UI->>API: POST /api/v1/auth/login
    API->>DB: Load account by email
    DB-->>API: Account record
    API->>API: Verify password and issue JWT
    alt Credentials valid
      API-->>UI: 200 AuthResponse (token, expiry, user)
      UI-->>Learner: Authenticated session
    else Credentials invalid
      API-->>UI: 401 (ProblemDetail)
      UI-->>Learner: Show sign-in error
    end
```

### 3.2 Assessment from role selection through scoring

```mermaid
sequenceDiagram
    autonumber
    actor Learner
    participant UI as Angular frontend
    participant API as Spring Boot API
    participant DB as PostgreSQL

    Learner->>UI: Browse jobs
    UI->>API: GET /api/v1/jobs
    API->>DB: Load available jobs
    DB-->>API: Job records
    API-->>UI: 200 JobResponse[]
    Learner->>UI: Select job
    UI->>API: GET /api/v1/jobs/{id}
    API->>DB: Load job and skill expectations
    DB-->>API: Job detail and target levels
    API-->>UI: 200 JobDetailResponse
    Learner->>UI: Confirm target profession
    UI->>API: PUT /api/v1/users/me/target-job (jobId), Bearer JWT
    API->>API: Authorize learner and validate active job
    API->>DB: Persist users.target_job_id
    DB-->>API: Updated learner profile
    API-->>UI: 200 UserResponse
    Learner->>UI: Start assessment
    UI->>API: POST /api/v1/assessments/start (jobId), Bearer JWT
    API->>API: Authorize learner and validate job
    API->>DB: Create session and select questions
    DB-->>API: Assessment and question set
    API-->>UI: 201 AssessmentSessionResponse
    loop Each presented question
      Learner->>UI: Choose an option
      Note over UI,API: The current submit contract has no per-answer autosave endpoint.
    end
    Learner->>UI: Submit answers
    UI->>API: POST /api/v1/assessments/{id}/submit (answers), Bearer JWT
    API->>API: Validate session and submitted answers
    API->>DB: Load question keys and target skill levels
    DB-->>API: Scoring inputs
    API->>API: Calculate overall score and per-skill levels/gaps
    API->>DB: Persist answers and assessment result
    DB-->>API: Persisted result
    API-->>UI: 200 AssessmentResultResponse
    UI-->>Learner: Display competency diagnostic
```

Adaptive follow-up selection and the scoring method are described in product documentation, but the exact algorithm is not defined in the API schemas. The diagram therefore leaves them as internal operations rather than assigning invented rules.

### 3.3 Gap prediction and learning-path recommendation

```mermaid
sequenceDiagram
    autonumber
    actor Learner
    participant Nginx as Edge Nginx Gateway
    participant UI as Angular Frontend
    participant API as Spring Boot API
    participant DB as PostgreSQL
    participant ML as FastAPI ML Service
    participant Redis as Redis 7 (Inference Cache)
    participant Rules as Spring Boot Rule Engine

    Learner->>UI: Open recommendations for assessment result
    UI->>Nginx: GET /api/v1/recommendations (JWT Bearer)
    Nginx->>API: Reverse-proxy to Spring Boot
    API->>DB: Load learner, target job, skill results, dependency DAG, resources
    DB-->>API: Assessment and recommendation inputs
    
    API->>ML: POST /api/v1/predict-gaps
    ML->>Redis: Check cached gap score (Key: ml:gaps:{job}:{scoresHash}:{ver})
    alt Cache Hit (<2ms)
      Redis-->>ML: Return cached priority gaps
    else Cache Miss
      ML->>ML: Compute model inference
      ML->>Redis: SETEX ml:gaps:{key} 86400 (TTL 24h)
    end
    alt ML Service Healthy
      ML-->>API: 200 GapPredictionResponse
    else ML Service Unavailable / Timeout (>2500ms)
      API->>Rules: Calculate deterministic priority gaps
      Rules-->>API: Gap priorities and fallback metadata
    end

    API->>ML: POST /api/v1/recommend-learning-path (prioritySkillIds)
    ML->>Redis: Check cached path (Key: ml:rec:{job}:{skillsHash}:{ver})
    alt Cache Hit (<2ms)
      Redis-->>ML: Return cached curriculum
    else Cache Miss
      ML->>ML: Rank resources using validated prerequisite DAG
      ML->>Redis: SETEX ml:rec:{key} 86400 (TTL 24h)
    end
    alt Recommendation Model Healthy
      ML-->>API: 200 LearningPathResponse
    else Recommendation Model Unavailable / Timeout (>2500ms)
      API->>Rules: Build deterministic path using validated prerequisite DAG
      Rules-->>API: Ordered recommendations, RULE_ENGINE provenance
    end

    API->>API: Merge scores, resources, provenance, and model status
    API->>DB: Persist learning path
    DB-->>API: Saved path
    API-->>Nginx: 200 OK (LearningPathResponse)
    Nginx-->>UI: Return response
    UI-->>Learner: Show ordered milestones and provenance
```

The backend recommendation proxy/response is implemented: `POST /api/v1/recommendations` returns `LearningPathResponse` with `recommendationSource`, `modelStatus`, `modelVersion` and per-module `confidenceScore`. Deterministic fallback metadata (`RULE_ENGINE`, `DEGRADED`) remains specified by `PRODUCT.md` and is delivered by US-09.

### 3.4 Learning progress update

```mermaid
sequenceDiagram
    autonumber
    actor Learner
    participant UI as Angular frontend
    participant API as Spring Boot API
    participant DB as PostgreSQL

    Learner->>UI: Mark a learning module complete
    UI->>API: Update module completion (designed operation), Bearer JWT
    API->>API: Authorize learner and validate path ownership
    API->>DB: Persist completion state and timestamp
    DB-->>API: Updated milestone
    API-->>UI: Updated progress (designed response)
    UI-->>Learner: Refresh completion status
```

The frontend domain component defines a completion toggle, but no progress endpoint is currently defined by the backend API contract.

### 3.5 Administrative role change and session invalidation

```mermaid
sequenceDiagram
    autonumber
    actor Admin as Administrator
    participant UI as Angular frontend
    participant API as Spring Boot API
    participant DB as PostgreSQL
    participant Target as Target user's client

    Admin->>UI: Confirm another user's role replacement
    UI->>API: PUT /api/v1/admin/users/{id}/role, Bearer JWT
    API->>DB: Load administrator and target account
    DB-->>API: Current roles and versions
    API->>API: Verify ADMIN authority and reject self-change
    alt Unauthorized, self-change, or stale update
      API-->>UI: 401, 403, or 409 ProblemDetail
      UI-->>Admin: Preserve state and show recovery guidance
    else Effective role change
      API->>DB: Update role and increment security version
      API->>DB: Insert audit entry with identity snapshots
      Note over API,DB: User update and audit insert share one transaction
      DB-->>API: Transaction committed
      API-->>UI: 200 AdminUserResponse
      UI-->>Admin: Role updated; existing sessions invalidated
    end
    Target->>API: Request with pre-change JWT
    API->>DB: Compare JWT role/security version with account
    DB-->>API: Current account security state
    API-->>Target: 401 /problems/session-invalidated
    Target-->>Target: End session and show sign-in guidance
```

The security-version comparison prevents a token issued before a role change from becoming valid again if the account later returns to its previous role. It also ensures that demotion removes administrative access immediately rather than waiting for token expiry.

## 4. Activity diagrams

Mermaid flowcharts are used to represent UML activity control flow, with decisions and guards shown explicitly.

### 4.1 Learner assessment activity

```mermaid
flowchart TD
    start((Start)) --> Auth{Authenticated?}
    Auth -- No --> RegisterLogin[Register or sign in]
    RegisterLogin --> Browse
    Auth -- Yes --> Browse[Browse target jobs]
    Browse --> Select[Select target job]
    Select --> LoadBaseline[Load job competency baseline]
    LoadBaseline --> Begin[Start assessment session]
    Begin --> Present[Present next scenario question]
    Present --> Answer[Select answer]
    Answer --> Enough{Enough diagnostic information?}
    Enough -- No, and below 24-question cap --> Adaptive[Select adaptive follow-up]
    Adaptive --> Present
    Enough -- Yes --> Submit[Submit answers]
    Enough -- No, cap reached --> Submit
    Submit --> Validate{Answers valid and session active?}
    Validate -- No --> Error[Show validation or session error]
    Error --> Present
    Validate -- Yes --> Score[Calculate per-skill levels and gaps]
    Score --> Save[Persist answers and assessment result]
    Save --> Report[Show competency diagnostic]
    Report --> End((End))
    Present -. "Pause session" .-> Pause[Pause or leave session]
    Pause -. "Resume within 30 days" .-> Present
    Pause -. "Inactive over 30 days" .-> Expired[Warn and offer a fresh session]
    Expired --> Begin
```

*Note: Pause/resume and per-answer autosave are specified in product documentation, but corresponding API endpoints are pending contract definition.*

### 4.2 Recommendation and remediation activity

```mermaid
flowchart TD
    start((Start)) --> Load[Load assessment result and target role]
    Load --> Predict[Request priority gap prediction]
    Predict --> ModelAvailable{ML model available within latency limit?}
    ModelAvailable -- Yes --> ModelGaps[Use model gap priorities]
    ModelAvailable -- No --> RuleGaps[Calculate deterministic gap priorities]
    ModelGaps --> Skills
    RuleGaps --> Skills[Select priority skills]
    Skills --> Recommend[Request learning recommendations]
    Recommend --> RecAvailable{Recommendation model available?}
    RecAvailable -- Yes --> Ranked[Rank recommended resources]
    RecAvailable -- No --> RulePath[Build path using deterministic rules]
    Ranked --> Order
    RulePath --> Order[Order modules by validated prerequisite DAG]
    Order --> Persist[Persist path and source/status metadata]
    Persist --> Display[Display milestones and resources]
    Display --> Complete{Learner completes a module?}
    Complete -- Yes --> Record[Record progress]
    Record --> More{More modules?}
    Complete -- No --> More
    More -- Yes --> Display
    More -- No --> End((End))
```

### 4.3 Administrative content curation activity

```mermaid
flowchart TD
    start((Start)) --> Login[Administrator signs in]
    Login --> Authorized{JWT role is ADMIN?}
    Authorized -- No --> Denied[Return unauthorized or forbidden response]
    Denied --> End((End))
    Authorized -- Yes --> Choose[Choose jobs, competency baselines, questions, or learning resources]
    Choose --> Edit[Create or update content]
    Edit --> Validate[Validate required fields and references]
    Validate --> Valid{Valid?}
    Valid -- No --> Feedback[Return validation errors]
    Feedback --> Edit
    Valid -- Yes --> Persist[Persist curated content]
    Persist --> Notify[Return successful update]
    Notify --> End
```

The corresponding administration endpoints and authorization guards for jobs, competencies, and questions are backlog and product requirements; the backend OpenAPI contract defines the learning resource administration endpoints, while the dedicated resource management UI is post-MVP.

### 4.4 Administrative role governance activity

```mermaid
flowchart TD
    start((Start)) --> Login[Administrator signs in]
    Login --> List[Search or filter user accounts]
    List --> Choose[Choose another account and a fixed role]
    Choose --> Confirm[Confirm previous and requested roles]
    Confirm --> Authorized{Still authorized and not self-targeting?}
    Authorized -- No --> Denied[Return RFC 9457 forbidden response]
    Denied --> End((End))
    Authorized -- Yes --> Current{Role change is effective and version current?}
    Current -- No --> Conflict[Return RFC 9457 conflict response]
    Conflict --> List
    Current -- Yes --> Persist[Atomically update role and security version]
    Persist --> Audit[Insert immutable audit entry]
    Audit --> Refresh[Refresh user and audit ledgers]
    Refresh --> End
```

### 4.5 ML model promotion activity

```mermaid
flowchart TD
    start((Start)) --> Train[Train candidate model]
    Train --> Track[Record experiment and model version]
    Track --> Evaluate[Evaluate candidate on held-out data]
    Evaluate --> Compare[Compare against baseline and active model]
    Compare --> Gate{All predefined quality thresholds met?}
    Gate -- No --> Reject[Reject candidate and retain active model]
    Reject --> End((End))
    Gate -- Yes --> Version[Version approved model]
    Version --> Promote[Promote candidate to serving]
    Promote --> Monitor[Monitor quality and service metrics]
    Monitor --> End
```

This flow is based on the MLOps user stories and specification; training, evaluation, tracking, and deployment code is not present in the current ML service scaffold.

## 5. Coverage and known contract gaps

| Capability | Source of truth | Current implementation/contract status |
| --- | --- | --- |
| Registration, login, profile, jobs, assessment start and submit | `backend-api.yaml` | Registration, login, profile and jobs implemented; assessment start and submit remain contract-only |
| Gap prediction and learning-path recommendation | `ml-service-api.yaml` | Implemented: content-based TF-IDF relevance model, gap severity arithmetic, Redis inference cache, backend orchestration through `POST /api/v1/recommendations` |
| Admin job/question management | Backlog and product specification | Profession and competency administration implemented; question bank has no backend endpoints or UI route |
| Autosave and pause/resume | User journey and product specification | No per-answer persistence or resume endpoints in backend contract |
| Learning-path proxy and deterministic fallback telemetry | `PRODUCT.md`, ML contract, user journey | Model path implemented with `recommendationSource`/`modelStatus`/`modelVersion` telemetry; deterministic fallback remains US-09 |
| Learning progress tracking | User journey and frontend domain component | No backend progress endpoint in contract |
| Competency dependency DAG | `PRODUCT.md`, dependency architecture docs | Required domain behavior; no API schema or implementation currently present |
| Fixed-role user access governance and audit history | `backend-api.yaml`, US-15 | Contract defined; backend and Angular implementation pending contract approval |
| Model training/evaluation/promotion | MLOps stories and product specification | Design requirement only; no fitted supervised model or dataset exists yet |
