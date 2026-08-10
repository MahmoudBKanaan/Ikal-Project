# Where to inspect local logs (Y-012)

- Record ID: OPS-Y-012
- Status: Documented
- Scope: Fake/resettable local development only
- Related: `OPERATOR_LOCAL_RUNBOOK.md`, `LOCAL_SETUP_GUIDE.md`, `TROUBLESHOOTING_DECISION_TREE.md`

## Summary map

| Component | Primary place to look | Format |
|---|---|---|
| **Backend** | Terminal running `Start-PublicSpaDevBackend.ps1` | Structured JSON / Spring console (requestId MDC) |
| **Public SPA** | Terminal running `npm run dev` + browser DevTools | Vite HMR / proxy errors; Network tab |
| **IFM** | Terminal running `pnpm dev:local` + browser DevTools | Vite + optional `devlocal.*.log` if redirected |
| **PostgreSQL** | `docker logs ikal-ops-postgres` | Postgres log lines |
| **Redis** | `docker logs` redis container | Redis log lines |
| **MinIO / object storage** | `docker logs` object-storage container | MinIO access / errors |
| **SPA diagnostics (dev)** | In-app API diagnostics panel (when enabled) | Operation + status + request id only |
| **Automated tests** | `IkalFoodsSPA/test-results/`, `playwright-report/` | Playwright traces, screenshots |
| **Evidence archives** | `docs/controlled/evidence/local-completion/runs/` | Copied reports + MANIFEST |

**Never** expect form bodies, CV signed URLs, captcha tokens, or applicant/contact PII in these channels (Y-013).

---

## 1. Backend

### Console (authoritative for host-run dev)

```powershell
Set-Location ${IKAL_WORKSPACE}\backend
.\scripts\dev\Start-PublicSpaDevBackend.ps1
# Logs stream in this window. Keep it open.
```

- Logback: `backend/src/main/resources/logback-spring.xml` (structured console encoder, `requestId` / correlation MDC whitelist).
- Level pattern includes `requestId` (`application.yml` → `logging.pattern.level`).
- Health: `http://127.0.0.1:8080/actuator/health` and `/actuator/health/readiness`.

### Optional redirected files (workstation only)

Some developers redirect stdout/stderr (examples observed on workstations — **not** committed as source of truth):

| File (if present) | Notes |
|---|---|
| `backend/backend.log`, `backend.err.log` | Manual redirect artifacts |
| `backend/backend-dev.out.log`, `backend-dev.err.log` | Manual redirect artifacts |

Prefer the live Spring terminal for day-to-day work.

### What to search for

| Safe | Unsafe / should not appear |
|---|---|
| `requestId`, HTTP method, path prefix, status | Contact message body, applicant email/phone |
| Validation error **codes** | Raw captcha tokens |
| Scanner **outcome** enum | Full signed PUT/GET URLs |

---

## 2. Public SPA

### Vite terminal

```powershell
Set-Location ${IKAL_WORKSPACE}\IkalFoodsSPA
npm run dev
```

Look for:

- `http proxy error: /api/...` → backend down or wrong `DEV_BACKEND_ORIGIN`
- Compile / HMR errors
- Port already in use (`strictPort` on 6001)

### Browser DevTools

| Panel | Use |
|---|---|
| **Console** | Runtime errors (SPA should not log PII — Y-013) |
| **Network** | `/api/v1/public/**` status, headers; **do not** paste request bodies with PII into tickets |
| **Application** | Confirm no contact/applicant drafts in `localStorage` / `sessionStorage` |

### Local API diagnostics panel (dev only)

When `VITE_API_DIAGNOSTICS_ENABLED=true` and `VITE_APP_ENV` is not production:

- Toggle: **API diagnostics** control (dev chrome)
- Stores only allowlisted operation names, phase, status, UUID request id, duration
- Code: `src/shared/api/diagnostics.ts`

---

## 3. IFM / Management SPA

```powershell
Set-Location ${IKAL_WORKSPACE}\IkalMgmtSPA
pnpm dev:local
```

| Location | Notes |
|---|---|
| Terminal | Vite + API client errors |
| Browser Network | Calls to `http://localhost:8080` (cookie session) |
| `IkalMgmtSPA/devlocal.out.log` / `devlocal.err.log` | Only if process stdout was redirected |

IFM may display **masked** applicant fields per product rules; still treat real PII carefully in screenshots.

---

## 4. Database (PostgreSQL)

```powershell
# Container name may be ikal-ops-postgres (Compose project ikal-ops-local)
docker ps --format "{{.Names}}" | Select-String postgres
docker logs ikal-ops-postgres --tail 100

# Interactive SQL (fake dev data only)
docker exec -it ikal-ops-postgres psql -U ikal -d ikal_ops_dev
```

Host port default: **5433**. Credentials: development-only values in `backend/.env.dev` (never production).

Use SQL only for local verification of contact/application rows (status `NEW`, etc.). Do not dump PII into chat or public evidence.

---

## 5. Redis

```powershell
docker ps --format "{{.Names}}" | Select-String redis
docker logs ikal-ops-redis --tail 50
# Optional CLI:
docker exec -it <redis-container> redis-cli ping
```

Used for rate-limit keys (public forms / CV upload). Clearing keys:  
`Inject-PublicSpaDevFailure.ps1 -Scenario ClearRateLimitKeys` or full Y-006 reset.

---

## 6. Object storage (MinIO)

```powershell
docker ps --format "{{.Names}}" | Select-String object
docker logs ikal-ops-object-storage --tail 100
```

| Surface | Port / URL |
|---|---|
| API | `http://localhost:10000` |
| Console | `http://localhost:10001` (if enabled) |
| Bucket | `ikal-dev` (private) |

Browser CV **PUT** failures appear as Network errors to `localhost:10000` (CORS / connection refused).  
**Do not** paste full signed URLs into logs, tickets, or screenshots.

---

## 7. Automated tests and evidence

| Artifact | Path (Public SPA) |
|---|---|
| Playwright HTML report | `IkalFoodsSPA/playwright-report/` |
| Failure traces / screenshots | `IkalFoodsSPA/test-results/` |
| Visual evidence captures | `IkalFoodsSPA/test-results/visual-x017/` |
| Vitest coverage (if run) | `IkalFoodsSPA/coverage/` |
| Archived completion pack | `docs/controlled/evidence/local-completion/runs/<stamp>/` |

```powershell
npm run evidence:archive:local   # X-020
```

---

## 8. One-command “is anything up?”

```powershell
Set-Location ${IKAL_WORKSPACE}\IkalFoodsSPA
npm run health:local
```

Does not dump logs; summarizes Docker, ports, readiness, sample public GET, SPA HTTP.

---

## 9. Privacy rule (Y-013) for log sharing

When filing defects or evidence:

1. Prefer **request id** + HTTP status + operation name.  
2. Redact emails, phones, names, message bodies, cover letters.  
3. Never attach CV files or signed URL query strings.  
4. Use synthetic local data only (`@example.test`, etc.).

### SPA enforcement

| Channel | Rule |
|---|---|
| `recordApiDiagnostic` | Allowlisted fields only (`diagnostics.ts`) |
| `safeDebugLog` | Rejects PII/token/URL-shaped meta (`safe-debug-log.ts`) |
| Feature/route/entity sources | No raw `console.*` (unit scan in `safe-debug-log.test.ts`) |
| CV upload | Comment + implementation: never log `uploadUrl` or tokens |

```powershell
npm run unit:x-pack-3
```
