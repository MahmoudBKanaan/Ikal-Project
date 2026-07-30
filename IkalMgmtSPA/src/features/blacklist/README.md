# Blacklist

`/customers/blacklist` is a private lazy route with bilingual metadata,
breadcrumbs, and direct-refresh handling. It is absent from navigation and the
`blacklist` flag defaults false.

The backend has an internal audited, company-scoped service using
`customer.manage`, but no controller, DTO, OpenAPI operation, or approved frontend
permission/scope contract. P0D-006 also has not approved keeping Blacklist in MVP.
No page-specific case model or adapter can therefore be defined without exposing
persistence entities or inventing a contract.

Future reads reserve
`["customers", "blacklist", companyId, legalEntityId, brandId, outletId,
kitchenId]`. The responsive Arabic RTL/English LTR contract panel contains no
customer, reason, creator, date, status, form, action, or fake case data.

Activation requires the feature flag, approved P0D-006 decision, implemented HTTP
API/DTOs, approved permissions/scopes, and frozen OpenAPI simultaneously. Evidence:
ADR-018, IFM-BE-013, component tests, route/flag tests, browser direct-refresh test,
and the project board.

Arabic RTL and English LTR metadata and contract labels are implemented. No case,
customer, creator, or other mixed-direction identifier is rendered. No approved
timestamp or monetary field exists, so Asia/Riyadh time and backend currency
presentation are inapplicable; no example value is invented.

Loading, empty, filtered-empty, permission-limited, validation, conflict,
rate-limit, safe not-found, integration-error, offline, disabled, and submitting
states are represented. Success and functional form validation remain structurally
unavailable until a privacy-safe response DTO and mutation contracts exist.

Blacklist data is memory-only. Customer IDs, case IDs, reasons, creators, audit data,
and payloads must not enter URLs, persistent storage, logs, analytics, screenshots,
fixtures, or stale caches. Tests contain scope labels only. Browser evidence verifies
no API activity, clean URL, and no local/session storage on direct URL and refresh.

Activated happy-path, server denial, session expiry, safe 404, and backend failure
E2E cases require P0D-006, session permissions, frozen OpenAPI, and IFM-BE-013.

P0D-006 remains pending. Pending does not authorize permanent removal or activation:
an approval to retain Blacklist triggers IFM-BE-013 implementation, while an approval
to remove it triggers deletion of the route, flag, navigation candidate, and MVP
acceptance tasks in the same reviewed scope change.

If retained, IFM-BE-013 defines the case model, localized reason taxonomy, evidence,
scope, lifecycle, creator/reviewer separation, restoration, permissions, retention,
legal hold, and immutable audit rules. It also requires list, detail, create, restore,
and server-generated effective-customer-status operations.

The privacy-safe list, filters, detail, create confirmation, and restoration flow
remain absent because those operations and DTOs do not exist. Their action gate
requires an explicit backend permission, confirmation, nonblank reason, and audit
acknowledgement.

`blacklistAuthorityPolicy` prohibits browser-calculated fraud scores, risk scores,
and inferred effective customer status. Only explicit server fields may ever be
displayed; absence is shown as unavailable, never replaced with a heuristic.

The default-false flag, hidden navigation, empty API surface, and activation predicate
ensure no fake functional screen ships.

## Required sign-off

| Discipline       | Status  | Required evidence                                               |
| ---------------- | ------- | --------------------------------------------------------------- |
| Product          | Pending | P0D-006, reason taxonomy, lifecycle and restoration approval    |
| Backend          | Pending | IFM-BE-013 DTOs, APIs, permissions, OpenAPI and scope tests     |
| Security/privacy | Pending | Risk data, evidence, retention, audit and separation review     |
| Accessibility    | Pending | Activated filters, detail, dialogs and restoration flow review  |
| QA               | Pending | Staging lifecycle, conflicts, permissions and concealment tests |

Only accountable human reviewers may approve these gates.
