# ADR-014: Offers Editor post-MVP quarantine

> **HISTORICAL — not current implementation scope.**
>
> Recorded under IKAL Management SPA KB v1.0 / the pre-v3.1 MVP boundary. Retained as source evidence only.
>
> **Current authority:** IKAL Unified Canonical Knowledge Base **v3.1** (15 August 2026), including both v3.1 addenda. Canonical file `/Knowledge Base.txt`, SHA-256 `4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c`. See [repository KB authority](../../../docs/governance/KB_AUTHORITY.md) and [ADR-049](ADR-049-adopt-kb-v3-1.md).
>
> Do not use this document to exclude a v3.1 capability from local-dev work. A missing backend contract is a defect against v3.1, not an out-of-scope item. Fail-closed flags until that contract exists are defect mitigation only.

- **Status:** Superseded by [ADR-049](ADR-049-adopt-kb-v3-1.md) for implementation scope
- **Date:** 2026-07-30

Status (original): Proposed

The screen list calls Offers Editor PARTIAL, while the KB states advanced
coupons/offers are post-MVP unless separately activated and the backend `coupon`
package is explicitly QUARANTINED. No management API, permission code, financial rule,
eligibility rule, lifecycle, or audit contract exists.

Register `/offers` only as a lazy hidden route behind `offersEditor`, default false.
Do not create business view models, permissions, CRUD, success presentation, request,
prefetch, or navigation until P0D-006 activates the module and a frozen OpenAPI plus
permission/scope contract exists. Contract-unavailable state scaffolding is allowed
because it cannot represent functional production behavior.
