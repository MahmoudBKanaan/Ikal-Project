# Password reset feature

Route: `/auth/password-reset`; lazy, public, AuthShell-only, and deep-link safe.

| Step                            | API                                        | Query key               | Permission                   |
| ------------------------------- | ------------------------------------------ | ----------------------- | ---------------------------- |
| Identify account                | `POST /api/v1/auth/password-reset/request` | None; uncached mutation | Public authentication policy |
| Recovery receipt + new password | `POST /api/v1/auth/password-reset/confirm` | None; uncached mutation | Public authentication policy |

There is no feature flag and no scope read. The request response is always generic
`accepted`; the page repeats neutral “if eligible” guidance. The receipt/token is held
only in an in-memory ref between the receipt and new-password steps, then cleared on
back, failure, and success. Passwords and tokens never enter URLs, storage, cache, logs,
analytics, fixtures, or breadcrumbs.

Back navigation is deterministic: new password → receipt (clears the token), receipt →
identify. Password and confirmation must match. The backend remains authoritative for
password acceptance. No backend password-policy projection exists in the implemented
contract, so displaying/enforcing backend-provided requirements is blocked rather than
reimplemented in the SPA.

Component tests cover stages, adapters, generic response, validation, matching, errors,
secret clearing, RTL/LTR, public/no-scope behavior, and completion. Playwright covers
desktop/mobile direct URL, refresh, happy path, 403, 401, and 5xx using API-shaped
reserved-domain fixtures.
