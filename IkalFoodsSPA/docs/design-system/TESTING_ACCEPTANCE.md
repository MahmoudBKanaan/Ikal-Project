# Automated test acceptance (X-001–X-020)

- Record ID: TEST-X-001
- Scope: Public SPA unit + component + contract + local-backend E2E + visual + a11y + evidence (fake/resettable fixtures for units; real local backend for integration scenarios)

## Pack map

| Ticket | Focus | Primary locations |
|---|---|---|
| **X-001** | Locale, direction, navigation active state, token mapping, error normalization | `locale.test.ts`, `public-navigation.test.ts`, `error-mapping.test.ts`, `form-errors.test.ts`, `scripts/design-system/design-tokens.test.mjs` |
| **X-002** | M3 buttons, cards, fields, chips, sheets, dialogs, navigation, state panels | `m3-primitives.component.test.tsx`, `m3-forms-shell.component.test.tsx`, `design-patterns.component.test.tsx`, `content-primitives.component.test.tsx`, `feature-components.component.test.tsx` |
| **X-003** | Brand lists with 0 / 1 / 4 / >4 records | `brand-list-model.test.ts` (`X-003 brand list counts`) |
| **X-004** | Careers search, filter, sort, paging, query serialization | `jobs-query.test.ts`, `careers-list-model.test.ts` |
| **X-005** | Form validation, error summary focus, field associations | `contact-form-schema.test.ts`, `form-errors.test.ts`, `ContactForm.component.test.tsx`, `m3-forms-shell` / `feature-components` FormErrorSummary cases |
| **X-006** | Contact duplicate prevention and safe retry | `contact-submission.test.ts` (`X-006`), `response-policy.test.ts` write coalesce |
| **X-007** | CV upload + scanner state machine | `cv-upload-api.test.ts`, `cv-grant-lifecycle.test.ts`, `dev-scanner-scenarios.test.ts` |
| **X-008** | Legal text controls and FAQ disclosure semantics | `feature-components.component.test.tsx` (`X-008` / M-019) |
| **X-009** | Cache separation by locale and route parameters | `cache-and-query.test.ts` (`X-009`) |
| **X-010** | Generated client vs OpenAPI snapshot | `generated-client-current.test.ts` + **`npm run api:check-generated`** + `npm run typecheck:generated` |
| **X-011** | Contract tests for every stable SPA error code | `stable-error-contracts.test.ts` |
| **X-012** | No management / customer-self / provider-webhook API calls | `public-api-boundary.test.ts` |
| **X-013** | Contact and applicant bodies never cached or written to diagnostics/logs | `pii-cache-log-safety.test.ts`, `contact-privacy-safety.test.ts`, `diagnostics.test.ts` |
| **Y-013** | Debug logs never include form bodies, CV URLs, tokens, or PII | `safe-debug-log.test.ts` (source scan + sanitizer) |
| **X-014** | E2E against running local backend (not mocks only) | `e2e/local-backend.spec.ts`, `e2e/local-integration.spec.ts` |
| **X-015** | Complete route suite Arabic RTL and English LTR | `e2e/bilingual-routes.spec.ts` |
| **X-016** | Local E2E: publication, brands, jobs, contact, CV/scan, application | `e2e/local-scenarios.spec.ts` |
| **X-017** | Visual regression — retained routes + principal M3 states | `e2e/visual-regression.spec.ts` |
| **X-018** | Automated a11y + manual keyboard / screen-reader acceptance | `A11Y_KEYBOARD_SR_ACCEPTANCE.md`, `e2e/visual-a11y.spec.ts`, `e2e/sr-smoke.spec.ts` |
| **X-019** | Clean reset, restart services, entire automated suite | `scripts/dev/Invoke-PublicSpaFullSuite.ps1` |
| **X-020** | Archive reports, screenshots, OpenAPI checksum, git commits | `scripts/dev/Archive-LocalCompletionEvidence.ps1`, `docs/controlled/evidence/local-completion/` |

## Commands

```powershell
Set-Location .\IkalFoodsSPA

# Unit packs X-001, X-003–X-007, X-009–X-013
npm run unit:x-pack
npm run unit:x-pack-2
npm run unit:x-pack-3

# Component packs X-002, X-005, X-008
npm run component:x-pack

# X-010 full regenerate hash check (authoritative)
npm run api:check-generated
npm run typecheck:generated

# X-014 / X-015
npm run e2e:local-backend
npm run e2e:bilingual
npm run e2e:x-pack

# X-016 local scenarios (backend + seed required for hard asserts)
npm run e2e:scenarios

# X-017 visual regression (update baselines after intentional design changes)
npm run e2e:visual
npm run e2e:visual:update

# X-018 automated a11y pack + manual checklists
npm run a11y:x-pack
# Manual: docs/design-system/A11Y_KEYBOARD_SR_ACCEPTANCE.md

# X-019 full suite (optional -ConfirmReset -StartServices)
npm run suite:full:local -- -StartServices

# X-020 archive evidence
npm run evidence:archive:local

# Full suites
npm run unit
npm run component
npm run e2e
```

## Notes

- OpenAPI jobs list currently serializes **only** `query`; client-side filter/sort/page are URL-state only until the contract expands (CONTRACT-NOTE).
- Brand “more than four” proves the list model does not hard-cap at four records.
- Contact writes never auto-retry; in-flight `contact.submit` is coalesced (X-006).
- CV scan interpretation uses the **completion receipt only** — no public poll API (X-007).
- X-010 unit pack guards presence/exports; `api:check-generated` is the full hash equality gate against `contracts/openapi/ikal-public-api-v1.json`.
- X-012 scans generated SDK URLs, OpenAPI snapshot paths, and non-generated SPA source for forbidden management/customer-self/webhook surfaces.
- X-013 proves never-cache domains for contact/application/applicant-pii, refuses query options for those domains, and proves diagnostics allowlist cannot store body/PII fields.
- X-014 skips hard assertions when `/actuator/health/readiness` is not UP; when ready it asserts real `/api/v1/public/**` traffic through the Vite proxy (no Playwright API mocks).
- X-015 walks the principal route inventory in default Arabic RTL, then English LTR via in-page language switch (both public and application shells expose `LanguageSwitch`).
- X-016 exercises publication reads, brand detail, job detail/apply shell, contact write, and CV upload → scan → application submit against the live local stack.
- X-017 default mode writes evidence PNGs under `test-results/visual-x017/` (design-system + shells offline; public routes require readiness). Strict pixel compare: `$env:VISUAL_STRICT='1'; npm run e2e:visual:update` then `npm run e2e:visual:strict`.
- X-018 gate = automated pack green + manual keyboard/SR checklists + zero open critical/serious defects.
- X-019 may wipe **fake** Compose volumes only when `-ConfirmReset` is passed; never point at production.
- X-020 writes a timestamped bundle under `docs/controlled/evidence/local-completion/runs/`.
