# Local Failure Injection Runbook (V-001–V-015)

- Record ID: INFRA-004
- Status: Documented
- Actions: V-001 through V-015
- Recorded date: 2026-08-02
- Scope: Fake/resettable local development only
- Audience: Frontend, backend, and QA verifying Public SPA error / offline / upload / anti-abuse states against the real local stack

## Y-010 quick index

For the one-page command matrix (V-001–V-015) plus CAPTCHA/scanner/publish/reset entry points, see **`OPERATOR_LOCAL_RUNBOOK.md` §5 (Y-010)**. This file remains the authoritative step-by-step procedure for each drill.

## Purpose

Document **controlled, reversible** ways to inject infrastructure and adapter failures while developing the Public SPA. These scenarios exercise:

| Ticket | Failure | Primary SPA surface |
|---|---|---|
| **V-001** | Backend process stopped; Vite SPA still running | Network / 5xx / offline panels on reads and writes |
| **V-002** | PostgreSQL stopped; backend still up | Actuator readiness **503**; API dependency failures |
| **V-003** | MinIO object storage stopped mid CV upload | Browser PUT failure and/or complete-upload failure |
| **V-004** | Deterministic malware scan pending or failed | Job Application scan receipt UI (no invented poll API) |
| **V-005** | CAPTCHA provider unavailable in dev | Contact / Job Application write returns integration failure (**502**) |
| **V-006** | Contact / job application / CV upload rate limits | **429** panels; draft kept; no automatic retry |
| **V-007** | Bean Validation failures on each public write | **400** field errors; safe draft kept |
| **V-008** | Transient **5xx** after form is filled | Draft preserved; explicit retry only (`planWriteFailureRecovery`) |
| **V-009** | Offline after successful published GETs | Cached reads only (React Query + Cache-Control policy) |
| **V-010** | Offline Contact / upload / application writes | Writes blocked (`network-offline`); no network call |
| **V-011** | Double-click / concurrent retry on writes | No duplicate Contact / complete / application rows from auto-retry or coalesce |
| **V-012** | Locale switch during in-flight reads | Stale requests cancelled; AR/EN cache partitions never mixed |
| **V-013** | Unpublish / deactivate after SPA cached publish | Generic unavailable after revalidation; no draft/inactive leak |
| **V-014** | Error UX + local diagnostics | Safe catalog copy; diagnostics keep only operation + request id + status |
| **V-015** | End-of-drill restore | Infra restore + smoke without manual DB repair |

**Do not use these procedures against shared, staging, or production systems.** All commands assume the local Compose project `ikal-ops-local` and the host-run backend from `Start-PublicSpaDevBackend.ps1`.

## Prerequisites (healthy baseline)

From the workspace root, start the normal stack in three terminals:

```powershell
# Terminal A — infrastructure
Set-Location .\backend
.\scripts\dev\Start-PublicSpaDevInfrastructure.ps1

# Terminal B — backend (blocks until stopped)
.\scripts\dev\Start-PublicSpaDevBackend.ps1

# Terminal C — Public SPA
Set-Location .\IkalFoodsSPA
npm run dev
```

Confirm readiness before injecting failures:

```powershell
# Backend aggregate health (expect HTTP 200, status UP)
Invoke-WebRequest -Uri http://127.0.0.1:8080/actuator/health -UseBasicParsing | Select-Object StatusCode, Content

# Readiness group used by smoke scripts
Invoke-WebRequest -Uri http://127.0.0.1:8080/actuator/health/readiness -UseBasicParsing | Select-Object StatusCode, Content

# SPA still serves HTML while backend is up or down
Invoke-WebRequest -Uri http://127.0.0.1:6001/ -UseBasicParsing | Select-Object StatusCode
```

Ports and service names: `PORT_REGISTER.md`, `INFRASTRUCTURE_AND_OBJECT_STORAGE.md`, `HEALTH_AND_LIFECYCLE_COMMANDS.md`.

Helper (optional, from `backend`):

```powershell
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario ShowHealth
```

---

## V-001 — Stop the backend; leave the SPA running

### Goal

Prove the Public SPA remains loaded and shows recoverable network/error UI when `/api/**` and `/actuator/**` proxy targets are unreachable.

### Procedure

1. Keep Terminal C (`npm run dev`) running. Do **not** stop Vite.
2. Stop only the backend process from Terminal B:
   - Preferred: focus Terminal B and press **Ctrl+C** until `spring-boot:run` exits.
   - Alternative (from any shell):

```powershell
Set-Location .\backend
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario StopBackend
```

3. Confirm the SPA origin still responds and the API does not:

```powershell
# SPA still up
Invoke-WebRequest -Uri http://127.0.0.1:6001/ -UseBasicParsing | Select-Object StatusCode

# Backend down (expect connection refused / failure)
try {
  Invoke-WebRequest -Uri http://127.0.0.1:8080/actuator/health -UseBasicParsing
} catch {
  $_.Exception.Message
}
```

4. In the browser, refresh a published read route (Home, Brands, Careers, Legal, FAQ) and open Contact or Job Application. Expect offline / retry / network-error panels — not a blank Vite crash.
5. Restore:

```powershell
Set-Location .\backend
.\scripts\dev\Start-PublicSpaDevBackend.ps1
```

### Expected observations

| Check | Expected |
|---|---|
| Vite process | Still running on 6001 |
| `GET http://127.0.0.1:6001/` | HTTP 200 |
| `GET http://127.0.0.1:8080/actuator/health` | Connection failure |
| SPA proxy `/api/**` | Failed fetch / network error mapped by existing SPA handlers |
| After backend restart | Health 200; normal reads resume after cache/refetch |

### Notes

- Infrastructure containers (Postgres, Redis, MinIO) stay up; only the Java process is stopped.
- Do not confuse this with `Stop-PublicSpaDevInfrastructure.ps1`, which stops Docker services and leaves the backend process orphaned until it fails its own connections.

