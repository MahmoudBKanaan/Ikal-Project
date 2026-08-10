# Roles

Route: `/security/roles` (`roles`, private, lazy-loaded).

The route is registered for deterministic refresh and gated by `rolesManagement`,
which defaults to `false`. Navigation, prefetch and API traffic are absent while
disabled.

## Verified contracts

| Operation            | Path                                | Permission                 |
| -------------------- | ----------------------------------- | -------------------------- |
| List roles           | `GET /api/v1/security/roles`        | `security.role.read`       |
| Create role          | `POST /api/v1/security/roles`       | `security.role.manage`     |
| Update role          | `PATCH /api/v1/security/roles/{id}` | `security.role.manage`     |
| Permission catalogue | `GET /api/v1/security/permissions`  | `security.permission.read` |

Strict adapters expose only role and permission catalogue response fields, never
persistence entities. Role read, manage and catalogue access remain independent UI
guards and never replace backend `403` or concealed `404`.

The reserved role key is
`["security","roles",companyId,legalEntityId,brandId,outletId,kitchenId]`; the
permission key uses the same dimensions with `"permissions"`. Scope transition must
cancel requests and clear incompatible security caches.

No role/user assignments, permission count, assigned-user count, scope type, impact
preview or role-permission editor contract exists. These are not inferred.

The permission catalogue can be grouped deterministically by domain, then resource,
then action. High-privilege highlighting is limited to exact codes in the approved
shared high-risk catalogue; unknown codes are never guessed to be safe or dangerous.

## Supported mutations and refresh

The frontend client implements only backend-supported create and update. Role code is
accepted on create and immutable afterward. Status `ACTIVE`/`INACTIVE` is sent through
update, and deactivation requires a normalized reason. Every mutation is
matching-company, explicitly confirmed, duplicate-submission guarded and configured
with `retryMode: "none"`. Conflict recovery reloads the latest role and requires
explicit reapplication.

Duplicate role, permission assignment/removal and impact preview remain absent
because no backend operations/projections exist. Dangerous permission changes cannot
be offered until those contracts exist; the confirmation policy and approved
high-risk highlighting are ready but do not simulate assignment.

After any role change, scoped Roles, Permissions and Users projections are
invalidated and the current session projection is reloaded. Because the backend
cannot report affected users/scopes, the result explicitly records that downstream
impact is unknown; IFM-BE-023 must define affected-session refresh/revocation.

Fixtures are synthetic and contain no real role assignments or access data. Unit
tests cover strict adapters, independent guards, all scope dimensions, privacy,
bilingual metadata and bidi-safe codes. Desktop/mobile Playwright covers direct URL,
refresh, zero API activity and absent navigation while disabled.

## Responsive, localization, states and privacy

The desktop role-directory/contract layout uses two columns, collapses to one column
on tablet and stacks the same role fields on mobile. No action is hover-only.
Arabic/English labels and names are supported, while role codes and identifiers use
bidi isolation. Backend-provided instants, if added to an approved projection, must
display in `Asia/Riyadh`. Currency is not applicable to the verified security
contracts and no value is invented.

Loading, empty, filtered-empty, permission-limited, validation, stale conflict,
rate-limit, integration-error, offline, disabled, submitting, concealed not-found
and success states are accessible. Form validation remains a state contract only
while the editor is disabled.

Role, permission and assignment data must not enter URLs, persistent storage, logs,
analytics, screenshots, real-data fixtures or stale cross-scope caches. Scope change
and logout clear the related in-memory state.

Activated happy-path, denied access, session expiry and backend-failure E2E evidence
remains blocked by ADR-027, IFM-BE-023, API-001 and AUTH-002.

## Test fixtures and acceptance evidence

All role/permission fixtures are synthetic. They contain no real employee/user
assignments, production permissions or customer/HR data.

| Reviewer         | Current status       | Evidence required before completion                                                  |
| ---------------- | -------------------- | ------------------------------------------------------------------------------------ |
| Product          | BLOCKED / unassigned | Role fields, duplicate behavior, scope type, impact preview and lifecycle approval   |
| Backend          | BLOCKED / unassigned | Frozen OpenAPI, IFM-BE-023 detail/assignment/impact operations and integration tests |
| Security/privacy | BLOCKED / unassigned | High-risk taxonomy, separation of duties, critical-admin and session-refresh review  |
| Accessibility    | BLOCKED / unassigned | Keyboard, screen-reader, RTL/LTR, reflow, focus and error-announcement evidence      |
| QA               | BLOCKED / unassigned | Activated desktop/tablet/mobile happy, denial, expiry, conflict and failure E2E      |

No approval is inferred without a named accountable reviewer and durable evidence
link.
