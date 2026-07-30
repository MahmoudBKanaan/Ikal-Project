# Price Editor

The private lazy route is `/menu/items/:itemId/prices`; only UUID item IDs resolve.
It belongs to the Menu navigation hierarchy and does not create duplicate sidebar
navigation. `priceEditor` defaults to false, so direct refresh fails closed without
requests or prefetch.

The backend build currently exposes only
`POST /api/v1/menu/items/{id}/prices`, protected by `menu.manage`. The service layer
contains list/get/update/deactivate operations, but they are not HTTP contracts.
Consequently no authoritative price read exists for the editor. `menu.read` is required
for eventual route access and `menu.manage` independently controls mutations.

The create form contains backend-provided outlet and sales-channel choices, an exact
SAR amount string, tax-included flag, date-only validity range, and server-owned
status/overlap notice. It does not derive identifiers or business options locally.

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
Mutation controls render only with `menu.manage`.

The current/future/history read contract is absent and tracked by IFM-BE-007. HTTP 409
is presented as a stale/overlap conflict and 422 as field/business validation. The
browser does not decide whether validity ranges overlap and never retries the mutation
blindly.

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

Evidence: `price-editor.test.tsx`, route tests, feature-flag tests,
`e2e/price-editor.spec.ts`, ADR-012, IFM-BE-007, and the repository `pnpm check` gate.
Browser evidence covers desktop/mobile direct URL, refresh, invalid identifiers,
fail-closed no-request behavior, and storage privacy. Authenticated happy path, denied
access, session expiry, and backend failure require the activated session/OpenAPI/read
contract.

| Required sign-off | Status  | Evidence                                                            |
| ----------------- | ------- | ------------------------------------------------------------------- |
| Product           | Pending | Price workflow and confirmation copy approval required              |
| Backend           | Pending | Frozen OpenAPI and IFM-BE-007 required                              |
| Security/privacy  | Pending | Audit summary and price-change authorization review required        |
| Accessibility     | Pending | Manual form/dialog and responsive review required                   |
| QA                | Pending | Activated staging mutation and cache-invalidation evidence required |
