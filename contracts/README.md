# Generated contracts

Canonical Knowledge Base v3.1 artefacts for CI.

| File | Role |
| --- | --- |
| [traceability.yaml](traceability.yaml) | IFM-01–IFM-48 → route, OpenAPI operation IDs, permissions, scope types, backend module, E2E IDs |
| [permissions.json](permissions.json) | Permission catalogue from backend Flyway seeds ∪ KB §20; versioned with `ikal-api.meta.json`; no stale aliases. IFM typed constants: `pnpm --dir IkalMgmtSPA permissions:generate` |
| [scopes.json](scopes.json) | Eight exact scope types (KB §19) plus valid Flyway `access_scopes` records; versioned with `ikal-api.meta.json`. IFM typed allowlist: `pnpm --dir IkalMgmtSPA scopes:generate` |
| [openapi/ikal-api.yaml](openapi/ikal-api.yaml) | Exact Springdoc `ikal-api-v1` document from this backend tree |
| [openapi/ikal-api.meta.json](openapi/ikal-api.meta.json) | SHA-256 and `HEAD:backend` identity for `ikal-api.yaml` |
| [openapi/operation-index.json](openapi/operation-index.json) | OpenAPI operation IDs and method/path pairs extracted from backend controllers and checked-in snapshots |
| [reports/management-operations.json](reports/management-operations.json) | KB §61 429 management families vs backend method/path: implemented-domain, implemented-generic, alias/mismatch, missing |
| [reports/generic-completeness.json](reports/generic-completeness.json) | Every IfmCompleteness/IfmSupport/`management_documents` operation → owning aggregate, temporary status (ADR-051) |
| [reports/ifm-dod-evidence.json](reports/ifm-dod-evidence.json) | IFM-01–IFM-48 Client DoD evidence class; synthetic suites cannot satisfy a row |

Regenerate catalogues and the YAML, then validate:

```powershell
node .\scripts\contracts\extract-permission-catalogue.mjs
node .\scripts\contracts\extract-scope-catalogue.mjs
node .\scripts\contracts\extract-openapi-operations.mjs
node .\scripts\contracts\generate-traceability.mjs
node .\scripts\contracts\validate-traceability.mjs
node .\scripts\contracts\reconcile-management-operations.mjs
node .\scripts\contracts\extract-generic-completeness.mjs
node .\scripts\contracts\extract-ifm-dod-evidence.mjs
node .\scripts\contracts\export-ikal-openapi.mjs
node .\scripts\contracts\verify-ikal-openapi.mjs
```

CI verifies `ikal-api.yaml` SHA-256 and that `ikal-api.meta.json` matches
`git rev-parse HEAD:backend/src/main`. Re-export after backend `src/main` changes.

CI fails when an **active** IFM screen lists a permission missing from the catalogue or an operation missing from the OpenAPI index. Edit `scripts/contracts/ifm-traceability-screens.mjs` and regenerate `traceability.yaml`; do not hand-edit the YAML.

Implementation status (operational / partial / scaffold-only / backend-blocked) is
[IkalMgmtSPA/docs/planning/IFM_SCREEN_STATUS_INVENTORY.md](../IkalMgmtSPA/docs/planning/IFM_SCREEN_STATUS_INVENTORY.md),
not this folder. Traceability `status: active` means in v3.1 scope, not complete.
