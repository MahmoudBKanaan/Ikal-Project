# Local Setup

## Prerequisites

- Node and pnpm versions from `.node-version` and `packageManager`.
- The Ikal backend and its PostgreSQL/Redis dependencies.

## Start

```powershell
pnpm install --frozen-lockfile
pnpm dev:local
```

The local public configuration points to `http://localhost:8080`. Authentication still
requires the approved local OIDC provider and browser-session architecture.

Run `pnpm check` before requesting review.
