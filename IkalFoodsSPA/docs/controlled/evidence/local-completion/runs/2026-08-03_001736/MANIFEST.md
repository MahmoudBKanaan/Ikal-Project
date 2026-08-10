# Local completion evidence (X-020)

- Recorded (UTC): 2026-08-02T21:17:38.4471347Z
- Stamp: 2026-08-03_001736
- Bundle path: `docs/controlled/evidence/local-completion/runs/2026-08-03_001736/`

## Git commits

| Tree | Path | Branch | Commit | Dirty |
|---|---|---|---|---|
| Frontend SPA | D:\Downloads\Ikal Project\IkalFoodsSPA | main | `0f0172b6cd6717d45586241c27d5989d4190af5b` | True |
| Backend | D:\Downloads\Ikal Project\backend | main | `0f0172b6cd6717d45586241c27d5989d4190af5b` | True |
| Repo root | D:\Downloads\Ikal Project | main | `0f0172b6cd6717d45586241c27d5989d4190af5b` | True |

## OpenAPI

| Field | Value |
|---|---|
| Contract | ikal-public-api-v1 |
| Manifest SHA-256 | `1373efc166411c4407dabb08eff3611997054cc06f7c013573e02458b940a2fa` |
| Snapshot file SHA-256 | `1373efc166411c4407dabb08eff3611997054cc06f7c013573e02458b940a2fa` |
| Captured at (manifest) | 2026-08-02T14:28:04.3729946Z |
| Backend commit (manifest) | `0f0172b6cd6717d45586241c27d5989d4190af5b` |

## Artifacts included

| Artifact | Present |
|---|---|
| playwright-report | True |
| test-results | True |
| coverage | False |
| openapi-manifest.json | True |
| openapi-sha256.txt | True |
| manual-keyboard.md | true |
| manual-screen-reader.md | true |

## Recommended commands that produced this evidence

```powershell
Set-Location .\IkalFoodsSPA
npm run unit:x-pack
npm run unit:x-pack-2
npm run unit:x-pack-3
npm run component:x-pack
npm run contract:x-pack
npm run e2e:x-pack
npm run e2e:scenarios
npm run e2e:visual
npm run a11y:x-pack
# Optional full reset + suite:
# npm run suite:full:local -- -ConfirmReset -StartServices
npm run evidence:archive:local
```

## Sign-off

| Role | Name | Date | Result |
|---|---|---|---|
| Frontend Lead |  |  |  |
| QA Lead |  |  |  |
| Backend API Owner |  |  |  |

Status values: Pass / Pass with notes / Blocked.
