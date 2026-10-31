# SkillGap Visual Design Directions & Exploration

<!-- impeccable:new-work 1 -->

## 1. Executive Summary & Selection Status

This document defines the visual design strategy for the SkillGap MVP. Grounded in the approved Product Discovery ([product-discovery-report.md](file:///home/yassineamjad/skillgap/docs/specifications/product-discovery-report.md)), Product Strategy ([product-strategy.md](file:///home/yassineamjad/skillgap/docs/strategy/product-strategy.md)), User Journeys ([user-journeys.md](file:///home/yassineamjad/skillgap/docs/ux/user-journeys.md)), Information Architecture ([information-architecture.md](file:///home/yassineamjad/skillgap/docs/ux/information-architecture.md)), and Wireframes ([README.md](file:///home/yassineamjad/skillgap/docs/ux/wireframes/README.md)), this specification establishes the approved visual direction and design system foundation.

> **Selection Status: Approved (Direction 1: Precision Diagnostic Console with Editorial Restraint)**
> The product leadership has officially approved **Direction 1 (Precision Diagnostic Console)**, enriched by the editorial clarity, comfortable reading rhythm, and whitespace discipline of **Direction 2 (Editorial Engineering Ledger)**. This synthesis establishes a distinct technical identity that avoids generic consumer SaaS dashboard aesthetics without imitating external products.

---

## 2. Step 1: Design Critique of Incumbent Implementation & Wireframes

An exhaustive review of the existing frontend codebase (`frontend/src/app/pages/home/home.component.html`, `app.component.html`, `styles.css`, `tailwind.config.js`) and approved wireframes reveals the following critical insights:

### 2.1 Existing Visual Inconsistencies & Anti-Patterns
1. **Generic Card Syndrome (Card Fatigue):**
   - The current landing page isolates every idea inside floating rectangular containers with `rounded-2xl border border-surface-200 bg-surface-0 shadow-xs`.
   - Sections like "How SkillGap Works" rely on generic 3-column SaaS card grids with numbered circles (`01`, `02`, `03`) and generic PrimeIcons (`pi pi-code`, `pi pi-sitemap`), diluting technical credibility.
2. **Typography & Hierarchy Ambiguity:**
   - The codebase defines IBM Plex Sans for body and JetBrains Mono for data, but applies them inconsistently. Monospaced text is used arbitrarily for small labels (e.g., `target_role: select baseline`), while critical metric values and levels alternate between standard sans and monospace without clear semantic rules.
   - Text contrast on secondary metadata (`text-surface-500` or `text-[11px]`) on `#FAF8F5` canvas hovers near the 4.5:1 WCAG AA boundary, degrading scanability under varied lighting.
3. **Data Presentation & Coordinate Distortion:**
   - The current landing page renders a custom SVG Radar Chart (Spider Graph) for role profiles. While visually eye-catching, multi-axis radar charts on 7–8 competencies distort perception:
     - Area scales quadratically ($r_1 \times r_2$), visually exaggerating differences between adjacent high scores.
     - Arbitrary angular adjacency implies relationships between unrelated skills (e.g., placing IaC next to CI/CD implies a spatial correlation that does not exist).
     - Reading exact L1–L5 values requires tedious circular eye tracking.
   - The horizontal track slider in the matrix is more objective, but its markers (a 10px circular dot for current level and a 4px tick notch for target level) lack clear touch targets and visual differentiation on mobile viewports.
4. **Excessive Visual Noise in Status Indicators:**
   - The matrix rows combine colored circular dots (`w-1.5 h-1.5 rounded-full`), colored text labels (`font-mono text-xs font-semibold text-red-600`), and colored horizontal fill bars (`bg-red-500`, `bg-amber-500`). This triple-encoding creates visual clutter rather than clean hierarchy.

### 2.2 Opportunities for a Distinctive Technical Identity
- **Developer-Native Ergonomics:** Engineers spend their working hours inside IDEs (VS Code, JetBrains, Neovim), terminal emulators, Git diff viewers, and observability dashboards (Grafana, Datadog). SkillGap should feel like a first-class developer tool, not a human resources marketing survey.
- **Tabular Data Scanability:** Competency assessments generate multi-dimensional data (skills, observed levels, target levels, deltas, DAG prerequisites). Clean, structured data ledgers with hairline rules outperform floating cards for dense comparisons.
- **Restrained Focus Mode:** The assessment workspace requires an environment of calm intellectual focus, eliminating peripheral visual noise to support deep scenario analysis.

---

## 3. Step 2: Three Evaluated Visual Directions

To provide the team with genuine strategic alternatives, three distinct design directions were formulated and evaluated:

### Direction 1: "Precision Diagnostic Console" (Selected Base)
- **Philosophy:** Modern engineering telemetry instrument (clean, high-density, flat hairline data ledgers, zero floating box shadows).
- **Typography:** Inter for interface prose; JetBrains Mono for levels, deltas, and technical keys.
- **Palette:** Crisp Technical Canvas (`#FAF9F7` / `#0F172A`), Slate (`#0F172A`), Precision Ultramarine Blue (`#1D4ED8`).

### Direction 2: "The Editorial Engineering Ledger" (Editorial Influence)
- **Philosophy:** Technical monograph authority (MIT Press, O'Reilly, Stripe Press). Scholarly, calm, wide margins, deliberate whitespace.
- **Typography:** Newsreader or IBM Plex Serif for headlines; IBM Plex Sans for body prose; IBM Plex Mono for data.
- **Palette:** Warm Archival Paper (`#FBF9F5` / `#181614`), Espresso text (`#1C1917`), Oxford Ink Blue (`#1E3A8A`).

### Direction 3: "Terminal Minimalist"
- **Philosophy:** Raw, unadorned developer CLI immersion (Neovim, tmux, Ghostty). Zero border radii, character-cell grid.
- **Typography:** 100% JetBrains Mono throughout the entire interface.
- **Palette:** Terminal Obsidian (`#0B0E14`), Phosphor text (`#F9FAFB`), Electric Cyan (`#06B6D4`).

---

## 4. Step 3: Comparative Analysis & Decision

### 4.1 Comparative Matrix

| Design Dimension | Direction 1: Precision Diagnostic Console | Direction 2: Editorial Engineering Ledger | Direction 3: Terminal Minimalist |
| :--- | :--- | :--- | :--- |
| **Visual Tone** | Utilitarian, telemetry-grade, calm | Scholarly, authoritative, archival | Raw, hacker-grade, monospaced |
| **Primary Typography** | Sans (Inter) + Mono (JetBrains) | Serif (Newsreader) + Sans + Mono | 100% JetBrains Mono |
| **Information Density** | High (tight 4px/8px modular grid) | Moderate-Generous (wide margins, leading) | Very High (character-cell alignment) |
| **Cognitive Load in Exam** | Very Low (flat single-column focus) | Low (calm reading paper feel) | Moderate (all-mono causes eye fatigue) |
| **Mobile Adaptation** | Seamless (collapses to linear ledger) | Strong (single-column reading) | Challenging (ASCII boxes clip on 360px) |
| **Audience Resonance** | Broad engineering audience | Pedagogical / Senior engineering leads | Pure command-line purists |
| **PrimeNG / Tailwind Fit** | Native alignment with Aura tokens | Custom styling required for serifs | Extensive styling override required |

### 4.2 Strategic Decision
The product team selected **Direction 1 (Precision Diagnostic Console)** with key editorial principles from **Direction 2**:
1. **Retain the Technical Identity of Direction 1:** Crisp hairline data ledgers, linear competency micro-steppers, and high-contrast numerical metrics.
2. **Incorporate the Editorial Strength of Direction 2:** Generous whitespace on marketing and discovery pages, strong editorial heading hierarchy, comfortable line-height (1.55–1.6) for scenario reading, and clear separation between descriptive prose and technical keys.
3. **Avoid Literal Imitation:** Do not clone existing products (Linear, Datadog, Grafana); create a tailored, authentic identity built specifically for engineering competency diagnostics.

---

## 5. Approved Visual Direction: Precision Diagnostic Console (with Editorial Restraint)

<!-- impeccable:shape 1 -->

### 5.1 Design Thesis & Identity
The approved direction establishes SkillGap as an **engineered diagnostic instrument** for production software professionals. It combines the structured rigor of an observability console with the typographic clarity of an authoritative technical journal:
- **Light-First Foundation:** Crisp, high-clarity canvas with warm technical undertones (`#FAF9F7`) that prevents eye fatigue during deliberate analytical reading.
- **Contextual Density Calibration:** Avoids uniform density across the product. Marketing and discovery views breathe with generous whitespace; active assessment workspaces provide calm, single-column focus; diagnostic results and administrative tables provide compact, tabular data density.
- **Hairline Structural Architecture:** Completely eliminates floating card syndrome, heavy drop shadows, and pastel pill badges. Section separation is achieved through 1px hairline rules, subtle surface shifts, and intentional whitespace.
- **Mathematical Determinism:** Competency levels (L1–L5) and deltas (`-2`, `-1`, `0`) are rendered linearly with micro-steppers and discrete status markers, completely replacing distortive radar charts.

---

### 5.2 Core Visual Principles

1. **Objective Capability Over Decorative Novelty:** Every visual element must serve comprehension. Gradients, glowing drop shadows, floating badge pills, and decorative illustrations are strictly prohibited.
2. **Variable Density by Task Context:**
   - *Public Landing & Discovery:* Moderate density, generous vertical breathing room (32px–48px gaps), editorial hierarchy.
   - *Assessment Workspace (Focus Mode):* Calm, focused single-column reading sanctum (760px maximum width) with 1.57 line-height.
   - *Results & Diagnostic Ledger:* High-efficiency tabular ledger with monospaced data alignment and compact rows.
   - *Administrative Workspace:* Compact, high-utility governance tables with minimal chrome.
3. **Strict Typographic Role Separation:**
   - *Inter (Selected Sans-Serif):* Assigned strictly to human-read prose, headings, instructions, scenario problem statements, and button labels.
   - *JetBrains Mono:* Assigned strictly to code manifests, technical identifiers, numerical levels (`L1`–`L5`), deltas (`-2`), timestamps, and taxonomy keys.
4. **Restrained Multi-Channel Semantic Signaling:**
   - Status is communicated simultaneously through:
     1. Exact signed numerical delta values (`[-2]`, `[-1]`, `[0]`).
     2. Explicit textual labels (`CRITICAL GAP`, `MODERATE GAP`, `ROLE READY`).
     3. Distinct geometric indicators (`[!]` for Critical, `[-]` for Moderate, `[o]` for Role Ready).
     4. Darkened high-contrast status colors.
   - Zero reliance on color alone to convey meaning.
   - Zero pastel background fills on status tags (no light-red or light-green rounded pills).
5. **Hairline Delimitation:** Containers use 1px borders (`#E2E8F0` light / `#334155` dark) with micro-radii (3px–4px). Elevation is communicated through border contrast, never blurry drop shadows.

---

### 5.3 Typography Direction: Inter & JetBrains Mono

The typographic system pairs the structural clarity of **Inter** with the mechanical precision of **JetBrains Mono**.

#### Semantic Typography Assignment Table:

| UI Role | Typeface | Size / Line-Height | Weight | Tracking | Functional Usage |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Display Heading** | Inter | 32px / 40px (1.25) | 700 (Bold) | -0.02em | Hero value propositions, primary landing banner |
| **Page Title (H1)** | Inter | 24px / 32px (1.33) | 700 (Bold) | -0.015em | Screen titles (Results, Briefing, Learning Path) |
| **Section Heading (H2)** | Inter | 18px / 26px (1.44) | 600 (SemiBold) | -0.01em | Major section dividers, matrix headers |
| **Subsection (H3)** | Inter | 15px / 22px (1.46) | 600 (SemiBold) | 0 | Competency titles, milestone titles, form labels |
| **Scenario / Editorial Prose** | Inter | 14px / 22px (1.57) | 400 (Regular) | 0 | Technical scenario incident text, diagnostic rationales |
| **Standard UI Body** | Inter | 13px / 20px (1.54) | 400 (Regular) | 0 | Standard labels, instructions, navigation links |
| **Technical Data & Levels** | JetBrains Mono | 12px / 16px (1.33) | 600 (SemiBold) | 0 | `L1`–`L5` tokens, numerical deltas (`-2`), status tags |
| **Code & Config Artifacts** | JetBrains Mono | 12px / 18px (1.50) | 400 (Regular) | 0 | YAML manifests, Dockerfiles, Terraform blocks |
| **Micro Metadata** | JetBrains Mono | 11px / 14px (1.27) | 500 (Medium) | +0.02em | Session IDs, timestamps, DAG dependency tags |

---

### 5.4 Color Palette Architecture & Accessibility Validation

The color system is light-first, high-contrast, and deeply restrained.

```text
+----------------------------------------------------------------------------------------------------+
| SKILLGAP COLOR ARCHITECTURE (LIGHT-FIRST TECHNICAL SPECIFICATION)                                  |
|                                                                                                    |
| Canvas Light:       #FAF9F7 (Technical Off-White)   | Canvas Dark:       #0F172A (Deep Slate)     |
| Surface Tint Light: #F1F3F5 (Subtle Cool Tint)      | Surface Tint Dark: #1E293B (Elevated Slate) |
| Hairline Border:    #E2E8F0 (1px Dividing Rule)     | Hairline Dark:     #334155 (Subtle Border)  |
| Primary Ink:        #0F172A (High Contrast 16.9:1)  | Primary Dark Ink:  #F8FAFC (Clean White)     |
| Secondary Ink:      #475569 (Secondary Text 7.2:1)  | Muted Dark Ink:    #94A3B8 (Secondary Slate)|
|                                                                                                    |
| Functional Accent:  #1D4ED8 (Deep Precision Blue)   | Accent Focus Ring: #93C5FD (Focus Outline)   |
| Critical Delta:     #DC2626 (Crimson - 4.59:1)      | Moderate Delta:    #B45309 (Dark Amber 4.77:1)|
| Benchmark Met:      #047857 (Dark Slate Green 5.21:1)| Neutral Status:   #475569 (Slate Neutral)  |
+----------------------------------------------------------------------------------------------------+
```

#### Mathematically Verified Contrast Ratios (WCAG AA Normal Text >= 4.5:1):

| Color Token | Hex Code | Contrast on `#FAF9F7` Canvas | Contrast on `#FFFFFF` Pure White | WCAG AA Normal Text Result |
| :--- | :--- | :--- | :--- | :--- |
| **Primary Ink** | `#0F172A` | **16.97 : 1** | **17.85 : 1** | PASS |
| **Secondary Ink** | `#475569` | **7.20 : 1** | **7.58 : 1** | PASS |
| **Muted Metadata** | `#64748B` | **4.52 : 1** | **4.76 : 1** | PASS |
| **Functional Accent Blue** | `#1D4ED8` | **6.37 : 1** | **6.70 : 1** | PASS |
| **Critical Gap Red** | `#DC2626` | **4.59 : 1** | **4.83 : 1** | PASS |
| **Moderate Gap Dark Amber** | `#B45309` | **4.77 : 1** | **5.02 : 1** | PASS *(Darkened from #D97706)* |
| **Role Ready Dark Green** | `#047857` | **5.21 : 1** | **5.48 : 1** | PASS *(Darkened from #059669)* |

*Note on Accessibility Verification:* Color tokens are mathematically verified to exceed the 4.5:1 contrast threshold for normal text. Comprehensive WCAG AA compliance (including keyboard navigation parity, dynamic focus ring management, touch targets, and screen reader announcements) will be audited across the rendered UI during the frontend implementation phase.

#### Multi-Channel Non-Color Differentiation:
To ensure accessibility for users with color vision deficiencies, all semantic indicators combine color with text and geometry:
- **Critical Gap:** Color `#DC2626` + Glyph `[!]` + Text `CRITICAL GAP` + Numerical Delta `[-2]`
- **Moderate Gap:** Color `#B45309` + Glyph `[-]` + Text `MODERATE GAP` + Numerical Delta `[-1]`
- **Role Ready:** Color `#047857` + Glyph `[o]` + Text `BENCHMARK MET` + Numerical Delta `[ 0]` / `[MET]`

---

### 5.5 Layout & Spatial Calibration by Task Mode

SkillGap calibrates spatial density strictly by task mode:

1. **Public Marketing & Discovery (`/` and `/jobs`):**
   - **Mode:** Persuade / Explore.
   - **Density:** Moderate. Wide margins, 32px–48px vertical section gaps, editorial typographic hierarchy.
   - **Layout:** Asymmetric split-screen hero: value proposition and role switcher on the left; clean competency preview ledger on the right.
2. **Assessment Workspace (`/assessments/:id`):**
   - **Mode:** Operate (High Focus).
   - **Density:** Restrained / Calm. Single-column reading sanctum constrained to **760px maximum width**.
   - **Navigation:** Global navigation completely suppressed. Focus telemetry bar anchored at 40px height.
   - **Reading Flow:** Generous 1.57 line-height for incident descriptions, framed code snippet pane with dark background, structured choice rows with 12px padding.
3. **Diagnostic Results (`/assessments/:id/results`):**
   - **Mode:** Read / Diagnostic Audit.
   - **Density:** High. Tabular data ledger organized strictly by deficit severity.
   - **Hierarchy:** High-level readiness banner -> Critical Gaps ledger -> Moderate Gaps ledger -> Role Ready ledger.
4. **Personalized Learning Path (`/learning-path`):**
   - **Mode:** Operate / Curriculum Execution.
   - **Density:** Moderate-High. Sequenced pipeline stages ordered by backend DAG.
   - **Visual Structure:** Milestone stage dividers, clear prerequisite dependency tags, resource links with difficulty tokens.
5. **Administrative Workspace (`/admin`):**
   - **Mode:** Operate / Governance.
   - **Density:** High. Dense tabular listings, search and filter toolbar, multi-field authoring form with real-time validation checklist.

---

### 5.6 Data Visualization Rules: Linear Competency Micro-Steppers

Radar charts are replaced by **Linear Competency Micro-Steppers** with explicit numerical labels and signed delta values.

#### 1. Discrete 5-Level Linear Scale
Competency proficiency is evaluated on a discrete 5-level scale (L1 Novice to L5 Expert). The micro-stepper renders as 5 horizontal segments:
- `[■]` Solid Segment: Observed capability level achieved.
- `[.]` Dashed Segment: Gap delta between observed level and target benchmark.
- `[ ]` Empty Segment: Unattained level beyond role requirement.

```text
Level 1 (Novice)           : [■][ ][ ][ ][ ]
Level 2 (Advanced Beginner): [■][■][ ][ ][ ]
Level 3 (Competent)        : [■][■][■][ ][ ]
Level 4 (Proficient)       : [■][■][■][■][ ]
Level 5 (Expert)           : [■][■][■][■][■]
```

#### 2. Explicit Delta Comparison Specification
Every competency display must explicitly distinguish:
1. **Competency Domain Title** (Sans-Serif, 14px SemiBold).
2. **Observed Proficiency Level** (Monospace `L1`–`L5` with textual level descriptor).
3. **Target Benchmark Level** (Monospace `L1`–`L5` with textual benchmark descriptor).
4. **Linear 5-Level Visual Stepper** (`[■][■][.][.][ ]`).
5. **Signed Numerical Gap Delta** (`-2 Levels`, `-1 Level`, `0 Levels`).
6. **Severity Category Label** (`[!] CRITICAL GAP`, `[-] MODERATE GAP`, `[o] ROLE READY`).

```text
EXAMPLE A: Critical Gap (-2 Levels)
Domain          : Container Orchestration
Observed Level  : L2 (Advanced Beginner)
Target Benchmark: L4 (Proficient)
Linear Stepper  : [■][■][.][.][ ]   (L1-L2 Observed, L3-L4 Gap, L5 Unattained)
Gap Delta       : -2 Levels | [!] CRITICAL GAP

EXAMPLE B: Moderate Gap (-1 Level)
Domain          : CI/CD Pipeline Automation
Observed Level  : L3 (Competent)
Target Benchmark: L4 (Proficient)
Linear Stepper  : [■][■][■][.][ ]   (L1-L3 Observed, L4 Gap, L5 Unattained)
Gap Delta       : -1 Level  | [-] MODERATE GAP

EXAMPLE C: Benchmark Met (0 Level Delta)
Domain          : Linux & Shell Scripting
Observed Level  : L4 (Proficient)
Target Benchmark: L4 (Proficient)
Linear Stepper  : [■][■][■][■][ ]   (L1-L4 Observed & Required)
Gap Delta       :  0 Levels | [o] BENCHMARK MET / ROLE READY
```

#### 3. Topological DAG Prerequisite Representation
Prerequisite dependency relationships in the learning path render as a structured linear graph:

```text
[STAGE 1: FOUNDATION]       Linux & Shell Scripting (L4 Benchmark Met)
                            └── PREREQUISITE FOR: Infrastructure as Code, Container Orch

[STAGE 2: CORE AUTOMATION]  Infrastructure as Code (Observed: L2 -> Target: L4 | Delta: -2)
                            ├── REQUIRES: Linux & Shell Scripting (Satisfied)
                            └── PREREQUISITE FOR: CI/CD Pipeline Automation

[STAGE 3: ORCHESTRATION]    Container Orchestration (Observed: L2 -> Target: L4 | Delta: -2)
                            └── REQUIRES: Infrastructure as Code (Pending Stage 2)
```

---

### 5.7 Assessment Session Persistence & Data Preservation Policy

To maintain architectural integrity and transparent user expectations:
- **Autosave Assurance:** Answers are persisted asynchronously to the server upon option selection (`Saving...` -> `Saved at [timestamp]` -> `Save failed` with retry).
- **Inactivity Expiration (Pilot Policy):** Unsubmitted active or paused assessment sessions expire after 30 days of inactivity, with an advance warning notification delivered starting at 7 days remaining (at Day 23). This represents an initial operational policy subject to empirical pilot calibration.
- **Data Preservation Principle:** Session expiration closes the unsubmitted assessment session and requires restarting if the candidate wishes to evaluate the role again. Crucially, session expiration **must not silently delete server-confirmed answers**. Formal retention schedules and eventual deletion periods remain subject to a separate policy decision.

---

### 5.8 Component Characteristics & Interaction States

1. **Buttons:**
   - Sharp 3px micro-radius (`rounded-xs` / `rounded-sm`). Zero rounded-full pills.
   - Primary: Solid `#1D4ED8` background, white text, 1px `#1E40AF` border. Hover: `#1E40AF`. Focus: 2px `#93C5FD` outline ring with 2px offset.
   - Secondary: `#FFFFFF` background, `#0F172A` text, 1px `#E2E8F0` hairline border. Hover: `#F1F3F5` background.
   - Ghost / Text: Transparent background, `#475569` text. Hover: `#0F172A` text, `#F1F3F5` background.
2. **Form Controls & Option Selectors:**
   - Text Inputs: 1px `#E2E8F0` border, white background, `#0F172A` text, 3px radius. Focus: 1px `#1D4ED8` border with 2px focus ring.
   - Choice Rows (Assessment Options): Full-width rectangular rows with 1px `#E2E8F0` border, 12px padding. Hover: border `#CBD5E1`, background `#F8FAFC`. Selected state: border `#1D4ED8`, subtle background tint `#EFF6FF`, solid blue radio indicator.
3. **Data Ledgers & Tables:**
   - Header row: `#F1F3F5` background, `#475569` text, 11px uppercase monospace font, 1px `#E2E8F0` bottom border.
   - Data rows: Flat `#FFFFFF` background, 1px `#E2E8F0` bottom dividing rule, 12px vertical cell padding. Hover: subtle `#F8FAFC` background. Zero alternating zebra stripes.
4. **Callout Banners & Notices:**
   - Left-anchored flat container with 1px `#E2E8F0` border, `#F8FAFC` background, 3px radius. Zero pastel colored fills.
   - Icon / Status: Monospaced tag `[!]` or `[i]` in primary blue or semantic color, followed by crisp description text.

---

## 6. Concrete Visual Examples Across the Five MVP Surfaces

### Surface 1: Public Homepage (`/`)
*Contextual Calibration: Moderate density, generous vertical breathing room, editorial typography, structured competency ledger.*

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap [v1.0]                           Roles       Documentation                      [Sign In] |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    OBJECTIVE ENGINEERING CAPABILITY MEASUREMENT                                                    |
|                                                                                                    |
|    Systematic Competency Benchmarks for Production Roles                                           |
|                                                                                                    |
|    SkillGap evaluates practical operational judgment through scenario-based assessments,           |
|    pinpoints granular proficiency deltas (L1 Novice to L5 Expert), and generates                   |
|    prerequisite-ordered learning roadmaps validated by dependency graphs.                          |
|                                                                                                    |
|    Target Role: [ DevOps Engineer (Active) ]  [ Cloud Architect ]  [ Full-Stack ]  [ MLOps ]       |
|                                                                                                    |
|    [ Explore Role Benchmarks -> ]                     [ Sign In to Account ]                       |
|                                                                                                    |
|    ────────────────────────────────────────────────────────────────────────────────────────────    |
|    BENCHMARK TAXONOMY LEDGER: DevOps Engineer (L4 Benchmark) | 7 Configured Domains                 |
|    ────────────────────────────────────────────────────────────────────────────────────────────    |
|    COMPETENCY DOMAIN             OBS   TGT   DELTA STATUS          5-TIER STEPPER     CRITERIA     |
|    ────────────────────────────────────────────────────────────────────────────────────────────    |
|    Container Orchestration       L2    L4    [-2] CRITICAL GAP     [■][■][.][.][ ]    Pod lifecycle|
|    Infrastructure as Code (IaC)  L2    L4    [-2] CRITICAL GAP     [■][■][.][.][ ]    State locking|
|    CI/CD Pipeline Automation     L3    L4    [-1] MODERATE GAP     [■][■][■][.][ ]    Canary gates |
|    Cloud Architecture & Network  L3    L4    [-1] MODERATE GAP     [■][■][■][.][ ]    Transit route|
|    Linux & Shell Scripting       L4    L4    [ 0] BENCHMARK MET    [■][■][■][■][ ]    eBPF tracing |
|    Observability & Telemetry     L4    L4    [ 0] BENCHMARK MET    [■][■][■][■][ ]    PromQL SLOs  |
|    Secret Governance             L3    L3    [ 0] BENCHMARK MET    [■][■][■][ ][ ]    Vault dynamic|
|    ────────────────────────────────────────────────────────────────────────────────────────────    |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
| SkillGap Platform v1.0.0 | API Contracts | System Status: Operational                              |
+----------------------------------------------------------------------------------------------------+
```

---

### Surface 2: Active Assessment Workspace (`/assessments/:id` - Focus Mode)
*Contextual Calibration: High focus, 760px centered column, 1.57 line-height for incident prose, monospaced code frame, clear option rows.*

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap [Focus Mode]   Question 7 of ~16-24 | Skill: Container Orchestration  [o Saved] [Pause & Exit] |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    SCENARIO INCIDENT: Pod Eviction During Rolling Deployment                                       |
|                                                                                                    |
|    You are investigating a production incident where an ingress-facing microservice deployment     |
|    experiences intermittent 502 Bad Gateway errors during rolling updates on an EKS cluster.       |
|    Pods are transitioning directly to Terminating status before in-flight connections complete.     |
|                                                                                                    |
|    Review the current Kubernetes Deployment resource manifest:                                     |
|    +------------------------------------------------------------------------------------------+    |
|    | apiVersion: apps/v1                                                                      |    |
|    | kind: Deployment                                                                         |    |
|    | spec:                                                                                    |    |
|    |   replicas: 6                                                                            |    |
|    |   strategy:                                                                              |    |
|    |     type: RollingUpdate                                                                  |    |
|    |     rollingUpdate:                                                                       |    |
|    |       maxUnavailable: 0                                                                  |    |
|    |   template:                                                                              |    |
|    |     spec:                                                                                |    |
|    |       containers:                                                                        |    |
|    |       - name: api                                                                        |    |
|    |         readinessProbe:                                                                  |    |
|    |           httpGet: { path: /healthz, port: 8080 }                                        |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    Which architectural modification prevents connection drops during rolling replacement?         |
|                                                                                                    |
|    +------------------------------------------------------------------------------------------+    |
|    | ( ) [1] Increase initialDelaySeconds to 30 to give upstream proxies time to deregister.  |    |
|    +------------------------------------------------------------------------------------------+    |
|    | (*) [2] Configure a preStop lifecycle hook with a sleep buffer and handle SIGTERM in app.|    |
|    +------------------------------------------------------------------------------------------+    |
|    | ( ) [3] Set strategy.rollingUpdate.maxSurge to 100% to instantiate replacement pods.     |    |
|    +------------------------------------------------------------------------------------------+    |
|    | ( ) [4] Replace the readiness probe with a liveness probe on port 8080.                  |    |
|    +------------------------------------------------------------------------------------------+    |
|                                                                                                    |
|    Hotkeys: Keys 1-4 select option | Enter advances                        [ Next Question -> ]    |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

---

### Surface 3: Diagnostic Delta Results (`/assessments/:id/results`)
*Contextual Calibration: High-clarity diagnostic report, tabular delta ledger, severity-ordered hierarchy, comfortable rationale prose.*

```text
+----------------------------------------------------------------------------------------------------+
| Roles > DevOps Engineer > Diagnostic Results                                         [User: amjad] |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    DIAGNOSTIC READINESS AUDIT: ACTION REQUIRED                                                     |
|    Role Benchmark: DevOps Engineer (L4) | Completed: Oct 31, 2026 | Session: asmt-7f89             |
|    Summary: 2 of 7 Competencies Meet Target | 3 Critical Gaps | 2 Moderate Gaps                    |
|                                                                                                    |
|    [ View Personalized Learning Path -> ]                       [ Retake Assessment ]              |
|                                                                                                    |
|    ────────────────────────────────────────────────────────────────────────────────────────────    |
|    PRIORITY DEFICITS REQUIRING REMEDIATION (ORDERED BY GAP SEVERITY)                               |
|    ────────────────────────────────────────────────────────────────────────────────────────────    |
|                                                                                                    |
|    1. Container Orchestration                                                 [-2] [!] CRITICAL GAP|
|       Observed Level  : L2 (Advanced Beginner)                                                     |
|       Target Benchmark: L4 (Proficient)                                                            |
|       Level Stepper   : [■][■][.][.][ ]  (L1-L2 Observed, L3-L4 Gap, L5 Unattained)                 |
|       Evaluation Rationale: Demonstrates basic Docker CLI familiarity but failed scenarios on     |
|       pod graceful termination lifecycles, preStop sleep buffers, and rolling ingress routing.     |
|       ────────────────────────────────────────────────────────────────────────────────────────     |
|    2. Infrastructure as Code (IaC)                                            [-2] [!] CRITICAL GAP|
|       Observed Level  : L2 (Advanced Beginner)                                                     |
|       Target Benchmark: L4 (Proficient)                                                            |
|       Level Stepper   : [■][■][.][.][ ]  (L1-L2 Observed, L3-L4 Gap, L5 Unattained)                 |
|       Evaluation Rationale: Incorrectly diagnosed Terraform remote state lock collision recovery   |
|       and automated workspace migration. L4 requires modular architecture and state resilience.    |
|       ────────────────────────────────────────────────────────────────────────────────────────     |
|    3. CI/CD Pipeline Automation                                               [-1] [-] MODERATE GAP|
|       Observed Level  : L3 (Competent)                                                             |
|       Target Benchmark: L4 (Proficient)                                                            |
|       Level Stepper   : [■][■][■][.][ ]  (L1-L3 Observed, L4 Gap, L5 Unattained)                   |
|       Evaluation Rationale: Confident with standard pipeline syntax; missed canary promotion gates.|
|                                                                                                    |
|    ────────────────────────────────────────────────────────────────────────────────────────────    |
|    COMPETENCIES MEETING BENCHMARK EXPECTATION                                                      |
|    ────────────────────────────────────────────────────────────────────────────────────────────    |
|    4. Linux & Shell Scripting                                                 [ 0] [o] ROLE READY  |
|       Observed Level  : L4 (Proficient)                                                            |
|       Target Benchmark: L4 (Proficient)                                                            |
|       Level Stepper   : [■][■][■][■][ ]  (L1-L4 Observed & Required)                               |
|       Evaluation Rationale: Accurately resolved eBPF trace diagnostics and systemd IPC isolation.  |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

---

### Surface 4: Personalized Learning Path (`/learning-path`)
*Contextual Calibration: Sequenced curriculum stages, topological DAG prerequisite ordering, resource metadata tags, milestone tracking.*

```text
+----------------------------------------------------------------------------------------------------+
| Learning Path > DevOps Engineer                                                      [User: amjad] |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    PERSONALIZED REMEDIATION CURRICULUM: DevOps Engineer                                            |
|    Progress: 2 of 6 Milestones Completed (33%) [======>--------------------]                       |
|    Provenance: [ Source: ML Engine | Graph: DAG Enforced | Fallback Status: Healthy ]               |
|                                                                                                    |
|    [i] PREREQUISITE SEQUENCING NOTICE                                                              |
|    Curriculum modules are sequenced in strict topological prerequisite order using the backend DAG.|
|    Foundational competencies must be mastered before tackling downstream architectural topics.      |
|                                                                                                    |
|    ============================================================================================    |
|    STAGE 1: FOUNDATIONAL PREREQUISITES                                                             |
|    ============================================================================================    |
|    [x] MILESTONE 1: Advanced Linux Networking & IPC                                [ COMPLETED ]   |
|        Domain: Linux & Shell Scripting | Level: L4                                                 |
|        Prerequisite For: Infrastructure as Code, Container Orchestration                           |
|        Resource: "Linux Advanced Routing & Traffic Control" (Linux Foundation)                     |
|        Tier: ADVANCED | Access: FREE | Language: EN                                                |
|        [ Open Resource -> ]                                                                        |
|                                                                                                    |
|    ============================================================================================    |
|    STAGE 2: CORE INFRASTRUCTURE AUTOMATION                                                         |
|    ============================================================================================    |
|    [ ] MILESTONE 2: Terraform State Architecture & Drift Recovery                  [ PENDING ]     |
|        Domain: Infrastructure as Code | Target: L4 | Deficit: -2 Levels (CRITICAL)                 |
|        Prerequisite: Linux & Shell Scripting (Satisfied)                                           |
|        Prerequisite For: CI/CD Pipeline Automation                                                 |
|        +--------------------------------------------------------------------------------------+    |
|        | Resource: "Managing State in HashiCorp Terraform Enterprise"                         |    |
|        | Provider: HashiCorp Developer | Tier: INTERMEDIATE | Access: FREE | Lang: EN          |    |
|        | [ Open Resource -> ]                                    [ Report broken link ]        |    |
|        +--------------------------------------------------------------------------------------+    |
|        [ Mark Milestone Completed ]                                                                |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

---

### Surface 5: Administrative Workspace (`/admin/roles` & `/admin/questions`)
*Contextual Calibration: High utility, compact controls, structured tabular inventory, validation-driven authoring.*

```text
+----------------------------------------------------------------------------------------------------+
| SkillGap [Admin]              Roles & Benchmarks       Question Bank            [Admin: admin@skillgap] |
+----------------------------------------------------------------------------------------------------+
| Admin > Question Bank                                                                              |
+----------------------------------------------------------------------------------------------------+
|                                                                                                    |
|    SCENARIO QUESTION BANK REPOSITORY                                                               |
|    Curate and maintain assessment items for baseline and adaptive diagnostic execution.            |
|                                                                                                    |
|    Filters:                                                                                        |
|    [ Search scenarios...     ] Skill: [ Container Orch v ] Level: [ L4 v ] Type: [ All v ]         |
|                                                                           [ + Author New Question ]|
|    ────────────────────────────────────────────────────────────────────────────────────────────    |
|    ID          SCENARIO TITLE EXCERPT             DOMAIN           LVL   USAGE      STATUS  ACTION |
|    ────────────────────────────────────────────────────────────────────────────────────────────    |
|    q-k8s-042   Pod Eviction During Rolling Upd    Container Orch   L4    BASELINE   ACTIVE  [Edit] |
|    q-k8s-089   Ingress TLS Termination Latency    Container Orch   L4    ADAPTIVE   ACTIVE  [Edit] |
|    q-iac-015   Terraform Remote State Locking     IaC              L4    BASELINE   ACTIVE  [Edit] |
|    q-iac-067   Workspace Module Refactoring       IaC              L3    BASELINE   ACTIVE  [Edit] |
|    q-cicd-02   Pipeline Build Cache Invalidation  CI/CD            L3    BASELINE   ACTIVE  [Edit] |
|    q-cicd-09   Automated Canary Promotion Gates   CI/CD            L4    ADAPTIVE   ACTIVE  [Edit] |
|    ────────────────────────────────────────────────────────────────────────────────────────────    |
|    Showing 6 of 84 Curated Questions                                                               |
|                                                                                                    |
+----------------------------------------------------------------------------------------------------+
```

---

## 7. Next Steps & Transition to Design System Implementation

With the visual direction formally selected and refined through concrete structural specifications across all five MVP surfaces:
1. **Stakeholder Approval:** This document is presented for team confirmation.
2. **Phase 7 (Design System & Tokens):** Upon approval, the refined visual direction will be formalized into `DESIGN.md`, defining exact Tailwind CSS token extensions, PrimeNG Aura theme overrides, and reusable component style contracts.
