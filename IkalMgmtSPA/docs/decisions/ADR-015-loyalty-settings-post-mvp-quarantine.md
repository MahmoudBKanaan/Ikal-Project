# ADR-015: Loyalty Settings post-MVP quarantine

> **HISTORICAL — not current implementation scope.**
>
> Recorded under IKAL Management SPA KB v1.0 / the pre-v3.1 MVP boundary. Retained as source evidence only.
>
> **Current authority:** IKAL Unified Canonical Knowledge Base **v3.1** (15 August 2026), including both v3.1 addenda. Canonical file `/Knowledge Base.txt`, SHA-256 `4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c`. See [repository KB authority](../../../docs/governance/KB_AUTHORITY.md) and [ADR-049](ADR-049-adopt-kb-v3-1.md).
>
> Do not use this document to exclude a v3.1 capability from local-dev work. A missing backend contract is a defect against v3.1, not an out-of-scope item. Fail-closed flags until that contract exists are defect mitigation only.

- **Status:** Superseded by [ADR-049](ADR-049-adopt-kb-v3-1.md) for implementation scope
- **Date:** 2026-07-30

Status (original): Accepted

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
