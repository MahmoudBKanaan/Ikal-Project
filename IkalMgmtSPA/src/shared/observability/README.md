# Observability boundary

Owns privacy-safe frontend diagnostics and correlation identifiers after P0D-015 and
P0D-016 approval. Payloads, credentials, personal data, raw exceptions, messages,
stacks, URLs, headers and form values are prohibited. `PrivacySafeErrorMonitor` uses
an allowlist-only event and remains disabled unless `privacyApproved` is true.

Operational metrics and breadcrumbs use closed TypeScript unions with bounded
dimensions. `FrontendSupportTrail` is a bounded, memory-only support aid—not a
business audit source—and must be cleared with session cleanup.
