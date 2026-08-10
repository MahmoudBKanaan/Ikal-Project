# Permission Scopes

Route: `/security/scopes` (`scopes`, private, lazy-loaded).

The route supports deterministic direct refresh and is gated by `scopesManagement`,
which defaults to `false`. Navigation and API traffic remain absent while ADR-028
dependencies are incomplete.

## Verified contract

| Operation         | Path                                          | Permission              |
| ----------------- | --------------------------------------------- | ----------------------- |
| Catalogue/search  | `GET /api/v1/security/scopes?q={query}`       | `security.scope.read`   |
| Read target users | `GET /api/v1/security/users`                  | `security.user.read`    |
| Assign to user    | `POST /api/v1/security/users/{userId}/scopes` | `security.scope.manage` |

The page-specific model contains only opaque access-scope ID, company ID, backend
scope type, opaque target ID, and bilingual name. It does not expose persistence
entities. Search is encoded and sent to the server; no authoritative access filtering
is performed in the browser.

The backend currently has no hierarchy relationship projection, role selector,
assignment removal endpoint, effective-access preview, conflict preview, or audited
save response. These controls remain absent rather than being inferred.

The verified add flow posts `{ accessScopeId }` to the user assignment endpoint,
never retries automatically, and requires matching company scope plus explicit audit
acknowledgement. Assigning `IKAL_COMPANY` requires a separate acknowledgement of
company-wide broadening. Backend authorization and audit remain final; selected UI
scope never grants authority.

Backend service code contains soft-removal methods, but there is no public controller
or OpenAPI removal operation. IFM-BE-024 tracks removal, hierarchy, assignments,
inherited/effective access, conflicts, role selection, audit result, and affected
sessions.

## Permissions, scope, and cache

Read, manage, and user-read permissions are independent UI guards. Backend `403` and
concealed `404` are final.

The query key is:

`["security","scopes",companyId,legalEntityId,brandId,outletId,kitchenId,normalizedQuery]`

Scope transition must cancel requests and clear incompatible security data. Scope
catalogues and assignments cannot enter persistent storage, URLs, logs, analytics,
screenshots, or real-data fixtures, and must clear on logout or scope change.
After assignment, every active query is invalidated because authorization changes
can affect navigation and any scoped domain, then the current session is reloaded.

## Responsive and bilingual behavior

Desktop uses catalogue and contract-status columns. Tablet collapses to one column;
mobile stacks every field with equivalent coverage and no hover-only controls.
Arabic and English labels and names are supported, while server types and opaque IDs
use bidi isolation. Backend instants, if later added, use Asia/Riyadh. Currency is
not applicable to this contract.

Loading, empty, filtered-empty, permission-limited, validation, stale conflict,
rate-limit, integration failure, offline, disabled, submitting, concealed not-found,
and success states are represented accessibly.

Synthetic fixtures use reserved UUIDs and invented labels only. Unit tests cover
strict adaptation, independent guards, all scope-key dimensions, privacy, states,
responsive structure, RTL/LTR, and bidi. Playwright covers disabled direct URL,
refresh, absent API/storage activity, and absent dead navigation. Activated
authorization and failure E2E evidence remains blocked by ADR-028, API-001, and
AUTH-002.

## Acceptance evidence

| Reviewer         | Status               | Required evidence                                                |
| ---------------- | -------------------- | ---------------------------------------------------------------- |
| Product          | BLOCKED / unassigned | Hierarchy, selectors, conflicts, broadening and removal approval |
| Backend          | BLOCKED / unassigned | Frozen OpenAPI and IFM-BE-024                                    |
| Security/privacy | BLOCKED / unassigned | Cross-company, audit, effective-access and session review        |
| Accessibility    | BLOCKED / unassigned | Keyboard, screen-reader, RTL/LTR, reflow and errors              |
| QA               | BLOCKED / unassigned | Activated happy, denial, expiry, conflict and failure E2E        |

No sign-off is inferred without a named reviewer and durable evidence link.
