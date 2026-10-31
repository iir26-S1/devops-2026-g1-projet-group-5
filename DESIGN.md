---
name: SkillGap
description: Precision Diagnostic Console with Editorial Restraint for Engineering Capability Measurement
colors:
  canvas: "#FAF9F7"
  surface-0: "#FFFFFF"
  surface-100: "#F1F3F5"
  surface-200: "#E2E8F0"
  surface-300: "#CBD5E1"
  surface-500: "#64748B"
  surface-700: "#334155"
  surface-800: "#1E293B"
  surface-900: "#0F172A"
  surface-950: "#020617"
  primary: "#1D4ED8"
  primary-hover: "#1E40AF"
  primary-focus: "#1D4ED8"
  primary-subtle: "#EFF6FF"
  delta-critical: "#DC2626"
  delta-moderate: "#B45309"
  delta-met: "#047857"
  text-primary: "#0F172A"
  text-secondary: "#475569"
  text-muted: "#64748B"
typography:
  display:
    fontFamily: "Inter, -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif"
    fontSize: "2rem"
    fontWeight: 700
    lineHeight: 1.25
    letterSpacing: "-0.02em"
  headline:
    fontFamily: "Inter, -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif"
    fontSize: "1.5rem"
    fontWeight: 700
    lineHeight: 1.33
    letterSpacing: "-0.015em"
  title:
    fontFamily: "Inter, -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif"
    fontSize: "1.125rem"
    fontWeight: 600
    lineHeight: 1.44
    letterSpacing: "-0.01em"
  subtitle:
    fontFamily: "Inter, -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif"
    fontSize: "0.9375rem"
    fontWeight: 600
    lineHeight: 1.46
    letterSpacing: "0em"
  prose:
    fontFamily: "Inter, -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif"
    fontSize: "0.875rem"
    fontWeight: 400
    lineHeight: 1.57
    letterSpacing: "0em"
  body:
    fontFamily: "Inter, -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif"
    fontSize: "0.8125rem"
    fontWeight: 400
    lineHeight: 1.54
    letterSpacing: "0em"
  data:
    fontFamily: "'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, monospace"
    fontSize: "0.75rem"
    fontWeight: 600
    lineHeight: 1.33
    letterSpacing: "0em"
  code:
    fontFamily: "'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, monospace"
    fontSize: "0.75rem"
    fontWeight: 400
    lineHeight: 1.5
    letterSpacing: "0em"
  metadata:
    fontFamily: "'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, monospace"
    fontSize: "0.6875rem"
    fontWeight: 500
    lineHeight: 1.27
    letterSpacing: "0.02em"
rounded:
  none: "0px"
  xs: "2px"
  sm: "3px"
  md: "4px"
  lg: "6px"
  xl: "8px"
spacing:
  "0": "0px"
  "1": "4px"
  "2": "8px"
  "3": "12px"
  "4": "16px"
  "5": "20px"
  "6": "24px"
  "8": "32px"
  "10": "40px"
  "12": "48px"
  "16": "64px"
components:
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.surface-0}"
    rounded: "{rounded.sm}"
    padding: "8px 16px"
  button-primary-hover:
    backgroundColor: "{colors.primary-hover}"
    textColor: "{colors.surface-0}"
    rounded: "{rounded.sm}"
    padding: "8px 16px"
  button-secondary:
    backgroundColor: "{colors.surface-0}"
    textColor: "{colors.text-primary}"
    rounded: "{rounded.sm}"
    padding: "8px 16px"
  button-ghost:
    backgroundColor: "transparent"
    textColor: "{colors.text-secondary}"
    rounded: "{rounded.sm}"
    padding: "8px 12px"
  tag-critical:
    backgroundColor: "{colors.surface-0}"
    textColor: "{colors.delta-critical}"
    rounded: "{rounded.xs}"
    padding: "2px 6px"
  tag-moderate:
    backgroundColor: "{colors.surface-0}"
    textColor: "{colors.delta-moderate}"
    rounded: "{rounded.xs}"
    padding: "2px 6px"
  tag-met:
    backgroundColor: "{colors.surface-0}"
    textColor: "{colors.delta-met}"
    rounded: "{rounded.xs}"
    padding: "2px 6px"
---

# Design System: SkillGap Precision Diagnostic Console

## 1. Design Philosophy and Visual Identity

**Creative North Star: "The Precision Diagnostic Console"**

SkillGap is an objective technical capability measurement and professional development platform for production software engineers. The design system rejects generic consumer SaaS aesthetics, decorative illustrations, floating card syndromes, and pastel status badges. Instead, it embodies the calm, utilitarian rigor of a mission-critical observability console (Grafana, Datadog, Prometheus) synthesized with the typographic clarity, generous margins, and editorial discipline of an authoritative engineering journal.

