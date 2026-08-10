# Testing

## Commands

| Command                    | Purpose                                                        |
| -------------------------- | -------------------------------------------------------------- |
| `pnpm test`                | Unit and component tests                                       |
| `pnpm test:coverage`       | Coverage with enforced thresholds                              |
| `pnpm test:e2e`            | Desktop and mobile Chromium browser tests                      |
| `pnpm test:e2e:a11y`       | Browser accessibility checks                                   |
| `pnpm storybook`           | Component documentation and visual review                      |
| `pnpm storybook:build`     | Deterministic static Storybook build                           |
| `pnpm api:fetch:staging`   | Authenticated immutable staging OpenAPI capture                |
| `pnpm api:generate`        | Generate TypeScript contracts from the selected snapshot       |
| `pnpm api:verify`          | Fail when generated contracts drift from the snapshot          |
| `pnpm api:breaking`        | Detect structural breaking changes between snapshots           |
| `pnpm typecheck`           | Strict TypeScript verification                                 |
| `pnpm lint`                | TypeScript, React, hooks, accessibility, security, and imports |
| `pnpm boundaries`          | Layer boundaries and circular dependencies                     |
| `pnpm build`               | Production compilation                                         |
| `pnpm bundle:size`         | Production asset budgets                                       |
| `pnpm dependency:audit`    | High/critical production dependency advisories                 |
| `pnpm dependency:licenses` | Production license allowlist and exceptions                    |
| `pnpm check`               | Deterministic local/CI quality gate                            |

Component tests use Vitest, jsdom, and Testing Library. Test observable behavior and
accessible semantics rather than component internals. Critical workflows additionally
require backend integration and end-to-end evidence before launch.

MSW handlers under `src/test/mocks` provide deterministic,
backend-envelope-shaped responses to isolated Vitest processes only. The running SPA
does not install a browser service worker and has no development mock mode: local,
development, E2E, staging, and production application builds always request their
configured backend origin. Fixtures remain provisional until the P0D-017 OpenAPI
baseline is frozen and must then be mechanically verified against generated types.

Playwright runs behavioral and accessibility checks at desktop and mobile
viewports. Storybook is the component documentation and visual-review environment;
its accessibility addon treats violations as errors. Manual release review uses the
[accessibility test record](../quality/ACCESSIBILITY_TEST_TEMPLATE.md).
