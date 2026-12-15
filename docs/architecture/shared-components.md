# Shared Angular UI Components & Architecture

## 1. Directory Structure & Component Placement Guide

SkillGap enforces a strict three-tier component architecture to prevent component bloat and maintain clear domain boundaries:

```text
frontend/src/app/
├── shared/
│   ├── ui/                  # Tier 1: Generic Shared UI Foundations
│   │   ├── page-header/     # Page titles, breadcrumbs, action slots
│   │   ├── status-indicator/# Micro-radius status chips (critical, moderate, ready, neutral, info)
│   │   ├── form-field/      # Accessible form field wrapper (label, error, hint, aria-describedby, aria-invalid)
│   │   ├── empty-state/     # Zero-data guidance containers
│   │   ├── error-state/     # RFC 7807 error problem detail cards with optional retry
│   │   └── confirm-dialog/  # Centralized PrimeNG ConfirmDialog shell host
│   │
│   └── domain/              # Tier 2: SkillGap Domain-Specific Components
│   │   ├── skill-level/     # Discrete L1-L5 capability badge & indicators
│   │   ├── competency-stepper/ # 5-level linear capability micro-stepper
│   │   ├── skill-gap/       # Triple metric gap comparison (delta levels & status)
│   │   ├── competency-result-row/ # Diagnostic evidence row composing level, stepper, gap & rationale
│   │   ├── assessment-progress/ # Assessment telemetry bar (budget, index, topic)
│   │   ├── assessment-save-status/ # Autosave state machine indicator
│   │   ├── learning-milestone/ # DAG prerequisite milestone node
│   │   └── provenance-indicator/ # Recommendation provenance & derivation badge
│
└── pages/                   # Tier 3: Feature & Workflow Page Views
    ├── home/                # Landing hero & role benchmark catalog
    ├── learning-path/       # Ordered learning curriculum runner (roadmap + milestone completion)
    └── ...                  # Future candidate, assessment, and admin feature routes
```

### Developer Placement Rules
1. **Generic Shared UI (`src/app/shared/ui/`)**:
   - Place components here if they are completely agnostic of SkillGap domain concepts (e.g. headers, inputs, empty states, error containers).
   - Never import domain models or assessment logic into `shared/ui/`.
2. **SkillGap Domain Components (`src/app/shared/domain/`)**:
   - Place components here if they model core SkillGap concepts (L1-L5 levels, gap deltas, assessment sessions, learning DAGs, recommendation provenance).
   - Domain components must derive states from foundational inputs (`observedLevel`, `targetLevel`) rather than accepting redundant or contradictory state flags.
3. **Feature Pages (`src/app/pages/`)**:
   - Place routed components, dashboards, and multi-step workflows here.
   - Assemble pages by composing components from `shared/ui/` and `shared/domain/`.

---

## 2. Group A Component API & Usage

### 2.1 PageHeaderComponent
- **Import:** `import { PageHeaderComponent } from '../shared/ui/page-header/page-header.component';`
- **Inputs:**
  - `title` (`string`, required): Page title rendered with 700 weight in Inter (`text-2xl sm:text-3xl font-bold`).
  - `description` (`string`, optional): Contextual explanation.
  - `eyebrow` (`string`, optional): Monospaced uppercase category tag.
- **Slots:**
  - `[actions]`: Projected primary or secondary action buttons (`p-button`).
  - `[metadata]`: Projected metadata chips or status tags.
- **Usage Example:**
```html
<app-page-header
  title="DevOps & Site Reliability Engineer"
  description="Cloud & Infrastructure baseline competency profile."
  eyebrow="ROLE CATALOG">
  <div actions>
    <p-button label="Run Assessment" icon="pi pi-arrow-right" severity="primary"></p-button>
  </div>
  <div metadata>
    <app-status-indicator variant="info" label="8 Standard Skills"></app-status-indicator>
  </div>
</app-page-header>
```

---

