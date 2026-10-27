# Contributing to SkillGap

Welcome to the team! As part of our 5-person engineering squad, follow these workflow guidelines to keep code quality consistent and velocity high.

---

## 1. Branching Strategy

Always create your branch from `main`:

- `feat/<feature-name>`: New user stories or features (e.g., `feat/auth-login`)
- `fix/<bug-name>`: Bug fixes (e.g., `fix/jwt-expiration`)
- `chore/<task-name>`: Chores, tooling, dependency bumps (e.g., `chore/bump-spring`)
- `docs/<doc-name>`: Documentation or ADR updates (e.g., `docs/auth-architecture`)

Never push directly to `main`.

---

## 2. Commit Message Standards

We follow [Conventional Commits](https://www.conventionalcommits.org/):

Format: `<type>(<scope>): <short description>`

Common types:
- `feat`: New feature
- `fix`: Bug fix
- `refactor`: Code refactoring without behavior change
- `chore`: Build tasks, package upgrades
- `docs`: Documentation changes
- `test`: Adding or updating test cases

Examples:
- `feat(frontend): add skill assessment radar chart`
- `fix(backend): correct pagination offset calculation`
- `chore(ml): update scikit-learn dependency`

---

## 3. Pull Request Guidelines

1. Open PR targeting `main`.
2. Fill out all sections in the [PR template](.github/PULL_REQUEST_TEMPLATE.md).
3. Ensure CI checks pass:
   - PR title format check
   - Service-specific tests and builds
4. Obtain at least 1 peer approval + Tech Lead review for infrastructure/critical contracts.
5. Rebase or merge cleanly into `main`.
