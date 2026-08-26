# Orders Board

The private lazy route is `/orders`, with localized metadata, breadcrumbs, refresh,
and conditional desktop/mobile Orders navigation. `ordersBoard` defaults false.

Verified operations use `orders.order.read`, `orders.order.accept`,
`orders.order.manage`, `orders.order.complete`, and `orders.order.cancel`.
The immutable adapter exposes only management-summary DTO fields and enforces UTC
instants plus exact decimal-string money. The board projection now includes the stable
order number and optimistic version.

Query keys contain company, legal entity, brand, outlet, and kitchen. Responsive
cards render equivalent content at desktop, tablet, and mobile widths. UUIDs use bidi
isolation, instants render in Asia/Riyadh, and server currency/value are formatted
without recalculation.

Payment status, labels, and urgent exceptions remain `null` because the backend
projection does not provide them. ADR-019 and IFM-BE-014 continue to block activation
until those approved operational fields and filter semantics are available.

## API and server state

The verified read is `generatedOperationDescriptor("search_1")`. Its adapter consumes the
`PageResponse<ManagementOrderSummary>` content and validates zero-based `page`, `size`,
`totalElements`, and `totalPages`. Page sizes are rejected outside `1..100`; the
default is `20`. The request adapter maps only backend-supported `legalEntityId`,
`brandId`, `outletId`, `kitchenId`, `salesChannelId`, `status`, `orderType`,
`placedFrom`, `placedTo`, `page`, and `size` parameters. The backend has no
`companyId` parameter, so company remains part of the cache key while effective
backend scope remains authoritative.

The query key is `orders / board / company / legal entity / brand / outlet / kitchen
/ status / outlet-filter / kitchen-filter / channel / order type / placed-from /
placed-to / page / size`. Scope or filter
changes create a separate key; the common scope/logout lifecycle must cancel requests
and clear incompatible entries. Order payloads are memory-only and prohibited from
persistent caches, URLs, logs, analytics, screenshots, and production fixtures.

## Presentation and evidence

The component explicitly presents loading, true-empty, filtered-empty,
permission-limited, validation, stale/conflict, rate-limit, integration-error,
offline, disabled, submitting, and success states. Success provides status,
outlet, kitchen, channel, fulfillment, and Riyadh-local date selectors; elapsed time
derived from the server instant; stable order number; scoped identifiers; exact total;
optimistic version; and bounded pagination. Date
controls convert Riyadh wall time to UTC instants before building the verified backend
query. Payment and exception values are labelled unavailable, not inferred.

Unit/component evidence covers contract rejection, pagination bounds, exact query
parameters, authorization, five-level scope keys, privacy policy, every state,
filter reset, Arabic/English rendering, bidi isolation, Riyadh time, and exact money.
Playwright covers the production-safe direct URL and refresh behavior on desktop and
mobile, including zero API requests while disabled. Happy-path, denied live session,
session-expiry, and backend-failure E2E evidence remains blocked by P0D-004,
AUTH-002, API-001, ADR-019, and IFM-BE-014. The feature flag is `ordersBoard` and
defaults false.

## Refresh, actions, layout, and cues

The approved interim transport is bounded 15-second polling while
`document.visibilityState` is `visible`. Polling stops while hidden or disabled and
resumes through the visibility-change lifecycle. A later realtime transport requires
a separate approved contract. Transition submission uses an in-memory per-order/action
guard so a repeated click cannot create a duplicate request.

Action buttons require the logical intersection of `validActions` returned for that
order and the current effective permission set. Immediately before a transition the
client reloads `getAllowedActions`, requires the response version to match the board
row, and rechecks the requested action. Missing `validActions` means no actions; the
browser never derives transitions from status. Server `403`, `404`,
`409`, `422`, and rate-limit rejection remains final and is returned to the shared
error/state handler.

Desktop renders horizontally scrollable status columns with equivalent order cards;
mobile stacks the same status sections and exposes a visible status chip on every
card. No field or action disappears at the mobile breakpoint.

Audible and visual new-order cues are disabled. They may both become eligible only
after explicit accessibility and operations approvals; the approval policy is covered
by unit tests. No synthetic sound, flashing treatment, or fake realtime behavior is
shipped.

SCR-17-099 remains pending. Product, backend, security/privacy, accessibility, and QA
must each provide an evidence link after ADR-019, IFM-BE-014, the OpenAPI baseline,
and live-session acceptance tests are complete.
