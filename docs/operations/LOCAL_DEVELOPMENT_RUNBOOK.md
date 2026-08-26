# Local development operations runbook

This is the canonical recovery and simulation guide for the Management SPA and its
local backend/provider stack. All commands are run from the repository root unless a
step says otherwise. Never use the development controls against shared or production
environments; the backend exposes them only with the `dev`/`local` profile and the
`system.dev.simulate` permission.

## Start, login, and scope switching

1. Put `IKAL_DEV_ADMIN_PASSWORD` in `backend/.env.dev` (never commit it).
2. Start the complete isolated stack:

   ```powershell
   Set-Location backend
   .\scripts\dev\Start-ManagementDevInfrastructure.ps1
   .\scripts\dev\Start-PublicSpaDevBackend.ps1
   ```

   Keep the backend process running. In a second terminal:

   ```powershell
   Set-Location "D:\Downloads\Ikal Project"
   Set-Location .\IkalMgmtSPA
   pnpm install --frozen-lockfile
   pnpm dev:local
   ```

3. Open `http://127.0.0.1:6002`. Login redirects to the canonical issuer
   `http://localhost:18080/realms/ikal-dev` using Authorization Code + PKCE. The SPA
   has no client secret; effective user type, status, permissions, and scopes come
   from `GET /api/v1/auth/session` after callback.
4. Change company/legal-entity/brand/outlet/kitchen scope with the header selector.
   A valid change cancels active reads and writes, clears scoped caches, refreshes
   effective access, and redirects to the first permitted route. If stale data is
   visible after a change, log out immediately and use the recovery section.

Verify discovery before debugging login:

```powershell
Invoke-RestMethod http://127.0.0.1:8080/api/v1/runtime-config
Invoke-RestMethod http://localhost:18080/realms/ikal-dev/.well-known/openid-configuration
```

## File upload and scanning

Use the UI workflow: upload request, object upload, completion, scan, then attach.
Only `CLEAN`/`ACTIVE` files are attachable or downloadable. Authorized local users can
set a deterministic result with `POST /api/v1/dev/files/{id}/scan-result`; real
scanner callbacks use `POST /api/v1/webhooks/files/scan-results` and its configured
scanner authentication. Do not call the webhook manually with invented credentials.

When a file remains pending, check MinIO and ClamAV, then the backend logs:

```powershell
docker compose -f backend/docker-compose.dev-ephemeral.yml ps
docker compose -f backend/docker-compose.dev-ephemeral.yml logs object-storage-dev clamav-dev
```

Inspect the terminal running `spring-boot:run` for backend scan errors.

Retry by creating a new upload request. Do not reuse completion tokens or signed URLs.

## Providers, messages, and outbox

The Settings development panel is the preferred audited interface. Its dedicated
`DEV_SUPER_ADMIN` operations are:

- `POST /api/v1/dev/provider-faults` and `DELETE /api/v1/dev/provider-faults`
- `POST /api/v1/dev/messages/{id}/deliver` or `/fail`
- `POST /api/v1/dev/outbox/run`
- `POST /api/v1/dev/time/advance`
- `GET /api/v1/dev/seed-manifest` and `POST /api/v1/dev/reset`

Every mutation requires a new UUID `Idempotency-Key`, an authenticated backend
session, and `system.dev.simulate`. Inspect attempts in Notifications/Integrations
and confirm the same correlation ID in the SPA error/support reference, backend JSON
logs, and provider request journal. Local provider health is available at
`http://127.0.0.1:18090/health` (payment), `:18091/health` (CAPTCHA), and Mailpit at
`http://127.0.0.1:8025`.

Reset is destructive to local seeded application data. Read the seed manifest first,
finish or discard active drafts, then invoke reset once through the Settings panel.
Never repeat it after a lost response with a different idempotency key; inspect the
original operation and audit trail first.

## OpenAPI regeneration

Regenerate only from a clean, verified backend contract:

```powershell
node scripts/contracts/export-ikal-openapi.mjs
Set-Location IkalMgmtSPA
pnpm api:generate
pnpm api:verify
pnpm api:breaking
pnpm api:compatibility
```

Review the YAML, metadata hash, generated client, permission catalogue, and scope
catalogue together. Generated files must not be hand-edited.

## Quality and evidence

`pnpm check` enforces formatting, lint, types, architectural boundaries, i18n, unit
tests, production build, route chunk budgets, OpenAPI compatibility, permissions, and
scopes. `pnpm test:coverage` enforces branch coverage. The integrated suite requires
the entire local stack and records service/correlation and performance evidence:

```powershell
Set-Location IkalMgmtSPA
pnpm test:e2e:real
```

Synthetic Vite tests are isolated evidence and never count as real-backend completion.
After the real suite passes, create the acceptance snapshot:

```powershell
pnpm acceptance:verify
pnpm acceptance:snapshot
```

The exact acceptance conditions are documented in
[Management SPA operational acceptance](../quality/MANAGEMENT_OPERATIONAL_ACCEPTANCE.md).

## Common recovery

- `401`/revoked session: let single-flight recovery finish once; if it fails, log in
  again. Private caches are cleared automatically.
- Keycloak unavailable: inspect `docker compose ... logs keycloak`; verify the issuer
  string exactly and restart only that local container.
- Provider or outbox failure: clear the injected fault, run the outbox once, then
  inspect the attempt detail. Reusing an idempotency key must not duplicate effects.
- PostgreSQL/Redis/MinIO/ClamAV unhealthy: inspect `docker compose ... ps` and the
  named service logs before restarting the individual service.
- Stale generated API: rerun the OpenAPI sequence above; do not patch generated types.
- Port conflict: stop the process occupying 6002, 8080, 18080, 18090, or 18091; do
  not silently change the canonical issuer port.

To stop while preserving data:

```powershell
docker compose -f backend/docker-compose.dev-ephemeral.yml down --remove-orphans
```

Adding `--volumes` deletes the isolated local database/object data. Use it only when
an intentional clean rebuild is required and after confirming the compose file above.
