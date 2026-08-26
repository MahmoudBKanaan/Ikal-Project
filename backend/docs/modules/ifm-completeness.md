# IFM completeness (V171)

This release activates the remaining Knowledge Base IFM-01–IFM-48 management surfaces for local development.

- Operational records persist in `management_documents` with `NUMERIC` money columns.
- Permissions listed in KB §61.19–61.40 are seeded and granted to CEO / finance / operations / system-admin / dev-super-admin.
- Development invoices and tax artifacts remain a ZATCA-guideline-aligned simulator. They are not production-certified.
- The Management SPA enables the corresponding routes behind backend-backed feature flags.

Validate a sample promotion with `GET /api/v1/promotions` after applying Flyway V171.
