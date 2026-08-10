# Clean-clone local setup guide (Y-001)

- Record ID: OPS-Y-001
- Status: Documented
- Scope: Fake/resettable local development only — **Local Dev Operational**, not production
- Goal: From a clean clone → tools installed → first successful **anonymous Public SPA** page with live public APIs

Related: [ENVIRONMENT_VARIABLES.md](./ENVIRONMENT_VARIABLES.md) (Y-002), [LOCAL_START_ORDER.md](./LOCAL_START_ORDER.md) (Y-003), [OPERATOR_LOCAL_RUNBOOK.md](./OPERATOR_LOCAL_RUNBOOK.md) (Y-006–Y-011), [LOCAL_LOG_LOCATIONS.md](./LOCAL_LOG_LOCATIONS.md) (Y-012), [TROUBLESHOOTING_DECISION_TREE.md](./TROUBLESHOOTING_DECISION_TREE.md) (Y-014), [PEER_WALKTHROUGH_GAPS.md](./PEER_WALKTHROUGH_GAPS.md) (Y-015).

---

## 0. What you will run

| Component | Path | Required for first page? |
|---|---|---|
| Docker (Postgres, Redis, MinIO) | `backend/` Compose | **Yes** |
| Spring Boot backend (`dev`) | `backend/` | **Yes** |
| Public SPA (Vite) | `IkalFoodsSPA/` | **Yes** |
| Management SPA / IFM | `IkalMgmtSPA/` | **No** (only for publish/edit content) |

Ports (defaults): Postgres **5433**, Redis **6380**, MinIO API **10000**, MinIO console **10001**, Backend **8080**, Public SPA **6001**, IFM **6002**.  
See `PORT_REGISTER.md`.

---

## 1. Install tools

| Tool | Version / note | Check |
|---|---|---|
| Git | Any recent | `git --version` |
| **JDK 21** | Temurin 21 recommended | `java -version` → 21.x |
| Docker Desktop | Running Linux containers | `docker version` |
| **Node.js** | **≥ 22.12.0** (Public SPA `engines`) | `node -v` |
| npm | Bundled with Node | `npm -v` |
| pnpm | **11.x** (IFM only) | `pnpm -v` (optional until IFM needed) |
| PowerShell | 5.1+ or 7+ | Windows host assumed for scripts |

Optional monorepo helpers (from workspace root `${IKAL_WORKSPACE}`):

```powershell
.\scripts\report-local-versions.ps1
.\scripts\preflight-local.ps1
```

---

## 2. Clone and locate the workspace

```powershell
git clone https://github.com/MahmoudBKanaan/Ikal-Project.git
Set-Location .\Ikal-Project   # ${IKAL_WORKSPACE}
```

Expected siblings:

```text
${IKAL_WORKSPACE}/
  backend/
  IkalFoodsSPA/
  IkalMgmtSPA/
```

Portable path rules: `WORKSPACE_STRUCTURE.md`.

---

## 3. Create ignored environment files

**Never commit** `.env.dev`, `.env.local`, or real secrets.

```powershell
# From ${IKAL_WORKSPACE}
Copy-Item .\backend\.env.dev.example .\backend\.env.dev
Copy-Item .\IkalFoodsSPA\.env.example .\IkalFoodsSPA\.env.local
```

| File | Audience | Secrets? |
|---|---|---|
| `backend/.env.dev` | Host-run backend + Compose | **Development-only** fake credentials (not production) |
| `IkalFoodsSPA/.env.local` | Vite browser bundle | **Public only** — no passwords, tokens, or private keys |

Full inventory and classification: **ENVIRONMENT_VARIABLES.md (Y-002)**.

IFM (later): use `IkalMgmtSPA/.env.example` / `dev:local` — credentials stay out of Public SPA files.

---

## 4. Install Public SPA dependencies

```powershell
Set-Location .\IkalFoodsSPA
npm install
# Optional lock-strict: npm ci   (when package-lock.json is authoritative)
```

Public SPA uses **npm** (see `package-lock.json` / `package.json`). Do not use pnpm for this package unless a controlled decision changes the pin.

---

## 5. Start infrastructure (order step 1)

```powershell
Set-Location ..\backend
.\scripts\dev\Start-PublicSpaDevInfrastructure.ps1
```

This starts **postgres**, **redis**, **object-storage** (MinIO) with profile `object-storage`, waits for health, and initializes private bucket `ikal-dev`.

**Database schema and seed (first-time clarity):**

