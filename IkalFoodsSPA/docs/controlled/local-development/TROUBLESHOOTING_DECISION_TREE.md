# Troubleshooting decision tree (Y-014)

- Record ID: OPS-Y-014
- Status: Documented
- Scope: Local Public SPA stack (fake/resettable data)
- Related: `LOCAL_LOG_LOCATIONS.md` (Y-012), `OPERATOR_LOCAL_RUNBOOK.md` §6 (Y-011), `npm run health:local` (Y-005)

Start every investigation with:

```powershell
Set-Location ${IKAL_WORKSPACE}\IkalFoodsSPA
npm run health:local
```

Then follow the branch that matches the symptom.

---

## Tree A — SPA cannot load

```text
SPA cannot load (blank page / connection refused / Vite error)
│
├─ Browser cannot open http://127.0.0.1:6001/
│  ├─ health: Port Public SPA 6001 DOWN
│  │  → Run: npm run dev
│  │  → If "Port already in use": stop other Vite or free 6001 (PORT_REGISTER.md)
│  └─ Vite terminal shows compile error
│     → Fix TypeScript/build error in terminal output
│
├─ Page loads shell but white main / crash boundary
│  ├─ Browser console: React error boundary ("تعذر تشغيل الصفحة")
│  │  → Check last deploy/build; restart npm run dev
│  │  → Open API diagnostics (dev) for route.render / application.render errors
│  └─ Infinite loading skeletons
│     → Go to Tree B (API unreachable) or Tree C (empty content)
│
└─ Wrong host (localhost vs 127.0.0.1) CORS-only issues
   → Prefer 127.0.0.1:6001 with VITE_API_BASE_URL=/ (proxy mode)
```

**Logs:** Vite terminal · browser Console · `LOCAL_LOG_LOCATIONS.md` §2.

---

## Tree B — API unreachable

```text
API unreachable (proxy errors, network panels, readiness fail)
│
├─ health: Backend readiness DOWN / Port 8080 DOWN
│  → Start: backend\scripts\dev\Start-PublicSpaDevBackend.ps1
│  → Watch Spring terminal until readiness UP
│
├─ health: Postgres/Redis ports DOWN
│  → backend\scripts\dev\Start-PublicSpaDevInfrastructure.ps1
│  → docker ps; docker logs <postgres|redis>
│
├─ Vite: "http proxy error: /api/..." ECONNREFUSED
│  → Backend not on DEV_BACKEND_ORIGIN (default 127.0.0.1:8080)
│  → $env:DEV_BACKEND_ORIGIN='http://127.0.0.1:8080'; npm run dev
│
├─ Browser Network: CORS error to :8080
│  → You are in direct-origin mode; switch VITE_API_BASE_URL=/ OR fix CORS_ALLOWED_ORIGINS + restart backend
│  → npm run cors:verify:local
│
└─ readiness 503 while port listens
   → Dependency down (often DB): Inject ShowHealth / StartDatabase
   → Full wipe only if corrupt: npm run reset:local -- -ConfirmReset
```

**Logs:** Spring console · Vite proxy lines · `docker logs` · actuator JSON.

---

## Tree C — Empty / missing content

```text
Empty content (no brands, no jobs, unavailable page, generic unavailable)
│
├─ Network: GET /api/v1/public/... returns 404 / success false
│  ├─ Seed missing or wiped
│  │  → backend\scripts\dev\Seed-DevDataset.ps1
│  │  → or npm run reset:local -- -ConfirmReset then start backend
│  └─ Content never published
│     → IFM publish (U-003–U-007) then hard reload / wait cache stale
│     → npm run ifm:verify:public-reads:local
│
├─ Network: 200 but SPA shows empty list
│  → Acceptable for zero active brands/jobs; publish or seed
│  → Filters on Careers/Brands clearing match set
│
├─ Legal / contact consent blocked ("notice required")
│  → Publish CUSTOMER_PRIVACY_NOTICE / PRIVACY_POLICY / APPLICANT_PRIVACY_NOTICE
│  → npm run ifm:verify:legal-faq:local
│
└─ Stale cached "published" after IFM unpublish
   → Hard reload; wait legal ~15s / page ~30s; V-013
```

