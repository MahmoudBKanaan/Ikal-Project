# Local start order (Y-003) and daily workflow (Y-004)

- Record IDs: OPS-Y-003, OPS-Y-004
- Status: Documented
- Scope: Fake/resettable local development only

## Y-003 — Exact start order

Services **must** be brought up in this sequence. Do not start the Public SPA expecting APIs before the backend is ready (pages may load chrome but public content and writes will fail).

```text
1. Docker Desktop running
2. Infrastructure (Postgres → Redis → MinIO + bucket init)
3. Backend Spring Boot (dev profile) until readiness UP
4. Public SPA Vite
5. IFM / Management SPA   ← optional; only when publishing or inspecting queues
```

### Why this order

| Step | Depends on | If skipped |
|---|---|---|
| 1. Docker | Host | Compose fails |
| 2. Infra | Docker | Backend readiness **503** / storage grants fail |
| 3. Backend | Infra + `.env.dev` | SPA proxy `ECONNREFUSED`; no public APIs |
| 4. Public SPA | Backend preferred | UI alone cannot complete local operational gate |
| 5. IFM | Backend | Login/publish fail; **not** required for anonymous browsing of already-seeded content |

### Command sequence (explicit)

```powershell
# --- Terminal A: infrastructure (exits when healthy) ---
Set-Location ${IKAL_WORKSPACE}\backend
.\scripts\dev\Start-PublicSpaDevInfrastructure.ps1

# --- Terminal B: backend (stays open / blocks) ---
Set-Location ${IKAL_WORKSPACE}\backend
.\scripts\dev\Start-PublicSpaDevBackend.ps1
# Wait for: http://127.0.0.1:8080/actuator/health/readiness → UP

# --- Terminal C: Public SPA ---
Set-Location ${IKAL_WORKSPACE}\IkalFoodsSPA
npm run dev
# Open http://127.0.0.1:6001/

# --- Terminal D: IFM (optional) ---
Set-Location ${IKAL_WORKSPACE}\IkalMgmtSPA
pnpm install --frozen-lockfile   # first time
pnpm dev:local
# Open http://127.0.0.1:6002/
```

### Stop order (non-destructive)

1. Stop Public SPA (Ctrl+C) and IFM if running  
2. Stop backend (Ctrl+C on Spring process)  
3. Optionally keep infra running, or:

```powershell
Set-Location ${IKAL_WORKSPACE}\backend
.\scripts\dev\Stop-PublicSpaDevInfrastructure.ps1   # volumes preserved
```

### Ports (do not reorder by changing ports ad hoc)

| Order | Service | Port |
|---:|---|---:|
| 2 | PostgreSQL | 5433 |
| 2 | Redis | 6380 |
| 2 | MinIO API / console | 10000 / 10001 |
| 3 | Backend | 8080 |
| 4 | Public SPA | 6001 |
| 5 | IFM | 6002 |

Coordinated alternatives: `PORT_REGISTER.md`.

---

## Y-004 — Daily one-command / minimal start

After first-time setup (`LOCAL_SETUP_GUIDE.md`), use:

```powershell
Set-Location ${IKAL_WORKSPACE}\IkalFoodsSPA
npm run start:local
```

### What `start:local` does

Script: `scripts/dev/Start-PublicSpaDevDay.ps1`

1. Ensures `backend/.env.dev` and `IkalFoodsSPA/.env.local` exist (copies from examples if missing)  
2. Starts infrastructure if not already healthy  
3. Starts backend in a **new** process if readiness is not UP  
4. Waits for readiness  
5. Optionally starts Public SPA in a new window (`-StartSpa`)  
6. Optionally starts IFM (`-StartIfm`)  
7. Prints a short health summary  

```powershell
# Infra + backend only (you run npm run dev yourself)
npm run start:local

# Also open Public SPA window
npm run start:local -- -StartSpa

# Full content-editing day
npm run start:local -- -StartSpa -StartIfm

# Skip health probe at end
npm run start:local -- -SkipHealth
```

### Minimal manual daily path (if you prefer separate terminals)

```powershell
# Already have infra up from yesterday?
npm run health:local
# If infra DOWN → Start-PublicSpaDevInfrastructure.ps1
# If backend DOWN → Start-PublicSpaDevBackend.ps1
# Then:
npm run dev
```

### Not for daily start

| Command | When |
|---|---|
| `npm run reset:local -- -ConfirmReset` | Dirty data / corrupt volumes (Y-006) — **destructive** |
| `npm run suite:full:local` | Full automated suite (X-019) |

---

## Verify after start (Y-005)

```powershell
npm run health:local
```

Expect **UP** (or PASS) for Postgres, Redis, MinIO, backend readiness, and optionally Public SPA HTTP 200.

---

## Related

- First clone: `LOCAL_SETUP_GUIDE.md` (Y-001)  
- Env classes: `ENVIRONMENT_VARIABLES.md` (Y-002)  
- Reset / failures: `OPERATOR_LOCAL_RUNBOOK.md` (Y-006–Y-011)  
