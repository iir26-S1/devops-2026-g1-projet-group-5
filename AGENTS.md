# AI Agent Guidelines & Engineering Standards

These rules apply to all AI coding agents (Antigravity, Copilot, Cursor, Claude Code, Devin) and team contributors working on SkillGap.

## 1. Anti-Slop Coding Principles

- **No Redundant Comments**: Do not write comments explaining what the code already says. Only write a single-line comment when non-obvious algorithmic complexity or external system constraints require it (e.g., `// Disk discovery`). Never use long dashes, banner dividers, or ornamental ASCII blocks.
- **Strict Typing**: Never use `any` or loose untyped objects in TypeScript/Angular. In Spring Boot, use explicit DTO records or classes with Bean Validation annotations. In FastAPI, enforce Pydantic schemas with type hints on all endpoints.
- **No Incomplete Code**: Do not commit placeholder stubs, dummy functions with `pass`, or `TODO` shortcuts. Implement complete, working logic or do not commit.
- **Robust Error Handling**: Never swallow exceptions with empty catch blocks. Always log structured errors and return appropriate RFC 7807 problem details or standard HTTP status codes.
- **Code Reuse & Zero Duplication (DRY)**: Actively search and inspect existing code before writing any new function. Reuse existing methods, classes, and utilities. Never duplicate logic. If existing logic needs small adjustments, refactor it cleanly rather than creating parallel copies.
- **No Silent Fallbacks or Mock Degradation (Fail-Fast)**: Do not write fallback mechanisms, fake return values, or degraded mock states to bypass errors. The solution must be fully correct and functional, or fail explicitly with structured errors. Never mask underlying defects with default fallbacks.
- **No Emojis**: Never include emojis in source code, inline comments, commit messages, pull request titles/descriptions, issue trackers, or technical documentation. Maintain a sober, professional engineering standard.
- **Dependencies & Boilerplate Reduction**: Avoid introducing unnecessary third-party libraries without team alignment. However, developer productivity libraries that eliminate boilerplate and reduce code complexity (such as Project Lombok in Spring Boot) are permitted and encouraged, provided annotation processors are properly configured in build tooling.

## 2. API Contract Compliance

- All REST endpoints, query parameters, headers, and request/response payloads must adhere to OpenAPI definitions located in `docs/api-contracts/`:
  - `docs/api-contracts/backend-api.yaml`: Core business logic, authentication, users, assessments.
  - `docs/api-contracts/ml-service-api.yaml`: Skill gap prediction and learning recommendation engine.
- If an endpoint or schema needs modification, update the OpenAPI contract in `docs/api-contracts/` first through a pull request before modifying service implementation code.

## 3. Git & Branching Rules

- **Branching**: Always branch off `main`. Never push directly to `main`.
  - `feat/<feature-name>`: New functionality
  - `fix/<bug-name>`: Bug fixes
  - `docs/<doc-name>`: Documentation and ADRs
  - `chore/<task-name>`: Build, tooling, CI, dependencies
- **Conventional Commits**: Format commit messages as `<type>(<scope>): <short description>`.
- **Pull Requests**: Every PR must link to a valid GitHub issue (`Closes #<id>` or `Fixes #<id>`), follow the repository PR template, and pass all CI checks.

## 4. Test-Driven Verification

- Any business logic or data transformation must include unit or integration tests.
- Tests must assert deterministic expectations, never mock away entire system validations.

## 5. Frontend Design Standards & Engineering Rules

You are a senior frontend engineer with strong product design skills. Your priority is to produce visually polished, distinctive, and production-quality interfaces, not merely functional components.

### 5.1 Technical Architecture (Angular 18, PrimeNG & Tailwind CSS)
- **PrimeNG Component Priority**: Always prioritize PrimeNG components (`p-button`, `p-menubar`, `p-card`, `p-table`, `p-tag`, `p-progressbar`, `p-dialog`) instead of crafting raw HTML tags or ad-hoc custom widgets.
- **Tailwind CSS & PrimeUI (Zero Ad-Hoc CSS)**: Use Tailwind CSS with `tailwindcss-primeui` utility classes for all layout, spacing, and positioning. Never write ad-hoc custom CSS rules in `*.component.css` files.
- **Standalone Architecture**: All Angular components must use `standalone: true` with explicit `imports: [...]`. Never create NgModules.
- **Signals & Reactivity**: Use Angular Signals (`signal()`, `computed()`) for UI state. Destroy subscriptions using `takeUntilDestroyed()`.
- **Strict Typing**: Never use `any` or untyped forms. Form models must use strictly typed `FormGroup` and `FormControl` matching OpenAPI schemas.
- **Aura Design Tokens**: Adhere to PrimeNG Aura theme tokens and PrimeUI color utilities (`text-surface-900`, `bg-primary`, `border-surface-200`). Avoid arbitrary hardcoded hex codes.

### 5.2 Design Principles
1. **Design with intention**: Every page must have a clear visual hierarchy, deliberate spacing, typography, and composition.
2. **Avoid generic AI-generated interfaces**:
   - No repetitive grids of identical cards.
   - No unnecessary gradient backgrounds.
   - No purple gradients by default.
   - No excessive rounded corners.
   - No decorative blobs or glowing orbs.
   - No oversized headings in dashboards.
   - No unnecessary borders around every section.