---

## V-002 — Stop the database; observe backend readiness failure

### Goal

Prove readiness is not reported **UP** while PostgreSQL is unavailable, matching the clean-start evidence in `BACKEND_CLEAN_START_RUNBOOK.md` (HTTP **503** when Postgres was deliberately stopped).

### Procedure

1. Ensure infrastructure + backend are healthy (prerequisites).
2. Stop **only** PostgreSQL (volumes preserved):

```powershell
Set-Location .\backend
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario StopDatabase
# Equivalent:
# docker compose --env-file .env.dev --profile object-storage stop postgres
```

3. Observe backend health:

```powershell
# Expect StatusCode 503 (or non-success) while DB is down
try {
  $r = Invoke-WebRequest -Uri http://127.0.0.1:8080/actuator/health -UseBasicParsing
  $r.StatusCode
  $r.Content
} catch {
  if ($_.Exception.Response) {
    [int]$_.Exception.Response.StatusCode
    $reader = [System.IO.StreamReader]::new($_.Exception.Response.GetResponseStream())
    $reader.ReadToEnd()
  } else { $_ }
}

# Readiness group
try {
  Invoke-WebRequest -Uri http://127.0.0.1:8080/actuator/health/readiness -UseBasicParsing
} catch {
  if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode } else { $_ }
}
```

4. Optionally hit a public read (for example brands or pages) and record the SPA error panel; do not invent success paths.
5. Restore database and re-check health:

```powershell
Set-Location .\backend
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario StartDatabase
# Wait for healthy, then:
Invoke-WebRequest -Uri http://127.0.0.1:8080/actuator/health -UseBasicParsing | Select-Object StatusCode, Content
```

### Expected observations

| Check | Expected |
|---|---|
| Container `postgres` | Stopped / exited |
| Named volume `postgres_data` | **Preserved** (do not use `down -v` or reset scripts for this test) |
| `GET /actuator/health` | HTTP **503** while DB is unreachable (documented in BACKEND-RUN-001) |
| After `StartDatabase` | Health returns HTTP **200** / UP without re-seeding |
| SPA | Remains running; API failures are recoverable after DB restore |

### Notes

- Redis and object-storage may remain healthy; the readiness failure is driven by the required `db` contributor.
- Prefer `docker compose … stop postgres` over `rm` so start is fast and data stays intact.

---

## V-003 — Stop local object storage during an upload

### Goal

Prove CV direct-upload (grant → browser PUT → complete) fails safely when MinIO is unavailable mid-flow. Required for Job Application acceptance of interrupt / storage errors (S-011–S-013, S-021).

### Prerequisites for this scenario

- `OBJECT_STORAGE_ENABLED=true` and `OBJECT_STORAGE_DIRECT_UPLOAD_ENABLED=true` in `backend/.env.dev` (see `.env.dev.example`).
- Object-storage profile started via `Start-PublicSpaDevInfrastructure.ps1`.
- A published job so `/careers/:jobId/apply` can request a CV grant.

### Procedure

1. Open Job Application and complete steps until the CV step is ready.
2. Choose a small fake PDF (ordinary name, for example `cv-sample.pdf`). Start the upload so the SPA obtains a signed upload grant.
3. **Before or during the browser PUT** (or before complete), stop MinIO only:

```powershell
Set-Location .\backend
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario StopObjectStorage
# Equivalent:
# docker compose --env-file .env.dev --profile object-storage stop object-storage
```

4. Observe one or both of:
   - Browser **PUT** to `localhost:10000` fails (network / CORS / connection refused).
   - **Complete** call fails after a failed or incomplete PUT (backend metadata / storage contributor path).
5. Confirm SPA shows a recoverable upload error; grant tokens must not be retained after remove/replace (S-016).
6. Restore storage, re-init bucket if needed, and retry with a new grant:

```powershell
Set-Location .\backend
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario StartObjectStorage
# If the private bucket was never recreated after a long outage:
docker compose --env-file .env.dev --profile object-storage run --rm --no-deps object-storage-init
```

### Expected observations

| Check | Expected |
|---|---|
| Container `object-storage` | Stopped |
| Volume `object_storage_data` | Preserved |
| Signed PUT | Fails while MinIO is down |
| SPA | Upload error / retry path; no silent success |
| Backend health contributor `devObjectStorage` | DOWN while MinIO/bucket unreachable (see INFRA-003) |
| After restore | New upload grant + PUT + complete can succeed for a clean filename |

### Timing tip

If the PUT finishes too quickly to stop MinIO mid-transfer, stop object storage **after** receiving the grant but **before** the SPA issues PUT, or throttle the network in DevTools. The acceptance goal is a storage interrupt, not a race win.

---

## V-004 — Delay or fail malware scanning

### Goal

Exercise Job Application scan-status UI from the **completion receipt only** (S-013–S-014). The local adapter is in-process and synchronous; there is **no** external scanner container and **no** documented anonymous poll API.

### Mode A — Per-file prefixes (no backend restart; recommended)

With `DEV_SCANNER_ENABLED=true` and `DEV_SCANNER_DEFAULT_OUTCOME=AUTO` (defaults in `application-dev.yml` / `.env.dev.example`):

| Fake filename prefix | Scan status | File status | SPA intent |
|---|---|---|---|
| (none / ordinary) | `CLEAN` | `ACTIVE` | Submit allowed after clean receipt |
| `pending-` | `PENDING` | `PENDING` | Controlled “not yet clean” / delay analogue |
| `rejected-` or `infected-` | `INFECTED` | `REJECTED` | Rejected CV UI |
| `failure-` or `failed-` | `FAILED` | `QUARANTINED` | Scan failure UI |

Examples:

- `pending-resume.pdf` → pending (do not invent polling; stay on receipt state).
- `rejected-resume.pdf` / `infected-resume.pdf` → rejected.
- `failure-resume.pdf` / `failed-resume.pdf` → failed / quarantined.

