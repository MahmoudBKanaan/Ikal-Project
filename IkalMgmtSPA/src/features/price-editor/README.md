# Price Editor

The private lazy route is `/menu/items/:itemId/prices`; only UUID item IDs resolve.
It belongs to the Menu navigation hierarchy and does not create duplicate sidebar
navigation. Access is exclusively controlled by the canonical
`menu.price.manage` permission and exact item-brand scope.

The generated contract exposes price list, history, detail, effective lookup, context,
create, update, and deactivate operations. Every operation requires
`menu.price.manage`; generic `menu.read` and `menu.manage` do not grant IFM-10 access.
Updates and deactivation require the current optimistic version.

The context operation supplies active bilingual outlet and sales-channel choices, the
company currency, and the company-timezone business date. Create and edit forms retain
the immutable outlet/channel context and support exact amount, tax-included flag, and
scheduled validity. History labels current, scheduled, expired, and inactive records
against the server business date.

The adapter exposes only the price editor projection and requires `price` to be an
exact non-negative decimal string with at most four fractional digits. JSON numbers are
rejected. Currency is supplied by the backend; dates remain date-only strings and are
never timezone-converted.

The query key is
`["menu", "price-editor", companyId, legalEntityId, brandId, outletId, kitchenId, itemId]`.
The shared scope transition cancels requests, clears server state, closes sensitive
details, and returns to a safe route.

The responsive presentation uses a desktop/tablet auto-fit price-card grid and a
single-column mobile layout with equivalent labeled actions and no hover dependency.
Arabic RTL and English LTR labels are supported; exact amount/currency and technical
status values are bidi-isolated. Validity values are date-only and preserved without
Asia/Riyadh conversion. The response contains no UTC instant; if one is added it must
use the shared Asia/Riyadh formatter.

Loading, empty, filtered-empty, permission-limited, validation, conflict, rate-limit,
integration-error, offline, disabled/submitting, and success states are explicit.
Mutation controls render only with `menu.price.manage`.

HTTP 409 represents stale versions and overlapping active ranges. The service rejects
overlaps before persistence and migration V213 adds a PostgreSQL exclusion constraint
for concurrent writers. The browser never decides overlap validity and never retries a
mutation blindly.

Before any save, an audited summary presents the item label, outlet label, sales-channel
label, exact amount/currency, tax flag, and validity dates. Internal IDs are excluded
from the human-readable summary. The mutation callback cannot run unless an injected
confirmation explicitly returns true.

After a successful mutation, the adapter must call `invalidateAfterPriceMutation`.
It invalidates the affected scope’s Price Editor, Item Editor, Menu List/Menu Detail,
and protected customer-preview query keys. Only active queries refetch; no public draft
preview request is created by invalidation.

Only the approved opaque item UUID enters the route. Price amounts, outlet/channel IDs,
scope values, validity, and status are not written to URLs, persistent/session storage,
logs, analytics, screenshots, or stale persistent caches. Test fixtures are synthetic
and contain no production values.

Evidence includes `price-editor.test.tsx`, `DefaultMenuItemPricingServiceTest`,
`MenuItemPricingControllerTest`, `MenuItemPriceTest`,
`HistoricalOrderTotalsAfterMenuPriceChangeTest`, route tests, and generated OpenAPI
verification.

| Required sign-off | Status  | Evidence                                                            |
| ----------------- | ------- | ------------------------------------------------------------------- |
| Product           | Pending | Price workflow and confirmation copy approval required              |
| Backend           | Pending | Frozen OpenAPI and IFM-BE-007 required                              |
| Security/privacy  | Pending | Audit summary and price-change authorization review required        |
| Accessibility     | Pending | Manual form/dialog and responsive review required                   |
| QA                | Pending | Activated staging mutation and cache-invalidation evidence required |
