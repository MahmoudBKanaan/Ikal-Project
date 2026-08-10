# Post-deploy staging smoke record

Status: **NOT RUN**

Use only approved synthetic identities and scopes. Do not use production PII or perform
a mutation with harmful financial, HR, customer, order, publication, security, or
notification effects.

| Check             | Safe evidence required                                                            | Result  |
| ----------------- | --------------------------------------------------------------------------------- | ------- |
| Login             | INTERNAL synthetic identity authenticates without recording credentials           | Not run |
| Session bootstrap | account/MFA state, effective permissions and scopes load from backend             | Not run |
| Scope             | select an explicitly granted synthetic brand/outlet; active scope persists safely | Not run |
| Core read         | one permission-filtered, bounded, non-sensitive core projection loads             | Not run |
| Safe mutation     | approved reversible synthetic mutation uses idempotency and audit evidence        | Not run |
| Cleanup           | logout clears session, cache, sensitive state and signed URLs                     | Not run |

Attach environment, frontend/backend releases, OpenAPI digest, exact scopes, request
IDs, timestamps and reviewer. Never attach passwords, OTPs, tokens, signed URLs, raw
PII or sensitive payloads.