Authority: `DeterministicDevMalwareScannerConfig`, `CONDITIONAL_DEPENDENCIES.md` (INFRA-002), `JOB_APPLICATION_ACCEPTANCE.md` (S-014).

### Mode B — Global default outcome (requires backend restart)

Force every scan to the same outcome regardless of filename:

```powershell
# In the shell used to start the backend, before Start-PublicSpaDevBackend.ps1:
# Or add to the ignored backend/.env.dev and restart.

$env:DEV_SCANNER_DEFAULT_OUTCOME = 'PENDING'   # or CLEAN | REJECTED | FAILURE | AUTO
Set-Location .\backend
.\scripts\dev\Start-PublicSpaDevBackend.ps1
```

| `DEV_SCANNER_DEFAULT_OUTCOME` | Effect |
|---|---|
| `AUTO` | Filename prefixes (Mode A) |
| `CLEAN` | All files clean |
| `PENDING` | All files left pending (delay analogue) |
| `REJECTED` | All files infected/rejected |
| `FAILURE` | All files scan-failed / quarantined |

Restore normal development:

```powershell
$env:DEV_SCANNER_DEFAULT_OUTCOME = 'AUTO'
# Restart backend after clearing or fixing .env.dev
```

### Expected observations

| Check | Expected |
|---|---|
| Complete upload response | Includes real `scanStatus` / file status from backend receipt |
| SPA | Maps receipt only; does not invent poll endpoints |
| `GET /actuator/health` detail `devScanner` | UP with `defaultOutcome` when adapter enabled |
| Outside local/dev | This adapter is profile-guarded and must not be used as production control |

### What “delay” means here

The dev scanner does **not** sleep or call an external service. **Pending** is the controlled delayed/indeterminate outcome for UX and acceptance. Do not add timers or fake pollers in the Public SPA.

---

## V-005 — Return CAPTCHA failure in dev

### Goal

Force public form CAPTCHA verification to fail closed without installing a real Turnstile/provider adapter.

### Backend behavior (authority)

- Property: `ikal.security.public-form-captcha.enabled` ← env `PUBLIC_FORM_CAPTCHA_ENABLED` (default **`false`** in non-production; production defaults **true**).
- When **disabled**: fallback verifier returns `notRequired` (`required() == false`). Contact and Job Application skip challenge verification.
- When **enabled** and **no** `PublicFormCaptchaVerifier` bean is registered by a provider adapter: fallback returns **`providerUnavailable`** with default `required() == true` (`PublicFormCaptchaConfiguration`).
- Abuse protection then throws `IntegrationException.providerUnavailable()` → GlobalExceptionHandler maps to **HTTP 502** (Bad Gateway) with a localized integration error — not a silent bypass.

### Procedure

1. Stop the backend if it is running.
2. Enable captcha without a provider (one-shot env or temporary line in ignored `.env.dev`):

```powershell
# Session override (does not print secrets)
$env:PUBLIC_FORM_CAPTCHA_ENABLED = 'true'
Set-Location .\backend
.\scripts\dev\Start-PublicSpaDevBackend.ps1
```

Optional permanent local override in ignored `backend/.env.dev`:

```env
PUBLIC_FORM_CAPTCHA_ENABLED=true
```

3. Keep Public SPA on the normal dev path (no production captcha site key required for this backend-side failure).
4. Submit Contact and/or Job Application (after any other local validation). Expect a **provider / integration** failure response (**502**), not a successful write.
5. Restore normal local CAPTCHA-off behavior:

```powershell
$env:PUBLIC_FORM_CAPTCHA_ENABLED = 'false'
# Remove the line from .env.dev if added
# Restart backend
.\scripts\dev\Start-PublicSpaDevBackend.ps1
```

### Expected observations

| Check | Expected |
|---|---|
| Backend captcha enabled, no provider | Fail closed: `providerUnavailable` |
| HTTP status | **502** Bad Gateway (`IntegrationException`) |
| SPA | Recoverable integration / write error UI on Contact and Job Application |
| Default dev (`PUBLIC_FORM_CAPTCHA_ENABLED` unset/false) | CAPTCHA not required; writes proceed under other validations |
| Production implication | None; this is a local fail-closed drill only |

### SPA note

`src/shared/security/captcha-mode.ts` documents that local/dev defaults align with backend captcha **not required**. Enabling backend captcha for V-005 intentionally **diverges** from that default so the SPA can show the provider-unavailable path. Revert both backend env and any temporary SPA site-key experiments after the drill.

---

## V-006 — Trigger Contact and application rate limits safely

### Goal

Exercise **HTTP 429** for public writes without abusing a shared environment or exhausting production-like limits for hours.

### Authority

| Form | Env keys (defaults) | Policy |
|---|---|---|
| Contact | `CONTACT_FORM_RATE_LIMIT_MAXIMUM_REQUESTS` (**5**), `CONTACT_FORM_RATE_LIMIT_WINDOW` (**PT1H**) | Redis IP bucket `public-form.contact` |
| Job application | `JOB_APPLICATION_RATE_LIMIT_MAXIMUM_REQUESTS` (**3**), `JOB_APPLICATION_RATE_LIMIT_WINDOW` (**PT1H**) | Redis IP bucket `public-form.job-application` |
| Applicant CV grant | `APPLICANT_CV_UPLOAD_RATE_LIMIT_MAXIMUM_REQUESTS` (**3**), `APPLICANT_CV_UPLOAD_RATE_LIMIT_WINDOW` (**PT1H**) | Redis IP bucket `file-upload.applicant-cv` |

Policies are **fail-closed** for public forms (`PublicFormRateLimits` / `FileUploadRateLimits`). Handler maps `RateLimitException` → **429** with code `rate_limit.exceeded` (no Redis keys or raw IP in the body). Backend currently does **not** emit a `Retry-After` header; SPA still classifies 429 as `rate-limited` and may track a client registry when a header is present.

