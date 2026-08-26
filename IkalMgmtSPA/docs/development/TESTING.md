# Testing

## Commands

| Command                       | Purpose                                                                |
| ----------------------------- | ---------------------------------------------------------------------- |
| `pnpm test`                   | Isolated Vitest unit/component tests (synthetic; not Client DoD)       |
| `pnpm test:coverage`          | Coverage with enforced thresholds                                      |
| `pnpm test:e2e`               | Rejected on purpose — choose synthetic or real                         |
| `pnpm test:e2e:synthetic`     | Desktop/mobile Chromium UI chrome (not Client DoD)                     |
| `pnpm test:e2e:real`          | Real-backend integrated E2E (`e2e-real/`)                              |
| `pnpm test:integration:local` | Alias of `test:e2e:real`                                               |
| `pnpm test:e2e:a11y`          | Synthetic browser accessibility checks                                 |
| `pnpm storybook`              | Component documentation and visual review                              |
| `pnpm storybook:build`        | Deterministic static Storybook build                                   |
| `pnpm api:fetch:staging`      | Authenticated immutable staging OpenAPI capture                        |
| `pnpm api:generate`           | Generate TypeScript contracts from the selected snapshot               |
| `pnpm api:verify`             | Fail when the OpenAPI baseline is missing or generated contracts drift |
| `pnpm api:breaking`           | Fail on missing comparison baseline or unreviewed structural breaks    |
| `pnpm api:compatibility`      | Fail when registered IFM operations are missing from the baseline      |
| `pnpm permissions:generate`   | Generate typed permission constants from `contracts/permissions.json`  |
| `pnpm permissions:verify`     | Fail when generated permission constants drift from the catalogue      |
| `pnpm scopes:generate`        | Generate typed scope constants from `contracts/scopes.json`            |
| `pnpm scopes:verify`          | Fail when generated scope constants drift from the catalogue           |
| `pnpm typecheck`              | Strict TypeScript verification                                         |
| `pnpm lint`                   | TypeScript, React, hooks, accessibility, security, and imports         |
| `pnpm boundaries`             | Layer boundaries and circular dependencies                             |
| `pnpm build`                  | Production compilation                                                 |
| `pnpm bundle:size`            | Production asset budgets                                               |
| `pnpm dependency:audit`       | High/critical production dependency advisories                         |
| `pnpm dependency:licenses`    | Production license allowlist and exceptions                            |
| `pnpm check`                  | Deterministic local/CI quality gate                                    |

Component tests use Vitest, jsdom, and Testing Library. Test observable behavior and
accessible semantics rather than component internals. Critical workflows additionally
require backend integration and end-to-end evidence before launch.

MSW handlers under `src/test/mocks` provide deterministic,
backend-envelope-shaped responses to **isolated Vitest processes only** (`msw/node`).
The SPA must not start MSW (`msw/browser`, `setupWorker`) or a Vite `configureServer`
business API in `dev`, `dev:local`, `dev:e2e`, preview, staging, or production.
`VITE_DATA_SOURCE=backend` is required on every application startup path; `pnpm
runtime-mocks:assert` enforces that in CI. Playwright UI journeys that need auth
envelopes intercept in the test process (`e2e/helpers/isolated-auth-api-routes.ts`);
that is not an application runtime mock and **does not count as Client DoD**.

Integrated evidence is only `pnpm test:e2e:real` against the real backend and
database. Before Playwright starts, this command verifies PostgreSQL, Redis,
Keycloak, MinIO, ClamAV, SMTP/message delivery, payment, and CAPTCHA together with
the backend. It writes `reports/ifm-real-backend-services.json`; the evidence
stamper rejects a missing, stale, incomplete, or unsuccessful attestation. The
real suite runs Vite in `devlocal` backend/OIDC mode and a separation check rejects
network interception anywhere under `e2e-real/`.

The real suite contains a generated access matrix from the checked-in OpenAPI,
Arabic and English journeys for every IFM-01–IFM-48 screen, guessed-ID and
cross-scope cache checks, plus real idempotency and optimistic-lock probes.
Security and resilience coverage additionally exercises direct-upload extension,
MIME, magic-byte, size, path, interruption, scan-state, and signed-URL expiry
behavior; provider signature/replay/order controls; axe, keyboard, focus,
screen-reader landmarks, 200% zoom, and reduced motion; browser privacy residue;
offline/session recovery; and bounded local latency, payload, pagination, export,
and frontend request-count smoke budgets. Performance measurements are written to
`reports/ifm-real-backend-performance.json`.
Classification: [IFM Client DoD evidence](../quality/IFM_CLIENT_DOD_EVIDENCE.md).
Fixtures remain provisional until the P0D-017 OpenAPI baseline is frozen and must then
be mechanically verified against generated types.

Synthetic Playwright (`e2e/`, projects `synthetic-desktop-chromium` /
`synthetic-mobile-chromium`) checks route chrome, refresh, and unavailable states.
Storybook is the component documentation and visual-review environment; its
accessibility addon treats violations as errors. Manual release review uses the
[accessibility test record](../quality/ACCESSIBILITY_TEST_TEMPLATE.md).
