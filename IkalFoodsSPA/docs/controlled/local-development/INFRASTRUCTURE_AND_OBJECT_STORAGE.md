# Persistent Local Infrastructure and Object Storage

- Record ID: INFRA-001
- Status: Configured and workstation-verified
- Actions: D-001 through D-007
- Recorded date: 2026-08-01
- Scope: Fake/resettable local development only

## Compose authority

Use `${IKAL_WORKSPACE}/backend/docker-compose.yml` with `backend/.env.dev`. It provides:

- PostgreSQL 16 with persistent `postgres_data` volume and health check.
- Redis 7 with persistent `redis_data` volume and health check.
- Conditional MinIO object storage with persistent `object_storage_data` volume and health check.
- One-shot bucket initializer ordered after MinIO becomes healthy.

## Start order

```powershell
Set-Location .\backend
.\scripts\dev\Start-PublicSpaDevInfrastructure.ps1
.\scripts\dev\Start-PublicSpaDevBackend.ps1
```

The infrastructure script health-gates long-running services and then runs the private-bucket initializer. The backend is intentionally run outside Compose and starts only after that command succeeds.

## Persistent development data and clean reset

Normal `docker compose down` preserves volumes. The explicit destructive reset requires confirmation:

```powershell
Set-Location .\backend
.\scripts\dev\Reset-PublicSpaDevInfrastructure.ps1 -ConfirmReset
```

The reset removes only this Compose project's fake local volumes, recreates services, waits for health, and recreates the private development bucket. Never point `.env.dev` at production resources.

## Redis applicability

Redis is included because the backend dev profile uses Redis-backed public-form and file-upload rate limiting. It is not included speculatively.

## CV object storage

When `OBJECT_STORAGE_ENABLED=true` and `OBJECT_STORAGE_DIRECT_UPLOAD_ENABLED=true`, the dev/local profile registers a MinIO adapter for private PUT/GET presigning and HEAD metadata verification. The bucket initializer:

1. Creates `${OBJECT_STORAGE_BUCKET}` idempotently.
2. Sets anonymous access to none.
3. Leaves the bucket private; MinIO API CORS is configured on the server only for the local SPA origins.

The bucket remains private; browser upload authority comes only from short-lived signed URLs.

## CORS

`OBJECT_STORAGE_CORS_ALLOWED_ORIGINS` feeds MinIO's `MINIO_API_CORS_ALLOW_ORIGIN` setting and defaults only to `http://localhost:6001` and `http://127.0.0.1:6001`. This is active only with the `object-storage` profile because browser direct upload requires it. Verify preflight from `http://localhost:6001` to a signed-upload-style object path after starting the current local stack.

## Workstation verification

On 2026-08-01, Compose validation succeeded; PostgreSQL, Redis, and MinIO reached healthy state; the initializer exited 0 after idempotently creating `ikal-dev` and setting it private; ports 5433 and 6380 accepted TCP connections; and the MinIO CORS preflight succeeded. The previous named ephemeral PostgreSQL/Redis stack was removed, discarding only its temporary fake development data, so the persistent Compose project is now authoritative.

Storage signing and metadata prerequisites are closed. Deterministic local scan outcomes are governed separately by `INFRA-002`.