### 2.2 StatusIndicatorComponent
- **Import:** `import { StatusIndicatorComponent } from '../shared/ui/status-indicator/status-indicator.component';`
- **Inputs:**
  - `variant` (`'danger' | 'warning' | 'success' | 'neutral' | 'info'`, default `'neutral'`): Determines semantic colors and glyphs matching DESIGN.md tokens:
    - `danger`: Border `#FCA5A5` (`border-red-200`), background `#FFFFFF` (`bg-surface-0`), text `#DC2626` (`text-red-600`), glyph `[!]`.
    - `warning`: Border `#FCD34D` (`border-amber-300`), background `#FFFFFF` (`bg-surface-0`), text `#B45309` (`text-amber-700`), glyph `[-]`.
    - `success`: Border `#6EE7B7` (`border-emerald-300`), background `#FFFFFF` (`bg-surface-0`), text `#047857` (`text-emerald-700`), glyph `[o]`.
    - `neutral`: Border `#E2E8F0` (`border-surface-200`), background `#F8FAFC` (`bg-surface-50`), text `#475569` (`text-surface-600`).
    - `info`: Border `#93C5FD` (`border-blue-200`), background `#FFFFFF` (`bg-surface-0`), text `#1D4ED8` (`text-primary`), glyph `[i]`.
  - `label` (`string`, required): Display text in JetBrains Mono.
  - `glyph` (`string`, optional): Custom glyph prefix.
  - `icon` (`string`, optional): PrimeIcon class (e.g., `pi pi-check`).
  - `showGlyph` (`boolean`, default `true`): Toggles prefix glyph visibility.
  - `dynamic` (`boolean`, default `false`): Toggles live announcements. When `true`, exposes `role="status"` and `aria-live="polite"`. When `false` (static indicators), omits live status attributes to keep the accessibility tree clean.
- **Geometry:** 1px border, 2px radius (`rounded-xs`), 12px minimum font (`text-xs font-mono font-semibold`), zero pill rounding.
- **Usage Example:**
```html
<app-status-indicator variant="danger" label="Priority Alert"></app-status-indicator>
<app-status-indicator variant="success" label="Active State"></app-status-indicator>
<app-status-indicator variant="neutral" label="Saving answer..." [dynamic]="true"></app-status-indicator>
```

---

### 2.3 FormFieldComponent
- **Import:** `import { FormFieldComponent } from '../shared/ui/form-field/form-field.component';`
- **Inputs:**
  - `label` (`string`, optional): Form label text associated with the control.
  - `forId` (`string`, optional): Associates label with the contained input control.
  - `required` (`boolean`, default `false`): Renders red asterisk indicator.
  - `hint` (`string`, optional): Supporting instructional copy.
  - `error` (`string`, optional): Error message rendered with alert semantics (`role="alert"`).
- **Accessibility Invariants:**
  - Automatically associates `aria-describedby` on the inner control, pointing to `${forId}-error` when an error is present or `${forId}-hint` when a hint is present.
  - Automatically sets `aria-invalid="true"` on the control when `error` is populated, and removes it when error is resolved.
  - Supports standard HTML controls as well as PrimeNG form controls (`pInputText`, `p-dropdown`, `p-password`).
- **Usage Example:**
```html
<app-form-field
  label="Target Role Identifier"
  forId="role-id"
  [required]="true"
  hint="Select from registered active roles"
  [error]="roleControl.invalid && roleControl.touched ? 'Role is required' : ''">
  <input pInputText id="role-id" formControlName="roleId" class="w-full" />
</app-form-field>
```

---

### 2.4 EmptyStateComponent
- **Import:** `import { EmptyStateComponent } from '../shared/ui/empty-state/empty-state.component';`
- **Inputs:**
  - `title` (`string`, required): Primary headline.
  - `description` (`string`, required): Informative remediation text.
  - `icon` (`string`, default `'pi pi-inbox'`): PrimeIcon identifier.
  - `actionLabel` (`string`, optional): Built-in button label.
- **Outputs:**
  - `(actionClick)`: Event emitted when action button is clicked.
- **Slots:**
  - `[action]`: Custom projected trigger button.
- **Usage Example:**
```html
<app-empty-state
  title="No Incomplete Assessments"
  description="You have completed all assigned assessments. Browse role catalog to start a new diagnostic session."
  icon="pi pi-check-circle"
  actionLabel="Browse Roles"
  (actionClick)="navigateToCatalog()">
</app-empty-state>
```