The system serves three primary modes of user interaction:
1. **Persuade & Explore (Public Surfaces):** Deliberate editorial pacing, generous vertical whitespace, structured role expectation matrices, and clear navigation paths without aggressive marketing embellishments.
2. **Operate & Focus (Assessment Sanctum):** Single-column focus mode (constrained strictly to a 760px maximum reading column) where global navigation is suppressed to eliminate distraction, supporting deep technical scenario analysis.
3. **Audit & Remediate (Diagnostic Results & Curriculum):** High-density tabular data ledgers, topological dependency visualizations, and discrete linear micro-steppers that make capability deltas immediately scannable.

### Key Visual Rejections (Anti-References)
- **No Card Fatigue:** Do not enclose every data item inside a floating box with rounded corners and drop shadows. Section separation is achieved through 1px hairline dividing rules, tonal shifts, and intentional whitespace.
- **No Coordinate-Distorting Radar Charts:** Never use multi-axis spider or radar graphs. Area scaling distort differences quadratically ($r_1 \times r_2$) and arbitrary angular positioning implies false correlations between independent technical skills.
- **No Pastel Pill Badges:** Never use rounded-full badges with light-colored pastel backgrounds (e.g., light red or light green pill fills). Indicators use flat hairline frames with high-contrast text and geometric symbols.
- **No Decorative Gradients or Blobs:** Avoid background gradients, colorful blur orbs, and ornamental illustrations. Visual energy comes from typographical hierarchy, data density, and functional color accents.

### Core Philosophy Rules
- **The Telemetry Grounding Rule.** The interface must feel like an operational engineering tool. If a visual element does not contribute to data scanability, scenario comprehension, or task execution, it must be removed.
- **The Anti-Card Rule.** Default to flat tabular ledgers with 1px dividing rules rather than isolated floating cards. Containers are bounded by subtle borders, not elevated shadows.
- **The Objective Diagnostic Rule.** Performance is reported as concrete mastery tiers (L1 Novice to L5 Expert) and signed numerical deltas (`-2`, `-1`, `0`), never as subjective percentages, gamified badges, or vague scorecards.

---

## 2. Color Tokens and Semantic Colors

The color palette is light-first, high-contrast, and deeply restrained. All colors are specified as concrete hexadecimal tokens mapped into PrimeNG Aura and Tailwind CSS utility classes.

### Palette Architecture

```text
+----------------------------------------------------------------------------------------------------+
| SKILLGAP PALETTE ARCHITECTURE (LIGHT-FIRST SPECIFICATION)                                         |
|                                                                                                    |
| Canvas Light:       #FAF9F7 (Technical Off-White)   | Canvas Dark:       #0F172A (Deep Slate)     |
| Surface Tint:       #F1F3F5 (Subtle Cool Tint)      | Surface Tint Dark: #1E293B (Elevated Slate) |
| Hairline Border:    #E2E8F0 (1px Dividing Rule)     | Hairline Dark:     #334155 (Subtle Border)  |
| Primary Text:       #0F172A (High Contrast 16.9:1)  | Primary Dark Text: #F8FAFC (Clean White)     |
| Secondary Text:     #475569 (Secondary Text 7.2:1)  | Muted Dark Text:   #94A3B8 (Secondary Slate)|
|                                                                                                    |
| Functional Accent:  #1D4ED8 (Deep Precision Blue)   | Accent Focus Ring: #1D4ED8 (Focus Outline)   |
| Critical Delta:     #DC2626 (Crimson - 4.59:1)      | Moderate Delta:    #B45309 (Dark Amber 4.77:1)|
| Benchmark Met:      #047857 (Dark Slate Green 5.21:1)| Neutral Status:   #475569 (Slate Neutral)  |
+----------------------------------------------------------------------------------------------------+
```

### Color Token Roster

#### 1. Canvas & Structural Surfaces
- **Canvas (`#FAF9F7`):** The primary application canvas. Warm, technical off-white that reduces eye fatigue during extended analytical reading compared to pure stark `#FFFFFF`.
- **Surface 0 (`#FFFFFF`):** High-clarity foreground surface used for interactive containers, tables, code panes, and input fields.
- **Surface 100 / Tint (`#F1F3F5`):** Subtle background tint for table header rows, code pane title bars, and hover highlights.
- **Surface 200 / Hairline Border (`#E2E8F0`):** The universal 1px structural dividing rule. Used for container borders, grid lines, and row dividers.

#### 2. Typography & Content
- **Text Primary (`#0F172A`):** Deep slate-black used for all headings, body text, problem descriptions, and active values.
- **Text Secondary (`#475569`):** Neutral slate used for supporting explanations, secondary actions, and table headers.
- **Text Muted / Metadata (`#64748B`):** Muted slate used strictly for timestamps, session IDs, and tertiary metadata. Maintains a 4.52:1 contrast ratio against the canvas.