### Safe Mode A — Temporary lowered limits (recommended)

1. Stop the backend.
2. Start with drill limits (session only; do not commit):

```powershell
$env:CONTACT_FORM_RATE_LIMIT_MAXIMUM_REQUESTS = '1'
$env:CONTACT_FORM_RATE_LIMIT_WINDOW = 'PT2M'
$env:JOB_APPLICATION_RATE_LIMIT_MAXIMUM_REQUESTS = '1'
$env:JOB_APPLICATION_RATE_LIMIT_WINDOW = 'PT2M'
$env:APPLICANT_CV_UPLOAD_RATE_LIMIT_MAXIMUM_REQUESTS = '1'
$env:APPLICANT_CV_UPLOAD_RATE_LIMIT_WINDOW = 'PT2M'
Set-Location .\backend
.\scripts\dev\Start-PublicSpaDevBackend.ps1
```

3. **Contact**: submit once successfully with fake data; submit again within the window → **429** (`data-submit-outcome="rate-limited"`; draft kept).
4. **Job application / CV**: request one CV grant (or submit one application) successfully; repeat → **429**.
5. Clear buckets or wait for the window, then restore defaults and restart:

```powershell
Set-Location .\backend
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario ClearRateLimitKeys
# Remove drill env vars or set them back to 5/3/3 and PT1H
Remove-Item Env:CONTACT_FORM_RATE_LIMIT_MAXIMUM_REQUESTS -ErrorAction SilentlyContinue
Remove-Item Env:CONTACT_FORM_RATE_LIMIT_WINDOW -ErrorAction SilentlyContinue
Remove-Item Env:JOB_APPLICATION_RATE_LIMIT_MAXIMUM_REQUESTS -ErrorAction SilentlyContinue
Remove-Item Env:JOB_APPLICATION_RATE_LIMIT_WINDOW -ErrorAction SilentlyContinue
Remove-Item Env:APPLICANT_CV_UPLOAD_RATE_LIMIT_MAXIMUM_REQUESTS -ErrorAction SilentlyContinue
Remove-Item Env:APPLICANT_CV_UPLOAD_RATE_LIMIT_WINDOW -ErrorAction SilentlyContinue
.\scripts\dev\Start-PublicSpaDevBackend.ps1
```

### Safe Mode B — Default limits (no restart)

With defaults, submit **6** distinct fake Contact messages (limit 5/hour) or **4** job applications (limit 3/hour) from the same client IP. Prefer Mode A for local UX work so the workstation is not blocked for an hour.

### API helper (no browser PII)

From `IkalFoodsSPA`:

```powershell
npm run failure:writes:local -- -Scenario RateLimitContact
# or
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/dev/Invoke-PublicWriteFailureDrills.ps1 -Scenario RateLimitContact
```

Uses only synthetic fake payloads against the local public API.

### Expected observations

| Check | Expected |
|---|---|
| HTTP status | **429** |
| Envelope code | `rate_limit.exceeded` (catalog message; no bucket internals) |
| SPA Contact | `data-submit-outcome="rate-limited"`; safe draft retained; no auto-retry |
| Client registry | Further `runPublicWrite` calls for the same operation key stay blocked while a Retry-After window is known |
| Recovery | Wait for window **or** `ClearRateLimitKeys` on local Redis only |

### Safety

- Local Redis only (`ikal-ops-redis` / port **6380**). Never flush a shared Redis.
- Prefer deleting keys matching `ikal:rate-limit:*` over `FLUSHALL`.
- Use conspicuously fake names/emails only.

---

## V-007 — Validation errors for each public write

### Goal

Return real backend Bean Validation failures for every anonymous public write the SPA uses, and confirm field-error binding keeps safe draft state.

### Writes in scope

| Write | Method / path | DTO | Example invalid body |
|---|---|---|---|
| Contact | `POST /api/v1/public/contact-messages` | `PublicContactMessageRequest` | Empty `senderName` / `messageBody`; invalid `senderEmail` |
| Job application | `POST /api/v1/public/job-applications` | `PublicJobApplicationRequest` | Missing `jobPostId`, blank `applicantName` / email / phone |
| CV grant | `POST /api/v1/public/job-applications/cv/upload-request` | `PublicCvUploadRequest` | Null `jobPostId`; blank `originalFilename` / `contentType`; non-positive `sizeBytes` |
| CV complete | `POST /api/v1/public/job-applications/cv/upload-request/{id}/complete` | `PublicCvUploadCompletionRequest` | Blank `completionToken` |

Backend maps `MethodArgumentNotValidException` → **HTTP 400** with `validation.failed` and `fieldErrors[]` (not 422). SPA treats **400/422** as `validation` and binds via `bindValidationFromFailure` (L-009).

### Procedure — API drill (recommended)

```powershell
Set-Location .\IkalFoodsSPA
npm run failure:writes:local -- -Scenario ValidationAll
```

Or individual scenarios: `ValidationContact`, `ValidationJobApplication`, `ValidationCvGrant`, `ValidationCvComplete`.

Manual Contact example:

```powershell
$body = '{"senderName":"","senderEmail":"not-an-email","messageBody":""}'
try {
  Invoke-WebRequest -Uri http://127.0.0.1:8080/api/v1/public/contact-messages `
    -Method POST -ContentType 'application/json; charset=utf-8' `
    -Headers @{ 'Accept-Language' = 'en' } -Body $body -UseBasicParsing
} catch {
  [int]$_.Exception.Response.StatusCode
  $reader = [System.IO.StreamReader]::new($_.Exception.Response.GetResponseStream())
  $reader.ReadToEnd()
}
```

Expect **400**, `error.code` = `validation.failed`, and field entries for blank/invalid properties.

### Procedure — browser (SPA)