| Path | What happens |
|---|---|
| **A — Recommended first clone** | After infra: start backend → **Flyway migrates** on boot. Then run seed (if lists are empty): `backend\scripts\dev\Seed-DevDataset.ps1` |
| **B — Nuclear clean baseline** | `IkalFoodsSPA`: `npm run reset:local -- -ConfirmReset` (wipes volumes, migrates, seeds). Then start backend again if not using `-StartBackend`. |

```powershell
# Path A after infra is healthy:
Set-Location ${IKAL_WORKSPACE}\backend
.\scripts\dev\Start-PublicSpaDevBackend.ps1
# New terminal once readiness is UP and if public lists are empty:
.\scripts\dev\Seed-DevDataset.ps1

# Path B (destructive fake data only):
Set-Location ${IKAL_WORKSPACE}\IkalFoodsSPA
npm run reset:local -- -ConfirmReset -StartBackend -Smoke
```

---

## 6. Start backend (order step 2)

Leave a dedicated terminal open (blocks on Spring Boot):

```powershell
Set-Location .\backend
.\scripts\dev\Start-PublicSpaDevBackend.ps1
```

Wait until readiness is UP:

```powershell
Invoke-WebRequest http://127.0.0.1:8080/actuator/health/readiness -UseBasicParsing
# Expect HTTP 200 and "status":"UP"
```

Optional smoke (public GETs):

```powershell
.\scripts\dev\Smoke-PublicSpaBackend.ps1
```

---

## 7. Start Public SPA (order step 3)

New terminal:

```powershell
Set-Location .\IkalFoodsSPA
npm run dev
```

Vite binds **127.0.0.1:6001** (`strictPort`).  
Browser: **http://127.0.0.1:6001/**  

`VITE_API_BASE_URL=/` → same-origin; Vite proxies `/api/**` and `/actuator/**` to the backend (default `http://127.0.0.1:8080`). Paths stay `/api/v1/public/**`.

---

## 8. First successful SPA page (acceptance)

1. Open http://127.0.0.1:6001/
2. Expect:
   - `html[lang="ar"]` and `dir="rtl"` (default locale)
   - Public shell (header + bottom nav)
   - A primary heading / home content (or a recoverable error panel if content unpublished — not a blank white crash)
3. DevTools → Network: requests to `/api/v1/public/...` via the SPA origin (not management APIs)
4. Optional language switch → English LTR

```powershell
# One-command health for all local services (Y-005)
npm run health:local
```

---

## 9. IFM only when needed (order step 4 — optional)

Start IFM **after** backend is up, only to publish content or inspect queues:

```powershell
Set-Location .\IkalMgmtSPA
pnpm install --frozen-lockfile
pnpm dev:local
# http://127.0.0.1:6002 — local-cookie auth; admin@ikal.test (seeded LOCAL_PASSWORD identity)
# Never copy IFM credentials into IkalFoodsSPA env files
```

Publish procedures: `IFM_PUBLIC_SPA_PUBLISH_OPERATIONS.md`.

---

## 10. Daily return (Y-004)

After the first successful setup, use the daily start workflow instead of re-cloning:

```powershell
Set-Location .\IkalFoodsSPA
npm run start:local
# or with SPA auto-start in a new window:
npm run start:local -- -StartSpa
```

Details: **LOCAL_START_ORDER.md** and `scripts/dev/Start-PublicSpaDevDay.ps1`.

---

## 11. Clean reset (Y-006)

When seed data is dirty or volumes are corrupt:

```powershell
npm run reset:local -- -ConfirmReset -StartBackend -Smoke
npm run dev
```

---

## Failure during first setup

Use the decision tree: **`TROUBLESHOOTING_DECISION_TREE.md` (Y-014)**.  
Logs: **`LOCAL_LOG_LOCATIONS.md` (Y-012)**.

| Stage | Symptom | Where to look |
|---|---|---|
| Tools | Wrong Java/Node | §1; `BUILD_REQUIREMENTS.md` |
| Env | Missing `.env.dev` | §3; `ENVIRONMENT_VARIABLES.md` |
| Docker | Compose not healthy | `INFRASTRUCTURE_AND_OBJECT_STORAGE.md` · `docker logs` |
| Backend | Readiness 503 | Postgres/Redis down; Spring terminal; `HEALTH_AND_LIFECYCLE_COMMANDS.md` |
| SPA | Proxy ECONNREFUSED | Backend not on 8080; Vite terminal; Tree B |
| Empty brands/jobs | Seed/publish missing | Seed-DevDataset or IFM; Tree C |
| CORS | Direct-origin only issues | Prefer proxy mode; `OPERATOR_LOCAL_RUNBOOK.md` §6 |

---

## Out of scope for this guide

- Production domains, WAF, real CAPTCHA providers, production DB/PII
- Customer login, applicant portal, management APIs from the Public SPA
- Mobile app / Lugma
