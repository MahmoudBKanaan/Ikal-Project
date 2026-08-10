# Careers & Job Detail local acceptance (Q-001–Q-015)

## Scope

| Route | API |
|---|---|
| `/careers` | `GET /api/v1/public/jobs` (`query` only) |
| `/careers/:jobId` | `GET /api/v1/public/jobs/{id}` |
| Privacy access | `GET /api/v1/public/legal-documents/APPLICANT_PRIVACY_NOTICE` |

## Contract note (M-010)

OpenAPI list defines **only** optional `query`. Client-side jobType chips + load-more window the fetched list. URL keeps `query`, `jobType`, `page` for return navigation (Q-008).

## List gates

| ID | Check |
|---|---|
| Q-001–Q-007 | Search, chips, cards, empty/loading/retry/load-more |
| Q-008 | URL preserves query/filter/page; scroll Y restored from session |
| Q-014 | `ApplicantPrivacyAccess` loads published notice title when available |

## Job Detail gates

| ID | Check |
|---|---|
| Q-009–Q-012 | get + summary/sections; Apply only when applicable |
| Q-013 | One `data-surface="job-generic-unavailable"` for closed/unpublished/expired/missing/guessed — `data-reveal-cause="false"` |
| Q-014 | Applicant privacy access from `APPLICANT_PRIVACY_NOTICE` |

## Shared acceptance (Q-015)

| Check | How to verify |
|---|---|
| Arabic RTL | Language switch → `html[dir=rtl]`; headings/cards/privacy block mirror |
| English LTR | Same hierarchy and landmarks |
| Keyboard | Tab search, chips, job actions, Apply, privacy link, back |
| Screen reader | Single `h1`; section `h2`; unavailable announced as status; privacy region labeled |
| M3 visual | Elevated job cards, tonal privacy surface, filled Apply |
| Local backend | Seed active jobs + applicant privacy notice; open `/careers` and a real job id |

## Commands

```powershell
npm run unit -- --run src/entities/job
npm run component -- --run src/routes/careers
npm run dev
# http://127.0.0.1:6001/careers
# http://127.0.0.1:6001/careers/{jobId}
# http://127.0.0.1:6001/careers/not-a-real-id  → generic unavailable
```
