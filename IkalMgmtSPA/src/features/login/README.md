# Login feature

Route: `/auth/login`. The module is lazy loaded and rendered only inside `AuthShell`.
The deployment host must provide the documented SPA fallback for direct refresh.

## Contracts

| Action                 | API                                      | Query/cache key                          | Permission                                                |
| ---------------------- | ---------------------------------------- | ---------------------------------------- | --------------------------------------------------------- |
| Email/password login   | `POST /api/v1/auth/login`                | None; mutation response is never cached  | Public authentication policy; response must be `INTERNAL` |
| Saudi mobile challenge | `POST /api/v1/auth/otp/whatsapp/request` | None; challenge response is never cached | Public authentication policy                              |

`LoginViewModel` exposes only the next workflow disposition. It does not expose backend
entities, IDs, credentials, tokens, or provider details. The identifier accepts email,
`05xxxxxxxx`, or `+9665xxxxxxxx`; local Saudi format is normalized before submission.
Responses remain neutral and do not reveal identity existence.

## Scope, flags, and privacy

Login has no scoped read or scope-derived query key. Existing application scope is
neither required nor displayed. There is no feature flag: this is the canonical public
authentication entry. Password and identifier values exist only in form controls for
the active submission; they are cleared after success and never enter URLs, browser
storage, query caches, logs, monitoring, analytics, breadcrumbs, or support trails.

## States and evidence

Component tests cover rendering, validation, both identifier types, INTERNAL workflow
projection, safe errors, password clearing, and Arabic/English direction. Route tests
cover the public registry and unknown paths. Playwright covers desktop/mobile direct
URL and refresh, accessibility, success, denial, expiry, 5xx failure, and persistence
isolation. Fixtures use reserved-domain identities and explicit test-only values.

Acceptance is partially gated: SCR-01-002 awaits the frozen OpenAPI baseline and
SCR-01-005 awaits P0D-002 breakpoint approval.

Successful password login enters `bootstrapManagementSession`: it rechecks INTERNAL,
honors forced-reset/MFA flags, loads the authoritative session projection, and handles
disabled status before authenticated navigation can render. CUSTOMER and APPLICANT
responses are rejected.

Password visibility is local component state. Enter submits the native form. Recoverable
failures retain only the identifier and immediately clear the password. Remember-device
is visibly unavailable until P0D-005 approves its lifetime, storage, revocation and
step-up behavior.
