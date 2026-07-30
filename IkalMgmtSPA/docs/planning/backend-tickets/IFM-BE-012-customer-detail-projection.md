# IFM-BE-012 — Customer Detail projection

Status: BLOCKED

Provide a permission-filtered, scope-safe detail projection and contracts for:

- `GET /api/v1/customers/{id}` with a privacy-minimal management projection;
- separately authorized `contact`, `consents`, `addresses`, `orders`, `complaints`,
  `ratings-comments`, `account-status`, and `risk-blacklist` subresources;
- base profile and separately authorized sensitive contact fields;
- consent indicators and versioned history;
- address, order, complaint, rating/comment histories with bounded pagination;
- account status, risk and blacklist projections;
- activate/deactivate operations with exact permissions, required reason,
  confirmation semantics, idempotency, optimistic conflict, and audit receipt;
- exact open-complaint and other status-action permissions;
- permission catalog for every subresource; absence of a permission must fail closed;
- independent caching and lazy retrieval so unopened sensitive tabs are not fetched;
- safe 403/404 behavior preventing resource enumeration;
- optimistic conflict behavior, retention, masking, and cross-scope tests;
- frozen OpenAPI operations and frontend-safe DTOs.
