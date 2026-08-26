# IFM continuous-integration gates

The project workflow is `.github/workflows/ci.yml`. Management SPA verification
installs with `--frozen-lockfile` and requires `pnpm api:verify`, `pnpm api:breaking`,
`pnpm api:compatibility`, `pnpm permissions:verify`, and `pnpm scopes:verify` as
merge-blocking contract gates. A missing `contracts/openapi/ikal-api.yaml` baseline,
generated-client or compatibility drift, permission-constant drift from
`contracts/permissions.json`, or scope-constant drift from `contracts/scopes.json`
fails the job; those scripts must not succeed with an informational report.

The same job also runs quality, unit/accessibility coverage, build, dependency
security, and **synthetic** browser journeys (`pnpm test:e2e:synthetic`). That job
uploads `ifm-synthetic-playwright-report` and stamps `countsAsClientDod: false`.
Real-backend E2E is a separate job (`IFM real-backend E2E`, `pnpm test:e2e:real`)
and is the only Playwright suite allowed to attach to Client Definition of Done.
The SPA webServer must not start MSW or a Vite synthetic business API;
`VITE_DATA_SOURCE=backend` is mandatory.

Artifacts are retained for 30 days and are named with the immutable workflow run ID.
They must not contain credentials, tokens, signed URLs, production PII, or raw
sensitive payloads.

## Repository-host settings required

The workflow file cannot enforce repository branch protection by itself. A repository
administrator must configure `main`, `develop`, and release branches to:

- require all five workflow jobs before merge;
- require the branch to be current and dismiss stale approvals;
- prohibit bypass except through the approved emergency process;
- block force pushes and deletion;
- require CODEOWNERS review where applicable;
- treat failed API compatibility, dependency security, or missing checks as
  merge-blocking.

Critical/high security findings from tools not represented by `pnpm audit` require an
approved integration and required status check before CI-004 can be complete.

## Staging release gate

The pull-request browser job uses the local deterministic mock environment. A full
staging suite is intentionally not invented here: it remains blocked by the approved
staging origin, authentication/session architecture, safe scoped test identities,
provider adapters, data policy, and protected environment approval. Once supplied,
the staging workflow must be separately protected and must publish its release ID and
safe reports.
