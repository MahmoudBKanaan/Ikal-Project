# Contact local acceptance (R-001–R-015)

## Scope

| Surface | Contract |
|---|---|
| Page content | `GET /api/v1/public/pages/contact` |
| Write | `POST /api/v1/public/contact-messages` (`submit_1`) |
| Privacy notice | `CUSTOMER_PRIVACY_NOTICE` when published |
| CAPTCHA (local) | Backend `public-form-captcha.enabled=false` by default → SPA `dev-not-required` |

## Gates

| ID | Check |
|---|---|
| R-001–R-006 | Content, channels, topics, schema fields, M3 form, privacy notice |
| R-007 | Local CAPTCHA mode when no site key + dev env; aligns with backend not-required |
| R-008 | Dev mode impossible in staging/production; banner + diagnostics marker (no token) |
| R-009 | Submit uses real `submit_1` via `runPublicWrite` (not a frontend mock) |
| R-010 | SubmitButton lock + write coalescing; no automatic retries |
| R-011 | Recoverable failures keep safe draft fields; CAPTCHA cleared |
| R-012 | Automated outcomes: success, 422 validation, 429, 5xx, spam honeypot block |
| R-013 | Contact PII never in URLs, local/session storage, diagnostics/analytics payloads |
| R-014 | Submitted messages visible in backend/IFM contact workflow (manual local check) |
| R-015 | Bilingual, a11y, M3 visual, privacy, local E2E acceptance |

## R-012 automated outcomes

| Outcome | Expected SPA behavior |
|---|---|
| Success (201) | Success panel; form PII cleared; no PII in URL |
| 422 validation | Field errors bound; safe draft kept |
| 429 rate limit | `data-submit-outcome="rate-limited"`; draft kept; explicit retry |
| 5xx | `data-submit-outcome="server"`; draft kept; no auto-retry |
| Spam honeypot | No API call; generic recovery; rule not disclosed in UI copy |

```powershell
npm run component -- --run src/features/contact-form/ContactForm
npm run unit -- --run src/features/contact-form/contact-privacy-safety
# Live backend drills: 400 validation, 429 rate limit, cache headers (V-006–V-007, V-009 probe)
npm run failure:writes:local -- -Scenario ValidationContact
# Browser offline / 5xx draft preserve / no-duplicate retry: LOCAL_FAILURE_INJECTION.md V-008–V-011
# Restore smoke after drills: npm run failure:restore-smoke:local (V-015)
```

## R-013 privacy boundaries (SPA)

- **URL**: `sourcePage` is always `/contact` (static). No query params carry name/email/phone/message.
- **Storage**: contact form does not write drafts to `localStorage` / `sessionStorage`.
- **Diagnostics**: only operation name, phase, status, request ID, duration — never bodies/tokens/PII.
- **Logs**: no `console` of form values in contact feature code.
- CAPTCHA tokens are discarded on failure and never preserved in safe-draft plans.

## R-014 — Viewing submissions (local / IFM)

After a successful local POST:

1. Ensure backend is running with the public API and a development database.
2. Submit from the Public SPA `/contact` (name + email or phone + message + privacy consent).
3. Confirm the row via one of:
   - **Backend / DB**: contact message table for status `NEW` (dev data only).
   - **IFM (Ikal Management SPA)**: contact / public-content workflow screens when enabled in the local management profile — open the new message without production PII.
4. Do not use production databases or real applicant/customer data.

Document the command you used in the local evidence register if claiming Local Dev Operational.

Operational sequence: **U-010** in
`docs/controlled/local-development/IFM_PUBLIC_SPA_PUBLISH_OPERATIONS.md`.


## R-015 shared acceptance

| Check | How |
|---|---|
| Arabic RTL | Language switch → `html[dir=rtl]`; labels, topics, privacy block mirror |
| English LTR | Same hierarchy |
| Keyboard | Tab through channels, fields, topics, consent, CAPTCHA region, submit |
| Screen reader | Form labels; error summary focus; success/error status panels |
| M3 visual | Filled fields, tonal surfaces, 44px channel actions |
| Privacy | Consent not preselected; published notice access; no PII in URL/storage/diagnostics |
| Local E2E | Real backend submit + R-014 visibility check |

## Local CAPTCHA notes

- Production/staging: provider required when site key present; never `isDevMode`.
- Local/dev/test without `VITE_CAPTCHA_SITE_KEY`: visible **DEV CAPTCHA** banner; token omitted for backend `notRequired()`.
- Diagnostics show `captcha.dev-mode` entries and a panel banner — never the token value.

## Y-009 operator steps

End-to-end local Contact exercise (dev CAPTCHA, privacy notice, queue visibility):  
`docs/controlled/local-development/OPERATOR_LOCAL_RUNBOOK.md` §4.

## Commands

```powershell
npm run unit -- --run src/entities/content/contact-projection src/features/contact-form src/shared/security
npm run component -- --run src/routes/contact src/features/contact-form
npm run dev
# open http://127.0.0.1:6001/contact with local backend
```
