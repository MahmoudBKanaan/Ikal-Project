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
