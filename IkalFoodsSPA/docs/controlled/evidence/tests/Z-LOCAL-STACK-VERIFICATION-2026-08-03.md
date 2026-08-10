# Local stack verification evidence (Z-001–Z-006)

- Record ID: EVIDENCE-Z-001
- Date: 2026-08-03
- Scope: Fake/resettable local development only
- Operator: automated verification session on workstation
- Workspace: `${IKAL_WORKSPACE}` monorepo (`backend`, `IkalFoodsSPA`)

## Summary

| Ticket | Gate | Result |
|---|---|---|
| **Z-001** | Clean local reset without manual DB edits | **PASS** |
| **Z-002** | Required infrastructure healthy | **PASS** |
| **Z-003** | Backend dev profile starts and readiness UP | **PASS** |
| **Z-004** | Migrations + development seed complete | **PASS** |
| **Z-005** | Generated TypeScript client matches running OpenAPI | **PASS** |
| **Z-006** | Public SPA starts with documented `npm run dev` | **PASS** |

Overall: **PASS** (all six gates).

---

## Z-001 — Clean local reset

**Command:**

```powershell
Set-Location .\IkalFoodsSPA
npm run reset:local -- -ConfirmReset
```

**Observed:**

1. Compose project `ikal-ops-local` containers and volumes removed (`postgres_data`, `redis_data`, `object_storage_data`).
2. Network `ikal-local` recreated; postgres / redis / object-storage started and became **Healthy**.
3. Private bucket init: `ikal-dev` created, access **private**.
4. Flyway migrate (CLI): **147 migrations** applied to empty schema → version **v147** (`BUILD SUCCESS`).
5. Seed scripts applied successfully:
   - `seed-dev-dataset.sql` (COMMIT + dataset row counts)
   - `seed-dev-complete-dataset.sql` (COMMIT; “IFM development dataset is ready”)
6. **No manual SQL** or hand-edits to `flyway_schema_history`.

**Exit code:** 0  
**Script output end:** `PASS: database, object storage, Redis (rate limits), and seed data reset.`

---

## Z-002 — Infrastructure services healthy

**Evidence (Docker):**

| Container | Status |
|---|---|
| `ikal-ops-postgres` | Up (healthy) |
| `ikal-ops-redis` | Up (healthy) |
| `ikal-ops-object-storage` | Up (healthy) |

**Ports accepting TCP:** 5433 (Postgres), 6380 (Redis), 9000 (MinIO).

**Health command (after full stack):**

```text
npm run health:local
→ HEALTH: OK (required services UP; IFM optional)
```

---

## Z-003 — Backend dev profile ready

**Command:**

```powershell
Set-Location .\backend
.\scripts\dev\Start-PublicSpaDevBackend.ps1
```

**Log evidence (structured console):**

- `"The following 1 profile is active: \"dev\""`
- Flyway on boot: `Current version of schema "public": 147` / `No migration necessary`
- `"Tomcat started on port 8080"`
- `"Started IkalOpsApplication in 17.914 seconds"`

**Actuator:**

| Endpoint | Result |
|---|---|
| `GET /actuator/health/readiness` | HTTP **200**, `{"status":"UP"}` |
| `GET /actuator/health` | HTTP **200** |

---

## Z-004 — Migrations and seed data

| Check | Result |
|---|---|
| Flyway applied during reset | **147** successful migrations → **v147** |
| Second start re-apply | None required (`Schema is up to date`) |
| Seed row samples (post-reset) | `brands=7`, `job_posts=7`, `app_users=7` |
| Public brands API | `data` count **6** active brands returned |
| Public home page | `success=true`, `slug=home` |

Seed applied only via `Seed-DevDataset.ps1` fixtures chained from baseline reset — no manual INSERT scripts.

---

## Z-005 — Generated TypeScript client vs running OpenAPI

| Check | Result |
|---|---|
| `npm run api:check-generated` | **PASS** generated client is current (16 files) |
| `npm run typecheck:generated` | **PASS** (exit 0) |
| Live OpenAPI SHA-256 | `1373efc166411c4407dabb08eff3611997054cc06f7c013573e02458b940a2fa` |
| Snapshot SHA-256 | same |
| Manifest `sha256` | same |
| Live == snapshot | **True** |
| `npm run contract:smoke:local` | **PASS** AR+EN public GETs (home, brands, menus, jobs, legal) |

Source: `GET http://127.0.0.1:8080/api-docs/ikal-public-api-v1` vs `contracts/openapi/ikal-public-api-v1.json`.

---

## Z-006 — Public SPA documented start

**Command (documented):**

```powershell
Set-Location .\IkalFoodsSPA
npm run dev
```

**Observed:**

```text
VITE v8.2.0  ready in 599 ms
➜  Local:   http://127.0.0.1:5173/
```

| Check | Result |
|---|---|
| `GET http://127.0.0.1:5173/` | HTTP **200**, HTML includes app root |
| Vite proxy readiness | `GET /actuator/health/readiness` via 5173 → **200 UP** |
| Vite proxy public API | `GET /api/v1/public/pages/home` via 5173 → **200** success body |

---

## Collateral fix during verification

`Get-PublicSpaLocalHealth.ps1` treated `Invoke-WebRequest` body as a **byte array** on this PowerShell host, so actuator JSON was not matched as `"status":"UP"` despite HTTP 200. Fixed by UTF-8 decoding of byte content before pattern match. Re-run produced **HEALTH: OK**.

---

## Reproduce

```powershell
Set-Location .\IkalFoodsSPA
npm run reset:local -- -ConfirmReset
# Terminal B:
Set-Location ..\backend
.\scripts\dev\Start-PublicSpaDevBackend.ps1
# Terminal C:
Set-Location ..\IkalFoodsSPA
npm run dev
# Verify:
npm run health:local
npm run api:check-generated
npm run contract:smoke:local
```