1. **Contact** (`/contact`): clear required fields or enter an invalid email; submit. Client-side Zod may catch first — to force a **server** validation response, bypass client checks only in DevTools (or send a valid client shape that still fails server constraints). Prefer the API helper for pure backend validation.
2. Confirm server field errors bind without clearing name/email/message draft.
3. **Job application**: submit without required personal fields / without clean CV when the SPA allows a network call; expect validation or business failure without auto-retry.
4. **CV grant/complete**: use the API helper; SPA upload path also maps upload failures without caching grants (never-cache domain).

### Contact honeypot (related, not Bean Validation)

Filling the hidden `website` field blocks the SPA before the API (generic recovery; rule not disclosed). Backend may also reject filled honeypot as `request.invalid` if the request reaches it — do not document spam rules in UI copy (R-012).

### Expected observations

| Check | Expected |
|---|---|
| HTTP | **400** + `validation.failed` + `fieldErrors` |
| SPA | Field-level messages / summary; `preserveSafeDraft: true` |
| Never | Success panel; PII in URL; auto-retry of the write |

---

## V-008 — Transient 5xx after preserving frontend form state

### Goal

Prove Contact (and application) **keep safe draft fields** when a submit hits a transient server/network failure, with **no automatic write retry** (`allowsAutomaticWriteRetry` always false; R-010 / L-011).

### Procedure (browser — Contact)

1. Open `/contact` with healthy backend and SPA.
2. Fill **fake** name, email or phone, topic, message, privacy consent. Leave the form dirty (do not submit yet).
3. Inject a transient backend failure **without** unloading the SPA:
   - **Preferred:** Terminal B **Ctrl+C** / `Inject-PublicSpaDevFailure.ps1 -Scenario StopBackend` (V-001) so the submit becomes network / 5xx-class failure through the proxy.
   - **Alternate:** `StopDatabase` (V-002) so writes fail while the process may still answer with **5xx/503**.
   - **Alternate:** V-005 CAPTCHA provider-unavailable → **502** (`integration.error` → SPA `server-error`).
4. Click Submit.
5. Observe:
   - `data-submit-outcome` is `network` or `server` (not success).
   - Name, email/phone, topic, subject, message, privacy acknowledgement remain.
   - CAPTCHA token cleared if any; honeypot cleared.
   - No second network write fires automatically.
6. Restore backend/DB, click the explicit retry/submit control, confirm success path still works with the preserved draft.

### Job application

Same pattern on `/careers/:jobId/apply` after filling personal/details steps: stop backend mid-submit; memory draft remains (S-006 memory-only); no localStorage persistence of PII.

### Expected observations

| Check | Expected |
|---|---|
| `planWriteFailureRecovery` | `automaticRetry: false`, `preserveSafeDraft: true`, `showRetryAction: true` for server/network |
| Contact UI | `data-submit-outcome="server"` or `"network"` |
| Network tab | Exactly one submit attempt until the user acts again |
| After restore | Manual resubmit can succeed |

---

## V-009 — Published cached reads when offline

### Goal

Confirm published **reads** still render from in-memory React Query cache when the browser is offline, according to backend `Cache-Control` when present and SPA defaults when absent.

### Policy authority (SPA)

| Source | Behavior |
|---|---|
| `Cache-Control: max-age=N` | `staleTime` / `gcTime` from header (capped: pages **300s**, legal **120s**) |
| Header omitted (common on local API today) | Defaults: pages/brands/jobs **30s** max-age; legal **15s** (`PUBLISHED_READ_DEFAULT_MAX_AGE_*`) |
| `no-store` / `private` | No client cache |
| `no-cache` / `must-revalidate` | `staleTime: 0`, short GC; refetch on focus for legal |
| Offline | `runPublicRead` → `allowCachedRead: true`; **no** new network read (`offline-read-cache-only`) |

Writes and upload/scan artifacts use **never-cache** domains and must not appear in query cache.

### Procedure — browser

1. With backend + SPA online, visit published routes so queries populate: `/`, `/brands`, `/careers`, a legal document, FAQ.
2. In DevTools → Network, enable **Offline** (or Application → Service workers offline if used; for this SPA, `navigator.onLine` is the probe).
3. Navigate among **already loaded** routes (or remount within `gcTime`).
4. Expect content still visible from cache; no successful network GETs.
5. Hard-reload while offline (empty memory cache) → offline/error empty state, not a successful silent invent of content.
6. Go online; confirm refetch resumes.

### Procedure — automated

```powershell
Set-Location .\IkalFoodsSPA
npm run unit -- --run src/shared/api/response-policy
npm run unit -- --run src/shared/api/cache-policy
```

`L-012` asserts offline cached read success and blocked writes; cache-policy tests cover header parsing and defaults.

### Inspect live Cache-Control (optional)

```powershell
$r = Invoke-WebRequest -Uri http://127.0.0.1:8080/api/v1/public/pages/home -Headers @{ 'Accept-Language' = 'ar' } -UseBasicParsing
$r.Headers['Cache-Control']
# null/empty → SPA uses 30s default for page domain
```

### Expected observations

| Check | Expected |
|---|---|
| Offline + warm cache | Published content still shown; `fromCache` path in policy |
| Offline + cold cache | Offline/error panel; no fabricated CMS copy |
| Online after cache | Normal network revalidation per staleTime / focus rules |
| Never | Offline mutation; caching of contact/application/CV payloads |

---

## V-010 — Contact, upload, and application writes blocked offline

### Goal

Confirm offline clients **cannot** start Contact submit, job application submit, or CV grant/PUT/complete network work.

### Authority

`resolveOfflineOperation('write'|'upload')` → `allowWrite: false`, `reason: offline-write-blocked`.  
`runPublicWrite` returns `failureKind: 'network-offline'` **before** invoking the client.  
CV helpers classify offline the same way (`cv-upload-api.ts`).

### Procedure — browser

