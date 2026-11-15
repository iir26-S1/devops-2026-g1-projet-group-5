# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

- Primary Learners & Candidates: Engineering students, junior-to-mid software developers, and infrastructure specialists (DevOps engineers, Cloud architects, Full-Stack developers) preparing for specific technical roles through objective capability measurement.
- Platform Administrators: Pedagogical and program administrators who curate job taxonomies, competence frameworks, question banks, and learning resource catalogs via administrative workflows. Basic administrative authorization (P0) secures these endpoints.
- Internal MLOps / DevOps Operators: Engineering and infrastructure operators who manage model training runs, validation gates, CI/CD automation, container orchestration, and observability (Prometheus/Grafana/ELK), distinct from functional platform administrators.
- Technical Recruiters: Fully deferred from MVP and preserved in the post-MVP roadmap. Recruiter-facing functionality, verified candidate directories, and employer screening are excluded from the initial release; the recruiter section and CTA are removed from the approved MVP homepage scope.

## Product Purpose

SkillGap bridges the gap between academic/self-taught knowledge and production-grade engineering requirements. It evaluates candidate capabilities against standardized industry role baselines across granular mastery levels (L1 to L5), pinpoints exact competency deficits, and generates an ML-driven, prerequisite-aware curriculum to achieve verified role readiness.

## Positioning

Unlike superficial quiz platforms or trivia-based certification tests, SkillGap provides deterministic, granular diagnostics (e.g., "Terraform: L2. Role requires L4"). It translates deficits into ordered dependency graphs and actionable learning sprints rather than abstract scores or generic course catalogs.

## Operating Context

SkillGap is accessed primarily on desktop workstations during focused assessment sessions, technical study, and interview preparation, with mobile accessibility for progress monitoring. The technical domain reflects real-world production engineering: Git workflows, container orchestration, CI/CD pipelines, cloud infrastructure, and reactive web applications.

## Capabilities and Constraints

