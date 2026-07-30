# Loyalty Settings

`/loyalty` is a private, lazy route with localized page metadata and breadcrumbs.
It has no navigation entry. The `loyalty` feature flag defaults to false, so direct
navigation fails closed without API requests.

The KB classifies loyalty as post-MVP, P0D-007 confirms it is disabled for MVP, and
the backend package is a quarantined shell. No management OpenAPI operations,
settings projection, activation decision, or settings permissions exist. Seeded
account/transaction permissions do not authorize the proposed settings screen.
The frontend therefore defines no loyalty balance, earning, redemption, tier,
expiry, eligible-brand, preview, mutation, or success model.

Future reads reserve the fully scoped key
`["loyalty", "settings", companyId, legalEntityId, brandId, outletId, kitchenId]`.
Activation requires the environment flag, an approved post-MVP product decision,
an active backend module, backend-defined effective permissions, and frozen
OpenAPI operations simultaneously.

The contract-safe page supports desktop, tablet, and mobile flow without hover-only
behavior. Arabic RTL and English LTR metadata and labels are present. Bidi
identifiers, Riyadh times, currency, and loyalty values are absent because no
approved projection exists; inventing sample business data would violate backend
authority.

Evidence is in `loyalty-settings.test.tsx`, `e2e/loyalty-settings.spec.ts`,
ADR-015, IFM-BE-010, route and feature-flag tests, and the project board.

## Contract and acceptance evidence

- **API calls:** none while quarantined. IFM-BE-010 owns the future OpenAPI work.
- **Query key:** `["loyalty", "settings", companyId, legalEntityId, brandId,
outletId, kitchenId]`.
- **Permissions:** no settings permission is approved. Existing account, points,
  and transaction codes are not settings authority.
- **Feature flag:** `loyalty`, default false. Formal activation must pass every
  condition in `MVP_FEATURE_FLAGS.md`.
- **Fixtures:** synthetic scope labels and IDs only. They contain no customer,
  balance, transaction, earning, redemption, tier, eligibility, or audit data.
- **Component evidence:** loading, empty, filtered-empty, permission-limited,
  validation, conflict, rate-limit, integration-error, offline, disabled, and
  submitting contract states; five-level scope; RTL/LTR; and absence of forms,
  controls, permissions, business values, calculations, and success state.
- **Browser evidence:** desktop/mobile direct URL, refresh, zero API activity,
  no local/session-storage persistence, and no MVP navigation entry.

A functional success state would falsely claim that an approved settings projection
exists, so it remains blocked. Form validation, server permission behavior, stale
version recovery, authenticated happy path, denied access, session expiry, and
backend failure tests must be added only after IFM-BE-010 supplies the contracts.

The module remains hidden from MVP navigation under accepted P0D-007 and ADR-015.
IFM-BE-010 defines earning, redemption, tier, expiry, eligible-brand, audit,
change-impact, and server-validated test-preview requirements before UI
implementation.

Restricted configuration must not render until the backend returns the approved
effective settings permission and an approved dual-control policy defines proposer,
reviewer, separation-of-duties, approval, rejection, expiry, conflict, and audit
behavior. `mayRenderLoyaltyConfiguration` makes these gates conjunctive.

For a specifically flagged non-production demo, the existing bilingual
post-MVP/unavailable panel may be shown. `mayShowLoyaltyDemoUnavailableState`
prohibits that demo exposure in production and when its demo flag is absent. It
contains no balances, points, rules, tiers, eligibility, customer data, or functional
controls. Production remains hidden behind the default-false `loyalty` gate.

## Required sign-off

| Discipline       | Status  | Required evidence                                                       |
| ---------------- | ------- | ----------------------------------------------------------------------- |
| Product          | Pending | Formal post-MVP activation, scope and configuration workflow approval   |
| Backend          | Pending | IFM-BE-010 implementation, permissions, dual control and frozen OpenAPI |
| Security/privacy | Pending | Separation-of-duties, audit, customer-data and retention review         |
| Accessibility    | Pending | Activated responsive workflow and assistive-technology evidence         |
| QA               | Pending | Staging lifecycle, permission, conflict, failure and isolation evidence |

Only accountable human reviewers may change these entries to approved.
