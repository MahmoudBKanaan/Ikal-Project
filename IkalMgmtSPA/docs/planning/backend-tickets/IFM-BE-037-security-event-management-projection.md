# IFM-BE-037 — Security-event management projection

Freeze the implemented list/search/resolve operations in OpenAPI with stable
operation IDs, bounds, envelopes, permission names, and conflict/rate-limit
behavior.

Define a backend-owned event-type taxonomy for suspicious login, OTP abuse,
permission abuse, and other indicators. Risk/severity remains the returned
`riskLevel`; the browser must never calculate or upgrade it.

Define privacy-minimal list and protected detail projections. Specify whether IP
address and user agent are unavailable, masked, or revealable under a separate
permission. Return already-masked values; do not make the browser a masking
authority. Define safe structured details and limits if details remain in scope.

Decide whether resolution requires a note. If required, add a bounded request
schema, validation, retention, audit, and privacy rules. Publish immutable
resolution history if more than the existing `resolvedAt`/`resolvedBy` pair is
required, plus conflict/idempotency behavior for concurrent resolution.

Define a permission-filtered dashboard alert aggregate and authorized deep-link
filters before exposing security-event counts or links on the dashboard.