- Architecture: Angular 18 standalone components, PrimeNG Aura theme preset, Tailwind CSS with `tailwindcss-primeui` utilities.
- Backend & ML: Spring Boot 3 REST services and FastAPI Python ML inference engine, strictly governed by OpenAPI 3.0 specifications.
- Assessment Engine: Scenario-based multiple-choice questions (QCM) measuring practical architectural decisions, configuration diagnostics, and debugging logic; live coding and terminal execution sandboxes are explicitly excluded from the MVP. The assessment session is configured with 2 baseline questions per competency and 1 to 2 adaptive follow-up questions where needed, resulting in approximately 14 to 24 questions for role profiles with 7 to 8 competencies. Sessions have no countdown timer; they include progress tracking, autosave, and pause/resume capability. These parameters are initial pilot assumptions requiring empirical calibration.
- Competency Dependencies: Dedicated competency dependency relationship entity in the backend schema rather than embedding `prerequisiteSkillIds` inside `SkillExpectation`. The backend serves as the canonical source of truth, enforcing Directed Acyclic Graph (DAG) validation and cycle detection. The ML recommendation service consumes this validated graph structure during inference to topologically sequence curriculum modules so that prerequisite skills precede advanced topics.
- Observable ML Fallback: The ML recommendation service must provide an explicit deterministic business-rule fallback when the model is unavailable or encounters high latency. Successful deterministic fallback returns an appropriate successful API response (HTTP 200) containing `recommendationSource` (`RULE_ENGINE`) and `modelStatus` (`DEGRADED` or `FALLBACK`) metadata. Fallback executions emit structured logs and Prometheus metrics. RFC 7807 problem details apply strictly to actual request failures (where neither the model nor the fallback rule engine can fulfill the request), not to successful fallback responses.
- Learning Resource Catalog Seeding: Catalog content is pre-seeded via an idempotent seed mechanism outside database schema migrations (avoiding mutable educational content in DDL/migration scripts). Each seed record specifies provider, URL, competency mapping, difficulty level, language, access information, and verification date.
- Authorization Tiering: Basic administrative authorization (securing administrative endpoints via JWT role guards) is classified as P0. US-15 adds P1 governance for assigning the fixed `LEARNER` and `ADMIN` roles, immediate session invalidation after role changes, and immutable administrative audit history. Dynamic role creation and permission matrices remain outside the approved scope.
- Engineering Standards: Anti-slop principles, strict typing (no `any`), fail-fast execution without fake mock fallbacks, zero emojis in code and technical documentation.
- Visual Constraints: Governed canonically by [DESIGN.md](file:///home/yassineamjad/skillgap/DESIGN.md). 2px to 6px micro-radii, 1px hairline rules, technical off-white canvas, zero pastel pill badges, and compact data density.

## Brand Commitments

- Name: SkillGap
- Identity: Precision Diagnostic Console with Editorial Restraint, restrained, authoritative, and developer-native.
- Visual System Source of Truth: Canonical design tokens, component conventions, typography, and layout rules are formally documented in [DESIGN.md](file:///home/yassineamjad/skillgap/DESIGN.md).
- Palette: Technical off-white canvas (`#FAF9F7`), high-contrast primary text (`#0F172A`), hairline dividing rules (`#E2E8F0`), and Precision Ultramarine Blue (`#1D4ED8`) as the single primary accent.
- Semantic Status Colors: Critical Gap Crimson (`#DC2626`), Moderate Gap Dark Amber (`#B45309`), and Benchmark Met Dark Slate Green (`#047857`). All status indicators enforce multi-channel signaling (color, distinct glyphs, text labels, and signed numerical deltas); pastel pill badge backgrounds are strictly prohibited.
- Typography: Inter for general UI prose, instructions, and navigation; JetBrains Mono for code, levels, numerical scores, signed deltas, and taxonomy identifiers.

## Evidence on Hand

- Competency Benchmark Methodology: Role baselines are formulated across five mastery levels (L1 Novice to L5 Expert). Traceable source references include CNCF Cloud Native Curricula (CKA/CKAD/CKS), Google SRE books and DevOps maturity models, AWS/Azure Professional Architect certification exam blueprints, and European e-Competence Framework (e-CF) / SFIA mappings.
- Concrete L1-L5 Proficiency Descriptors:
  - L1 (Novice): Understands fundamental definitions, terminology, and high-level concepts; requires step-by-step guidance.
  - L2 (Advanced Beginner): Demonstrates basic syntax familiarity, common CLI workflows, and routine operational tasks with reference documentation.
  - L3 (Competent): Independently builds, configures, and debugs standard production services; diagnoses common incidents.
  - L4 (Proficient): Deep production mastery; handles edge cases, resilience patterns, scaling, and security posture.
  - L5 (Expert): Sets architectural direction, defines platform governance standards, leads complex incident investigations, and mentors engineering teams.
- Framework Alignment Distinction: Role competency targets represent framework-aligned baseline profiles synthesized from industry standards, distinguished from psychometrically validated benchmarks which require formal empirical standard-setting studies.
- Project specification & requirements: `docs/specifications/cahier-des-charges.md`
- Dependency DAG and critical path analysis: `docs/architecture/dependency-graph.md`
- Core REST API OpenAPI contract: `docs/api-contracts/backend-api.yaml`
- Machine Learning API contract: `docs/api-contracts/ml-service-api.yaml`
- User stories backlog (US-01 through US-19): `docs/backlog/user-stories.md`

## Product Principles and MVP Priorities

1. Objective Capability Over Trivia: Test practical architecture and engineering decisions rather than memorized syntax.
2. Granular Determinism: Report exact proficiency levels and deltas (L1–L5) rather than vague percentiles.
3. Prerequisite-Aware Remediation: Every identified delta translates directly to a prioritized, dependency-respecting learning path governed by backend DAG validation.
4. Engineering-Grade Restraint: Prioritize scanability, typographic clarity, and information density over decorative gradients or animations.
5. Strict MVP Scope Governance:
   - P0 MVP Core: User registration & JWT session (US-01, US-02), basic administrative authorization for admin endpoints, role taxonomy & selection (US-03, US-04), question bank admin (US-05), scenario-based QCM assessment with 14-24 questions, no timer, progress tracking, autosave, pause/resume (US-06), competency delta calculation (US-07), ML gap prediction & recommendation (US-08, US-10) with observable deterministic fallback returning 200 OK and metadata (US-09), basic progress tracking (US-11), pre-seeded learning resources via idempotent loader, and MLOps tracking baseline (US-16, US-17).
   - P1 Post-MVP / Evolution: Assessment history comparison (US-12), comprehensive analytics dashboard (US-13), learning resource catalog management UI (US-14), and fixed-role user access governance with administrative audit history (US-15).
   - Deferred Roadmap: Recruiter portal, verified candidate search, and employer screening workflows. The recruiter section and CTA are removed from the approved MVP homepage scope. Live coding execution sandboxes and certified PDF exports remain deferred.

## Accessibility & Inclusion

- Target Standard: Conformance target of WCAG 2.1 Level AA across desktop, tablet, and mobile viewports (down to 360px).
- Color Contrast: All documented foreground text and semantic indicator combinations are mathematically verified to exceed the 4.5:1 contrast threshold on both `#FAF9F7` canvas and `#FFFFFF` surfaces.
- Implementation Validation: Full WCAG 2.1 AA conformance—including keyboard navigation parity, dynamic focus ring management, ARIA live region announcements for autosave state, and screen reader semantic mappings—will be verified and validated across the rendered interface during frontend implementation and browser QA.
