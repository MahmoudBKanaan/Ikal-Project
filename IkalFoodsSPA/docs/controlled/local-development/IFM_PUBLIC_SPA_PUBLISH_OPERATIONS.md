# IFM ↔ Public SPA publication and recruitment (U-001–U-013)

- Record ID: IFM-PUB-001
- Status: Local operational runbook
- Scope: Fake/resettable development data only
- Authority: Backend `dev` profile, IFM `local-cookie` auth, Public SPA anonymous reads
- Related: `DEV_EPHEMERAL_DATASET.md`, ADR-048, `JOB_APPLICATION_MANAGEMENT_VISIBILITY.md`, `CONTACT_ACCEPTANCE.md`
- Operator index (Y-008 seed/publish): `OPERATOR_LOCAL_RUNBOOK.md` §3

---

## U-001 — Start Management SPA only when needed

Start IFM **only** to create, edit, or publish content / brands / jobs / legal / FAQ that the Public SPA must read, or to inspect contact/application queues after public writes. Daily Public SPA route work does **not** require IFM.

| Process | When | Command | Port |
|---|---|---|---:|
| Infrastructure + backend | Always for local API | Backend compose + `Start-PublicSpaDevBackend` | 8080 |
| Public SPA | Always for public verification | `npm run dev` in `IkalFoodsSPA` | 6001 |
| **IFM / Management SPA** | **Only for publish / queue / CV inspection** | `pnpm install --frozen-lockfile`; `pnpm dev:local` in `IkalMgmtSPA` | 6002 |

Stop IFM when the exercise ends. The Public SPA remains anonymously operational without it.

### Local IFM module flags (UI only — not permissions)

| Exercise | Flag keys (local only) | Routes |
|---|---|---|
| Home / pages / FAQ content | `publicContentEditor` | `/content` |
| Brands | `brandsManagement` | `/brands` |
| Jobs | `hiringPostEditor` | `/recruitment/jobs/...` |
| Applications list/detail | `applicationsList`, `applicationDetail` | `/recruitment/applications` |
| Audit | `auditEvents` (if available in local profile) | audit routes |

Never enable production feature flags from this runbook.

---

## U-002 — Dev authentication for IFM only

1. Backend profile: **`dev`** with cookie sessions enabled.
2. IFM: `VITE_AUTH_MODE=local-cookie`, `VITE_API_BASE_URL=http://localhost:8080`.
3. Sign-in: `POST /api/v1/auth/login` with seeded **LOCAL_PASSWORD** identity (`admin@ikal.test`).
4. Session: `GET /api/v1/auth/session`; credentials `include`; CSRF on mutations.
5. Passwords/tokens never go in Public SPA env files, URLs, or logs.

### Public SPA access rules (must not be weakened)

| Rule | Required state |
|---|---|
| Public routes | Anonymous |
| Public SPA env | No management credentials |
| Management APIs | Not called from Public SPA |
| CORS | Documented local origins only |

---

## U-003 — Bilingual Home content

1. IFM Content → page slug **`home`** (canonical).
2. Edit AR + EN; publish with confirmation.
3. Record marker string and version.

---

## U-004 — Public SPA reflects Home after cache revalidation

| Domain | Default stale | Acceptance path |
|---|---:|---|
| `page` / `brand` / `job` | **30s** | Wait ≥30s + soft re-nav, or hard reload |

```powershell
npm run ifm:verify:public-reads:local -- -HomeMarker "your-unique-marker"
```

---

## U-005 — Brand activate / deactivate

1. Create synthetic brand (`DEVU005…`); activate → public list includes code.
2. Deactivate with reason → public list excludes code; detail non-success / no draft leak.
3. Restore seed baseline when finished.

---

## U-006 — Job publish / close / unpublish

| Lifecycle | Public Careers | Public Job Detail |
|---|---|---|
| Draft | Hidden | Generic unavailable |
| Published | Visible | Readable |
| Closed / unpublished | Hidden | Generic unavailable (`revealCause: false`) |

---

## U-007 — Publish revised Privacy, Terms, applicant notice, contact notice, FAQ

Publish **current** versions through IFM content/legal workflows (or management APIs with `content.manage`). Confirm **anonymous** public current-version selection.

| Artifact | Public type / path | Confirm |
|---|---|---|
| Privacy | `GET /api/v1/public/legal-documents/PRIVACY_POLICY` | `version` + body marker |
| Terms | `GET /api/v1/public/legal-documents/TERMS_AND_CONDITIONS` | published only (draft Terms stay 404) |
| Applicant notice | `GET /api/v1/public/legal-documents/APPLICANT_PRIVACY_NOTICE` | Careers/apply consent |
| Contact notice | `GET /api/v1/public/legal-documents/CUSTOMER_PRIVACY_NOTICE` | Contact consent |
| FAQ | `GET /api/v1/public/pages/faq` | Q&A pairs + search |

```powershell
npm run ifm:verify:legal-faq:local -- -PrivacyMarker "p-marker" -FaqMarker "f-marker"
```

After publish: wait legal stale window (**15s** default) or hard-reload Public SPA `/privacy`, `/terms`, `/faq`.

---

## U-008 — IFM draft preview never appears on anonymous Public APIs

**Rule:** Public APIs return only **published/active** projections. IFM draft preview is management-authenticated and labeled not public.

### Checks (anonymous — no session cookie)

1. Create or leave a **DRAFT** page/legal/job with a unique marker string `DRAFT-ONLY-U008`.
2. Call public GETs (script below). Marker must be **absent** from every success body.
3. Draft job detail must not return success with draft fields.
4. Public SPA hard-reload of related routes must not show the marker.

```powershell
npm run ifm:verify:draft-isolation:local -- -DraftMarker "DRAFT-ONLY-U008"
```

