# Brand Selector

The lazy private route is `/scope/brands`. Its application navigation registration
exists in route configuration, but `brandSelector` defaults to false, so production
navigation is hidden and direct access returns the safe unavailable state. ADR-007
records the conflict between the READY label and P0D-009.

## Verified backend contract

- `GET /api/v1/brands`
- permission: `brand.read`
- required query: `ikalCompanyId`
- optional query: `legalEntityId`
- response: `ApiResponse<List<BrandResponse>>`

The handwritten adapter was checked against the backend record and exposes only ID,
company/legal-entity relationship, bilingual name, code, and status. OpenAPI generation
remains blocked by P0D-017/API-001.

The reserved query key includes company, legal entity, brand, outlet, and kitchen.
Shared scope transitions cancel requests and clear incompatible cache data. No request
is currently made, so there is no persistence, logging, analytics, fixture, or stale
cache exposure.

The page supports loading, empty, filtered-empty, permission-limited, validation,
conflict, rate-limit, integration-error, offline, disabled/submitting, and success
presentation. Cards reflow across desktop, tablet, and mobile with equivalent
keyboard/touch actions. Arabic and English names and bidi-safe codes are covered. The
response has no time or money values, so Riyadh/currency display is not applicable.

## Selection and privacy

Only an active option returned by the authorized projection and matching the selected
company may be selected. Selection uses the shared scope transition, which cancels
requests, clears scoped caches and removes outlet/kitchen children before storing the
opaque brand ID under `ikal-ifm.preference.brand-id`. Names, status, response payloads,
permissions and scope objects are never persisted.

Outlet count and effective scope render only when supplied. “All Brands” renders only
when `allBrandsAllowed` is explicitly true. The current response provides none of
these signals; IFM-BE-002 tracks the required projection. Revoked or inactive current
selections fail reconciliation.

Unit/component evidence covers adapters, states, scope keys, RTL/LTR, All Brands
gating, inactive/revoked selection and safe preference persistence. Browser evidence
covers gated direct URL/refresh and absence of functional content. Authenticated happy
path, denial, expiry and backend-failure E2E remain blocked by AUTH-002, P0D-009,
OpenAPI and IFM-BE-002.
