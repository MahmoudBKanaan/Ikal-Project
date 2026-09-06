# Ikal Project

Ikal is a centralized digital ecosystem for operating multiple food brands through a
Spring Boot backend, a public website, a management portal, and a mobile ordering
application. The platform provides shared Arabic/English contracts for menus, ordering,
payments, content, recruitment, HR, customer service, security, and business operations.

## Repository structure

| Path                            | Component                                   | Current state                                       |
| ------------------------------- | ------------------------------------------- | --------------------------------------------------- |
| `backend/`                      | Java 21 / Spring Boot operations server     | Buildable application                               |
| `IkalFoodsSPA/`                 | Public Ikal Foods SPA                       | Product/design source; application scaffold pending |
| `IkalMgmtSPA/`                  | React/Vite internal management SPA          | Buildable application                               |
| `Lugma/`                        | Luqma customer ordering application         | Expo application                                    |
| `Knowledge Base.txt`            | Unified Canonical Knowledge Base **v3.1**   | Sole implementation authority (see below)           |
| `contracts/`                    | Traceability, permissions, scopes, OpenAPI  | IFM-01–IFM-48 CI gate                               |

The backend remains the system of record. Client applications must not own final
authorization, prices, discounts, tax, payment state, order state, eligibility, or other
business truth.

## Implementation authority

[Knowledge Base v3.1](Knowledge%20Base.txt) (15 August 2026), including both v3.1
addenda (brand home hero carousels; canonical Saudi city and neighborhood catalogue),
is the sole implementation authority.

| Field | Value |
| --- | --- |
| Canonical file | `Knowledge Base.txt` |
| Version | 3.1 |
| SHA-256 | `4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c` |
| Record | [docs/governance/KB_AUTHORITY.md](docs/governance/KB_AUTHORITY.md) |
| IFM adoption | [ADR-049](IkalMgmtSPA/docs/decisions/ADR-049-adopt-kb-v3-1.md) |

Older IFM scope documents are marked historical in
[IkalMgmtSPA/docs/governance/HISTORICAL_IFM_SCOPE.md](IkalMgmtSPA/docs/governance/HISTORICAL_IFM_SCOPE.md).

## Local backend verification

The complete local backend pipeline requires Docker Desktop:

```powershell
cd backend
.\scripts\full-local-check.ps1
```

If PostgreSQL port `5432` is occupied, select another host port:

```powershell
$env:DB_PORT = "55432"
.\scripts\full-local-check.ps1
```

## Continuous integration

The single project workflow is `.github/workflows/ci.yml`. It validates the monorepo
layout; runs backend clean verification, Flyway validation, dependency scanning,
test-report publication, packaging, and container-image validation; and runs Management
SPA formatting, linting, type checking, architecture boundaries, localization, unit
tests, production build, bundle checks, API compatibility checks, dependency auditing,
and browser end-to-end tests.

Additional frontend jobs should be added to the same workflow when their application
manifests and source scaffolds are introduced. Every frontend API client must be
generated from or verified against the backend OpenAPI contract.

Production deployment is intentionally not automatic. Release candidates require
staging validation, immutable artifact provenance, and protected manual approval as
defined by the knowledge base.

## Local development startup order

The current completion target is **Local Dev Operational**, not Production Ready. Use
fake/resettable development data only. Never use production databases, PII, files,
credentials, tokens, signed URLs, or provider secrets.

**Public SPA operator guides (Y-001–Y-011):**  
`IkalFoodsSPA/docs/controlled/local-development/LOCAL_SETUP_GUIDE.md` (clean clone),  
`ENVIRONMENT_VARIABLES.md`, `LOCAL_START_ORDER.md`, `OPERATOR_LOCAL_RUNBOOK.md`.

```powershell
# After first-time setup — daily start + health
Set-Location .\IkalFoodsSPA
npm run start:local -- -StartSpa
npm run health:local
```

1. Verify tool versions from the repository root:

   ```powershell
   .\scripts\report-local-versions.ps1
   ```

   Create ignored local environment files from the committed non-secret templates when
   they do not yet exist, then run preflight:

   ```powershell
   Copy-Item .\backend\.env.dev.example .\backend\.env.dev
   Copy-Item .\IkalFoodsSPA\.env.example .\IkalFoodsSPA\.env.local
   .\scripts\preflight-local.ps1
   ```

2. Start the resettable backend dependencies:

   ```powershell
   Set-Location .\backend
   .\scripts\dev\Start-PublicSpaDevInfrastructure.ps1
   Set-Location ..
   ```

