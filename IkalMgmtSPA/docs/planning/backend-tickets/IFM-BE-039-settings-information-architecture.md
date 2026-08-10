# IFM-BE-039 — Settings information architecture

Define settings sections, stable read/manage permissions, supported scope
dimensions, and list/detail/update operations for profile, language, notification
preferences/templates, authentication/MFA, session management, app defaults,
integration status, content defaults, privacy, and support.

Separate safe local preferences from server-owned security, content, integration,
and privacy state. Responses must never contain provider secrets, raw tokens, or
production credentials. Define audit, conflict, idempotency, masking, and
permission-refresh behavior for every mutation.

Current-user profile/effective-access is already supplied by
`GET /api/v1/auth/session`; do not create a duplicate contract. Still required:
session inventory/revocation and browser-compatible logout semantics, plus a
protected integration-health projection containing only allowlisted provider
category, safe status, last checked time, and correlation/reference metadata—never
secrets, tokens, sender credentials, provider keys, endpoints containing secrets,
or raw provider errors.
