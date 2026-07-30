# Offers Editor

The private lazy route is `/offers`, with localized metadata and breadcrumbs. It belongs
to the application route registry but has no navigation entry. `offersEditor` defaults
to false, so direct URL and refresh fail closed without requests.

The backend `coupon` package declares itself QUARANTINED and post-MVP. No management
OpenAPI operations, permission codes, scope semantics, lifecycle, money, eligibility,
audit, or publication contracts exist. P0D-006 must separately approve whether Offers
belongs in MVP. The frontend therefore defines no Offer DTO/view model, CRUD form,
currency assumption, or success state.

Future query keys are reserved as
`["offers", "editor", companyId, legalEntityId, brandId, outletId, kitchenId]`.
Any activation requires the feature flag, active backend module, approved permission
codes, and frozen OpenAPI simultaneously. Shared scope transition behavior will cancel
and clear incompatible data.

The contract-safe responsive panel works at desktop, tablet, and mobile widths with no
hover behavior. Arabic RTL and English LTR labels are present. There are no identifiers,
times, or monetary fields to format; Riyadh conversion and backend currency are
inapplicable until contracts exist.

Loading, empty, filtered-empty, permission-limited, validation, conflict, rate-limit,
integration-error, offline, disabled, and submitting scaffolds exist only to explain
contract/module unavailability. A success state is intentionally absent because it
would create a fake functional screen.

No offer/customer/eligibility data enters URLs, browser storage, logs, analytics,
screenshots, fixtures, or caches. Evidence: `offers-editor.test.tsx`, route/flag tests,
`e2e/offers-editor.spec.ts`, ADR-014, IFM-BE-009, and `pnpm check`.

Fixtures contain scope labels/IDs only and no production offer, customer, coupon,
eligibility, code, or financial data. Component evidence verifies there is no form,
permission string, mutation control, or success projection to validate prematurely.
Browser evidence covers desktop/mobile direct URL, refresh, no API request, local and
session storage, and absence of an Offers navigation link. Authenticated happy path,
denied access, session expiry, and backend failure cannot exist until activation.

P0D-006 remains pending. Until an authorized product decision keeps Offers in MVP, the
application treats it as post-MVP: no navigation and no dead feature entry. If P0D-006
removes it from MVP, the hidden route registration may be removed in the approved scope
change. If activated, IFM-BE-009 governs the complete model and lifecycle.

`offersAuthorityPolicy` makes the authority boundary executable: the browser never
calculates final eligibility or discounted totals, never infers permission names, and
accepts draft preview/impact only from server validation. Because that server contract
does not exist, no local draft preview or impact summary is rendered.

The activation ticket requires list, detail, create, update, publish, deactivate, and
eligibility-preview/impact-summary operations with backend-defined read, mutation, and
high-risk lifecycle permissions.

| Required sign-off | Status  | Evidence                                                               |
| ----------------- | ------- | ---------------------------------------------------------------------- |
| Product           | Pending | P0D-006, model, eligibility, lifecycle and preview approval required   |
| Backend           | Pending | Module activation, permission catalog, OpenAPI and IFM-BE-009 required |
| Security/privacy  | Pending | Audience/eligibility data, audit and publication review required       |
| Accessibility     | Pending | Activated responsive workflow review required                          |
| QA                | Pending | Staging eligibility, totals, lifecycle and failure evidence required   |
