# IFM-BE-005 — Menu List Projection and Category Management

Status: PARTIALLY IMPLEMENTED — VALIDATION AND LIST PROJECTION BLOCKED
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

Category list/detail/create/update/reorder/activate/deactivate contracts are implemented
under `/api/v1/menu/categories`, with `menu.read`/`menu.manage`, brand/company scope
enforcement, optimistic versions and audit records.

`MenuResponse` still has no category/item counts or version, outlet filtering remains
absent, and menu/category deactivation has no server-generated impact-preview contract.

## Acceptance evidence

- frozen OpenAPI and generated frontend types;
- two-brand/outlet isolation and stable sorting/count tests;
- concurrent edit/lifecycle 409 tests;
- category reorder, audit, idempotency, and rollback tests;
- deactivation preview/confirmation tests.

## Implementation evidence

- `backend/src/main/java/com/ikal/ops/menu/api/MenuCategoryManagementController.java`
- `backend/src/main/java/com/ikal/ops/menu/service/DefaultMenuCategoryManagementService.java`
- category request/response DTOs in `backend/src/main/java/com/ikal/ops/menu/dto/`
- ADR-040

No tests were run at the user's direction, so this ticket cannot be closed yet.
