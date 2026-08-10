# Local Dev Operational Checklist

- Record ID: LOCAL-DEV-001
- Status: Adopted / Gate
- Recorded date: 2026-08-01
- Owner: Frontend Lead, Backend/API Owner, and QA Lead
- Final gate: **Local Dev Operational** - not Production Ready
- System boundary: Backend dev profile, database, required local infrastructure, Public SPA, and IFM only where needed to create or publish SPA content.
- Data boundary: Fake or resettable development data only; no production PII, secrets, files, tokens, databases, backups, or provider credentials.

The local design rule is Ikal Heritage Premium implemented through Material 3 methods: tonal surfaces, elevation, state layers, positive semantic colors, and business-oriented icons. Material 3 supplies the component/interaction method and does not replace the adopted Ikal palette or brand character.

## How to use this checklist

- [ ] Complete tasks in dependency order. A later route task is not complete while its local backend contract, seed data, or development adapter is missing.
- [ ] Use real local backend APIs for final acceptance. Mocks remain useful for component tests but do not satisfy local operationality.
- [ ] Mark a conditional task `Not Applicable` only when the running development profile and a recorded decision prove it is not required.
- [ ] Keep all development data fake and resettable. Never copy production databases, applicant files, messages, credentials, or secrets into local development.
- [ ] Keep production-only work explicitly separate from the local-development gate.
- [ ] Reproduce every completion claim from a clean clone using the documented local runbook; undocumented workstation state does not count.

## Local completion definition

- [ ] A clean workstation starts the required local infrastructure, backend development profile, and Public SPA from documented commands.
- [ ] IFM is started only when required to create or publish SPA content; the Public SPA remains operationally anonymous (U-001).
- [ ] IFM uses documented `local-cookie` / LOCAL_PASSWORD auth only; Public SPA access rules are not weakened (U-002).
- [ ] Bilingual Home content can be published from IFM and appears on Public SPA after normal cache revalidation (U-003, U-004).
- [ ] Brand activate/deactivate and job publish/close are confirmed on Public SPA careers/brands routes (U-005, U-006).
- [ ] Privacy, Terms, applicant/contact notices, and FAQ current versions publish and appear (U-007).
- [ ] IFM draft markers never appear on anonymous public APIs (U-008); unpublish/deactivate is generic unavailable (U-009).
- [ ] Contact submit reaches local IFM/DB queue (U-010); application submit shows masked list + permissioned detail/CV (U-011).
- [ ] Sensitive reads / CV downloads leave expected local audit evidence when implemented (U-012).
- [ ] Full IFM→backend→Public SPA sequence documented and executable (U-013).
- [ ] The SPA reads backend-owned published content, brands, jobs, legal documents, FAQs, and state from local APIs.
- [ ] Contact and Job Application complete end to end through development-only anti-abuse, private storage, and scanner controls.
- [ ] Arabic RTL and English LTR pass.
- [ ] Accessibility checks pass.
- [ ] Mobile visual/keyboard gates pass (W-001–W-016): viewports through contrast, zoom/text/diacritic clip, fixed-nav clearance, AR/EN SR smoke, and **zero open critical/serious** defects — `docs/design-system/VISUAL_A11Y_ACCEPTANCE.md` / `npm run e2e -- e2e/visual-a11y.spec.ts` / `npm run e2e -- e2e/sr-smoke.spec.ts` / `docs/controlled/evidence/accessibility/A11Y_DEFECT_LOG.md`.
- [ ] The approved Material 3 hybrid visual-quality review passes.
- [ ] Loading, empty, unavailable, recoverable error, offline, disabled, success, and rate-limit states pass where applicable.
- [ ] Controlled failure injection drills pass (V-001–V-015): infrastructure/write/offline failures, no-duplicate retries, locale cache isolation, unpublish revalidation, safe errors/diagnostics, and post-drill restore smoke without manual DB repair — see `docs/controlled/local-development/LOCAL_FAILURE_INJECTION.md`.
- [ ] Clean-clone setup documented and executable (Y-001): `docs/controlled/local-development/LOCAL_SETUP_GUIDE.md`.
- [ ] Environment variables classified public / development-only / secret (Y-002): `ENVIRONMENT_VARIABLES.md`.
- [ ] Local start order documented (Y-003) and daily start works (Y-004): `LOCAL_START_ORDER.md` / `npm run start:local`.
- [ ] One-command health summary works (Y-005): `npm run health:local`.
- [ ] Development data reset and service restart procedures pass (Y-006 one-command: `npm run reset:local -- -ConfirmReset` — see `docs/controlled/local-development/OPERATOR_LOCAL_RUNBOOK.md`).
- [ ] Operator procedures documented and executable (Y-006–Y-011): clean reset, OpenAPI/client regen, seed/IFM publish, Contact/Job Application CAPTCHA+scanner, failure triggers, common troubleshooting — `OPERATOR_LOCAL_RUNBOOK.md`.
- [ ] Log locations known (Y-012): `LOCAL_LOG_LOCATIONS.md`.
- [ ] Debug/diagnostics never leak form bodies, CV URLs, tokens, or PII (Y-013): `npm run unit:x-pack-3`.
- [ ] Troubleshooting decision tree available (Y-014): `TROUBLESHOOTING_DECISION_TREE.md`.
- [ ] Peer walkthrough gaps recorded and closed (Y-015/Y-016): `PEER_WALKTHROUGH_GAPS.md` (G-008 operator re-verify optional).
- [ ] Required automated tests pass (including X-001–X-020 packs: `npm run unit:x-pack`, `npm run unit:x-pack-2`, `npm run unit:x-pack-3`, `npm run component:x-pack`, `npm run contract:x-pack`, `npm run e2e:x-pack`, `npm run e2e:scenarios`, `npm run e2e:visual`, `npm run a11y:x-pack` — see `docs/design-system/TESTING_ACCEPTANCE.md`).
- [ ] Local E2E scenarios pass for publication, brands, jobs, contact, CV/scan, application (X-016): `npm run e2e:scenarios`.
- [ ] Visual regression baselines accepted for retained routes + principal M3 states (X-017): `npm run e2e:visual`.
- [ ] Automated a11y + manual keyboard/SR acceptance complete (X-018): `npm run a11y:x-pack` + `docs/design-system/A11Y_KEYBOARD_SR_ACCEPTANCE.md`.
- [ ] Clean reset / restart / full suite procedure executed when claiming local completion (X-019): `npm run suite:full:local -- -StartServices` (use `-ConfirmReset` only for destructive fake-data wipe).
- [ ] Local completion evidence archived (X-020): `npm run evidence:archive:local` → `docs/controlled/evidence/local-completion/`.
- [ ] Production-only work and unresolved production gates remain explicitly identified and separate.
- [ ] Production deployment, final legal approval, real providers, WAF, production monitoring, production domains, rollback readiness, and go-live approval remain explicitly excluded.