---

### 2.5 ErrorStateComponent
- **Import:** `import { ErrorStateComponent } from '../shared/ui/error-state/error-state.component';`
- **Inputs:**
  - `title` (`string`, required): Error summary.
  - `message` (`string`, required): RFC 7807 problem detail description.
  - `statusCode` (`number`, optional): HTTP status code (e.g. `409`, `404`, `500`).
  - `actionLabel` (`string`, optional): Action button text. **Optional:** The action button is rendered only when `actionLabel` is explicitly provided.
- **Outputs:**
  - `(retry)`: Event emitted when retry button is clicked.
- **Usage Example:**
```html
<!-- Read-only problem notice without retry action -->
<app-error-state
  title="Session Expired"
  message="Your draft assessment session exceeded the 30-day inactivity threshold."
  [statusCode]="409">
</app-error-state>

<!-- Recoverable error with retry action -->
<app-error-state
  title="Cluster Network Timeout"
  message="Unable to reach the scoring worker. Retrying may resolve transient network partitions."
  actionLabel="Retry Verification"
  (retry)="onRetryVerification()">
</app-error-state>
```

---

### 2.6 ConfirmDialogHostComponent & ConfirmationService
- **Host Component:** `import { ConfirmDialogHostComponent } from '../shared/ui/confirm-dialog/confirm-dialog-host.component';`
- **Service:** `ConfirmationService` from `primeng/api`.
- **Architectural Invariant:**
  - **Mount Exactly Once:** `<app-confirm-dialog-host></app-confirm-dialog-host>` is mounted **strictly once** in the root application shell ([app.component.html](file:///home/yassineamjad/skillgap/frontend/src/app/app.component.html)).
  - **Zero Duplicate Hosts:** Feature components, dialogs, and services must **never** mount additional `<app-confirm-dialog-host>` or `<p-confirmdialog>` elements. Duplicate hosts cause event duplication and race conditions.
  - **Shared Service:** Features simply inject the shared `ConfirmationService` and call `this.confirmationService.confirm({ ... })`.
- **Styling:** Adheres strictly to DESIGN.md Section 7.6 (6px radius `rounded-lg`, 1px `#E2E8F0` border, max-width 520px, `#0F172A` 40% backdrop scrim).
- **Usage Example:**
```typescript
constructor(private confirmationService: ConfirmationService) {}

pauseAssessment(): void {
  this.confirmationService.confirm({
    header: 'Pause Assessment Session?',
    message: 'Your answered questions are saved. You can resume at any time within 30 days.',
    icon: 'pi pi-exclamation-triangle',
    acceptLabel: 'Pause & Exit',
    rejectLabel: 'Continue Assessment',
    accept: () => this.exitToDashboard()
  });
}
```

---

## 3. Group B Component API & Usage (SkillGap Core Domain Indicators)

### 3.1 Domain Types & Architectural Boundary
- **Source File:** `frontend/src/app/shared/domain/competency.types.ts`
- **Backend Model vs. UI ViewModel Boundary:**
  - In backend OpenAPI schemas (`docs/api-contracts/backend-api.yaml`), `SkillScore.currentLevel` and `SkillExpectation.targetLevel` are strictly integers between 1 and 5.
  - The frontend never transmits proficiency levels to the backend during evaluation submission (`POST /assessments/:id/submit` accepts only question/option answers).
  - Observed scores are exclusively computed and returned by the server.
  - The nullable `ObservedLevel` (`CompetencyLevel | null`) exists strictly in the frontend presentation layer to represent unassessed competency states prior to evaluation. Fictitious "Level 0" is prohibited.

```typescript
export type CompetencyLevel = 1 | 2 | 3 | 4 | 5;
export type TargetLevel = CompetencyLevel;
export type ObservedLevel = CompetencyLevel | null;
export type GapSeverity = 'critical' | 'moderate' | 'ready' | 'unassessed';
```

---

### 3.2 SkillLevelIndicatorComponent
- **Import:** `import { SkillLevelIndicatorComponent } from '../shared/domain/skill-level/skill-level-indicator.component';`
- **Inputs:**
  - `level` (`ObservedLevel`, required): Mastery tier `1 | 2 | 3 | 4 | 5 | null`.
  - `variant` (`'observed' | 'target' | 'standalone'`, default `'standalone'`).
  - `showDescriptor` (`boolean`, default `false`): Appends official level rubric (e.g. `L4 (Proficient)`).
- **Invariants & Validation:**
  - If `variant="target"`, `level` cannot be `null` or `undefined`. An explicit fail-fast runtime assertion validates target integrity.
  - If `variant="observed"` and `level === null`, displays `"Observed: Unassessed"`.
  - Mandatory 12px minimum typography (`text-xs font-mono font-semibold`, 12px/16px line-height).
- **Accessibility:**
  - Assessed: `aria-label="<variant> Level <level> (<descriptor>)"`
  - Unassessed: `aria-label="<variant> Level: Unassessed"`
- **Usage Example:**
```html
<!-- Target benchmark tag -->
<app-skill-level-indicator [level]="4" variant="target" [showDescriptor]="true"></app-skill-level-indicator>

<!-- Observed candidate level -->
<app-skill-level-indicator [level]="2" variant="observed"></app-skill-level-indicator>

<!-- Unassessed observed level -->
<app-skill-level-indicator [level]="null" variant="observed"></app-skill-level-indicator>
```

---

### 3.3 CompetencyStepperComponent
- **Import:** `import { CompetencyStepperComponent } from '../shared/domain/competency-stepper/competency-stepper.component';`
- **Inputs:**
  - `observedLevel` (`ObservedLevel`, required): Candidate assessed level (`1 | 2 | 3 | 4 | 5 | null`).
  - `targetLevel` (`TargetLevel`, required): Expected benchmark (`1 | 2 | 3 | 4 | 5`).
- **Segment State Machine (5 segments for index 1..5):**
  - **Assessed (`observedLevel !== null`):**
    - $i \le \text{observedLevel}$: Solid attained segment (`bg-surface-900 border border-surface-900`).
    - $\text{observedLevel} < i \le \text{targetLevel}$: Measured deficit gap segment (`bg-surface-0 border border-dashed border-surface-400`).
    - $i > \max(\text{observedLevel}, \text{targetLevel})$: Empty unattained segment (`bg-surface-100 border border-surface-200`).
  - **Unassessed (`observedLevel === null`):**
    - Zero segments are filled as attained or deficit.
    - $i < \text{targetLevel}$: Neutral track segment (`bg-surface-50 border border-surface-200`).
    - $i === \text{targetLevel}$: Neutral target milestone indicator (`bg-surface-100 border border-surface-400`).
    - $i > \text{targetLevel}$: Neutral beyond-target segment (`bg-surface-100 border border-surface-200`).
- **Accessibility Contract:**
  - **Assessed:** Container exposes `role="meter"`, `aria-valuemin="1"`, `aria-valuemax="5"`, `aria-valuenow="observedLevel"`, and `aria-valuetext="Observed Level <observed> of 5, Target Level <target> of 5, Delta <delta> levels"`.
  - **Unassessed:** Container omits `role="meter"` and all `aria-value*` attributes. Exposes container `role="img"` with descriptive `aria-label="Unassessed competency. Target requirement is Level <target> (<Descriptor>) of 5."`
- **Usage Example:**
```html
<!-- Assessed Stepper -->
<app-competency-stepper [observedLevel]="2" [targetLevel]="4"></app-competency-stepper>

<!-- Unassessed Stepper with Target Marker -->
<app-competency-stepper [observedLevel]="null" [targetLevel]="3"></app-competency-stepper>
```

---

### 3.4 SkillGapIndicatorComponent
- **Import:** `import { SkillGapIndicatorComponent } from '../shared/domain/skill-gap/skill-gap-indicator.component';`
- **Inputs:**
  - `observedLevel` (`ObservedLevel`, required): Candidate assessed level (`1 | 2 | 3 | 4 | 5 | null`).
  - `targetLevel` (`TargetLevel`, required): Expected benchmark (`1 | 2 | 3 | 4 | 5`).
  - `displayMode` (`'full' | 'tag-only' | 'delta-only'`, default `'full'`).
- **Derived Domain Arithmetic & Generic Mapping:**
  - **Assessed State:**
    - $\Delta = \text{observedLevel} - \text{targetLevel}$
    - If $\Delta \le -2$: Domain `critical` $\to$ Generic `danger` (`[!] CRITICAL GAP`, `-2 Levels`).
    - If $\Delta === -1$: Domain `moderate` $\to$ Generic `warning` (`[-] MODERATE GAP`, `-1 Level`).
    - If $\Delta \ge 0$: Domain `ready` $\to$ Generic `success` (`[o] ROLE READY`, `0 Levels` or `+1 Level`).
  - **Unassessed State:**
    - Domain `unassessed` $\to$ Generic `neutral` (`UNASSESSED`, `—` em dash; never a fake negative deficit).
- **Decoupling Architecture:**
  - `StatusIndicatorComponent` remains strictly generic (`danger | warning | success | neutral | info`).
  - `SkillGapIndicatorComponent` encapsulates all delta math and maps domain states to generic visual variants.
- **Usage Example:**
```html
<!-- Assessed Gap Indicator -->
<app-skill-gap-indicator [observedLevel]="2" [targetLevel]="4" displayMode="full"></app-skill-gap-indicator>

<!-- Unassessed Gap Indicator -->
<app-skill-gap-indicator [observedLevel]="null" [targetLevel]="4" displayMode="full"></app-skill-gap-indicator>
```

---

### 3.5 Triple Metric Composition Example
```html
<div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 py-3 border-b border-surface-200">
  <div class="flex flex-col gap-1">
    <span class="text-sm font-semibold text-surface-900">Container Orchestration</span>
    <div class="flex items-center gap-2">
      <app-skill-level-indicator [level]="2" variant="observed"></app-skill-level-indicator>
      <span class="text-xs text-surface-300">|</span>
      <app-skill-level-indicator [level]="4" variant="target"></app-skill-level-indicator>
    </div>
  </div>

  <div class="flex items-center gap-4">
    <app-competency-stepper [observedLevel]="2" [targetLevel]="4"></app-competency-stepper>
    <app-skill-gap-indicator [observedLevel]="2" [targetLevel]="4" displayMode="full"></app-skill-gap-indicator>
  </div>
</div>
```

---

## 4. Group C Component API & Usage (Workflow Telemetry & Curriculum Primitives)

### 4.1 AssessmentProgressComponent
- **Import:** `import { AssessmentProgressComponent } from '../shared/domain/assessment-progress/assessment-progress.component';`
- **Inputs:**
  - `currentIndex` (`number | null`, optional): 1-based display index for active question ($1 \le \text{currentIndex} \le N$). When null or `<= 0`, displays `"Loading session..."`.
  - `totalQuestions` (`number | null`, optional): Actual question count from session metadata (`session.questions.length`). When null, progress remains indeterminate. When `0`, displays `"No questions"`.
  - `competencyTopic` (`string | null`, optional): Name of active competency domain (e.g. `"Container Orchestration"`).
- **Progress & Boundary Semantics:**
  - When `currentIndex > totalQuestions`, displays `"Question N of N (Complete)"` and clamps progressbar value to 100%.
  - When `totalQuestions === 0`, renders `"No questions"` notice and omits the progressbar element to prevent invalid accessibility ranges.
  - When `totalQuestions === null`, renders an animated indeterminate progress bar.
- **Accessibility:**
  - `role="progressbar"` and all ARIA attributes are mounted directly on the inner progress bar track element:
    - Determinate: `aria-valuenow="currentIndex"`, `aria-valuemin="1"`, `aria-valuemax="totalQuestions"`, `aria-valuetext="Question <N> of <Total>, Competency: <Topic>"`.
    - Indeterminate: `aria-valuetext="Question <N>, Competency: <Topic>"`, omitting value min/max.
- **Usage Example:**
```html
<!-- Determinate Progress -->
<app-assessment-progress
  [currentIndex]="7"
  [totalQuestions]="18"
  competencyTopic="Container Orchestration">
</app-assessment-progress>

<!-- Indeterminate Session Progress -->
<app-assessment-progress
  [currentIndex]="1"
  [totalQuestions]="null"
  competencyTopic="Linux & Shell">
</app-assessment-progress>
```

---

### 4.2 AssessmentSaveStatusComponent
- **Import:** `import { AssessmentSaveStatusComponent } from '../shared/domain/assessment-save-status/assessment-save-status.component';`
- **Inputs:**
  - `status` (`'idle' | 'saving' | 'saved' | 'failed'`, required): Current autosave state.
  - `lastSavedText` (`string | null`, optional): Caller-provided formatted timestamp (e.g. `"14:32:05"`).
  - `errorMessage` (`string`, default `'Save failed'`): Error description label.
  - `allowRetry` (`boolean`, default `false`): Controls visibility of inline retry trigger.
- **Outputs:**
  - `(retry)`: Event emitted when user clicks the retry button.
- **Invariants & Non-Duplication Accessibility:**
  - The retry button is rendered strictly when `status === 'failed'` AND `allowRetry === true`.
  - When `status === 'failed'`, the outer container carries `role="alert"`, while the inner status indicator receives `[dynamic]="false"`, preventing duplicate assistive technology announcements.
  - When `status === 'saving'` or `'saved'`, the outer container has no alert role, and the inner status indicator manages polite live announcements (`[dynamic]="true"`).
- **Usage Example:**
```html
<!-- Live Autosave Status -->
<app-assessment-save-status
  status="saved"
  lastSavedText="14:32:05">
</app-assessment-save-status>

<!-- Failed Save with Retry Trigger -->
<app-assessment-save-status
  status="failed"
  [allowRetry]="true"
  (retry)="onRetrySave()">
</app-assessment-save-status>
```

---

### 4.2.1 AssessmentCompetencyStepperComponent
- **Import:** `import { AssessmentCompetencyStepperComponent } from '../shared/domain/competency-stepper/assessment-competency-stepper.component';`
- **Inputs:**
  - `steps` (required): Ordered competency items containing `skillId`, `skillName`, `state`, `answeredQuestionCount`, and `questionCount`.
  - `activeSkillId` (`number | null`, default `null`): Competency containing the currently displayed question.
- **Outputs:**
  - `(select)`: Emits the selected competency ID so the assessment runner can navigate to its first question.
- **State & Accessibility:**
  - Each step uses `NOT_STARTED`, `IN_PROGRESS`, or `COMPLETED` and announces answered/total question counts.
  - The active competency receives `aria-current="step"`; navigation is exposed as a labeled list of buttons.
  - Steps stack vertically on narrow viewports and wrap horizontally from the small breakpoint upward.

---

### 4.3 ProvenanceIndicatorComponent
- **Import:** `import { ProvenanceIndicatorComponent } from '../shared/domain/provenance-indicator/provenance-indicator.component';`
- **Inputs:**
  - `source` (`'ML_MODEL' | 'RULE_ENGINE' | null`, default `null`): Engine responsible for recommendation ordering. Nullable to prevent blocking pending OpenAPI schema patch.
  - `modelStatus` (`string | null`, default `null`): Operational telemetry of the ML inference service (`'ONLINE' | 'DEGRADED' | 'FALLBACK'`).
  - `modelVersion` (`string | null`, default `null`): Traceable identifier of the model artifact when `ML_MODEL` produced the ranking.
  - `confidenceScore` (`number | null`, default `null`): Ranking confidence in `[0, 1]`, rendered as a rounded percentage.
  - `compact` (`boolean`, default `false`): When `true`, suppresses the desktop-only supplementary DAG description (`(Validated prerequisite DAG ordering)`), preserving compact layout in dense lists.
- **OpenAPI Contract Ownership & Separation Rationale:**
  - `ml-service-api.yaml`: Directly produces the ML inference telemetry, generating `recommendationSource` (`'ML_MODEL' | 'RULE_ENGINE'`), `modelStatus` (`'ONLINE' | 'DEGRADED' | 'FALLBACK'`), `modelVersion`, and `confidenceScore`.
  - `backend-api.yaml`: Orchestrates and proxies the diagnostic & curriculum responses (`AssessmentResultResponse.provenance`, `LearningPathResponse`), exposing these properties to the Angular client so learners can verify transparency.
  - While backend OpenAPI contracts are pending implementation, `source` is nullable (`null` maps safely to neutral `"Curriculum Roadmap"` fallback).
- **Visual Mapping:**
  - `ML_MODEL`: Informative blue badge (`variant="info"`), label `"ML Recommendation Engine"`, glyph `"[i]"`.
  - `RULE_ENGINE`: Neutral badge (`variant="neutral"`), label `"Deterministic Rule Engine"`, glyph `""` (strictly neutral styling, zero warning amber).
  - `null`: Neutral fallback chip (`"Curriculum Roadmap"`).
  - `modelStatus`: Secondary neutral chip (`"Status: <modelStatus>"`).
  - `modelVersion`: Secondary neutral chip (`"Model: <modelVersion>"`).
  - `confidenceScore`: Secondary neutral chip (`"Confidence: <N>%"`).
- **Usage Example:**
```html
<app-provenance-indicator
  source="ML_MODEL"
  modelStatus="ONLINE"
  modelVersion="recommender-onnx-1.1.0"
  [confidenceScore]="0.86">
</app-provenance-indicator>
```

---

### 4.4 CompetencyResultRowComponent
- **Import:** `import { CompetencyResultRowComponent } from '../shared/domain/competency-result-row/competency-result-row.component';`
- **Inputs:**
  - `skillName` (`string`, required): Competency title.
  - `observedLevel` (`ObservedLevel`, required): Evaluated L1-L5 mastery tier (`1 | 2 | 3 | 4 | 5 | null`).
  - `targetLevel` (`TargetLevel`, required): Expected benchmark tier (`1 | 2 | 3 | 4 | 5`).
  - `rationale` (`string | null`, optional): Diagnostic evidence summary explaining the assigned tier.
- **Composition:** Composes `SkillLevelIndicatorComponent` (`observed` and `target`), `CompetencyStepperComponent`, and `SkillGapIndicatorComponent` inside a flat ledger row with 1px hairline separation.

---

### 4.5 LearningMilestoneComponent
- **Import:** `import { LearningMilestoneComponent } from '../shared/domain/learning-milestone/learning-milestone.component';`
- **Inputs:**
  - `milestone` (`LearningMilestoneData`, required): Milestone data item containing `competencyId`, `competencyName`, `targetLevel`, optional `observedLevel`, optional `prerequisiteFor`, and `resources`.
- **Outputs:**
  - `(resourceToggle)`: Event emitting `{ courseId: string; completed: boolean }` when candidate toggles a module completion checkbox.
- **Contract Mapping & Type Compatibility:**
  - **Schema Mapping:** Backend OpenAPI `CourseRecommendation.targetSkillId` maps directly to `milestone.competencyId` in feature page view-model aggregation.
  - **Strict Type Compatibility:** `milestone.targetLevel` is strictly `CompetencyLevel` (`1 | 2 | 3 | 4 | 5`). In `SkillLevelIndicatorComponent`, `level` input expects `ObservedLevel` (`CompetencyLevel | null`). Because `CompetencyLevel` is a direct subtype of `ObservedLevel`, passing `targetLevel` into `SkillLevelIndicatorComponent` is compile-time verified and requires zero casting or runtime conversions.
- **Security & Accessibility:**
  - External resource links include `target="_blank"`, `rel="noopener noreferrer"`, visually hidden `(opens in a new tab)` text, and external icon (`pi pi-external-link`).
  - Checkbox IDs are scoped to prevent collisions: `id="milestone-${competencyId}-resource-${courseId}"`.
  - Difficulty and access metadata render with neutral hairline styling (`border-surface-200 bg-surface-50 text-surface-600 font-mono text-xs`).
- **Usage Example:**
```html
<app-learning-milestone
  [milestone]="milestoneData"
  (resourceToggle)="onResourceToggled($event)">
</app-learning-milestone>
```


