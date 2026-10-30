# GitHub Copilot Instructions - SkillGap

Follow these strict rules when generating code, tests, or documentation:

## Coding Style
- Write concise, idiomatic, and maintainable code for Spring Boot, Angular, and FastAPI.
- Do not add comments unless code is difficult to understand. If needed, use a single-line comment (e.g., `// Disk discovery`). Avoid long decorative comments, em dashes, or section banners.
- Always enforce strict type safety (no `any` in TypeScript, explicit DTOs in Java, Pydantic models in Python).
- Do not output dummy placeholder code, empty try/catch blocks, or unfinished functions.
- Reuse existing functions and methods across the codebase; never write duplicate logic.
- Do not add silent fallback values or mock degradation to hide errors. Solve correctly or fail fast with explicit errors.
- Never use emojis in code, comments, commit messages, or documentation.

## API Contracts
- Before creating or modifying endpoints, consult `docs/api-contracts/backend-api.yaml` and `docs/api-contracts/ml-service-api.yaml`.
- Do not hallucinate fields, endpoints, or data models. Match the OpenAPI specifications exactly.

## Git Standards
- Follow Conventional Commits: `<type>(<scope>): <description>`.
- Always assume changes belong on a dedicated branch branched off `main`.
