# IFM-BE-009: Offers module activation contract

Status: BLOCKED

Requires an approved P0D-006 scope decision before implementation.

If activated, define dedicated offer/coupon management list/get/create/update,
activate/deactivate, preview/publication, eligibility, redemption-limit, stacking,
scope, validity, audit, idempotency, conflict and cache-invalidation operations.
Define exact permission codes and company/brand/outlet/channel scope semantics.

The minimum HTTP contract is list, detail, create, update, publish, deactivate, and
eligibility-preview/impact-summary operations. The backend permission catalog must
define separate read and mutation/publication authorities plus any higher-risk publish
or deactivate authority; the frontend must consume the returned codes and must not
invent their names.

Represent money/percentage values without browser floating point and return currency
codes. Define timezone/date-only behavior, PII prohibition, lifecycle enums, public
projection, and safe 403/404 behavior. Publish frozen OpenAPI plus allowed, denied,
cross-scope, 409, 422, 429, Arabic/English, financial-boundary, and audit tests.

The approved model must explicitly define bilingual offer name/content, schedule,
audience rules, eligible companies/brands/outlets/items/channels, public code behavior,
discount type and exact value, currency where monetary, per-user/global limits,
stacking, eligibility, status, validation, publication lifecycle, preview, redemption,
revocation, versioning, and retention.

Eligibility preview must accept the complete draft plus approved scope/test context and
return server-validated eligibility decisions, affected-resource summaries, warnings,
and exact authoritative totals. The browser must not reproduce eligibility rules or
discount arithmetic.
