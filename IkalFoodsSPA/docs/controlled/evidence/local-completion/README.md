# Local completion evidence (X-019 / X-020)

- Record ID: EVIDENCE-X-020
- Scope: Fake/resettable local development only — not production release evidence

## Purpose

Archive the proof pack required for **Local Dev Operational** completion:

| Item | Source |
|---|---|
| Automated suite results | Unit / component / contract / E2E / a11y reports |
| Screenshots | Playwright `test-results` + visual regression snapshots |
| OpenAPI checksum | `contracts/openapi/manifest.json` + file SHA-256 |
| Backend commit | `git rev-parse` in `backend/` (+ manifest `backendCommit`) |
| Frontend commit | `git rev-parse` in SPA / monorepo root |
| Manual keyboard / SR | Filled templates in each run folder |

## Commands

```powershell
Set-Location .\IkalFoodsSPA

# X-019 — optional destructive reset + start services + full automated suite
npm run suite:full:local -- -StartServices
# Destructive (wipes fake volumes):
# npm run suite:full:local -- -ConfirmReset -StartServices

# X-020 — archive reports, checksums, commits
npm run evidence:archive:local
```

## Layout

```text
docs/controlled/evidence/local-completion/
  README.md
  LATEST.md                 # pointer written by archive script
  runs/
    <yyyy-MM-dd_HHmmss>/
      MANIFEST.md
      manual-keyboard.md
      manual-screen-reader.md
      full-suite-summary.md   # when produced by suite:full:local
      artifacts/
        openapi-manifest.json
        openapi-sha256.txt
        playwright-report/    # optional HTML
        test-results/
        package.json
```

## Policy

- Evidence is **local** and may contain workstation paths; do not paste production secrets.
- Large HTML reports may be omitted from git; keep `MANIFEST.md` and checksums as the durable record.
- Production go-live evidence remains separate (`evidence/release/`).