3. **Choose a coherent visual identity**:
   - Use a deliberate color palette.
   - Establish typography hierarchy.
   - Define consistent spacing and sizing.
   - Use subtle shadows and borders.
   - Create visual depth without excessive decoration.
4. **Use real UI patterns**:
   - Clear navigation.
   - Well-designed forms and tables.
   - Useful empty, loading, error, and success states.
   - Consistent buttons and interactions.
   - Responsive layouts.
5. **Layout diversity**: Avoid making every section a card. Use whitespace, dividers, columns, and full-width layouts where appropriate.

### 5.3 Before Implementation
- Inspect the existing project and its design system.
- Understand the page's purpose and target users.
- Consider the information hierarchy and user workflows.
- Define the visual direction before choosing components.
- Reuse existing dependencies and components.

### 5.4 Implementation Rules
- Follow the existing framework and architecture.
- Never introduce an additional UI framework without justification.
- Reuse design tokens instead of hardcoding random values.
- For every frontend user story, match the closest existing page and reuse the shared components. For admin screens, use Framework and Resources as the reference for page headers, compact filter toolbars, table typography, and row actions.
- Keep components reusable and maintainable.
- Use appropriate icons rather than emoji.
- Ensure accessibility and sufficient color contrast.
- Support desktop, tablet, and mobile.

### 5.5 Quality Control
Never consider a frontend task finished merely because the code compiles.

When browser access is available:
1. Start the application.
2. Inspect the actual rendered interface.
3. Test desktop and mobile layouts.
4. Identify visual inconsistencies.
5. Fix spacing, alignment, typography, contrast, and overflow.
6. Repeat until the result looks polished.

Do not sacrifice design quality for implementation speed.

## 6. Backend Architecture Standards (Spring Boot 3)

### 6.1 Package-by-Feature with Layered Subtrees
All backend code in `io.skillgap.backend` must be organized strictly by bounded business context (package-by-feature). Developers must not introduce flat multi-concern directories or clump multiple classes into a single file.

- **Root Domain Packages**: Each business domain has its own top-level package (e.g., `framework`, `assessment`, `learningpath`, `account`, `authentication`).
- **Shared Infrastructure**: Cross-cutting concerns belong exclusively in `io.skillgap.backend.common` (`common.config`, `common.error`).
- **Standardized Subpackage Tree**: Every domain feature package must adhere to this five-layer layout:
  - `domain`: JPA entities, domain aggregates, value objects, and domain enums. Never import DTOs or web types here.
  - `repository`: Spring Data JPA repository interfaces. Dedicated file per repository. Custom queries must use derived queries or JPQL with `JOIN FETCH` / `@EntityGraph` to eliminate N+1 queries.
  - `service`: Business validation, domain orchestration, and `@Transactional` boundaries. Never inject controllers or repository types from other domains directly.
  - `mapper`: MapStruct interfaces annotated with `@Mapper(componentModel = "spring")`. No presentation mapping logic inside services or controllers.
  - `web`: `@RestController` classes handling HTTP routing and Bean Validation (`@Valid`).
  - `web.dto`: Immutable Java records for request and response payloads. Exactly one public record per file. Never reuse request DTOs as response DTOs. Never expose JPA entities in response payloads.

### 6.2 Cross-Domain Interaction Rules
- Controllers must only inject services from their own domain package.
- Inter-feature communication must occur exclusively between `@Service` layers or via asynchronous events. Controllers must never query repositories from other bounded contexts.

### 6.3 Lombok & MapStruct Conventions
- **JPA Entities**: Use `@Getter`, `@Setter`, and `@NoArgsConstructor(access = AccessLevel.PROTECTED)`. Never use `@Data` or `@EqualsAndHashCode` on JPA entities to avoid infinite recursion and lazy-loading failures with Hibernate proxies.
- **Spring Components**: Use `@RequiredArgsConstructor` for constructor-based dependency injection on services, mappers, and controllers. Never use `@Autowired` field injection.
- **Logging**: Use `@Slf4j` for structured SLF4J logging. Never write `System.out.println`.
- **Mappers**: Always use MapStruct with `componentModel = "spring"`. Keep mapping decoupled from business service methods.

### 6.4 Error Handling & RFC 9457 Problem Details
- Handle API exceptions centrally in `@RestControllerAdvice`.
- Never hardcode external static URLs as problem `type` URIs. Use `about:blank`, relative paths, or environment-configurable base URIs.
- Ensure HTTP response status matches the `status` field in the Problem Detail body.

### 6.5 Integrated Agent Skills
The following vetted agent skills in `.agents/skills/` govern Spring Boot development:
- `layered-architecture`: Layer boundaries, DTO separation, and controller/service rules.
- `spring-data-jpa`: Entity modeling conventions, N+1 query prevention, and projections.
- `problem-details-rfc9457`: Standardized RFC 9457 problem detail error responses.
- `rest-api-conventions`: REST resource naming, status code mapping, and pagination.
- `transactional-patterns`: Transaction boundaries, read-only optimizations, and propagation.
- `testing-pyramid`: Unit, slice, and integration testing structure with Mockito and Testcontainers.
- `configuration-properties`: Type-safe configuration binding and validation.

