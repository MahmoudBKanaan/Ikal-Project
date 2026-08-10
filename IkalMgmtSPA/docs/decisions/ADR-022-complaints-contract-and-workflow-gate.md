# ADR-022: Complaints contract and workflow gate

- Status: Proposed
- Date: 2026-07-30
- Tasks: SCR-20-001–SCR-20-004
- Backend dependency: IFM-BE-017

The backend implements list/detail with `complaint.read` and reply/close with
`complaint.manage`, brand-scoped. No frozen frontend OpenAPI snapshot exists and
P0D-013 leaves workflow and retention unresolved.

Prepare the private lazy route and strict adapter, but default `complaints` to false.
No navigation, request, or action activates until P0D-013, IFM-BE-017, and this ADR
are approved. Backend `403` and safe `404` remain final.
