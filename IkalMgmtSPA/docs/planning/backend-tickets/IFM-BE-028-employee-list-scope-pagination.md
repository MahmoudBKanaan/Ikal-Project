# IFM-BE-028 — Employee List scope and pagination

## Gap

The implemented employee search is privacy-minimal and filterable, but returns an
unbounded list and authorizes at company scope. IFM requires approved legal-entity,
brand, outlet, and kitchen scope behavior plus bounded results.

## Acceptance

- Approve P0D-009 and P0D-012 employee visibility and retention rules.
- Return a bounded server-paginated summary with stable sorting and total metadata.
- Enforce effective company/legal-entity/brand/outlet/kitchen scope server-side.
- Preserve privacy-minimal rows; do not add contact, documents, salary, or identifiers
  not required by the directory.
- Add outlet assignment and privacy-minimal document-expiry indicators only after
  P0D-012 defines visibility and retention.
- Replace or approve GET free-text search so employee PII is not placed in URLs,
  browser history, proxy logs, or support telemetry.
- Freeze OpenAPI and add Arabic/English search, guessed-ID, cross-scope, pagination,
  permission-denial, concealed-404, and audit/privacy tests.