3. Start the backend with Java 21 and the `dev` profile:

   ```powershell
   Set-Location .\backend
   .\scripts\dev\Start-PublicSpaDevBackend.ps1
   ```

4. In a new shell, start the Public SPA (**npm**, not pnpm) after dependencies are installed:

   ```powershell
   Set-Location .\IkalFoodsSPA
   npm install
   npm run dev
   # Daily alternative after first setup:
   # npm run start:local -- -StartSpa
   # http://127.0.0.1:6001/
   ```

5. Start IFM only when local content must be created or published:

   ```powershell
   Set-Location .\backend
   # First add IKAL_DEV_ADMIN_PASSWORD to the ignored backend/.env.dev file.
   .\scripts\dev\Start-ManagementDevInfrastructure.ps1
   Set-Location ..
   Set-Location .\IkalMgmtSPA
   pnpm install --frozen-lockfile
   pnpm dev:local
   # http://127.0.0.1:6002/
   ```

The Public SPA template is `IkalFoodsSPA/.env.example`. The backend development template
is `backend/.env.dev.example`; the committed values are development-only examples, not
production credentials. Required/default ports and coordinated alternatives are recorded
in `IkalFoodsSPA/docs/controlled/local-development/PORT_REGISTER.md`.

The backend normally runs on the host and reaches dependencies through `localhost` ports.
If it is containerized, attach it to the stable `ikal-local` Docker network and use
`backend/.env.dev.container.example`; service DNS names are `postgres`, `redis`, and
`object-storage`. Browser-facing signed URLs use `localhost:10000`.

### LAN development

To expose the complete development stack to other devices on the same private LAN, run
the coordinated launcher from the repository root. It detects the active private IPv4
address; pass `-LanAddress` only when the machine has multiple network adapters.

```powershell
.\scripts\dev\Start-IkalLan.ps1

# Optionally launch the installed Luqma development client on one connected Android phone.
.\scripts\dev\Start-IkalLan.ps1 -LaunchConnectedAndroid
```

The launcher binds the public SPA (`6001`), Management SPA (`6002`), backend (`8080`),
Expo/Metro (`8081`), private object storage (`10000`/`10001`), and development Keycloak
(`18080`) to the LAN. It also registers the detected Management SPA origin with Keycloak,
publishes LAN-safe backend and signed-object URLs, and limits new Windows Firewall rules
to `LocalSubnet` on the Private profile. Run the shell as Administrator when those
firewall rules do not already exist. PostgreSQL, Redis, SMTP, ClamAV, and simulator ports
are not opened to LAN clients.

The dev scanner is in-process. In its default `AUTO` mode, ordinary fake filenames scan
clean; prefixes `pending-`, `rejected-`/`infected-`, and `failure-`/`failed-` simulate the
other controlled outcomes. These switches are forbidden outside local/dev profiles.

Stop infrastructure without deleting data, or explicitly destroy and recreate all fake
development data, with separate commands:

```powershell
Set-Location .\backend
.\scripts\dev\Stop-PublicSpaDevInfrastructure.ps1
.\scripts\dev\Reset-PublicSpaDevInfrastructure.ps1 -ConfirmReset
```

Controlled failure drills (V-001–V-015: dependency stops, scanner/CAPTCHA, rate limits,
validation, 5xx draft preserve, offline cache/writes, no-duplicate retries, locale
isolation, unpublish revalidation, safe diagnostics, restore smoke) are documented in
`IkalFoodsSPA/docs/controlled/local-development/LOCAL_FAILURE_INJECTION.md`, with helpers
`backend/scripts/dev/Inject-PublicSpaDevFailure.ps1`,
`npm run failure:writes:local`, and `npm run failure:restore-smoke:local`.

Mobile visual/keyboard acceptance (**W-001–W-016**: **390×844** baseline through zoom/clip,
fixed-nav clearance, AR/EN SR smoke, and zero critical/serious defects) is in
`IkalFoodsSPA/docs/design-system/VISUAL_A11Y_ACCEPTANCE.md`,
`npm run e2e -- e2e/visual-a11y.spec.ts`, and `npm run e2e -- e2e/sr-smoke.spec.ts`.

The reset command deletes only the `ikal-ops-local` PostgreSQL, Redis, and MinIO volumes.

The Public SPA currently has no `package.json` or lockfile, so step 4 remains blocked until
the application scaffold and explicit Node/package-manager pins are added.

The persistent fake development infrastructure is reset only by the explicit command below:

```powershell
Set-Location .\backend
.\scripts\dev\Reset-PublicSpaDevInfrastructure.ps1 -ConfirmReset
```
