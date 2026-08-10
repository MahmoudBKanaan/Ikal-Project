# Public SPA local operator runbook (Y-006–Y-011)

- Record ID: OPS-Y-006
- Status: Documented
- Scope: Fake/resettable local development only
- Audience: Frontend, backend, and QA operating the Public SPA against the real local stack
- Authority: Existing controlled runbooks (INFRA-*, BACKEND-RUN-001, IFM-PUB-001, INFRA-004)

**First-time / daily start (Y-001–Y-005):**  
`LOCAL_SETUP_GUIDE.md` · `ENVIRONMENT_VARIABLES.md` · `LOCAL_START_ORDER.md` · `npm run start:local` · `npm run health:local`

**Logs · safe diagnostics · troubleshooting · peer gaps (Y-012–Y-016):**  
`LOCAL_LOG_LOCATIONS.md` · `TROUBLESHOOTING_DECISION_TREE.md` · `PEER_WALKTHROUGH_GAPS.md` · `src/shared/debug/safe-debug-log.ts`

This handbook covers **reset, contracts, publish, writes, failures, and troubleshooting**. Deep procedures remain in the linked records; this page indexes **exact commands** for Y-006–Y-011.

| Ticket | Topic | Primary command / section |
|---|---|---|
| **Y-001–Y-005** | Clean clone, env inventory, start order, daily start, health | `LOCAL_SETUP_GUIDE.md`, `npm run start:local`, `npm run health:local` |
| **Y-006** | One-command clean reset | [§1 Clean reset](#1-y-006--one-command-clean-reset) |
| **Y-007** | OpenAPI + TypeScript client | [§2 OpenAPI regeneration](#2-y-007--regenerate-openapi-and-the-typescript-client) |
| **Y-008** | Seed / publish content | [§3 Seed and publish](#3-y-008--seed-or-publish-content-ifm-or-fixtures) |
| **Y-009** | Contact + Job Application (CAPTCHA, files, scanner) | [§4 Contact and application](#4-y-009--contact-and-job-application-dev-captcha--local-filescanner) |
| **Y-010** | Failure scenarios | [§5 Failure triggers](#5-y-010--trigger-each-important-failure-scenario) |
| **Y-011** | Common problems | [§6 Troubleshooting](#6-y-011--common-problems-cors-proxy-migration-storage-signed-url-scanner-locale-ports) |

---

## Prerequisites (healthy baseline)

| Process | Port | Start |
|---|---:|---|
| PostgreSQL / Redis / MinIO | 5433 / 6380 / 10000 | `backend\scripts\dev\Start-PublicSpaDevInfrastructure.ps1` |
| Backend (Spring `dev`) | 8080 | `backend\scripts\dev\Start-PublicSpaDevBackend.ps1` |
| Public SPA (Vite) | 6001 | `IkalFoodsSPA`: `npm run dev` |
| IFM / Management SPA (optional) | 6002 | Only for publish / queue inspection |

```powershell
# Quick readiness
Invoke-WebRequest http://127.0.0.1:8080/actuator/health/readiness -UseBasicParsing
Invoke-WebRequest http://127.0.0.1:6001/ -UseBasicParsing
```

Ports and alternatives: `PORT_REGISTER.md`. Connectivity / proxy: `SPA_BACKEND_CONNECTIVITY.md`.

---

## 1. Y-006 — One-command clean reset

Resets **database**, **object storage** (MinIO volumes + private bucket re-init), **Redis** (rate-limit / ephemeral keys), and **seeded fixtures**. Deterministic **scanner** state is clean on the next backend process (in-process `DEV_SCANNER` adapter).

### From Public SPA (preferred)

```powershell
Set-Location .\IkalFoodsSPA

# Destructive — requires explicit confirmation
npm run reset:local -- -ConfirmReset

# Reset + start backend + smoke
npm run reset:local -- -ConfirmReset -StartBackend -Smoke
```

### From backend (equivalent core)

```powershell
Set-Location .\backend
.\scripts\dev\Reset-PublicSpaDevBaseline.ps1 -ConfirmReset
.\scripts\dev\Start-PublicSpaDevBackend.ps1
# optional:
.\scripts\dev\Smoke-PublicSpaBackend.ps1
```

### What the reset does (in order)

1. Stop host-run Java backend on `SERVER_PORT` (refuses non-java owners).
2. `docker compose … down --volumes` for project **`ikal-ops-local`** only (postgres + redis + object storage).
3. Start infrastructure, health-gate, initialize private bucket `ikal-dev`.
4. `mvnw flyway:migrate`.
5. Apply `seed-dev-dataset.sql` + `seed-dev-complete-dataset.sql`.

### What it does **not** do

- Does not touch production or non-`ikal-ops-local` Compose projects.
- Does not wipe the Public SPA `node_modules` or Vite cache.
- Does not restart the Public SPA process (restart `npm run dev` yourself if needed).

Related: `BACKEND_CLEAN_START_RUNBOOK.md`, `INFRASTRUCTURE_AND_OBJECT_STORAGE.md`, `HEALTH_AND_LIFECYCLE_COMMANDS.md`.

---

## 2. Y-007 — Regenerate OpenAPI and the TypeScript client

**Rule:** Never hand-edit `contracts/openapi/ikal-public-api-v1.json` or anything under `src/shared/api/generated/`.

### Capture from running backend + regenerate client (full path)

Backend must serve the public group at `/api-docs/ikal-public-api-v1`.

```powershell
Set-Location .\IkalFoodsSPA
# Alias: npm run contract:capture
npm run api:generate:local
```

This runs `scripts/contracts/Generate-PublicApiClient.ps1`, which:

1. Downloads `http://127.0.0.1:8080/api-docs/ikal-public-api-v1` (override with `-BackendOrigin`).
2. **Fails** if any path is outside `/api/v1/public/**`.
3. Writes snapshot + `manifest.json` (SHA-256, backend commit, capture time).
4. Runs `npm run api:generate` (`openapi-ts` via `openapi-ts.config.ts`).
5. Runs `typecheck:generated` and `typecheck:fixtures`.

### Regenerate client from the **checked-in** snapshot (no backend)

```powershell
npm run api:generate
npm run typecheck:generated
npm run typecheck:fixtures
```

### Prove the checked-in client is current

```powershell
npm run api:check-generated
# Full gate used by build:
npm run build
# Live bilingual GET smoke (backend up):
npm run contract:smoke:local
npm run contract:ready:local
```

Details: `contracts/openapi/README.md`, `ROUTE_OPERATION_MAP.md`.

---

## 3. Y-008 — Seed or publish content (IFM or fixtures)

### Path A — SQL fixtures (no IFM)

Applied automatically by **Y-006** / `Reset-PublicSpaDevBaseline.ps1`. To re-seed only while infra is already up:

```powershell
Set-Location .\backend
.\scripts\dev\Seed-DevDataset.ps1
# Requires container ikal-ops-postgres running; applies:
#   scripts/dev/seed-dev-dataset.sql
#   scripts/dev/seed-dev-complete-dataset.sql
```

Then restart or soft-reload the backend if projections are cached in memory (usually not required for DB-backed public reads).

### Path B — IFM / Management SPA publish (U-001–U-013)

Use IFM **only** when you need to create, edit, publish, or inspect queues. Daily Public SPA route work does not require IFM.

```powershell
# Terminal — IFM (port 6002)
Set-Location .\IkalMgmtSPA
pnpm install --frozen-lockfile
pnpm dev:local
# Auth: VITE_AUTH_MODE=local-cookie; login admin@ikal.test (LOCAL_PASSWORD) — never put in Public SPA env
```

| Exercise | IFM area | Public confirmation |
|---|---|---|
| Home / pages / FAQ | Content editor | `npm run ifm:verify:public-reads:local` / `ifm:verify:legal-faq:local` |
| Brands activate/deactivate | Brands | `ifm:verify:public-reads:local -- -ExpectBrandCode CODE` |
| Jobs publish/close | Hiring posts | `ifm:verify:public-reads:local -- -ExpectJobId ID` |
| Legal notices | Legal documents | Privacy, Terms, applicant + contact notices |
| Draft isolation | Leave DRAFT marker | `ifm:verify:draft-isolation:local -- -DraftMarker "DRAFT-ONLY-U008"` |

Full sequence: `IFM_PUBLIC_SPA_PUBLISH_OPERATIONS.md`.

### Cache revalidation after publish

| Domain | Default stale | Operator action |
|---|---:|---|
| page / brand / job | ~30s | Wait ≥30s + navigate, or hard reload |
| legal | ~15s | Wait ≥15s or hard reload `/privacy`, `/terms` |

---

## 4. Y-009 — Contact and Job Application (dev CAPTCHA + local file/scanner)

### Shared local anti-abuse defaults

| Control | Dev default | Operator note |
|---|---|---|
| Public form CAPTCHA | **Off** (`PUBLIC_FORM_CAPTCHA_ENABLED=false`) | SPA shows **DEV CAPTCHA** banner; token omitted (`dev-not-required`) |
| Rate limits | Redis-backed | Clear with failure inject `ClearRateLimitKeys` or full Y-006 reset |
| Privacy notices | Must be **published** | Contact needs customer/privacy notice; apply needs `APPLICANT_PRIVACY_NOTICE` |

Never set production CAPTCHA site keys or claim production anti-abuse readiness from local mode.

### Contact (Public SPA)

1. Ensure backend readiness UP and `/contact` page + privacy notice published.
2. `npm run dev` → open `http://127.0.0.1:6001/contact`.
3. Fill **fake** PII only; acknowledge published privacy checkbox.
4. Submit → success panel (no reference number promised).
5. Confirm queue: IFM contact workflow or dev DB status `NEW` (U-010).

Automated / unit:

```powershell
npm run component -- --run src/features/contact-form/ContactForm
npm run unit -- --run src/features/contact-form
npm run e2e:scenarios   # includes contact when backend up
```

Acceptance: `docs/design-system/CONTACT_ACCEPTANCE.md`.

### Job Application + CV + scanner

1. Open a **published** job → `/careers/:jobId/apply` (focused shell, no public bottom nav).
2. Personal details → Details & CV → Review & consent.
3. CV upload path (real local adapters):
   - `POST /api/v1/public/job-applications/cv/upload-request` (grant)
   - Browser **PUT** to signed MinIO URL (`localhost:10000`)
   - `POST …/complete` with one-time token
   - Scan result from **completion receipt only** (no public poll API)

#### Deterministic scanner filenames (`DEV_SCANNER_DEFAULT_OUTCOME=AUTO`)

| Filename pattern | Scan | File state | SPA expectation |
|---|---|---|---|
| Ordinary (e.g. `resume.pdf`) | CLEAN | ACTIVE | Can submit |
| `pending-*` | PENDING | PENDING | Block submit; no poll |
| `rejected-*` / `infected-*` | INFECTED | REJECTED | Rejected UI; choose another file |
| `failure-*` / `failed-*` | FAILED | QUARANTINED | Scan failed UI |

#### Object storage prerequisites

- `OBJECT_STORAGE_ENABLED=true`, direct upload enabled
- MinIO healthy; private bucket `ikal-dev`
- Browser CORS for SPA origins on MinIO (`OBJECT_STORAGE_CORS_ALLOWED_ORIGINS`)

```powershell
# Infra + backend with object-storage profile (default Start scripts)
Set-Location .\backend
.\scripts\dev\Start-PublicSpaDevInfrastructure.ps1
.\scripts\dev\Start-PublicSpaDevBackend.ps1
```

Acceptance: `JOB_APPLICATION_ACCEPTANCE.md`, `CONDITIONAL_DEPENDENCIES.md` (scanner table).

### Force CAPTCHA provider failure (local)

```powershell
# Backend process env (then restart backend)
$env:PUBLIC_FORM_CAPTCHA_ENABLED = 'true'
# Without a real provider adapter, writes fail closed (~502) — V-005
# Restore:
$env:PUBLIC_FORM_CAPTCHA_ENABLED = 'false'
```

---

## 5. Y-010 — Trigger each important failure scenario

Authoritative deep runbook: **`LOCAL_FAILURE_INJECTION.md` (V-001–V-015)**. Quick index:

| ID | Failure | How to trigger |
|---|---|---|
| **V-001** | Backend stopped; SPA up | `Inject-PublicSpaDevFailure.ps1 -Scenario StopBackend` |
| **V-002** | PostgreSQL down | `-Scenario StopDatabase` → readiness **503** |
| **V-003** | MinIO down mid CV upload | `-Scenario StopObjectStorage` during PUT |
| **V-004** | Scanner pending/failed | Upload `pending-*.pdf` / `rejected-*.pdf` / `failure-*.pdf` |
| **V-005** | CAPTCHA provider unavailable | `PUBLIC_FORM_CAPTCHA_ENABLED=true` without adapter; restart backend |
| **V-006** | Rate limit **429** | `npm run failure:writes:local -- -Scenario RateLimitContact` (or hammer writes) |
| **V-007** | Validation **400** | `npm run failure:writes:local -- -Scenario ValidationAll` / ValidationContact |
| **V-008** | Transient **5xx** + draft keep | Stop backend after form fill; or inject backend 5xx; explicit retry only |
| **V-009** | Offline cached reads | DevTools offline after successful GETs; only published cache may show |
| **V-010** | Offline writes blocked | DevTools offline; Contact/CV/application must not POST |
| **V-011** | No duplicate write retry | Double-click submit; coalesce / lock; no auto-retry |
| **V-012** | Locale switch mid-flight | Switch AR↔EN during slow network; partitions cancel |
| **V-013** | Unpublish after cache | IFM unpublish/close; hard reload → generic unavailable |
| **V-014** | Safe diagnostics | Open local diagnostics panel; only op + request id + status |
| **V-015** | Restore smoke | `npm run failure:restore-smoke:local` (+ `-RestoreInfrastructure`) |

### Helper commands

```powershell
# Backend inject (from backend/)
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario ShowHealth
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario RestoreInfrastructure
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario ClearRateLimitKeys

# SPA write drills
Set-Location .\IkalFoodsSPA
npm run failure:writes:local
npm run failure:restore-smoke:local
```

After drills, prefer **V-015** or **Y-006** rather than manual SQL repair.

---

## 6. Y-011 — Common problems (CORS, proxy, migration, storage, signed URL, scanner, locale, ports)

### CORS

| Symptom | Likely cause | Fix |
|---|---|---|
| Browser blocks `fetch` to `:8080` | Direct origin mode without CORS allowlist | Prefer Vite proxy (`VITE_API_BASE_URL=/`); or set `CORS_ALLOWED_ORIGINS` to include both `http://localhost:6001` and `http://127.0.0.1:6001`, **restart backend** |
| Preflight fails for IFM `:6002` | Origin missing | Add IFM origin to backend CORS; restart |
| MinIO PUT blocked | Object storage CORS | `OBJECT_STORAGE_CORS_ALLOWED_ORIGINS` must list SPA origins; re-init MinIO / restart compose profile |

```powershell
npm run cors:verify:local
```

### Proxy (Vite → backend)

| Symptom | Likely cause | Fix |
|---|---|---|
| `/api/**` → ECONNREFUSED | Backend down | Start backend; check `:8080` |
| Wrong host | `DEV_BACKEND_ORIGIN` override | `$env:DEV_BACKEND_ORIGIN='http://127.0.0.1:8080'; npm run dev` |
| Paths rewritten / 404 shape | Custom proxy bug | Public paths must remain `/api/v1/public/**` unchanged (`SPA_BACKEND_CONNECTIVITY.md`) |

### Migrations (Flyway)

| Symptom | Likely cause | Fix |
|---|---|---|
| Backend fails on start | Dirty schema / failed migration | **Y-006** clean reset; do not hand-edit `flyway_schema_history` |
| Second start re-applies | Corrupt history | Reset baseline; see `BACKEND_CLEAN_START_RUNBOOK.md` |
| “Migration checksum mismatch” | Edited applied SQL | Reset local volumes only; never rewrite applied production migrations |

### Object storage / signed URLs

| Symptom | Likely cause | Fix |
|---|---|---|
| Grant OK, browser PUT fails | MinIO down / wrong endpoint | Start object-storage profile; `OBJECT_STORAGE_ENDPOINT=http://localhost:10000` |
| PUT 403 | Expired grant / clock skew / bad headers | Complete within signed TTL; do not rewrite signed URL |
| Complete fails metadata | Internal endpoint wrong for containerized backend | Host-run: internal=localhost; container: `object-storage:9000` (`.env.dev.container.example`) |
| Bucket missing | Init skipped | Re-run `Start-PublicSpaDevInfrastructure.ps1` or Y-006 |

### Scanner

| Symptom | Likely cause | Fix |
|---|---|---|
| Always pending | Filename prefix `pending-` or global outcome | Use ordinary name; check `DEV_SCANNER_DEFAULT_OUTCOME=AUTO` |
| Unexpected reject | `rejected-` / `infected-` prefix | Rename file |
| Health DOWN for scanner | Adapter disabled | `DEV_SCANNER_ENABLED=true` on dev profile |

### Locale / bilingual

| Symptom | Likely cause | Fix |
|---|---|---|
| AR/EN content mixed | Cache key missing locale | SPA uses locale in query keys; hard reload after switch |
| Wrong `dir` | Language switch not applied | Use in-page LanguageSwitch; expect `html[lang]` + `html[dir]` |
| Backend body wrong language | Missing `Accept-Language` | Public client sets header from active locale |

```powershell
npm run i18n:parity:local
npm run e2e:bilingual
```

### Port conflicts

| Port | Service | If busy |
|---:|---|---|
| 8080 | Backend | Stop other Java; or coordinated `SERVER_PORT` + SPA proxy/CORS |
| 6001 | Public SPA | Stop other Vite; config uses `strictPort` |
| 6002 | IFM | Stop other process; config uses `strictPort` |
| 5433 / 6380 / 10000 | Postgres / Redis / MinIO | Stop foreign containers; do not reuse production hosts |

**Rule:** A port occupied by the **intended** Ikal service is healthy. Alternatives must be changed **together** (Compose, `.env.dev`, CORS, SPA). See `PORT_REGISTER.md`.

```powershell
# Windows: who owns a port
Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue |
  Select-Object OwningProcess; Get-Process -Id <pid>
```

---

## Quick command cheat sheet

```powershell
# Y-006 reset
Set-Location .\IkalFoodsSPA
npm run reset:local -- -ConfirmReset -StartBackend -Smoke

# Y-007 contract
npm run api:generate:local          # capture + generate (backend up)
npm run api:check-generated         # CI gate
npm run contract:smoke:local

# Y-008 seed / publish verify
# backend: .\scripts\dev\Seed-DevDataset.ps1
npm run ifm:verify:public-reads:local
npm run ifm:verify:legal-faq:local
npm run ifm:verify:draft-isolation:local -- -DraftMarker "DRAFT-ONLY-U008"

# Y-009 flows
npm run dev                         # then /contact and /careers/:id/apply
npm run e2e:scenarios

# Y-010 failures
npm run failure:writes:local
npm run failure:restore-smoke:local
# backend: Inject-PublicSpaDevFailure.ps1 -Scenario …

# Y-011 diagnostics
npm run cors:verify:local
Invoke-WebRequest http://127.0.0.1:8080/actuator/health/readiness -UseBasicParsing
```

---

## Related controlled records

| Record | Path |
|---|---|
| INFRA-001 Storage | `INFRASTRUCTURE_AND_OBJECT_STORAGE.md` |
| INFRA-002 Scanner / hostnames | `CONDITIONAL_DEPENDENCIES.md` |
| INFRA-003 Lifecycle | `HEALTH_AND_LIFECYCLE_COMMANDS.md` |
| INFRA-004 Failures V-001–V-015 | `LOCAL_FAILURE_INJECTION.md` |
| BACKEND-RUN-001 | `BACKEND_CLEAN_START_RUNBOOK.md` |
| IFM-PUB-001 | `IFM_PUBLIC_SPA_PUBLISH_OPERATIONS.md` |
| PORTS-001 | `PORT_REGISTER.md` |
| Connectivity | `SPA_BACKEND_CONNECTIVITY.md` |
| OpenAPI | `../../contracts/openapi/README.md` (repo: `IkalFoodsSPA/contracts/openapi/README.md`) |
