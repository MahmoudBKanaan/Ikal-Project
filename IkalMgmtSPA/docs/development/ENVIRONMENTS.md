# Frontend Environment Configuration

Vite embeds every `VITE_*` value into browser-delivered JavaScript. Therefore every
frontend environment value is public even if stored in a CI variable or hosting
configuration.

Tracked files:

- `.env.devlocal`: safe local defaults for Vite mode `devlocal` (`local` is a
  Vite-reserved suffix and cannot be a mode name).
- `.env.development`: development deployment defaults.
- `.env.staging`: staging deployment placeholders.
- `.env.production`: production deployment placeholders.
- `.env.example`: documented public configuration contract.

The `.invalid` deployment URLs intentionally fail until approved environment endpoints
are supplied. Do not silently replace them with production assumptions.

Never place provider secrets, passwords, access or refresh tokens, cookies, OTPs,
private keys, signing/encryption keys, database credentials, object-storage
credentials, CAPTCHA secret keys, production credentials, or personal data in this
repository or in any `VITE_*` variable. Secrets belong in approved backend/provider
secret management and must never be delivered to the browser.

Developer-specific overrides use ignored `.env.*.local` files and remain subject to the
same public-only rule.

## Current public contract and unresolved values

| Concern                 | Current source                                                      | Status                                                                                                                                                                                                              |
| ----------------------- | ------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| API origin              | `VITE_API_BASE_URL`                                                 | Local/development use Spring Boot on port 8080; deployment placeholders remain reviewed separately                                                                                                                  |
| Environment label       | `VITE_APP_ENV`                                                      | Defined and validated                                                                                                                                                                                               |
| Release identity        | `VITE_RELEASE_ID`                                                   | Defined and required                                                                                                                                                                                                |
| Runtime API data        | `VITE_DATA_SOURCE=backend`                                          | Mandatory for `dev`, `devlocal`, `e2e`, `development`, `staging`, `production`, and preview. Any other value stops Vite and SPA bootstrap. MSW/Vite synthetic business APIs are prohibited outside isolated Vitest. |
| Authentication behavior | `VITE_AUTH_MODE`                                                    | `oidc` for development/staging/production; `test-adapter` only for isolated local/E2E tests                                                                                                                         |
| Feature activation      | Fail-closed defaults plus approved backend/deployment configuration | Blocked by BKG-029; no browser variable may claim backend activation                                                                                                                                                |
| Monitoring DSN/provider | Privacy-approved monitoring configuration                           | Blocked by P0D-015/OBS-001/OBS-005; no DSN is currently delivered                                                                                                                                                   |

Deployment configuration must replace placeholders with reviewed public values, bind
them to an immutable release, and retain approval evidence. A value being public does
not make it safe to expose if it embeds credentials, sensitive identifiers, or private
provider configuration.