#### 3. Functional Accent
- **Primary Accent Blue (`#1D4ED8`):** Precision ultramarine blue used strictly for primary call-to-action buttons, active navigation indicators, and selected option states. Kept rare to preserve its visual hierarchy.
- **Primary Hover (`#1E40AF`):** Darkened blue for pointer hover states on primary interactive elements.
- **Primary Subtle / Selected Tint (`#EFF6FF`):** Light blue background wash for selected option rows in the assessment workspace.
- **Focus Ring Blue (`#1D4ED8`):** High-visibility focus ring color providing 6.37:1 contrast on `#FAF9F7` and 6.70:1 on `#FFFFFF` for WCAG 2.1 SC 1.4.11 non-text contrast compliance.

#### 4. Semantic Status Colors (Mathematically Verified)
All semantic status colors meet the WCAG AA minimum contrast ratio of 4.5:1 for normal text on both the `#FAF9F7` canvas and `#FFFFFF` pure white:

| Token Name | Hex Code | Contrast on `#FAF9F7` | Contrast on `#FFFFFF` | Status Meaning |
| :--- | :--- | :--- | :--- | :--- |
| **`delta-critical`** | `#DC2626` | **4.59 : 1** | **4.83 : 1** | Deficit $\ge 2$ levels below target expectation |
| **`delta-moderate`** | `#B45309` | **4.77 : 1** | **5.02 : 1** | Deficit $= 1$ level below target expectation |
| **`delta-met`** | `#047857` | **5.21 : 1** | **5.48 : 1** | Proficiency meets or exceeds target benchmark |
| **`delta-neutral`** | `#475569` | **7.20 : 1** | **7.58 : 1** | Unassessed baseline or informational status |

### Multi-Channel Non-Color Signaling
Color is never the sole medium used to convey status. All semantic indicators must simultaneously combine:
1. A darkened, high-contrast semantic color.
2. A distinct geometric ASCII glyph (`[!]`, `[-]`, `[o]`).
3. An explicit textual status label (`CRITICAL GAP`, `MODERATE GAP`, `BENCHMARK MET`).
4. An exact signed numerical delta value (`[-2]`, `[-1]`, `[ 0]`).

### Named Color Rules
- **The Multi-Channel Guarantee Rule.** No status may be represented by a color dot alone. Every status indicator must include a text label or numerical delta.
- **The Zero-Pastel Rule.** Status tags must never use light-colored pastel background fills. Tags render with a 1px border (`#E2E8F0`), transparent or white background, and high-contrast foreground text.
- **The 10% Accent Rule.** Primary Blue (`#1D4ED8`) may not occupy more than 10% of the visual area of any screen. Its power comes from restraint.

---

## 3. Typography System

The typography system pairs **Inter** (human-read prose, instructions, and UI labels) with **JetBrains Mono** (technical artifacts, code, scores, and taxonomy identifiers).

### Font Stack Specifications
- **Primary Interface Font:** `Inter, -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif`
- **Technical & Data Font:** `"JetBrains Mono", ui-monospace, SFMono-Regular, Menlo, monospace`

### Typography Scale & Semantic Assignment Table

| Role | Family | Size / Line-Height | Weight | Tracking | Usage Context |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Display Heading** | Inter | 32px / 40px (1.25) | 700 (Bold) | -0.02em | Landing page hero headlines |
| **Page Title (H1)** | Inter | 24px / 32px (1.33) | 700 (Bold) | -0.015em | Top-level view headers (Results, Briefing) |
| **Section Heading (H2)** | Inter | 18px / 26px (1.44) | 600 (SemiBold) | -0.01em | Major section dividers, matrix headers |
| **Subsection (H3)** | Inter | 15px / 22px (1.46) | 600 (SemiBold) | 0 | Competency titles, milestone titles, form labels |
| **Scenario / Prose** | Inter | 14px / 22px (1.57) | 400 (Regular) | 0 | Assessment incident statements, rationales |
| **Standard UI Body** | Inter | 13px / 20px (1.54) | 400 (Regular) | 0 | Button labels, body copy, navigation items |
| **Technical Data & Levels** | JetBrains Mono | 12px / 16px (1.33) | 600 (SemiBold) | 0 | `L1`–`L5` tokens, numerical deltas, status tags |
| **Code & Config Artifacts** | JetBrains Mono | 12px / 18px (1.50) | 400 (Regular) | 0 | YAML manifests, Dockerfiles, command blocks |
| **Micro Metadata** | JetBrains Mono | 11px / 14px (1.27) | 500 (Medium) | +0.02em | Session IDs, timestamps, DAG dependency keys |

### Minimum Type Size Standard
To ensure legibility under all workstation conditions:
- **12px (`0.75rem`)** is the mandatory minimum size for all meaningful text, data tokens, labels, and interactive triggers.
- **11px (`0.6875rem`)** is permitted exclusively for secondary non-critical micro-metadata (such as SHA hashes, timestamps, and DAG dependency tags).
- No text element in the entire application may render smaller than 11px.

