# IFM continuous-integration gates

The pull-request workflow is defined in
`.github/workflows/pull-request.yml`. It uses the pinned Node and pnpm versions,
installs with `--frozen-lockfile`, and defines separately visible required checks for
quality, unit/accessibility coverage, build/API compatibility, dependency security,
and mock-browser smoke journeys.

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
