# Users

Route: `/security/users` (`users`, private, lazy-loaded).

The route is registered for deterministic direct refresh but remains gated by
`usersManagement`, which defaults to `false`. Navigation and API traffic are omitted
until ADR-026 dependencies are complete.

## Verified backend contract

| Operation    | Backend path                                   | Permission              |
| ------------ | ---------------------------------------------- | ----------------------- |
| List users   | `GET /api/v1/security/users`                   | `security.user.read`    |
| Create user  | `POST /api/v1/security/users`                  | `security.user.manage`  |
| Update user  | `PATCH /api/v1/security/users/{userId}`        | `security.user.manage`  |
| Assign role  | `POST /api/v1/security/users/{userId}/roles`   | `security.user.manage`  |
| Assign scope | `POST /api/v1/security/users/{userId}/scopes`  | `security.scope.manage` |
| Disable user | `POST /api/v1/security/users/{userId}/disable` | `security.user.manage`  |

The implemented mutation adapter uses the safer internal-provisioning operation
`POST /api/v1/security/internal-users`, plus update, disable, role assignment and
scope assignment. Every mutation has `retryMode: "none"`. Matching company scope and
explicit confirmation are mandatory; disable additionally requires a normalized
reason. Duplicate controls must remain disabled while pending, and a conflict
requires reloading and explicit reapplication.

The generic create-user operation is documented but is not selected for the internal
provisioning workflow. No invitation endpoint or invitation lifecycle exists, so the
frontend does not label provisioning as an invitation.

The page adapter consumes the implemented `UserResponse` projection but exposes only
opaque IDs, display name, masked contact, user type, status and MFA state. Backend
identity records and raw contacts are deliberately excluded.

The verified directory currently supports masked contact, user type, status and MFA.
It does not provide role summaries, scope summaries, last login, server search,
server filters or pagination. These fields and controls stay absent until IFM-BE-021
adds a privacy-reviewed server projection. The browser does not load the unrestricted
list and pretend client-side filtering is an authoritative directory contract.

The backend session projection exposes effective permission codes for the current
user only. It does not expose a target user's direct permissions, role-derived
permissions or provenance. Therefore an effective-access preview and
direct-versus-role-derived distinction are not rendered.

## Account safety and session refresh

The backend already supports reactivation through user update with status `ACTIVE`,
exposes the privacy-minimal current-session projection, prevents self-disable and
revokes all target refresh tokens on disable. Role/scope removal service methods are
not public API contracts, targeted session revocation is absent, and no atomic
last-critical-administrator invariant was found. IFM-BE-022 tracks only those missing
capabilities.

The frontend policy blocks disable/role removal/scope removal when actor and target
are the same. It also fails closed on any role/scope removal unless the backend
explicitly confirms a critical administrator remains. These warnings are usability
controls; the backend invariant is mandatory and final.

After an access change, the scoped Users, Roles and Scopes projections are
invalidated. If the affected user is the current user, `/api/v1/auth/session` must be
reloaded before further privileged UI is shown. A browser cannot refresh another
user's session; such changes return an explicit “affected session revocation
required” result until IFM-BE-022 supplies the backend mechanism.

## Scope and permissions

The reserved key is
`["security","users",companyId,legalEntityId,brandId,outletId,kitchenId]`.
All dimensions are explicit. Scope change must use the shared transition boundary to
cancel requests and clear incompatible sensitive caches.

Route read, user management and scope management are independent usability guards.
They never replace backend authorization, and the UI must safely handle backend
`403` and concealed `404`.

No live OpenAPI-shaped fixtures or route calls are enabled until the frozen staging
baseline and session/scope integration exist. The mutation client is contract-tested
but is not connected to the disabled page. Unit evidence covers strict adaptation,
contact masking, identity exclusion, independent permissions, every scope dimension,
bilingual rendering and safe denial.

## Responsive, localization, states and privacy

The desktop directory/contract layout uses two columns, collapses to one column on
tablet and stacks row fields on mobile with equivalent content and no hover-only
actions. Identifiers and masked mixed-direction contacts use bidi isolation.
Backend-provided instants, when the approved projection adds them, must display in
`Asia/Riyadh`. Currency is not applicable to the verified Users projection and no
financial value is invented.

Loading, empty, filtered-empty, permission-limited, validation, stale conflict,
rate-limit, integration failure, offline, disabled, submitting, concealed not-found
and success states are accessible. Validation is currently a display contract only;
no live form is exposed while disabled.

User and identity payloads are prohibited from URL state, persistent storage, logs,
analytics, screenshots, real-data fixtures and stale caches. Only privacy-minimized
synthetic fixtures are allowed. Logout and scope change must clear all related
in-memory data.

Playwright covers desktop/mobile direct URL, refresh, zero API activity, no session
storage and absent navigation. Activated happy path, denied access, session expiry
and backend-failure evidence remains blocked by ADR-026, IFM-BE-021, API-001 and
AUTH-002.

## Test fixtures and acceptance evidence

Current unit fixtures are synthetic and use `.invalid` contacts. There are no enabled
live Users fixtures beyond the pre-existing empty response, and no fixture may
contain real contacts, identity subjects, role assignments, scopes or employee data.

| Reviewer         | Current status       | Evidence required before completion                                                      |
| ---------------- | -------------------- | ---------------------------------------------------------------------------------------- |
| Product          | BLOCKED / unassigned | Directory fields, provisioning/invitation semantics and access-preview approval          |
| Backend          | BLOCKED / unassigned | Frozen OpenAPI, IFM-BE-021/022, missing operations and integration tests                 |
| Security/privacy | BLOCKED / unassigned | Contact minimization, privilege change, self-lockout and session-revocation review       |
| Accessibility    | BLOCKED / unassigned | Keyboard, screen-reader, RTL/LTR, reflow, focus and error-announcement evidence          |
| QA               | BLOCKED / unassigned | Activated desktop/tablet/mobile happy, denial, expiry, conflict and failure E2E evidence |

No sign-off is inferred without a named accountable reviewer and durable evidence
link.
