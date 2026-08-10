# Public API contract snapshot

`ikal-public-api-v1.json` is captured from the running backend Dev profile at
`/api-docs/ikal-public-api-v1`. `manifest.json` records its SHA-256 checksum and the
backend Git revision used for integration.

Do not manually edit the snapshot or anything under `src/shared/api/generated`. Regenerate
both from the repository root with:

```powershell
npm run api:generate:local
```

The capture fails if the document is empty or contains any path outside
`/api/v1/public/**`. Client generation is reproducible from the checked-in snapshot
with `npm run api:generate` and requires no running backend. Strict verification uses
`npm run typecheck:generated` and `npm run typecheck:fixtures`.

The frozen mapping from retained SPA routes to generated operation IDs is recorded in
`ROUTE_OPERATION_MAP.md`.

## Y-007 — Operator steps (regenerate OpenAPI + TypeScript client)

| Goal | Command | Backend required? |
|---|---|---|
| Capture live public group + regenerate client + typecheck | `npm run api:generate:local` (alias `npm run contract:capture`) | **Yes** (`/api-docs/ikal-public-api-v1`) |
| Regenerate client from **checked-in** snapshot only | `npm run api:generate` | No |
| Prove generated tree matches snapshot (CI gate) | `npm run api:check-generated` | No |
| Strict compile of generated + fixtures | `npm run typecheck:generated` && `npm run typecheck:fixtures` | No |
| Live bilingual public GET smoke | `npm run contract:smoke:local` | Yes |
| Build + smoke | `npm run contract:ready:local` | Yes |

Script: `scripts/contracts/Generate-PublicApiClient.ps1`  
Optional: `-BackendOrigin http://127.0.0.1:8080` when the API is not on the default host.

Full local operator handbook (Y-006–Y-011):  
`docs/controlled/local-development/OPERATOR_LOCAL_RUNBOOK.md`.

## Readiness gates

- `npm run api:check-generated` regenerates into an isolated temporary directory and
  fails when any checked-in generated file is missing, new, or changed.
- `npm run build` runs the stale-client gate plus strict generated and fixture checks.
- `npm run contract:smoke:local` invokes the running backend in Arabic and English and
  covers every generated public GET operation without performing writes.
- `npm run contract:ready:local` combines the build and live smoke gates. Route
  implementation is not contract-ready while this command fails.
