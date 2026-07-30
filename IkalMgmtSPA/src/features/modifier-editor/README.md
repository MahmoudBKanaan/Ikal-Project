# Modifier Editor

The private lazy route is `/menu/modifiers`. It belongs to the Menu navigation area,
uses localized metadata/breadcrumbs, and supports direct refresh. `modifierEditor`
defaults to false, so navigation and direct access fail closed without requests.

The backend contains modifier group, modifier, and item-assignment response DTOs plus
public projection/selection validation logic. It exposes no authenticated management
HTTP operations for list, get, create, update, lifecycle, reorder, or assignment.
Service/domain types are not frontend contracts.

The handwritten adapters expose bilingual group/modifier view models only. Signed
price deltas are exact decimal strings and JSON numbers are rejected. Eventual reads
require `menu.read`; CRUD independently requires `menu.manage`, with backend
authorization final.

Specification, specification-option, and item-group-assignment adapters mirror the
verified backend DTO shapes without exposing persistence entities. Group selection
minimums cannot exceed maximums. The backend modifier DTO does not carry a currency
code, so the UI labels currency unavailable instead of assuming SAR.

The query key is
`["menu", "modifier-editor", companyId, legalEntityId, brandId, outletId, kitchenId]`.
The shared scope transition cancels requests, clears incompatible server state, closes
sensitive views, and returns to a safe route.

The presentation uses a two-column desktop/tablet form layout and one-column mobile
layout with equivalent labeled controls and no hover dependency. It covers bilingual
group/option names, required/default toggles, min/max selections, specification type,
sort order, signed exact price delta, status, and item assignment. Controls remain
read-only/disabled because no CRUD contract exists.

Local usability validation checks non-negative minimum/maximum values, minimum ≤
maximum, option-count bounds, and at least one required selection. These checks never
authorize or validate a mutation; backend validation remains final.

When draft data is supplied in memory, the customer-experience preview renders the
current localized group, selection rule, options, and exact price deltas. It is
prominently labelled Unsaved changes and non-authoritative. It is not persisted,
published, or fetched from the public endpoint.

Loading, empty, filtered-empty, permission-limited, validation, stale/conflict,
rate-limit, integration-error, offline, disabled/submitting, and success states are
explicit. Arabic RTL and English LTR fields plus bidi-isolated codes are tested. The
DTOs contain no UTC instant and no currency code, so Riyadh conversion and currency
rendering are not applicable until IFM-BE-008 supplies them.

Only the route path is exposed. Names, price deltas, assignments, scope IDs and status
are not persisted in URLs, browser storage, logs, analytics, screenshots, or stale
persistent caches. Fixtures are synthetic.

Evidence: `modifier-editor.test.tsx`, route/feature-flag tests,
`e2e/modifier-editor.spec.ts`, ADR-013, IFM-BE-008, and `pnpm check`. Browser evidence
covers desktop/mobile direct URL, refresh, no-request gating, and storage privacy.
Authenticated happy path, denied access, session expiry, and backend failure await the
management/session/OpenAPI contracts.

The existing item-clarification action is unrelated to modifier management and must
never be used as a CRUD, reorder, activation, or assignment substitute. IFM-BE-008
tracks every dedicated operation.

The screen has two independent gates: the default-false `modifierEditor` flag and
absence of any Modifier navigation link until activation. Unknown or direct access
renders only the safe unavailable state; no fake functional screen ships.

| Required sign-off | Status  | Evidence                                                  |
| ----------------- | ------- | --------------------------------------------------------- |
| Product           | Pending | Workflow, preview, and lifecycle approval required        |
| Backend           | Pending | Frozen OpenAPI and IFM-BE-008 required                    |
| Security/privacy  | Pending | Scope, audit, draft-preview, and mutation review required |
| Accessibility     | Pending | Manual responsive form/preview review required            |
| QA                | Pending | Activated staging CRUD/error evidence required            |
