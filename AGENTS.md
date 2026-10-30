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
- **Minimal Dependencies**: Do not introduce new third-party libraries or npm/pip/maven dependencies without team alignment. Use standard library or already installed packages whenever possible.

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
