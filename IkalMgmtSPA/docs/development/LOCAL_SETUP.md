# Local Setup

## Prerequisites

- Node and pnpm versions from `.node-version` and `packageManager`.
- The Ikal backend and its PostgreSQL/Redis dependencies.

## Start

```powershell
pnpm install --frozen-lockfile
pnpm dev:local
```

The local public configuration points to `http://localhost:8080` and uses
`VITE_AUTH_MODE=local-cookie`. Sign-in calls the backend's development
`LOCAL_PASSWORD` endpoint and then loads the authoritative server-side session. No
local or production OIDC provider is required at this stage. This mode is rejected for
staging and production; see
[ADR-048](../decisions/ADR-048-local-development-authentication.md).

Run `pnpm check` before requesting review.
