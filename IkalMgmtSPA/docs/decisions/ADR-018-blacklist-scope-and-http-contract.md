# ADR-018: Blacklist scope and HTTP contract

Status: Proposed

The KB marks Blacklist PARTIAL and requires either a complete domain/API contract or
removal from MVP. P0D-006 has not selected either outcome. The backend contains an
audited, company-scoped service using `customer.manage`, but exposes no controller,
privacy-safe DTO, list/search/filter operation, or OpenAPI contract. The service
returns persistence entities internally and cannot be consumed by the frontend.

Register `/customers/blacklist` only as a private lazy route behind default-false
`blacklist`, with no navigation or functional content. Do not infer that the internal
service permission is the final screen/action permission. Activate only after
P0D-006 and IFM-BE-013 are approved and implemented.