### Named Typography Rules
- **The Strict Font Separation Rule.** Never use monospace for conversational prose or generic button text. Never use sans-serif for numerical scores, levels, or code snippets.
- **The Comfortable Line-Height Rule.** Scenario reading prose must maintain a line-height of at least 1.55 (22px on 14px type) to support prolonged analytical focus without visual fatigue.

---

## 4. Spacing Scale

The spacing scale is based on a strict 4px modular grid. Arbitrary pixel offsets (e.g., `margin-top: 13px`) are strictly forbidden.

| Token | Pixels | Rem | Typical Usage Context |
| :--- | :--- | :--- | :--- |
| `space-0` | 0px | 0rem | Reset / flush alignment |
| `space-1` | 4px | 0.25rem | Micro gaps, badge inner padding, border offsets |
| `space-2` | 8px | 0.5rem | Button vertical padding, icon-to-label gaps, tight item spacing |
| `space-3` | 12px | 0.75rem | Option row padding, table cell vertical padding, input padding |
| `space-4` | 16px | 1.0rem | Standard container padding, form field gaps, table cell horizontal padding |
| `space-5` | 20px | 1.25rem | Card / container internal padding on tablet |
| `space-6` | 24px | 1.5rem | Section spacing within workspaces, component group margins |
| `space-8` | 32px | 2.0rem | Major section dividers on desktop, page header bottom margin |
| `space-10` | 40px | 2.5rem | Telemetry bar height, large section gaps |
| `space-12` | 48px | 3.0rem | Marketing landing vertical section padding |
| `space-16` | 64px | 4.0rem | Landing hero vertical padding |

### Named Spacing Rules
- **The Grid Multiplier Rule.** All margins, paddings, and layout gaps must evaluate to a multiple of 4px.
- **The Contextual Density Rule.** Assessment Focus Mode uses compact 12px padding between option rows; Marketing surfaces use 32px–48px gaps to provide editorial breathing room.

---

## 5. Layout and Responsive Breakpoints

### Breakpoint Matrix

| Breakpoint | Minimum Width | Primary Target Devices | Layout Behavior |
| :--- | :--- | :--- | :--- |
| `sm` | 640px | Large mobile phones (landscape), small tablets | Single-column stacked layout, full-width buttons |
| `md` | 768px | Tablets (portrait), small laptops | Two-column grid, compact table layout |
| `lg` | 1024px | Tablets (landscape), standard laptops | Full navigation bar, side-by-side matrices |
| `xl` | 1280px | Desktop monitors | Maximum container constraint (1280px), multi-column ledgers |
| `2xl` | 1536px | Large desktop displays | Centered container with generous fluid margins |

### Spatial Models by Interaction Mode

#### 1. Public Marketing & Exploration Mode (`/`, `/jobs`, `/jobs/:id`)
- **Container:** Centered max-width of **1200px** with responsive horizontal padding (16px on mobile, 32px on tablet, 48px on desktop).
- **Hero Layout:** Asymmetric 60/40 desktop split: left column hosts value proposition, role selectors, and CTA; right column hosts the live preview benchmark ledger.
- **Vertical Rhythm:** 48px to 64px between primary sections.

#### 2. Assessment Sanctum / Focus Mode (`/assessments/:id`)
- **Reading Sanctum Constraint:** Content is strictly bounded to a centered **760px maximum reading column**.
- **Navigation Suppression:** Global headers, sidebars, account switchers, and footers are completely suppressed. The top of the viewport hosts a persistent **40px telemetry bar** displaying progress (`Question 7 of ~16-24`), domain topic, and autosave status.
- **Vertical Stacking:** Incident description -> framed code pane -> answer option rows -> hotkey hint bar and advance button.

#### 3. Diagnostic Results & Administrative Mode (`/assessments/:id/results`, `/admin/*`)
- **Container:** Full desktop width constrained to **1280px**.
- **Grid Structure:** Dense, multi-column tabular ledgers with sticky headers, fixed-width metadata columns, and flexible description cells.

### Named Layout Rules
- **The Single-Column Focus Rule.** The active assessment question view may never exceed 760px in content width. Wider reading widths cause excessive eye-tracking fatigue.
- **The Zero-Horizontal-Scroll Rule.** No viewport size down to 360px may trigger horizontal scrollbars. Tables and code panes must wrap or provide self-contained horizontal scrolling containers.

---

## 6. Borders, Radiuses, and Elevation

### Hairline Structural Architecture
SkillGap rejects heavy dropped shadows. Visual elevation is communicated through border contrast, surface tonal shifts, and 1px hairline dividing rules:
- **Default Border:** 1px solid `#E2E8F0` (`border-surface-200`).
- **Interactive Hover Border:** 1px solid `#CBD5E1` (`border-surface-300`).
- **Active / Selected Border:** 1px solid `#1D4ED8` (`border-primary`).
- **Focus Outline:** 2px solid `#1D4ED8` with a 2px offset (`ring-2 ring-primary ring-offset-2`).