1. Open `/contact`, fill a valid **fake** form.
2. DevTools → Network → **Offline**.
3. Submit → expect offline/network panel (`data-submit-outcome` network/offline path); **zero** `POST /api/v1/public/contact-messages` requests.
4. Open job application, reach CV or final submit; go offline; attempt grant/upload/submit → blocked; no signed PUT to MinIO.
5. Go online; explicit user action may submit once.

### Procedure — automated

```powershell
Set-Location .\IkalFoodsSPA
npm run unit -- --run src/shared/api/response-policy
npm run unit -- --run src/features/job-application/application-flow.scenarios
npm run component -- --run src/features/contact-form/ContactForm
```

### Expected observations

| Operation | Offline result |
|---|---|
| Contact `runPublicWrite` | `network-offline`; invoke not called |
| Application submit | Same |
| CV create / complete / browser PUT | Blocked; no grant tokens retained after user clears attachment |
| Published GET with cache | May still render (V-009) — **writes stay blocked** |

---

## V-011 — Retries must not create duplicate writes

### Goal

Confirm Contact submit, CV **complete**, and job application submit never auto-retry after 5xx/network failure, and that concurrent UI actions share a single in-flight write per operation key.

### Authority (SPA)

| Guard | Location | Behavior |
|---|---|---|
| No automatic write retry | `write-policy.ts` → `allowsAutomaticWriteRetry` always **false** | 5xx/network/contract never re-POST by themselves |
| In-flight coalesce | `runPublicWrite` `inFlightWrites` Map | Same `operationKey` shares one Promise |
| Contact key | `contact.submit` | R-010 SubmitButton lock + coalesce |
| Application key | `job-application.submit` (S-017) | Single-flight submit |
| CV complete | Per-grant key + `beginCvCompletion` / `finishCvCompletion` | Second complete for same upload request id blocked in-session; backend one-time token also rejects replay |

### Procedure — automated

```powershell
Set-Location .\IkalFoodsSPA
npm run unit -- --run src/shared/api/response-policy
npm run unit -- --run src/features/job-application/cv-grant-lifecycle
npm run unit -- --run src/features/job-application/application-flow.scenarios
npm run component -- --run src/features/contact-form/ContactForm
```

`L-011` asserts coalescing: two concurrent `runPublicWrite` calls with the same key invoke the network **once**.

### Procedure — browser / local backend

1. **Contact double-submit**: fill fake form; double-click Submit quickly. Network tab: **one** `POST …/contact-messages` while locked. After success, form clears (PII gone) — a second intentional submit is a **new** message only after explicit “submit another”.
2. **Failed then explicit retry (not duplicate of failure)**: trigger V-008 (backend down on submit). One failed attempt. Restore backend. Click submit once → **one** success. Count IFM/DB rows for that fake email: **one** new row from the successful attempt (not two from the failed+success pair — failed must not have been auto-retried).
3. **CV complete**: complete a clean upload once; force a second complete with the same grant (DevTools replay or double-click). SPA: `duplicate-complete` / conflict path; no second ACTIVE file from the same grant id.
4. **Application**: double-click final submit; one `POST …/job-applications` in flight.

### Expected observations

| Check | Expected |
|---|---|
| Auto-retry after 5xx | **None** |
| Concurrent same key | Single network invoke |
| CV grant complete twice | Client block and/or backend conflict; not two completions |
| User intentional second Contact | Allowed only as a new explicit submission after success UX |

---

## V-012 — Locale switching cancels stale requests; AR/EN caches stay partitioned

### Goal

Prove language switch aborts in-flight public reads and never applies an Arabic payload under an English key (or the reverse).

### Authority (SPA)

| Mechanism | Location |
|---|---|
| Query key shape | `['locale', locale, domain, route, params]` (`query-keys.ts`, L-015) |
| Cancel all public queries on switch | `LanguageSwitch` → `cancelAllPublicQueries` before `changeLocale` |
| Refetch only next locale | `invalidateQueries` / `refetchQueries` predicate `isQueryForLocale(nextLocale)` |
| Navigation cancel | `QueryLifecycleManager` + `cancelObsoletePublicQueries` with `activeLocale` |
| Accept-Language | `public-client` overwrites stale Accept-Language to active locale |

### Procedure — automated

```powershell
Set-Location .\IkalFoodsSPA
npm run unit -- --run src/shared/api/cache-and-query
npm run component -- --run src/shared/i18n/LanguageSwitch
npm run i18n:parity:local
```

(`query-lifecycle.ts` is exercised via LanguageSwitch cancel + cache/query key partition tests; there is no separate `query-lifecycle` unit file.)

### Procedure — browser

1. Open Home (or Brands/Careers) in **Arabic**; note RTL and Arabic titles.
2. Open DevTools Network; throttle to Slow 3G.
3. Click language switch to **English** while a GET is still pending.
4. Observe pending public GETs **cancelled** (status cancelled/aborted).
5. English content renders with `dir=ltr`; React Query Devtools (if open) shows keys under `locale → en`, not mixed `ar` data on `en` keys.
6. Switch back to Arabic; confirm partition independence (no English strings under Arabic chrome).

### Expected observations

| Check | Expected |
|---|---|
| In-flight on switch | Cancelled via `cancelAllPublicQueries` |
| Cache keys | Always include locale segment `ar` or `en` |
| UI after switch | Matches active locale metadata (`meta.locale` / direction from new responses) |
| Never | Arabic body shown under English partition or vice versa |

---

## V-013 — Inactive / unpublished records do not leak after revalidation

### Goal

After IFM unpublish/deactivate, the Public SPA must not keep showing published content past revalidation, and must never reveal draft/unpublished disposition text.

### Authority

| Layer | Rule |
|---|---|
| Backend public GETs | Only published/active projections; drafts/inactive → not found / empty list |
| SPA unavailable UX | `toGenericUnavailable` — single generic surface; `revealCause: false`; `sanitizeUnavailableReason` always `null` |
| Cache | Short default staleTime (30s page / 15s legal) or `Cache-Control`; locale switch / focus / navigation refetch |
| Draft isolation script | `npm run ifm:verify:draft-isolation:local -- -DraftMarker "…"` (U-008/U-009) |

