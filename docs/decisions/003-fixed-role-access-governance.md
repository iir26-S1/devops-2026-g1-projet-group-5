# ADR 003: Fixed-Role Access Governance and Session Invalidation

## Status
Proposed

## Context
SkillGap currently embeds a user's `LEARNER` or `ADMIN` role in a signed JWT that remains valid until expiry. US-15 requires administrators to change another account's role, reject self-elevation attempts, and record sensitive administrative operations. A role-only token would allow a demoted administrator to retain access until token expiry and could become valid again if the account later returned to the role stored in that token.

The governance workflow must also prevent stale administrative views from overwriting newer account changes and must never commit a role mutation without its audit record.

## Decision
1. **Fixed Role Boundary**:
   - US-15 manages only the existing `LEARNER` and `ADMIN` roles.
   - Custom roles, permission matrices, and policy-authoring interfaces are outside scope.

2. **Contracted Administration Operations**:
   - `GET /api/v1/admin/users` returns a filtered, server-paginated account directory without credentials or password hashes.
   - `PUT /api/v1/admin/users/{id}/role` replaces another account's role using the client's `expectedVersion`.
   - `GET /api/v1/admin/audit-logs` returns immutable role-change records ordered newest first.

3. **Authoritative Authorization State**:
   - User accounts persist a monotonic `securityVersion`.
   - JWTs include the role and security version captured at issuance.
   - Every authenticated request validates both claims against the current account before authorities are granted.
   - An effective role change increments the target account's security version, immediately invalidating all previously issued tokens.
   - Tokens without a security-version claim are rejected after deployment, requiring a one-time sign-in.

4. **Mutation Safety**:
   - User accounts use optimistic locking. The request's `expectedVersion` must match the persisted account version.
   - Self-role changes are rejected before mutation, even for administrators.
   - Requesting the current role is rejected as a conflict and creates no audit record.
   - A stale account version is rejected as a conflict and creates no audit record.

5. **Atomic Audit History**:
   - The role update, security-version increment, and audit insert execute in one database transaction.
   - The audit entry records the action, administrator ID, target user ID, previous role, new role, and UTC timestamp.
   - It also captures administrator and target full-name/email snapshots so historical entries remain human-readable if account details later change.
   - The application exposes no audit update or delete operation.

6. **HTTP and Error Semantics**:
   - Unauthenticated or invalidated tokens return HTTP 401.
   - A token invalidated by a role change returns the stable problem type `/problems/session-invalidated` with detail instructing the user to sign in again.
   - Authenticated learners and self-role-change attempts return HTTP 403.
   - Stale versions and no-op role requests return HTTP 409.
   - Missing accounts return HTTP 404.
   - Error bodies use RFC 9457 problem details and the response status matches the body status.

## Consequences
- Demotion and promotion take effect immediately across all existing sessions.
- Authentication performs an indexed user-account lookup for each protected request so persisted authorization state remains authoritative.
- Existing sessions issued before the security-version claim is deployed require a one-time sign-in.
- The Angular authentication interceptor can preserve the session-invalidated reason during its login redirect and show a specific re-authentication message.
- Audit responses remain readable without additional user lookups, at the cost of retaining identity snapshots in the administrator-only audit table.
- Security tests that currently use tokens for synthetic, non-persisted users must create real test accounts.
- Optimistic locking gives the Angular client deterministic conflict recovery instead of last-write-wins behavior.
- Keeping audit persistence in the same transaction prevents unaudited privilege changes; asynchronous audit publication is intentionally not used for this workflow.