### Micro-Radius Scale
Containers maintain sharp, engineered micro-radii. Bulbous corners and pill shapes are strictly prohibited:

| Token | Value | Tailwind Class | Permitted Component Applications |
| :--- | :--- | :--- | :--- |
| `rounded-none` | 0px | `rounded-none` | Full-width bars, table divider borders |
| `rounded-xs` | 2px | `rounded-xs` | Status tags, micro-stepper segments, small badges |
| `rounded-sm` | 3px | `rounded-sm` | Primary & secondary buttons, text input fields, code frames |
| `rounded-md` | 4px | `rounded-md` | Option choice cards, dialog containers, notification banners |
| `rounded-lg` | 6px | `rounded-lg` | Outer modal shells, major panel wrappers (maximum radius) |

*Prohibition:* `rounded-full` is strictly prohibited except for purely circular icon backgrounds or status dots. Never create pill-shaped buttons or pill tags.

### Elevation Vocabulary
- **At Rest:** Flat (`shadow-none`). All surfaces sit flush on `#FAF9F7` or `#FFFFFF` bounded by 1px hairline rules.
- **Hover on Interactive Element:** Subtle hairline contrast shift (`border-surface-300`) with zero drop shadow.
- **Modals & Overlays:** `box-shadow: 0 4px 20px -2px rgba(15, 23, 42, 0.08)` paired with a 1px `#E2E8F0` border and `#0F172A` backdrop scrim at 40% opacity.

### Named Shape & Elevation Rules
- **The Flat-by-Default Rule.** Surfaces are flat at rest. Elevation is communicated through border contrast and background tone, not blurry drop shadows.
- **The Sharp Corner Rule.** No interactive component or container may have a border-radius exceeding 6px.

---

## 7. Component Design Conventions

All components must map directly to official PrimeNG Aura components styled with Tailwind utility classes. Raw HTML widgets or ad-hoc custom CSS are strictly prohibited.

### 1. Buttons (`p-button`)
- **Primary Action:** Solid background `#1D4ED8`, text `#FFFFFF`, 1px border `#1E40AF`, radius `rounded-sm` (3px), padding `8px 16px` (`py-2 px-4`). Hover: `#1E40AF`. Focus: 2px `#1D4ED8` ring with 2px offset.
- **Secondary Action:** Background `#FFFFFF`, text `#0F172A`, 1px hairline border `#E2E8F0`, radius `rounded-sm` (3px), padding `8px 16px`. Hover: background `#F1F3F5`. Focus: 2px `#1D4ED8` ring with 2px offset.
- **Text / Ghost Action:** Transparent background, text `#475569`, radius `rounded-sm` (3px), padding `8px 12px`. Hover: background `#F1F3F5`, text `#0F172A`.
- **Destructive Action:** Background `#FFFFFF`, text `#DC2626`, 1px border `#FCA5A5`, radius `rounded-sm` (3px). Hover: background `#FEF2F2`.

### 2. Form Inputs & Text Fields (`p-inputtext`)
- **Style:** Background `#FFFFFF`, text `#0F172A`, 1px border `#E2E8F0`, radius `rounded-sm` (3px), padding `8px 12px` (`py-2 px-3`), font Inter 13px.
- **Focus State:** 1px border `#1D4ED8` with 2px `#1D4ED8` focus ring with 2px offset (`ring-2 ring-primary ring-offset-2`).
- **Error State:** 1px border `#DC2626` with red error helper text below the field.

### 3. Assessment Option Rows (Choice Selectors)
- **Geometry:** Full-width rectangular container with 1px `#E2E8F0` border, `rounded-md` (4px) radius, 12px internal padding (`p-3`).
- **Typography:** Inter 13px (1.54 line-height), text `#0F172A`.
- **States:**
  - *Default:* Background `#FFFFFF`, border `#E2E8F0`.
  - *Hover:* Background `#F8FAFC`, border `#CBD5E1`.
  - *Selected:* Background `#EFF6FF`, border `#1D4ED8`, solid blue radio indicator.
  - *Keyboard Focus:* 2px `#1D4ED8` ring with 2px offset.

### 4. Data Ledgers & Tables (`p-table`)
- **Header Row:** Background `#F1F3F5`, text `#475569`, font JetBrains Mono 11px uppercase with +0.02em tracking, 1px bottom border `#E2E8F0`, padding `8px 16px`.
- **Body Rows:** Background `#FFFFFF`, 1px bottom border `#E2E8F0`, vertical cell padding 12px (`py-3`), horizontal cell padding 16px (`px-4`). Zero alternating zebra striping. Hover: background `#F8FAFC`.
- **Numeric Alignment:** All numerical values, levels, and percentages must align to the right or center using tabular figures (`font-mono`).

