# ADR-015: Loyalty Settings post-MVP quarantine

Status: Accepted

The visual prompt describes Loyalty Settings configuration, while the authoritative
KB classifies loyalty as post-MVP, P0D-007 confirms it is disabled for MVP, and the
backend `loyalty` package is a quarantined shell. No settings API, settings
projection, applicable settings permission, or lifecycle contract exists.

Register `/loyalty` only as a private lazy route behind the `loyalty` flag, which
defaults false. Keep it out of navigation and do not create settings forms,
balances, earning/redemption rules, tiers, previews, requests, prefetching, or a
success presentation until an approved activation decision and IFM-BE-010 are
implemented and reflected in frozen OpenAPI.

The contract-unavailable page and fully scoped future query-key reservation are
allowed because neither represents functional production behavior.
