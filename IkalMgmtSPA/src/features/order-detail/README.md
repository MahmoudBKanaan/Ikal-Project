# Order Detail

Private lazy route: `/orders/:orderId`. Only canonical UUID paths resolve. The page
provides localized metadata and breadcrumbs and supports direct refresh through the
route matcher. `orderDetail` defaults to false.

The verified backend read is `generatedOperationDescriptor("getOrder")` guarded by
`orders.order.read`. Transition permissions remain independent:
`orders.order.accept`, `orders.order.manage`, `orders.order.complete`, and
`orders.order.cancel`. Financial and fulfillment actions are separately permissioned:
`orders.order.refund`, `orders.refund.approve`, `payment.manage`, `payment.refund`,
and `delivery.manage`. UI guards never replace backend authorization; denied or
out-of-scope resources use the safe permission-limited/concealed-not-found states.

Implemented transition operations are:

| Action          | Method/path                                     | Permission              |
| --------------- | ----------------------------------------------- | ----------------------- |
| Accept          | `generatedOperationDescriptor("accept")`        | `orders.order.accept`   |
| Send to kitchen | `generatedOperationDescriptor("sendToKitchen")` | `orders.order.manage`   |
| Ready           | `generatedOperationDescriptor("markReady")`     | `orders.order.manage`   |
| Complete        | `generatedOperationDescriptor("complete_1")`    | `orders.order.complete` |
| Cancel          | `generatedOperationDescriptor("cancel")`        | `orders.order.cancel`   |

Mutations use `retryMode: none`, require explicit confirmation, disable all actions
while submitting, surface backend rejection, and invalidate the scoped detail, board,
and dashboard keys afterward. Cancel requires a non-blank reason in the request body. Refund request, refund
approval/rejection, payment verify/retry, and delivery assignment use idempotency
keys and `retryMode: none`. Duplicate in-flight posts are coalesced by the shared
transport.

Visible buttons are the intersection of response `validActions` and effective
permissions. Missing response actions means no buttons; status is never interpreted as
a client transition table. A `409` transition failure reloads the latest detail once,
shows that state, and requires the user to confirm and click again. It never
automatically repeats a mutation.

Transition errors expose only validated request/correlation UUIDs supplied by the
central transport. They are rendered with bidi isolation for support. Raw exceptions,
payloads, notes, credentials, and provider details are never included.

The query key is `orders / detail / company / legal entity / brand / outlet / kitchen
/ order id`. Common scope transition, permission refresh, terminal session failure,
and logout behavior cancel requests and clear incompatible sensitive data. Customer
notes and order payloads are memory-only and prohibited from persistent storage,
URLs, logs, analytics, screenshots, production fixtures, and stale scoped caches.

The adapter exposes page-specific immutable view models rather than persistence
entities. It validates UTC instants and exact money. ADR-020 and IFM-BE-015 document
that the current backend serializes `BigDecimal` as JSON numbers and omits server-valid
actions; numeric values are rejected and no action is inferred.

Desktop uses summary, item, and totals columns. Tablet uses two columns with totals
spanning the row. Mobile stacks identical sections without hover-only controls.
Customer ID is masked; customer note is rendered only in this authorized, memory-only
detail. Payment state is loaded through canonical `searchManagementPayments` followed
by `getManagementPayment` for the latest attempt when the session has `payment.read`.
The page displays only the server-computed attempt/status/captured/refunded aggregate
and reconciliation flag; it does not infer financial state from the order. Audit events load through `searchAuditEvents` when `audit.read` is granted.
Quote context is the frozen order pricing snapshot plus applied offer rows.
Line tax and discount snapshots are allocated from those stored totals.

The component explicitly represents loading, empty, filtered-empty,
permission-limited, validation, conflict/stale-version, rate-limit,
integration-error, offline, disabled, submitting, concealed-not-found, and success
states. English and Arabic labels, bilingual snapshots, bidi-isolated identifiers,
Asia/Riyadh timestamps, and backend currency codes/decimal strings are tested.

Evidence: route, adapter validation, exact-money rejection, independent permissions,
five-scope query key, privacy policy, all safe states, bilingual rendering, bidi
isolation, Riyadh time, and responsive CSS are covered by automated tests. Playwright
covers desktop/mobile direct URL, refresh, invalid UUID, fail-closed behavior, and
zero API requests while disabled. Live happy-path, denied-session, expiry, and backend
failure tests await ADR-020, IFM-BE-015, P0D-004, AUTH-002, API-001, and activation.

Test fixtures contain synthetic UUIDs, bilingual menu snapshots, UTC instants, and
decimal strings only. Acceptance evidence currently consists of the feature unit/API
tests, route/flag tests, desktop/mobile disabled-route Playwright tests, formatting,
lint, type-check, dependency-boundary, i18n, and production build gates. Product,
backend, security/privacy, accessibility, and QA sign-off remains outstanding.

SCR-18-099 is blocked: product, backend, security/privacy, accessibility, and QA have
not supplied approval/evidence links, ADR-020 remains Proposed, IFM-BE-015 is open, and
the live authenticated E2E suite is incomplete.
