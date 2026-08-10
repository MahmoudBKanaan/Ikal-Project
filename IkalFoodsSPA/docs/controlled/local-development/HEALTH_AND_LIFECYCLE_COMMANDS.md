# Local Health and Infrastructure Lifecycle Commands

- Record ID: INFRA-003
- Status: Configured and workstation-verified
- Actions: D-013 through D-016
- Recorded date: 2026-08-01
- Scope: Fake/resettable local development only

## Health contract

| Capability | Infrastructure check | Backend health contributor | Applicability |
|---|---|---|---|
| PostgreSQL | `pg_isready` in Compose | Spring Boot `db` | Required |
| Redis cache/rate limits | `redis-cli ping` in Compose | Spring Boot `redis` | Required for retained writes |
| MinIO object storage | `mc ready local` in Compose | `devObjectStorage`, including private-bucket existence | Required for CV upload |
| Deterministic scanner | In-process; no container | `devScanner`, including configured default outcome | Required for CV acceptance |
| Queue/broker | None | None | Not Applicable under `LD-024` |
| Mail sink/provider | None | None | Not Applicable under `LD-023` |

The aggregate application endpoint is `GET /actuator/health`. Health details remain subject to the existing authorization policy. A missing/unreachable MinIO bucket reports the storage contributor DOWN; the scanner contributor exists only when the profile-guarded adapter is enabled.

## One-command lifecycle

Run from `backend`:

```powershell
# Start required long-running services, wait for health, then initialize the private bucket.
.\scripts\dev\Start-PublicSpaDevInfrastructure.ps1

# Stop containers and network while retaining all named volumes.
.\scripts\dev\Stop-PublicSpaDevInfrastructure.ps1

# Destructively remove and recreate all fake development volumes.
.\scripts\dev\Reset-PublicSpaDevInfrastructure.ps1 -ConfirmReset
```

### Y-006 — Full clean reset (DB + storage + Redis + seed)

From **Public SPA** (wraps backend baseline: stop Java → wipe volumes → Flyway → seed):

```powershell
Set-Location .\IkalFoodsSPA
npm run reset:local -- -ConfirmReset
npm run reset:local -- -ConfirmReset -StartBackend -Smoke
```

Equivalent core from `backend`:

```powershell
.\scripts\dev\Reset-PublicSpaDevBaseline.ps1 -ConfirmReset
```

Operator handbook (Y-006–Y-011): `OPERATOR_LOCAL_RUNBOOK.md`.

The destructive command refuses to run without `-ConfirmReset` and verifies that the resolved Compose project is exactly `ikal-ops-local` before invoking `down --volumes`. It was syntax- and guard-validated but was not executed during this action, so existing persistent fake data was not destroyed.

## Controlled failure injection (V-001–V-015)

Do not use full infrastructure stop when you only need a single dependency failure. Documented drills live in `LOCAL_FAILURE_INJECTION.md` and the helpers:

```powershell
# From backend — examples
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario StopBackend
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario StopDatabase
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario StopObjectStorage
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario ClearRateLimitKeys
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario RestoreInfrastructure
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario ShowHealth

# From IkalFoodsSPA — validation / rate-limit / cache-header probes
npm run failure:writes:local
npm run failure:writes:local -- -Scenario ValidationAll
npm run failure:writes:local -- -Scenario RateLimitContact
npm run failure:writes:local -- -Scenario ShowCacheHeaders

# End of drill: restore + smoke (no manual DB repair) — V-015
npm run failure:restore-smoke:local
npm run failure:restore-smoke:local -- -RestoreInfrastructure
```

Scanner, CAPTCHA, offline, locale isolation, unpublish revalidation, and diagnostics safety are also in that runbook.

## Verification

- Start and stop scripts passed PowerShell syntax validation.
- Stop was executed and preserved the exact three named volumes: `postgres_data`, `redis_data`, and `object_storage_data` under project `ikal-ops-local`.
- Start was executed after stop; PostgreSQL, Redis, and MinIO returned healthy, and private bucket initialization exited successfully.
- Backend production sources compiled for Java 21.
- Standalone live checks returned UP for the MinIO bucket health contributor and deterministic scanner health contributor.
