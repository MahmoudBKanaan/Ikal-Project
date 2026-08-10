# Job Application local acceptance (S-001–S-022)

## Scope

`/careers/:jobId/apply` — focused shell (no public bottom navigation).

## Gates

| ID | Check |
|---|---|
| S-001 | `data-public-nav="absent"`; shell `application`; not in bottom nav destinations |
| S-002 | `usePublicJob` + mount `refetch`; unavailable job → generic panel, no form |
| S-003 | Steps: personal → details/CV → review/consent |
| S-004 | Fields only from OpenAPI write shape (+ local recruitment consent / CV) |
| S-005 | Filled M3 fields, tonal review card, ApplicationStepper, elevated primary |
| S-006 | `data-ephemeral-draft="memory-only"`; no local/session storage |
| S-007 | Temporary progress warning status region |
| S-008 | CV constraints from local contract: PDF/DOC/DOCX, MIME allowlist, max 10 MB |
| S-009 | Local validation usability-only (`securityAccepted: false`) |
| S-010 | `POST .../cv/upload-request` via generated `create` + `runPublicWrite` |
| S-011 | Browser `PUT` to signed `upload.uploadUrl` with grant headers |
| S-012 | `POST .../cv/upload-request/{id}/complete` with one-time token |
| S-013 | Scan status from completion receipt only; no invented poll API |
| S-014 | Dev scanner scenarios: clean, pending, rejected, failure |
| S-015 | Submit requires `hasBackendApprovedCleanCv` |
| S-016 | Remove/replace clears attachment; no retained grant tokens |
| S-017 | Duplicate complete blocked; submit lock + write coalesce |
| S-018 | Published `APPLICANT_PRIVACY_NOTICE` title/version/body |
| S-019 | Recruitment consent unchecked by default; `data-consent-scope=recruitment-only`; no marketing opt-in |
| S-020 | `CaptchaField` + `resolveCaptchaSession` (dev-not-required when backend captcha disabled) |
| S-021 | Scenario tests: validation, consent, pending, rejected, interrupt, retry, 429, offline, 5xx, success, clear |
| S-022 | Management visibility documented for IFM/backend list/detail/CV download |

## Dev scanner (S-014)

| Filename | Scan | File |
|---|---|---|
| ordinary | CLEAN | ACTIVE |
| `pending-*` | PENDING | PENDING |
| `rejected-*` / `infected-*` | INFECTED | REJECTED |
| `failure-*` / `failed-*` | FAILED | QUARANTINED |

Operator drills for backend-down, DB-down, MinIO mid-upload, scanner, CAPTCHA, rate limits, validation, 5xx draft preserve, offline cache/writes, no-duplicate retries, locale isolation, unpublish revalidation, safe diagnostics, restore smoke: `docs/controlled/local-development/LOCAL_FAILURE_INJECTION.md` (V-001–V-015).

## Y-009 operator steps

Contact + Job Application with dev CAPTCHA, MinIO signed upload, and deterministic scanner filenames:  
`docs/controlled/local-development/OPERATOR_LOCAL_RUNBOOK.md` §4.

## Management visibility (S-022)

See [JOB_APPLICATION_MANAGEMENT_VISIBILITY.md](./JOB_APPLICATION_MANAGEMENT_VISIBILITY.md).

## Commands

```powershell
npm run unit -- --run src/features/job-application
npm run component -- --run src/routes/careers/job-application
```
