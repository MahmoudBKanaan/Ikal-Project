# Users

Route: `/security/users` (`users`, private, lazy-loaded).

The route is registered for deterministic direct refresh but remains gated by
`usersManagement`, which defaults to `false`. Navigation and API traffic are omitted
until ADR-026 dependencies are complete.

## Verified backend contract

| Operation       | Backend path                                               | Permission              |
| --------------- | ---------------------------------------------------------- | ----------------------- |
| List users      | `GET /api/v1/security/users`                               | `security.user.read`    |
| User detail     | `GET /api/v1/security/users/{id}`                          | `security.user.read`    |
| Create user     | `POST /api/v1/security/users`                              | `security.user.manage`  |
| Activate user   | `POST /api/v1/security/users/{id}/activate`                | `security.user.manage`  |
| Update user     | `PATCH /api/v1/security/users/{userId}`                    | `security.user.manage`  |
| Assign role     | `POST /api/v1/security/users/{userId}/roles`               | `security.user.manage`  |
| Assign scope    | `POST /api/v1/security/users/{userId}/scopes`              | `security.scope.manage` |
| Disable user    | `POST /api/v1/security/users/{userId}/disable`             | `security.user.manage`  |
| List sessions   | `GET /api/v1/security/users/{id}/sessions`                 | `security.user.manage`  |
| Revoke sessions | `POST /api/v1/security/users/{userId}/sessions/revoke-all` | `security.user.manage`  |

The implemented mutation adapter uses the safer internal-provisioning operation
`POST /api/v1/security/internal-users`, plus update, disable, role assignment and
scope assignment. Every mutation has `retryMode: "none"`. Matching company scope and
explicit confirmation are mandatory; disable additionally requires a normalized
reason. Duplicate controls must remain disabled while pending, and a conflict
requires reloading and explicit reapplication.

Internal provisioning is one backend-orchestrated operation across both trust domains:

1. the backend uses a least-privilege confidential service account to create the
   Keycloak identity with a temporary password and required password update;
2. the backend stores the returned stable Keycloak subject on the Ikal identity,
   creates the internal user, and assigns the initial company scope;
3. database rollback triggers compensating Keycloak deletion, so a failed Ikal record
   does not leave an orphaned sign-in identity;
4. role and additional-scope assignment remain explicit administrator operations.

The service-account secret never enters the SPA, API response, logs, or browser
storage. Ikal stores no password for Management SPA identities.

The generic create-user operation is documented but is not selected for the internal
provisioning workflow. No invitation endpoint or invitation lifecycle exists, so the
frontend does not label provisioning as an invitation.

The page adapter consumes the implemented `UserResponse` projection but exposes only
opaque IDs, display name, masked contact, user type, status and MFA state. Backend
identity records and raw contacts are deliberately excluded.

The directory list is privacy-minimized: masked email and phone, user type, status,
MFA, last login, account lock, active session count, role codes and assigned scopes.
Raw contacts and identity subjects are never kept in the view model. Server search,
server filters and pagination remain absent; the browser does not invent a client-side
directory contract over an unrestricted list.

Detail selection loads the same masked projection plus ordered sessions and the
server effective-access preview (`GET /api/v1/security/users/{id}/effective-access`).
Role and scope assign/remove, activate, disable, and revoke-all use shared
confirmation dialogs. Technical roles such as `system.admin` are labelled as not
granting HR, payroll or finance access; the backend rejects those permission
assignments on technical roles.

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