## Evidence record

| Gate | Result | Evidence/command | Owner | Date |
|---|---|---|---|---|
| Clean-workstation startup | **PASS** (Z-001–Z-006) | `docs/controlled/evidence/tests/Z-LOCAL-STACK-VERIFICATION-2026-08-03.md` / `npm run reset:local -- -ConfirmReset` + `Start-PublicSpaDevBackend` + `npm run dev` | Verification session | 2026-08-03 |
| Local APIs and seeded data | **PASS** | Flyway v147 + seed fixtures; `npm run contract:smoke:local`; public home/brands | Verification session | 2026-08-03 |
| Routes + refresh + real content + M3 + bilingual + Contact/Apply | **PASS** (Z-007–Z-013) | `npm run e2e:z-pack` / `docs/controlled/evidence/tests/Z-007-013-ACCEPTANCE-2026-08-03.md` | Verification session | 2026-08-03 |
| Management observability + safe unavailable + failure packs + full tests + secrets + restart | **PASS** (Z-014–Z-019) | `docs/controlled/evidence/tests/Z-014-020-CLOSURE-2026-08-03.md` | Verification session | 2026-08-03 |
| Local operational declaration (not production-ready) | **DECLARED** (Z-020) | `docs/controlled/evidence/release/LOCAL_OPERATIONAL_DECLARATION.md` | Frontend / Backend / QA | 2026-08-03 |
| Published read flows | **PASS** (covered Z-008) | `npm run e2e:z-pack` / public API home/brands/jobs | Verification session | 2026-08-03 |
| IFM publish + recruitment (U-001–U-013) | Documented / optional for anonymous Public SPA | `docs/controlled/local-development/IFM_PUBLIC_SPA_PUBLISH_OPERATIONS.md` | | 2026-08-03 |
| Contact end to end | **PASS** (Z-012) | `npm run e2e:z-pack` | Verification session | 2026-08-03 |
| Job Application/upload/scan end to end | **PASS** (Z-013) | `npm run e2e:z-pack` (clear rate-limit keys if 429) | Verification session | 2026-08-03 |
| Arabic RTL / English LTR | **PASS** (Z-011) | `npm run e2e:z-pack` / bilingual routes | Verification session | 2026-08-03 |
| Accessibility | **PASS** | `npm run a11y:x-pack` (19 pass / 7 soft-skip) | Verification session | 2026-08-03 |
| Visual/a11y W-001–W-016 | **PASS** (soft-skips without CMS paint OK) | `e2e/visual-a11y.spec.ts`; `e2e/sr-smoke.spec.ts` | Verification session | 2026-08-03 |
| Material 3 hybrid visual quality | **PASS** (Z-009/Z-010) | `npm run e2e:z-pack` | Verification session | 2026-08-03 |
| Network/error states | **PASS** (Z-016) | unit/component ContactForm 422/429/5xx; response-policy | Verification session | 2026-08-03 |
| Failure injection V-001–V-015 | Documented | `LOCAL_FAILURE_INJECTION.md`; `ClearRateLimitKeys` exercised | Verification session | 2026-08-03 |
| Reset and restart | **PASS** (Z-019) | stop/start infra scripts + `health:local` | Verification session | 2026-08-03 |
| Automated tests | **PASS** (Z-017) | unit/component/contract/e2e/a11y packs | Verification session | 2026-08-03 |
| Production-only separation | **PASS** (Z-018) | no prod secrets required; declaration non-prod | Verification session | 2026-08-03 |
| Clean-clone runbook reproducibility | **PASS** (Y + Z runbooks) | `LOCAL_SETUP_GUIDE.md`; `OPERATOR_LOCAL_RUNBOOK.md` | Verification session | 2026-08-03 |

## Local write acceptance

Contact and Job Application may use explicit dev adapters, test modes, or emulators without implying production readiness. Acceptance still requires the real local public API boundary, representative success/failure/retry/replay behavior, fake/resettable data, and documented startup/reset/test commands.

## Declaration

- Local Dev Operational result: Not achieved
- Open blockers: TBD
- Frontend Lead/date: TBD
- Backend/API Owner/date: TBD
- QA Lead/date: TBD