### 5. Status Tags & Badges (`p-tag`)
- **Geometry:** 1px border, 2px radius (`rounded-xs`), padding `2px 6px` (`py-0.5 px-1.5`).
- **Typography:** JetBrains Mono 11px or 12px, weight 600 (SemiBold).
- **Variants:**
  - *Critical:* Border `#FCA5A5`, background `#FFFFFF`, text `#DC2626`.
  - *Moderate:* Border `#FCD34D`, background `#FFFFFF`, text `#B45309`.
  - *Role Ready:* Border `#6EE7B7`, background `#FFFFFF`, text `#047857`.
  - *Neutral / Tag:* Border `#E2E8F0`, background `#F8FAFC`, text `#475569`.

### 6. Modal Dialogs (`p-dialog`, `p-confirmdialog`)
- **Geometry:** Bounded shell with 1px `#E2E8F0` border, `rounded-lg` (6px) radius, background `#FFFFFF`. Maximum width 520px for confirmation dialogs.
- **Header:** Inter 16px SemiBold, 1px bottom border `#E2E8F0`, padding 16px 20px.
- **Footer:** 1px top border `#E2E8F0`, padding 12px 20px, right-aligned action buttons with secondary action preceding primary.

---

## 8. Competency Visualization Specifications

SkillGap measures competency on a discrete 5-level scale (L1 Novice to L5 Expert). All radar charts and spider graphs are strictly prohibited.

### Discrete 5-Level Scale Definitions
- **L1 (Novice):** Understands fundamental definitions, terminology, and high-level concepts; requires guided workflows.
- **L2 (Advanced Beginner):** Demonstrates basic syntax familiarity, common CLI workflows, and routine operational tasks.
- **L3 (Competent):** Independently builds, configures, and debugs standard production services; diagnoses common incidents.
- **L4 (Proficient):** Deep production mastery; handles edge cases, resilience patterns, scaling, and security posture.
- **L5 (Expert):** Sets architectural direction, defines platform governance standards, and mentors engineering teams.

### Linear Micro-Stepper Specification
The 5-tier micro-stepper renders as 5 horizontal segments that visually represent capability acquisition:
- `[■]` Solid Segment: Observed capability level achieved by candidate.
- `[.]` Dashed / Patterned Segment: Gap delta deficit between observed score and target benchmark.
- `[ ]` Empty Segment: Unattained level beyond role requirement.

```text
Level 1 (Novice)           : [■][ ][ ][ ][ ]
Level 2 (Advanced Beginner): [■][■][ ][ ][ ]
Level 3 (Competent)        : [■][■][■][ ][ ]
Level 4 (Proficient)       : [■][■][■][■][ ]
Level 5 (Expert)           : [■][■][■][■][■]
```

### Triple Metric Display Requirement
Every competency row on diagnostic results must explicitly display:
1. **Domain Title** (Inter 14px SemiBold).
2. **Observed Level vs Target Benchmark** (JetBrains Mono 12px, e.g., `Observed: L2 | Target: L4`).
3. **Linear Micro-Stepper** (`[■][■][.][.][ ]`).
4. **Signed Numerical Delta** (`[-2 Levels]`, `[-1 Level]`, `[ 0 Levels]`).
5. **Multi-Channel Status Tag** (`[!] CRITICAL GAP`, `[-] MODERATE GAP`, `[o] ROLE READY`).
6. **Diagnostic Rationale** (Inter 13px, comfortable 1.54 line-height explaining score derivation).

```text
CONCRETE RESULTS ROW SPECIFICATION:

1. Container Orchestration                   Observed: L2 | Target: L4   [!] CRITICAL GAP [-2]
   Proficiency: [■][■][.][.][ ]  (L1-L2 Observed, L3-L4 Gap Deficit, L5 Unattained)
   Rationale: Candidate demonstrated basic Docker syntax familiarity but failed scenario
   evaluations on pod eviction lifecycles, rolling update ingress routing, and resource quotas.
```

### Topological DAG Prerequisite Representation
Learning recommendations are visually sequenced by the backend Directed Acyclic Graph (DAG):
- Foundational dependencies must precede advanced topics.
- Modules display upstream prerequisite tags (`Requires: Linux & Shell Scripting (Satisfied)`) and downstream unlock tags (`Prerequisite for: Container Orchestration`).

---

## 9. Assessment Interaction States

The assessment workspace is a high-stakes, intellectual environment. Interaction design must eliminate accidental loss of progress.

### Autosave State Machine
Answers are persisted asynchronously to the server upon option selection:
1. **Saving State:** Render monospaced label `[...] Saving answer...` with a subtle pulsing indicator.
2. **Saved State:** Render monospaced label `[o] Saved at 14:32:05` in text `#475569`.
3. **Save Failed State:** Render monospaced warning `[!] Save failed - network offline` in `#DC2626` with an immediate `[ Retry Save ]` trigger. Option remains visibly selected in local state.