### Procedure — IFM + SPA (local fake data)

1. Publish a **fake** brand or job (or page block) with a unique marker string (for example `UNPUBLISH-V013-DEV`).
2. Confirm Public SPA and `npm run ifm:verify:public-reads:local` see the published content.
3. In IFM, **unpublish / deactivate** the same record (leave draft/management state only).
4. On Public SPA:
   - Soft: wait past staleTime or switch language (forces cancel + refetch of active partition).
   - Hard: hard-reload the detail URL.
5. Expect generic **unavailable** or list without the record — **not** the draft body, not “unpublished”, not management-only fields.
6. Run draft isolation:

```powershell
npm run ifm:verify:draft-isolation:local -- -DraftMarker "UNPUBLISH-V013-DEV"
```

### Procedure — automated (cause-safe UI)

```powershell
npm run unit -- --run src/shared/api/response-policy
# sanitizeUnavailableReason / generic unavailable assertions
```

### Expected observations

| Check | Expected |
|---|---|
| After revalidation | Detail gone or generic unavailable |
| Error copy | Catalog `routes.unavailable.*` only |
| Public API body | No draft marker string |
| Stale React Query | May show old data only until staleTime/refetch; must not survive hard reload or post-refetch success |

---

## V-014 — Safe error messages; diagnostics keep only operation metadata

### Goal

User-visible errors stay catalog/i18n-safe; local diagnostics never store bodies, tokens, signed URLs, or PII.

### Authority

| Surface | Safe content | Forbidden |
|---|---|---|
| Form validation binding | Mapped `messageKey` (`validation.required`, `validation.fallback`, …) via `form-errors.ts` | Raw backend English/Arabic exception text as the sole UX source of truth for unknown codes |
| Unavailable | Generic title/description keys only | Draft/closed/unpublished reason strings |
| Diagnostics (`recordApiDiagnostic`) | Allowlisted `operationName`, UUID `requestId`, `phase`, `status`, `durationMs` | Bodies, emails, signed URLs, arbitrary operation strings, non-UUID ids |
| Support display | Optional request id only | Stack traces, storage keys |

Diagnostics run only when `import.meta.env.DEV` and `runtimeConfig.apiDiagnosticsEnabled`.

### Procedure — automated

```powershell
Set-Location .\IkalFoodsSPA
npm run unit -- --run src/shared/api/diagnostics
npm run unit -- --run src/shared/api/cache-and-query
npm run unit -- --run src/shared/api/response-policy
npm run unit -- --run src/shared/i18n/localization-content
```

### Procedure — browser

1. Trigger a known failure (V-007 validation, V-006 429, V-001 network).
2. Confirm UI copy is localized product language, not SQL/stack/internal paths.
3. Open the local diagnostics panel (if enabled in dev) or call `getApiDiagnosticsSnapshot` from the unit tests: entries show only operation names like `submit_1` / `getPage` and UUID request ids.
4. Confirm Contact/application form values never appear in diagnostics or URL.

### Expected observations

| Check | Expected |
|---|---|
| Diagnostics entry shape | `{ operationName, phase, requestId?, status?, durationMs? }` only |
| Rejected diagnostic inputs | Non-allowlisted operation names; non-UUID request ids |
| Validation UX | i18n keys; unknown codes → `validation.fallback` |
| 404 UX | Generic unavailable; support id optional |

---

## V-015 — Restore all services and rerun smoke tests (no manual DB repair)

### Goal

After any V-001–V-014 drill, return the local stack to a healthy baseline using **documented start/restore scripts only** — no hand-edited SQL, no manual Flyway repairs, no production data.

### Procedure (canonical)

```powershell
# 1) From backend — restore Compose services + private bucket (volumes preserved)
Set-Location .\backend
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario RestoreInfrastructure
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario ClearRateLimitKeys

# 2) Reset any drill-only process env, then ensure backend is running
$env:DEV_SCANNER_DEFAULT_OUTCOME = 'AUTO'
$env:PUBLIC_FORM_CAPTCHA_ENABLED = 'false'
Remove-Item Env:CONTACT_FORM_RATE_LIMIT_* -ErrorAction SilentlyContinue
Remove-Item Env:JOB_APPLICATION_RATE_LIMIT_* -ErrorAction SilentlyContinue
Remove-Item Env:APPLICANT_CV_UPLOAD_RATE_LIMIT_* -ErrorAction SilentlyContinue
# If backend was stopped (V-001), start it in its own terminal:
.\scripts\dev\Start-PublicSpaDevBackend.ps1

# 3) From IkalFoodsSPA — restore smoke pack (waits for readiness; no DB repair)
Set-Location .\IkalFoodsSPA
npm run failure:restore-smoke:local
```

`failure:restore-smoke:local` runs `scripts/dev/Invoke-PublicSpaRestoreSmoke.ps1`, which:

1. Optionally restores infrastructure (`-RestoreInfrastructure`).
2. Clears local rate-limit keys when Redis is up.
3. Waits until `/actuator/health/readiness` is **UP**.
4. Runs `contract:smoke:local`, `cors:verify:local`, and the V-011–V-014 unit packs (no destructive reset).

### What is **not** required

- Manual `flyway repair` / editing `flyway_schema_history`
- Dropping/recreating tables by hand
- Pointing at non-dev databases

If the database volume is corrupt beyond Compose health, use the **explicit** destructive path only:

```powershell
Set-Location .\backend
.\scripts\dev\Reset-PublicSpaDevInfrastructure.ps1 -ConfirmReset
.\scripts\dev\Start-PublicSpaDevBackend.ps1
# First boot reapplies migrations automatically (BACKEND_CLEAN_START_RUNBOOK.md)
```

### Expected observations

