# Reports

IFM-39 is implemented as the private lazy route `/reports`.

`GET /api/v1/reports/definitions` is the only report catalogue. The backend
filters definitions using `analytics.read`, the report-specific permission, and
the exact active scope. Each generated definition supplies bilingual names,
category, accepted scope types, parameter metadata, supported presentations,
drill-down path, and maximum export rows. The SPA creates its date and active
scope parameter form from that metadata and does not invent report capabilities.

`POST /api/v1/reports/{code}/run` returns server-generated exact-string cards,
series, a bounded table, and allowlisted drill-down links. Operational,
commercial, recruitment/HR, inventory, finance, and security results query their
dedicated authoritative tables. Charts use only returned points and always have
a textual caption and complete table alternative. Currency values remain exact
decimal strings and are formatted only at the display boundary.

`POST /api/v1/reports/{code}/exports` exports only the bounded aggregate table.
It requires `analytics.export` and an idempotency key bound to the exact CSV
content. CSV formula injection is neutralized. The shared export workflow polls
`GET /api/v1/reports/exports/{id}`, observes expiry, requests audited short-lived
download metadata, downloads, and retains neither rows nor signed URLs.

All definition/result adapters reject arbitrary JSON. Query identity and request
cancellation cover company, legal entity, brand, outlet, kitchen, report code,
and date range. Report caches are private, memory-only, and cleared on route,
scope, permission, and session changes.