### Must not

- Share IFM session with the Public SPA browser profile used for verification.
- Call management preview endpoints from the Public SPA.

---

## U-009 — Unpublish / deactivate → generic unavailable (no draft leak)

| Action | Public list | Public detail |
|---|---|---|
| Unpublish page (Home/FAQ) | N/A | Generic unavailable / non-success; **no** draft body |
| Archive legal document | N/A | `404` / generic unavailable; **no** prior version body unless still published as current |
| Deactivate brand | Excluded | Non-success; no inactive “almost public” page |
| Close / unpublish job | Excluded | One generic unavailable surface; **never** closed/draft/expired cause |

Confirm UI: `data-reveal-cause="false"` on careers job unavailable; legal/FAQ use generic `routes.unavailable.*` copy.

```powershell
# After close/unpublish of known ids:
npm run ifm:verify:public-reads:local -- -ExpectJobId "<uuid>" -JobMustBeUnavailable
npm run ifm:verify:public-reads:local -- -ExpectBrandCode "DEVU005" -BrandMustBeAbsent
```

---

## U-010 — Contact message → local management queue / DB

1. Public SPA `/contact`: submit with fake PII only (`Sara Test`, `sara@example.test`, message, consent).
2. Note success (no reference number promised in UI).
3. Confirm arrival via **one** of:
   - IFM contact-message queue (`content.contact_message.read`) when content UI exposes it.
   - Management list API: contact messages endpoint under content module.
   - Dev DB: contact_messages / equivalent table — status **`NEW`**, synthetic row only.
4. Do not open production DBs. Mask or omit message body in evidence screenshots if policy requires.

Permissions: `content.contact_message.read` (queue). Detail may be further restricted — follow IFM content README.

---

## U-011 — Application submit → masked list + permissioned detail/CV

1. Public SPA: apply to a **published** job with **clean** CV (ordinary filename; not `pending-` / `rejected-` / `failure-`).
2. Note public receipt `{ id, jobPostId, status, submittedAt }` (no PII).
3. IFM (flags on): Applications list — **masked** email/phone; no raw contacts, no CV bytes.
4. Detail with `recruitment.application.read`: applicant fields + `cvFileId`.
5. CV: `GET /api/v1/files/{cvFileId}/download-url` — short-lived; open once; do not store URL.
6. Full steps: `docs/design-system/JOB_APPLICATION_MANAGEMENT_VISIBILITY.md`.

---

## U-012 — Audit evidence for sensitive reads and CV downloads

When audit endpoints are available to the local admin:

| Action | Expected audit signal (backend contract) |
|---|---|
| Application detail (PII) | `recruitment.application.pii.read` (or typed equivalent) |
| Sensitive file / CV download | `sensitive_file_downloaded` (AUDIT_LOGGING.md) |
| Content / legal publish | Public content publication / legal-document change events |

### Local confirmation

1. Perform U-011 detail open + CV download once.
2. IFM Audit Events (`audit.read`) **or** `GET /api/v1/audit/events` with filters.
3. Confirm events exist with **safe** details only (no passwords, CV content, raw PII dumps).
4. If audit UI is still flag-gated, record “API/DB evidence” path and mark UI N/A.

Never paste full audit `details_json` containing accidental PII into tickets.

---

## U-013 — Complete IFM → backend → Public SPA test sequence

Run in order on a clean or freshly seeded dev database:

| Step | Tickets | Actions |
|---:|---|---|
| 0 | — | Start infra + backend; Public SPA `npm run dev` |
| 1 | U-001, U-002 | Start IFM only now; `local-cookie` login as `admin@ikal.test` |
| 2 | U-003, U-004 | Publish Home AR/EN marker; revalidate Public SPA `/` |
| 3 | U-005 | Activate brand; confirm public list; deactivate; confirm absence |
| 4 | U-006 | Publish job; confirm Careers/Detail; close; generic unavailable |
| 5 | U-007 | Publish Privacy, Terms (if ready), applicant + contact notices, FAQ markers |
| 6 | U-008 | Leave draft with marker; `ifm:verify:draft-isolation:local` |
| 7 | U-009 | Unpublish/deactivate fixtures; confirm no draft leak |
| 8 | U-010 | Public Contact submit; confirm IFM/DB queue |
| 9 | U-011 | Public apply + clean CV; IFM masked list + detail + CV grant |
| 10 | U-012 | Confirm audit events for PII read / CV download |
| 11 | U-001 | **Stop IFM**; re-seed baseline if disposable data remains |

### Master commands

```powershell
# Anonymous public verification (no IFM cookies)
npm run contract:smoke:local
npm run ifm:verify:public-reads:local
npm run ifm:verify:legal-faq:local
npm run ifm:verify:draft-isolation:local -- -DraftMarker "DRAFT-ONLY-U008"
```

---

## Evidence table

| ID | Result | Command / URL | Notes | Date |
|---|---|---|---|---|
| U-001 | | IFM only when needed | | |
| U-002 | | local-cookie | Public SPA anonymous | |
| U-003 | | Home publish | Marker: | |
| U-004 | | 30s / hard reload | | |
| U-005 | | Brand lifecycle | | |
| U-006 | | Job lifecycle | | |
| U-007 | | Legal + FAQ versions | | |
| U-008 | | draft-isolation script | | |
| U-009 | | unpublish checks | no cause leak | |
| U-010 | | Contact → queue | | |
| U-011 | | Apply → IFM list/detail/CV | | |
| U-012 | | Audit events | | |
| U-013 | | Full sequence completed | | |

## Safety

- Fake/resettable data only.
- Restore with `Seed-DevDataset` / clean-start runbook.
- Public SPA remains unauthenticated; never share IFM session for “public” verification.
