# Termination Workflow

Private lazy route `/hr/termination/:employeeId`, quarantined behind the
default-false `terminationWorkflow` flag with no navigation entry.

The implemented backend exposes employee detail, but it does not expose a
termination operation, an exact termination permission, approval transitions,
coordinated account disable/session revocation, handoff, or immutable termination
audit reference. `security.user.manage` covers only the separate security
capability and never authorizes termination. The route and termination action
therefore fail closed and make no API request while disabled.

The view model is frontend-specific and does not expose persistence entities.
Because there is no approved termination response, it contains only the path
employee ID, `partial` contract status, and a non-actionable marker.

Any future read is keyed by employee ID plus company, legal entity, brand, outlet,
and kitchen. Scope change cancels requests, clears draft/query data, closes the
sensitive view, and returns to `/hr/employees`. Backend authorization remains
final, including safe 403/concealed 404 behavior.

Activation requires P0D-012 and a frozen OpenAPI contract defining the exact
termination permission, employee lifecycle transitions, approvals, effective
date/time, reason taxonomy, pending-work/asset handoff, account disable and
session revocation timing, retention, audit evidence, idempotency, and conflict
behavior.

The desktop layout uses a workflow summary with a separate policy/context panel.
Tablet stacks both regions, and mobile uses the same single-column content without
hover-only behavior. Arabic and English have equivalent labels and state messages;
identifiers use `bdi`. Future backend instants render in Asia/Riyadh, date-only
values are preserved, and any money remains an exact backend value with its backend
currency code.

Loading, empty, filtered-empty, permission-limited, validation, conflict,
stale-version, rate-limit, integration-error, offline, disabled/submitting,
contract-unavailable, and non-actionable success states are modeled. Until the
contract exists, no form or action button is rendered.

Only the employee UUID required by the route may appear in the path. Sensitive
payloads never enter query parameters, persistent storage/cache, logs, analytics,
screenshots, or fixtures. In-memory sensitive state must clear on logout, terminal
session failure, permission loss, and scope change.

## API, permissions, fixtures, and acceptance evidence

- Existing read reference: `GET /api/v1/hr/employees/{employeeId}`. It is not a
  termination endpoint and is not called while this route is disabled.
- Missing mutation: IFM-BE-033 must supply one server-owned or resumable
  termination workflow with idempotency, optimistic versioning, authoritative
  result, and immutable audit reference. The browser must not chain destructive
  employee, account, session, request, asset, or document calls.
- Query key:
  `["hr","termination-workflow",employeeId,companyId,legalEntityId,brandId,outletId,kitchenId]`.
- Permissions: exact termination permission is unresolved and represented as
  `null`. `security.user.manage` may authorize a separate access-disable operation
  only and never authorizes termination.
- Feature flag: `terminationWorkflow`, default `false`; no navigation, prefetch,
  request, mutation, or functional screen while disabled.
- Fixtures: structural UUID and empty state only. No names, contacts, employment
  details, reasons, documents, assets, requests, or real personal data.
- Unit/component evidence:
  `src/features/termination-workflow/termination-workflow.test.tsx`.
- E2E evidence: `e2e/termination-workflow.spec.ts` covers desktop/mobile disabled
  direct URL, refresh, invalid ID, zero API requests, zero actions, and empty
  browser storage.

The activated happy path, backend denial, session expiry, and backend-failure E2E
scenarios are blocked by P0D-012 and IFM-BE-033. They must be added against the
frozen OpenAPI contract before acceptance.

## Required server domain

IFM-BE-033 must define termination states, server reason taxonomy, effective
date/time, document checklist, access-disable timing, asset return, open-request
checks, approvals, and retention effects. Future-dated and immediate account/session
revocation are server-scheduled or atomic; browser timers are not authoritative.
The server returns unresolved blockers and an irreversible-action confirmation
summary. The client never infers blockers and cannot complete while any remain.

Employee history is preserved by the server; termination must never destructively
delete the employee record. IFM-BE-033 must provide an immutable termination
timeline and audit reference and apply the retention policy approved under
P0D-012. No retention period is invented by the frontend, and no browser-persistent
history copy is allowed.

The activation gate requires accepted ADR-037, approved P0D-012, implemented
IFM-BE-033, frozen OpenAPI, and product, backend, security/privacy, accessibility,
and QA sign-offs. Until all exist, `terminationWorkflow` remains false with no
navigation, prefetch, API activity, mutation, form, action, or fake functional
screen.
