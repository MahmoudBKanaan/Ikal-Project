# Clean Backend Start, Flyway, Restart, and Readiness

- Record ID: BACKEND-RUN-001
- Status: Passed
- Actions: E-001 through E-005
- Verified date: 2026-08-02
- Scope: Fake/resettable dev data only

## Exact commands

### Y-006 one-command (recommended from Public SPA)

```powershell
Set-Location .\IkalFoodsSPA
npm run reset:local -- -ConfirmReset
# Optional: -StartBackend -Smoke
```

This stops the host backend, wipes Compose volumes (DB/Redis/MinIO), migrates, and seeds fixtures via `backend\scripts\dev\Reset-PublicSpaDevBaseline.ps1`.

### Step-by-step from `backend`

Destroy and recreate the controlled fake-data baseline:

```powershell
.\scripts\dev\Reset-PublicSpaDevInfrastructure.ps1 -ConfirmReset
# Full baseline (infra + Flyway + seed):
.\scripts\dev\Reset-PublicSpaDevBaseline.ps1 -ConfirmReset
```

Start the backend with the dev profile and ignored `.env.dev` values:

```powershell
.\scripts\dev\Start-PublicSpaDevBackend.ps1
```

The backend script loads `.env.dev` without printing values, forces `SPRING_PROFILES_ACTIVE=dev`, and invokes the repository Maven Wrapper with `spring-boot:run`.

## Verification result

1. The confirmed reset removed and recreated only the three `ikal-ops-local` named volumes and started healthy PostgreSQL, Redis, and MinIO services.
2. The first backend start logged the active `dev` profile and Flyway reported: `Successfully applied 146 migrations`, reaching version 146.
3. `flyway_schema_history` contained 146 rows, maximum installed rank 146, and zero unsuccessful rows.
4. The controlled history fingerprint was `ddaa0f5ca26f942f1816b44eb3b70435`.
5. After stopping the first Java process and starting the backend again, the row count, rank, failure count, and fingerprint were unchanged: `146|146|0|ddaa0f5ca26f942f1816b44eb3b70435`.
6. The aggregate health endpoint returned HTTP 200 when dependencies were available, HTTP 503 after PostgreSQL was deliberately stopped, and HTTP 200 after PostgreSQL became available again.

This proves the clean database migrates without manual edits, a second start does not reapply or corrupt migration history, and readiness is not reported while the mandatory database is unavailable.

## Related: deliberate readiness failure drill

To reproduce the PostgreSQL-down **503** observation without a full reset, use **V-002** in `LOCAL_FAILURE_INJECTION.md` (`Inject-PublicSpaDevFailure.ps1 -Scenario StopDatabase`).
