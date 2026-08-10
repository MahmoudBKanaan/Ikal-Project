# Storage Locations

Route: `/storage-locations` (`storage-locations`, private, lazy-loaded).

This is a post-MVP module quarantined behind the `inventory` feature flag, which
defaults to `false`. It has no application navigation entry, API request, prefetch,
mutation, persistent cache, or functional production screen. Direct navigation and
refresh return the shared unavailable state.

## Contracts, adapters, and permissions

The reviewed backend/OpenAPI snapshot contains no storage-location or inventory
operations, response types, or approved permission codes. The view model is therefore
an explicit inactive projection with no persistence entity fields, and
`storageLocationPermissionContract` is `null`. Access fails closed even when an
unrecognized client permission string is supplied. Backend `403` and safe `404`
remain authoritative after activation.

| Frontend need             | Current API call/type/permission | Activation requirement                                                    |
| ------------------------- | -------------------------------- | ------------------------------------------------------------------------- |
| List and filter locations | None                             | Permission-filtered, bounded, server-paginated projection                 |
| Location detail           | None                             | Scope-concealing detail operation with safe `403/404`                     |
| Create/update             | None                             | Versioned, server-authorized mutations and stable validation errors       |
| Activate/deactivate       | None                             | Server lifecycle policy, reason requirements, audit and idempotency rules |
| Outlet relationship       | None                             | Authoritative relationship representation and validation                  |
| Kitchen relationship      | None                             | Authoritative relationship representation and validation                  |
| Manager projection        | None                             | Privacy-minimal manager reference and independent access rule             |

There is no generated or handwritten API client for this feature while disabled.
There are no guessed permission strings: read, manage, lifecycle, relationship and
manager-access permissions must be supplied by the activated backend contract.

Activation requires a server-defined storage-location entity, its outlet/kitchen
relationships, status and manager fields, scope rules, stable permissions, paginated
read operations, and supported administration actions. The frontend must not imply
full inventory management when only location administration is activated.

The unresolved contract decisions are tracked by
`docs/planning/backend-tickets/IFM-BE-020-storage-locations.md`. Until they are
approved and published in the frozen OpenAPI baseline, SCR-23-002, SCR-23-003 and
SCR-23-021 remain blocked.

## Scope, query key, and cache

The reserved key is:

`["inventory","storage-locations",companyId,legalEntityId,brandId,outletId,kitchenId]`

Every dimension is explicit. Future reads must use the shared scope-transition
boundary to cancel requests and clear incompatible data. No current read occurs.

## Fixtures, privacy, and evidence

There are no API fixtures while the module is disabled. Activation fixtures must be
OpenAPI-shaped, synthetic, bilingual, scope-isolated, and contain no real operational
or employee data. Payloads must not enter browser storage, URLs, logs, analytics, or
stale caches.

Unit tests cover the inactive model, fail-closed guard, five-dimensional scope key,
bilingual metadata, RTL/bidi/Riyadh/backend-exact display policy, every shared state,
privacy policy, responsive layout, and absence of operational controls. The desktop
two-column information layout collapses to one column on tablet, with compact mobile
spacing and equivalent content. There are no actions, and therefore no hover-only
behavior.

All future instants must be backend-provided and displayed in `Asia/Riyadh`; any
identifier must use bidi isolation. Currency, if later added to the approved
projection, must use backend currency codes and exact decimal values without browser
calculation.

Playwright covers desktop/mobile direct URL, refresh, no API/storage behavior, and
absence from navigation.
Functional authentication, permission denial, session expiry, and backend-failure
tests remain blocked until formal post-MVP activation.

## Feature boundary

`inventory` is `false` in the default feature flags. MVP navigation, route prefetch,
API traffic and production claims exclude this feature. Enabling the flag alone is
insufficient: activation also requires the accepted product decision, frozen
OpenAPI, implemented backend module, permission/scope integration tests and release
approval.

The future UI may administer storage-location records only. It must not expose or
simulate stock balances, quantities, item availability, transfers, receipts, issues,
adjustments, procurement, suppliers, counts, reservations, costing, valuation,
replenishment or warehouse analytics. Each additional capability requires its own
approved business decision, backend contract, permission set, feature flag and ADR.

## Acceptance evidence

| Reviewer         | Current status       | Evidence required before completion                                                     |
| ---------------- | -------------------- | --------------------------------------------------------------------------------------- |
| Product          | BLOCKED / unassigned | Post-MVP activation, entity semantics, lifecycle and location-only scope approval       |
| Backend          | BLOCKED / unassigned | IFM-BE-020, frozen OpenAPI, implementation and integration-test evidence                |
| Security/privacy | BLOCKED / unassigned | Manager-data minimization, scope isolation, audit, retention and telemetry review       |
| Accessibility    | BLOCKED / unassigned | Keyboard, screen-reader, RTL/LTR, reflow, focus and error-announcement results          |
| QA               | BLOCKED / unassigned | Activated desktop/tablet/mobile bilingual happy, denial, expiry and failure E2E results |

No reviewer is inferred, and no row may be marked approved without a named
accountable reviewer and durable evidence link. SCR-23-099 remains blocked.
