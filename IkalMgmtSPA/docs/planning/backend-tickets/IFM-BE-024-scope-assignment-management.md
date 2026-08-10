# IFM-BE-024 — Permission scope assignment management

## Status

BLOCKED / unassigned.

## Required contract

Provide a company-authorized, privacy-minimal management projection supporting:

- target user/role selection;
- current direct assignments and server-computed inherited/effective access;
- applicable scope relationships;
- server-generated conflict and accidental-broadening warnings;
- public, audited assignment removal;
- a safe audit result reference;
- concurrency, idempotency, and affected-session policy.

The existing user add-assignment endpoint remains authoritative. Internal
`UserAdminService.removeScope(s)` methods are not public API contracts and must not
be called or imitated by the browser.

Every operation requires `security.scope.manage` at the backend-resolved company
scope. Selected UI scope is never authorization. Acceptance requires frozen OpenAPI,
Arabic/English envelopes, safe denial, conflict/rate-limit, audit, cross-company,
critical-admin, and session integration tests.
