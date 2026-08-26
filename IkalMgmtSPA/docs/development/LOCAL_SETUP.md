# Local Setup

## Prerequisites

- Node and pnpm versions from `.node-version` and `packageManager`.
- The Ikal backend and its PostgreSQL/Redis dependencies.

## Start

```powershell
pnpm install --frozen-lockfile
pnpm dev:local
```

The canonical development configuration points to `http://127.0.0.1:8080`, uses
`VITE_AUTH_MODE=oidc`, and discovers the public Keycloak configuration through
`/api/v1/runtime-config`. Add an environment-supplied `IKAL_DEV_ADMIN_PASSWORD` to
`backend/.env.dev`, then start the persistent dependencies and the local identity
provider:

```powershell
Set-Location ..\backend
.\scripts\dev\Start-ManagementDevInfrastructure.ps1
Set-Location ..\IkalMgmtSPA
```

The issuer is `http://localhost:18080/realms/ikal-dev`. Port 8081 is reserved for the
Luqma Expo/Metro server and must not be used for Keycloak.
The SPA never receives a client secret and authorizes only from the backend session
projection after the PKCE callback.

Open IFM at `http://127.0.0.1:6002`. Both `pnpm dev` and `pnpm dev:local` use OIDC;
the latter labels the non-production environment as `local`. The cookie test adapter
is restricted to the explicit E2E mode and is not an operator sign-in path.

Run `pnpm check` before requesting review.

Operational simulation, file scanning, outbox, reset, OpenAPI, and recovery procedures
are centralized in the [local development operations runbook](../../../docs/operations/LOCAL_DEVELOPMENT_RUNBOOK.md).
