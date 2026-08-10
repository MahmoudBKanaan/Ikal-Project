# ADR-024: Brands Management contract gate

- Status: Proposed
- Date: 2026-07-30
- Tasks: SCR-22-001–SCR-22-005
- Backend dependency: IFM-BE-019

The backend implements brand search/detail/create/update/activate/deactivate with
`brand.read` and `brand.manage`. Outlet/kitchen relationships, presence metadata, and
a frozen frontend OpenAPI are absent. Register the fail-closed route and strict models,
but keep `brandsManagement` false until IFM-BE-019, API-001, and this ADR are approved.
