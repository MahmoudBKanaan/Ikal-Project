# Legal Entity Selector

The lazy private route is `/scope/legal-entities`. Route metadata and application
navigation registration exist, but `legalEntitySelector` defaults false and direct
access fails closed. ADR-008 records the READY/P0D-009 conflict.

## Backend contract

- `GET /api/v1/legal-entities`
- permission: `legal_entity.read`
- required query: `ikalCompanyId`
- optional query: `brandId`
- response: `ApiResponse<List<LegalEntityResponse>>`

The backend-verified handwritten adapter exposes only opaque ID, company ID, optional
legacy brand relationship, bilingual legal name, city, and status. Commercial
registration, VAT registration, national address, and country are discarded. OpenAPI
generation remains blocked by P0D-017/API-001.

The query key contains company, legal entity, brand, outlet, and kitchen. Shared scope
changes cancel requests and clear incompatible caches. No live request, persistent
response cache, log, analytics event, or operational fixture exists.

The page implements all standard selector states. Responsive cards provide equivalent
desktop/tablet/mobile controls. Arabic/English names are supported. The response has no
selector time or money values, so Riyadh time and currency are not applicable.

The success card shows bilingual legal name, backend city, status and current selection.
Linked brands render only from an authoritative `linkedBrands` projection. The current
backend exposes only a single optional legacy reverse-link ID, which is not treated as
the required relationship; IFM-BE-003 tracks the missing selector projection.

Tests use synthetic placeholder values only and prove registration, VAT, and address
fields never enter the view model or rendered output. With the flag disabled, browser
tests prove direct URL/refresh fail closed and no legal-entity preference is written.
Authenticated happy path, 403/404, session expiry and backend failure remain blocked by
AUTH-002, P0D-009, OpenAPI, and IFM-BE-003.

The page explicitly explains that legal entities and brands are independent concepts.
Company-wide/no-legal-entity context appears only when `companyWideAllowed` is returned
as true by the future authorized projection. Selecting an entity, or an authorized
company-wide context, uses the shared scope transition and clears brand, outlet, and
kitchen descendants and their cached queries.

Optional registration, VAT, address, or accounting values may be absent without
blocking selection because the adapter neither requires nor exposes them.
