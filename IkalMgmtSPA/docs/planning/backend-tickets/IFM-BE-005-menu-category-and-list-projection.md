# IFM-BE-005 — Menu List Projection and Category Management

Status: OPEN  
Priority: P1  
Frontend flag: `menuList` (default `false`)  
Related: SCR-08-020–SCR-08-025, ADR-010

## Required contract

- brand/outlet filters, stable sort allowlist and deterministic ordering;
- category and item counts;
- optimistic version on reads and edits/lifecycle mutations;
- category list/create/update/deactivate/reorder operations with permissions, audit,
  validation, idempotency, and conflict behavior;
- server-generated deactivation impact warning;
- safe detail response and 403/404 concealment.

Backend code has `MenuCategoryResponse` but no category CRUD/reorder controller.
`MenuResponse` has no counts/version, and deactivation has no preview contract.

## Acceptance evidence

- frozen OpenAPI and generated frontend types;
- two-brand/outlet isolation and stable sorting/count tests;
- concurrent edit/lifecycle 409 tests;
- category reorder, audit, idempotency, and rollback tests;
- deactivation preview/confirmation tests.