| Check | Expected |
|---|---|
| Readiness | HTTP 200 / `status: UP` |
| Contract smoke | PASS for ar + en public GETs |
| CORS verify | PASS for local SPA origins |
| Unit safety pack | PASS (write coalesce, locale cancel, diagnostics, unavailable sanitize) |
| DB | Unchanged named volumes unless you opted into `-ConfirmReset` |

---

## Restore everything

Return to a healthy local stack without destroying data:

```powershell
Set-Location .\backend

# Restart any stopped Compose services + ensure bucket exists
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario RestoreInfrastructure

# Optional: clear local rate-limit buckets after V-006
.\scripts\dev\Inject-PublicSpaDevFailure.ps1 -Scenario ClearRateLimitKeys

# Or full infrastructure script:
.\scripts\dev\Start-PublicSpaDevInfrastructure.ps1

# Backend with normal scanner/captcha/rate-limit defaults
$env:DEV_SCANNER_DEFAULT_OUTCOME = 'AUTO'
$env:PUBLIC_FORM_CAPTCHA_ENABLED = 'false'
Remove-Item Env:CONTACT_FORM_RATE_LIMIT_MAXIMUM_REQUESTS -ErrorAction SilentlyContinue
Remove-Item Env:CONTACT_FORM_RATE_LIMIT_WINDOW -ErrorAction SilentlyContinue
Remove-Item Env:JOB_APPLICATION_RATE_LIMIT_MAXIMUM_REQUESTS -ErrorAction SilentlyContinue
Remove-Item Env:JOB_APPLICATION_RATE_LIMIT_WINDOW -ErrorAction SilentlyContinue
Remove-Item Env:APPLICANT_CV_UPLOAD_RATE_LIMIT_MAXIMUM_REQUESTS -ErrorAction SilentlyContinue
Remove-Item Env:APPLICANT_CV_UPLOAD_RATE_LIMIT_WINDOW -ErrorAction SilentlyContinue
.\scripts\dev\Start-PublicSpaDevBackend.ps1
```

Then from `IkalFoodsSPA`:

```powershell
npm run failure:restore-smoke:local
```

Destructive full data wipe (only when intentional):

```powershell
.\scripts\dev\Reset-PublicSpaDevInfrastructure.ps1 -ConfirmReset
```

---

## Helper script reference

### Infrastructure (`backend/scripts/dev/Inject-PublicSpaDevFailure.ps1`)

| `-Scenario` | Effect |
|---|---|
| `ShowHealth` | Print backend `/actuator/health` and `/actuator/health/readiness` status codes |
| `StopBackend` | Stop process listening on backend port from `.env.dev` / default 8080 |
| `StopDatabase` | `docker compose … stop postgres` |
| `StartDatabase` | `docker compose … start postgres` and wait healthy |
| `StopObjectStorage` | `docker compose … stop object-storage` |
| `StartObjectStorage` | `start object-storage` and wait healthy |
| `RestoreInfrastructure` | Start postgres, redis, object-storage; run bucket init |
| `ClearRateLimitKeys` | Delete local Redis keys matching `ikal:rate-limit:*` only |

### Public write drills (`IkalFoodsSPA/scripts/dev/Invoke-PublicWriteFailureDrills.ps1`)

| `-Scenario` | Effect |
|---|---|
| `ValidationAll` | POST invalid Contact, job application, CV grant, CV complete bodies |
| `ValidationContact` / `ValidationJobApplication` / `ValidationCvGrant` / `ValidationCvComplete` | Single write class |
| `RateLimitContact` | Exhaust contact form limit with synthetic posts (expects lowered limit or default 5) |
| `ShowCacheHeaders` | Print `Cache-Control` on sample published GETs |

```powershell
npm run failure:writes:local
npm run failure:writes:local -- -Scenario ValidationContact
npm run failure:writes:local -- -Scenario RateLimitContact -ContactAttempts 3
```

### Restore smoke (`IkalFoodsSPA/scripts/dev/Invoke-PublicSpaRestoreSmoke.ps1`)

```powershell
npm run failure:restore-smoke:local
npm run failure:restore-smoke:local -- -RestoreInfrastructure -SkipUnitPack
```

Scanner (V-004), CAPTCHA (V-005), offline browser steps (V-009/V-010), draft-preserving 5xx (V-008), and IFM unpublish (V-013) remain primarily manual or covered by the unit/IFM scripts named above.

---

## Cross-links

| Record | Path |
|---|---|
| Lifecycle start/stop | `HEALTH_AND_LIFECYCLE_COMMANDS.md` |
| Scanner outcomes | `CONDITIONAL_DEPENDENCIES.md` |
| Object storage | `INFRASTRUCTURE_AND_OBJECT_STORAGE.md` |
| Clean start + 503 evidence | `BACKEND_CLEAN_START_RUNBOOK.md` |
| Connectivity / proxy | `SPA_BACKEND_CONNECTIVITY.md` |
| IFM publish / unpublish | `IFM_PUBLIC_SPA_PUBLISH_OPERATIONS.md` |
| Contact acceptance | `../../design-system/CONTACT_ACCEPTANCE.md` |
| Job Application acceptance | `../../design-system/JOB_APPLICATION_ACCEPTANCE.md` |
| Operational checklist | `../traceability/LOCAL_DEV_OPERATIONAL_CHECKLIST.md` |
| Public API rate/cache notes | `../../../../backend/docs/api/PUBLIC_API.md` |

## Safety rules

1. Fake/resettable data only; never point `.env.dev` at production databases, buckets, or captcha secrets.
2. Prefer `stop` / `start` over `down --volumes` for failure drills.
3. After V-004 Mode B, V-005, or V-006 lowered limits, restore env defaults before normal feature work.
4. Clear rate-limit keys only on the local Compose Redis; never against shared environments.
5. Do not document or implement Public SPA workarounds that invent poll APIs, weaken public access, bypass rate limits, or bypass production CAPTCHA policy.
6. End every drill session with V-015 restore smoke; do not hand-repair the database.
