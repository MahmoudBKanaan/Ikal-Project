# Local Workspace Structure

- Record ID: WORKSPACE-001
- Status: Adopted
- Actions: B-001, B-002
- Recorded date: 2026-08-01
- Repository: `https://github.com/MahmoudBKanaan/Ikal-Project.git`

## Portable path convention

Documentation and scripts must resolve projects relative to the repository root, represented as `${IKAL_WORKSPACE}`. Developer-specific absolute paths, drive letters, usernames, and home-directory paths must not be committed.

```text
${IKAL_WORKSPACE}/
  backend/                       # Spring Boot backend and local infrastructure definitions
  IkalFoodsSPA/                  # Anonymous Public SPA
  IkalMgmtSPA/                   # IFM / Management SPA
  LugmaMobileApp/                # Separate mobile product; outside Public SPA local gate
  .github/                       # Monorepo CI/workflows
  README.md                      # Workspace overview
```

## Project register

| Component | Portable local path | Repository/source | Local-gate role |
|---|---|---|---|
| Monorepo root | `${IKAL_WORKSPACE}` | `https://github.com/MahmoudBKanaan/Ikal-Project.git` | Common workspace and revision boundary |
| Backend | `${IKAL_WORKSPACE}/backend` | Monorepo path; historical backend remote `https://github.com/MahmoudBKanaan/IkalOps.git` is recorded only as provenance | Required |
| Public SPA | `${IKAL_WORKSPACE}/IkalFoodsSPA` | Monorepo path | Required |
| Management SPA / IFM | `${IKAL_WORKSPACE}/IkalMgmtSPA` | Monorepo path | Conditional: only when creating/publishing SPA content |
| Local PostgreSQL/Redis and supporting services | Compose/config files under `${IKAL_WORKSPACE}/backend` | Same monorepo | Required as selected by backend dev profile |

## Local infrastructure definitions

- `${IKAL_WORKSPACE}/backend/docker-compose.yml`
- `${IKAL_WORKSPACE}/backend/docker-compose.dev-ephemeral.yml`
- `${IKAL_WORKSPACE}/backend/docker/docker-compose.local.yml`
- `${IKAL_WORKSPACE}/backend/src/main/resources/application-dev.yml`
- `${IKAL_WORKSPACE}/backend/src/main/resources/application-local.yml`

The authoritative development-profile composition must be selected in the local runbook. Duplicate compose variants must not be mixed without a recorded local decision.

## Workspace rules

- Run Git operations from `${IKAL_WORKSPACE}`; the projects share one repository revision.
- Do not move or duplicate sibling projects into the Public SPA directory.
- Do not commit generated build output, developer-specific paths, private environment files, credentials, or local data volumes.
- IFM is a sibling application, not part of the anonymous Public SPA bundle.

