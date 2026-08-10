# HR Requests

Private lazy route `/hr/requests`, behind default-false `hrRequests`.

Verified implemented operations:

- `GET /api/v1/hr/requests?employeeId=&status=` — `hr.request.read`.
- `POST /api/v1/hr/requests/{id}/approve` — `hr.request.manage`.
- `POST /api/v1/hr/requests/{id}/reject` — `hr.request.manage`.

The adapter validates the backend `HRRequestResponse` projection and server enums
without exposing the persistence entity. The view model contains request and
employee UUIDs, type, title, description, status, reviewer UUID, and UTC
created/reviewed instants.

Read and manage usability guards are independent. Backend 403 and concealed 404
remain final for every read and action.

Query key:
`["hr","requests",companyId,legalEntityId,brandId,outletId,kitchenId,employeeId,status]`.
The implemented backend authorization is company-scoped. The frontend still keys
by all five current-scope identifiers, cancels in-flight reads, clears incompatible
non-persistent sensitive queries, and closes sensitive detail on scope change.

The route is structurally registered for direct refresh but has no production
navigation while `hrRequests` is false. Activation awaits the frozen OpenAPI
snapshot, contract tests, session/scope integration, privacy handling for title and
description, and resolution of the unbounded-list and narrower-scope gaps in
IFM-BE-034.

Desktop uses a data table, tablet retains a compact scrollable table, and mobile
uses cards with equivalent fields and approve/reject controls. No behavior is
hover-only. Identifiers use `bdi`; UTC instants use the shared Asia/Riyadh formatter.
The verified projection contains no money, so no currency is invented.

Loading, empty, filtered-empty, permission-limited, validation, conflict,
stale-version, rate-limit, integration-error, offline, disabled/submitting,
not-found, and success states are modeled. Approve/reject controls require
`hr.request.manage` and server status `PENDING`; backend rejection remains final.

Request title and description are sensitive. They never enter URL filters,
persistent storage/cache, logs, analytics, or real-data screenshots/fixtures.
In-memory query data clears on logout, terminal session failure, permission loss,
and scope change.

## API, query, permission, fixture, and acceptance evidence

- API: the three verified list/approve/reject operations above. There is no request
  detail, conversation/history, timeline, assignment, or reason/reply operation.
- Query key: the complete nine-part key documented above. No request title,
  description, or free-text filter enters the URL.
- Permissions: `hr.request.read` for list visibility and `hr.request.manage` for
  approve/reject usability. Backend permission, scope, state, 403, and concealed
  404 remain final.
- Feature flag: `hrRequests`, default `false`; no production navigation, prefetch,
  query, mutation, or functional route while disabled.
- Fixtures: UUIDs and synthetic structural text only; no real employee or request
  content.
- Component evidence:
  `src/features/hr-requests/hr-requests.test.tsx`.
- E2E specification: `e2e/hr-requests.spec.ts` covers disabled direct URL, refresh,
  zero API calls, and empty browser storage on configured desktop/mobile projects.
  The activated happy path, denial, session expiry, and backend-failure case is
  explicitly reserved until IFM-BE-034 and live session integration.
- Execution note: these tests were added but were not run for SCR-36-010–SCR-36-021
  at the user’s explicit request.

## Queue and decision boundary

The implemented queue shows type, employee UUID, submitted (`createdAt`) time,
status, and a masked content label and can filter by employee and status. The backend
does not provide brand/outlet, assignee, type/brand/outlet/assignee filters, bounded
pagination, detail, conversation/history, or immutable timeline. Those requirements
remain blocked by IFM-BE-034 and are not simulated in the browser.

Approve and reject are available only for server status `PENDING` and
`hr.request.manage`. Both require an explicit confirmation dialog before invoking
the supplied mutation callback. The current endpoints accept no reason or reply, so
the UI does not invent or silently discard either field. Server authorization,
state transition, audit record, and stale-conflict response remain authoritative.

## Extended workflows, masking, and invalidation

Assignment, management reply/conversation, and employee self-service creation have
no implemented contracts. IFM-BE-035 requires a product scope decision and, if
retained, dedicated operations, permissions, identity rules, validation,
idempotency, audit, notification, retention, and concealed-access behavior.
Management must never impersonate an employee by supplying an arbitrary employee ID.

Queue rows mask backend title and never render description; they show the localized
“Request content restricted” label. Full content remains sensitive, on-demand
detail data only after a future contract. Analytics receives neither content nor
free-text values.

After an authoritative approve/reject success, integration must invalidate the HR
request queue, affected employee directory/detail data, and dashboard counters.
Assignment/reply will use the same policy only after their contracts exist.
Counters are never adjusted optimistically in the browser.

The `hrRequests` activation gate remains default false with no navigation, prefetch,
API activity, or functional disabled-route screen until ADR-038, IFM-BE-034,
IFM-BE-035 (if retained), frozen OpenAPI, and all external sign-offs are complete.