### Keyboard Navigation & Hotkeys
- Number keys `1`–`4` immediately select the corresponding option row.
- `Enter` advances to the next question when an option is selected.
- `Escape` invokes the Pause Assessment confirmation dialog.
- Persistent hotkey footer hint: `Keys 1-4 select option | Enter advances`.

### Inactivity Expiration Notification (Pilot Policy)
- Inactivity expiration threshold: **30 days** for unsubmitted draft sessions.
- Advance warning notification delivered starting at **7 days remaining** (Day 23).
- **Data Preservation Guarantee:** Session expiration closes the draft session but **must not silently delete server-confirmed answers**. Formal retention and deletion schedules remain governed by a separate policy decision.

---

## 10. Loading, Empty, Error, and Success States

Every screen and data container must provide deterministic implementations for all four secondary states.

### 1. Loading States (Skeleton Loaders)
- **Prohibition:** Avoid full-screen blocking spinners or spinner wheels.
- **Pattern:** Use PrimeNG `p-skeleton` with flat hairline borders mimicking the target data layout.
- **Progress Bars:** For assessment submission transitions, use `p-progressbar` with an indeterminate hairline blue bar (`bg-primary`) and step-by-step audit logs.

### 2. Empty States (Zero Data)
- **Anatomy:** Left-aligned or centered flat container bounded by 1px `#E2E8F0` border.
- **Content:**
  - Crisp title in Inter 15px SemiBold (`No Active Assessments Found`).
  - Clear, informative description in Inter 13px (`You have not initialized an evaluation for this role. Browse available roles to begin.`).
  - Primary call-to-action button (`[ Explore Engineering Roles -> ]`).
- **Prohibition:** No cartoonish empty-box illustrations or playful mascots.

### 3. Error States (RFC 7807 Problem Details)
- **Container:** 1px border `#FCA5A5`, background `#FFFFFF`, text `#0F172A`, 3px radius.
- **Content:**
  - Status header with `[!]` glyph in `#DC2626` (`Error 409: Session Already Finalized`).
  - RFC 7807 problem detail summary and actionable remediation instruction.
  - Action button: `[ Retry Action ]` or `[ Return to Dashboard ]`.
- **Prohibition:** Never swallow exceptions or display blank white screens.

### 4. Success States
- **Container:** 1px border `#6EE7B7`, background `#FFFFFF`, text `#0F172A`, 3px radius.
- **Content:** `[o]` glyph in `#047857`, followed by a concise confirmation sentence and unambiguous next-step trigger.

---

## 11. Accessibility Requirements

SkillGap enforces strict conformance with **WCAG 2.1 Level AA** standards.

### Color Contrast Mandate
- Normal text ($< 18$px regular or $< 14$px bold) must maintain a minimum contrast ratio of **4.5:1** against its backing surface.
- Large text ($\ge 18$px regular or $\ge 14$px bold) and functional UI components (borders, icons) must maintain a minimum contrast ratio of **3.0:1**.

### Focus Indicator Standards
- Focus rings must be clearly visible on keyboard navigation: `ring-2 ring-blue-300 ring-offset-2`.
- Default browser outlines that fail visibility or get clipped by `overflow: hidden` are prohibited.

### Screen Reader Support
- All interactive triggers must feature explicit `aria-label` or visible text content.
- Autosave status announcements must use `aria-live="polite"` regions so assistive technologies receive persistence confirmations without interrupting reading.
- Linear micro-steppers must include descriptive text alternatives (`aria-label="Observed Level 2 of 5, Target Level 4 of 5, Gap deficit 2 levels"`).

### Touch Target Minimum
- On touch devices, all buttons, option rows, and interactive links must provide an active hit target of at least **44px $\times$ 44px**.

---

## 12. Responsive Behavior

Layouts adapt gracefully across three responsive viewport ranges:

### Desktop Viewport ($\ge 1024$px)
- Multi-column data ledgers with full descriptive text, tabular level chips, and linear micro-steppers.
- Asymmetric split-screen hero on landing page.
- Assessment Focus Mode constrained to centered 760px column.

### Tablet Viewport ($768$px – $1023$px)
- Multi-column tables collapse secondary metadata columns.
- Grid layouts adjust from 3 or 4 columns down to 2 columns.
- Padding drops to 24px (`px-6`).

### Mobile Viewport ($360$px – $767$px)
- Full-width stacked linear layout.
- Horizontal ledgers collapse into vertically stacked metric cards with hairline dividers.
- Top telemetry bar sticks to the top of the mobile viewport (`sticky top-0 z-20`).
- Touch targets expand to full viewport width with minimum 44px height.
- Assessment question options stack with full-width tap targets.

---

## 13. PrimeNG Aura Integration Guidelines