**Logs:** Network response envelopes · IFM publish confirmation · SQL only if necessary (no PII paste).

---

## Tree D — CV upload failure

```text
CV upload failure (grant / PUT / complete / scan)
│
├─ Cannot get upload grant (POST upload-request fails)
│  ├─ 429 rate limit → wait or ClearRateLimitKeys / Y-006
│  ├─ 400 validation → file type/size (PDF/DOC/DOCX, max contract size)
│  ├─ Network offline → restore network; no auto-retry
│  └─ Backend/storage health DOWN → fix infra (Tree B)
│
├─ Grant OK; browser PUT to :10000 fails
│  ├─ Port MinIO 10000 DOWN → start object-storage profile
│  ├─ CORS on MinIO → OBJECT_STORAGE_CORS_ALLOWED_ORIGINS includes SPA origin
│  ├─ 403 expired signature → re-select file (new grant); do not log URL
│  └─ Wrong endpoint in signed URL → OBJECT_STORAGE_ENDPOINT=http://localhost:10000
│
├─ PUT OK; complete fails
│  ├─ One-time token already used → upload again (S-017)
│  └─ Metadata HEAD fails → INTERNAL_ENDPOINT / bucket init
│
└─ Complete OK but SPA blocks submit
   ├─ Filename pending-* → expected PENDING (no poll API)
   ├─ rejected-* / infected-* → choose different file
   ├─ failure-* → scan failed UI
   └─ Ordinary name still not CLEAN → DEV_SCANNER_DEFAULT_OUTCOME / restart backend
```

**Logs:** SPA Network (status only) · MinIO docker logs · backend complete operation · **never** signed URL strings (Y-013).  
Scanner matrix: `CONDITIONAL_DEPENDENCIES.md` / `JOB_APPLICATION_ACCEPTANCE.md`.

---

## Tree E — Contact or application submission failure

```text
Application / Contact submit failure
│
├─ Contact
│  ├─ Legal notice gate visible → publish privacy notice (Tree C)
│  ├─ Validation field errors → fix required name/message/email-or-phone
│  ├─ data-submit-outcome=rate-limited → wait / clear Redis keys
│  ├─ server / 5xx → check backend logs; draft kept; manual retry only
│  ├─ Success never shows but Network 201 → UI bug; check diagnostics submit_1
│  └─ CAPTCHA 502 when PUBLIC_FORM_CAPTCHA_ENABLED=true without provider → set false (V-005)
│
└─ Job application
   ├─ Job unavailable panel → job closed/unpublished (generic; no cause leak)
   ├─ Submit disabled → missing clean CV, consent, or captcha unavailable
   ├─ 429 → rate limit (same as contact)
   ├─ 400 validation → field binding; safe draft preserved
   └─ 201 / success panel → verify IFM masked list (U-011); no PII in URL
```

**Logs:** `data-submit-outcome` attribute · Network status + request id · backend validation codes · IFM queue (masked).

---

## Cross-cutting quick actions

| Action | Command |
|---|---|
| Health summary | `npm run health:local` |
| Restore after drills | `npm run failure:restore-smoke:local` |
| Destructive clean stack | `npm run reset:local -- -ConfirmReset` |
| CORS proof | `npm run cors:verify:local` |
| Public read proof | `npm run ifm:verify:public-reads:local` |

---

## When to stop and reset (Y-006)

Use a full reset only if:

- Flyway/history is corrupted  
- Seed data is irrecoverably mixed  
- Redis rate-limit state blocks all work and clear-keys failed  
- MinIO bucket state is inconsistent after manual tampering  

Otherwise prefer targeted start/stop and V-015 restore smoke.
