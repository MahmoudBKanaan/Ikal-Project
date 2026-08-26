# Ikal Foods Management SPA (IFM)

The Ikal Foods Management SPA is the internal React, Vite, and TypeScript client for
Ikal operations. Its strict application and tooling foundation is active. Knowledge
Base v3.1 is the implementation scope. Unimplemented backend contracts still fail
closed; that is defect mitigation, not a scope exclusion.

## Governing documents

The adopted implementation authority is
[Knowledge Base v3.1](../Knowledge%20Base.txt)
(SHA-256 `4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c`), including
both v3.1 addenda, governed by the
[repository KB authority](../docs/governance/KB_AUTHORITY.md) and the
[IFM KB authority policy](docs/governance/KB_AUTHORITY.md)
([ADR-049](docs/decisions/ADR-049-adopt-kb-v3-1.md)). Every deviation requires an
accepted ADR before implementation. IKAL Management SPA KB v1.0 is
[historical](IKAL_Management_SPA_Knowledge_Base_v1.0.HISTORICAL.md).

Apply these sources in order:

1. Approved Ikal business decisions and applicable, professionally validated law,
   regulation, contracts, tax, employment, payment, privacy, and retention obligations.
2. Knowledge Base v3.1, including both v3.1 addenda.
3. Implemented and tested backend behavior, database migrations, and the current
   OpenAPI contract.
4. Backend API and module documentation.
5. UI prompt libraries and visual design sources, for screen scope and visual intent
   only.

The project-wide authority and conflict rules remain authoritative. IFM documentation
narrows those rules for this client; it does not supersede them.

## IFM architecture

- [Architecture overview](docs/architecture/README.md)
- [Data ownership and cache policy](docs/architecture/DATA_OWNERSHIP_AND_CACHE.md)
- [Product and contract decisions](docs/decisions/DECISIONS.md)
- [Architecture decision index](docs/decisions/ADR-INDEX.md)
- [ADR-001: Desktop-first, mobile-friendly IFM](docs/decisions/ADR-001-desktop-first-mobile-friendly.md)
- [MVP boundary and feature flags](docs/architecture/MVP_FEATURE_FLAGS.md)
- [MVP definition of done and launch gate](docs/quality/MVP_DEFINITION_OF_DONE.md)
- [Project board](docs/planning/PROJECT_BOARD.md)
- [Screen/API/permission matrix](docs/planning/SCREEN_API_PERMISSION_MATRIX.md)
- [Backend dependency board](docs/planning/BACKEND_DEPENDENCY_BOARD.md)
- [Vertical-slice delivery milestones](docs/planning/VERTICAL_SLICE_MILESTONES.md)
- [ADR-052: Vertical-slice milestones](docs/decisions/ADR-052-vertical-slice-milestones.md)
- [Release promotion stages](docs/planning/RELEASE_MILESTONES.md)
- [Visual-system approval gate](docs/design/VISUAL_SYSTEM_DECISION.md)
- [Pending P0 product and architecture decisions](docs/decisions/P0_PRODUCT_DECISION_GATES.md)
- [IFM OpenAPI baseline policy](docs/api/OPENAPI_BASELINE.md)
- [HTTP transport contract](docs/api/HTTP_TRANSPORT.md)
- [API release coordination](docs/api/RELEASE_COORDINATION.md)
- [API compatibility report](reports/api-compatibility.md)
- [Component catalog and restrictions](docs/design/COMPONENT_CATALOG.md)

## Development

- [Repository and branch workflow](docs/development/REPOSITORY_WORKFLOW.md)
- [Environment configuration](docs/development/ENVIRONMENTS.md)
- [Local setup](docs/development/LOCAL_SETUP.md)
- [Testing](docs/development/TESTING.md)
- [Dependency exception process](docs/quality/DEPENDENCY_EXCEPTION_PROCESS.md)
- [Manual accessibility test template](docs/quality/ACCESSIBILITY_TEST_TEMPLATE.md)
- [Deployment](docs/development/DEPLOYMENT.md)
- [Troubleshooting](docs/development/TROUBLESHOOTING.md)
- [Contributing](CONTRIBUTING.md)
- [Security policy](SECURITY.md)

Use the pinned Node and pnpm versions, then install and verify:

```powershell
pnpm install --frozen-lockfile
pnpm check
```

Run the local application against the local backend:

```powershell
pnpm dev:local
```