SkillGap builds upon PrimeNG Aura using `definePreset` in `frontend/src/app/theme/skillgap-preset.ts`.

### Preset Extension Contract

```typescript
// frontend/src/app/theme/skillgap-preset.ts
import { definePreset } from '@primeng/themes';
import Aura from '@primeng/themes/aura';

export const SkillGapPreset = definePreset(Aura, {
  primitive: {
    borderRadius: {
      none: '0',
      xs: '2px',
      sm: '3px',
      md: '4px',
      lg: '6px',
      xl: '8px'
    }
  },
  semantic: {
    primary: {
      50: '#eff6ff',
      100: '#dbeafe',
      200: '#bfdbfe',
      300: '#93c5fd',
      400: '#60a5fa',
      500: '#2563eb',
      600: '#1d4ed8', // Approved Primary Accent
      700: '#1e40af', // Hover State
      800: '#1e3a8a',
      900: '#172554',
      950: '#0f172a'
    },
    colorScheme: {
      light: {
        surface: {
          0: '#ffffff',
          50: '#FAF9F7', // Approved Canvas
          100: '#F1F3F5', // Tint
          200: '#E2E8F0', // Hairline Border
          300: '#CBD5E1',
          400: '#94A3B8',
          500: '#64748B', // Muted Text
          600: '#475569', // Secondary Text
          700: '#334155',
          800: '#1E293B',
          900: '#0F172A', // Primary Text
          950: '#020617'
        }
      }
    }
  }
});
```

### CSS Layer Order
To ensure Tailwind utilities cleanly override PrimeNG default styles without specificity hacks:
```css
@layer tailwind-base, primeng, tailwind-utilities;
```

### PrimeTemplate Slot Requirement
When passing custom templates into PrimeNG components (such as `header`, `footer`, `body`), always import `PrimeTemplate` from `primeng/api` in the standalone component's `imports` array.

---

## 14. Tailwind CSS Conventions

### The Zero Component CSS Invariant
- **Strict Rule:** Never write custom CSS rules in `*.component.css` files. All component CSS files must remain empty.
- Layout, spacing, alignment, and typography must be declared exclusively via Tailwind utility classes and `tailwindcss-primeui` tokens.

### Approved Tailwind Utility Mappings
- **Canvas Background:** `bg-[#FAF9F7]` or `bg-surface-50`
- **Surface Background:** `bg-white` or `bg-surface-0`
- **Tonal Tint Background:** `bg-surface-100` (`#F1F3F5`)
- **Hairline Border:** `border border-surface-200` (`#E2E8F0`)
- **Primary Text:** `text-surface-900` (`#0F172A`)
- **Secondary Text:** `text-surface-600` (`#475569`)
- **Muted Metadata:** `text-surface-500` (`#64748B`)
- **Primary Accent:** `bg-primary` / `text-primary` (`#1D4ED8`)
- **Critical Status:** `text-red-600 border-red-200` (`#DC2626`)
- **Moderate Status:** `text-amber-700 border-amber-300` (`#B45309`)
- **Benchmark Met Status:** `text-emerald-700 border-emerald-300` (`#047857`)
- **Typography Font Families:** `font-sans` (Inter) vs `font-mono` (JetBrains Mono)

---

## 15. Rules for Introducing New Components or Modifying Existing Ones

`DESIGN.md` is the single source of truth for all frontend visual conventions. Every contributor and AI coding agent must adhere to the following governance protocol:

### 1. The Single Source of Truth Mandate
- No page, component, or developer may invent ad-hoc colors, custom drop shadows, or unapproved border radii.
- If a proposed UI element cannot be built with existing PrimeNG components and documented design tokens, the developer must propose a design system change rather than introducing a page-specific style hack.

### 2. Design System Change RFC Process
A formal update to `DESIGN.md` (and its associated preset/config) is required when:
1. Introducing a new semantic status color or state indicator.
2. Adding a new PrimeNG component family not yet present in the design system inventory.
3. Modifying breakpoint thresholds or layout constraints.
4. Changing font pairings or typography scale ratios.

### 3. Pre-Merge Verification Checklist
Before submitting a pull request that affects the frontend UI:
- [ ] Uses Inter for all UI prose and JetBrains Mono for data/code.
- [ ] No ad-hoc CSS written in `*.component.css`.
- [ ] All colors derive from design tokens; no arbitrary hex codes in HTML classes.
- [ ] All borders use 1px hairline rules (`border-surface-200`).
- [ ] No `rounded-full` pills on containers or status tags.
- [ ] Verified contrast $\ge 4.5:1$ for all text elements.
- [ ] Semantic indicators provide multi-channel non-color signaling.
- [ ] Assessment question workspace respects 760px single-column constraint.
- [ ] Zero emojis in UI copy, code comments, and documentation.
- [ ] Layout tested and verified on both 1440px desktop and 390px mobile viewports.
