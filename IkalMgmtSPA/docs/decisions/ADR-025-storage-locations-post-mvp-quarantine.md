# ADR-025: Storage Locations post-MVP quarantine

> **HISTORICAL — not current implementation scope.**
>
> Recorded under IKAL Management SPA KB v1.0 / the pre-v3.1 MVP boundary. Retained as source evidence only.
>
> **Current authority:** IKAL Unified Canonical Knowledge Base **v3.1** (15 August 2026), including both v3.1 addenda. Canonical file `/Knowledge Base.txt`, SHA-256 `4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c`. See [repository KB authority](../../../docs/governance/KB_AUTHORITY.md) and [ADR-049](ADR-049-adopt-kb-v3-1.md).
>
> Do not use this document to exclude a v3.1 capability from local-dev work. A missing backend contract is a defect against v3.1, not an out-of-scope item. Fail-closed flags until that contract exists are defect mitigation only.

- **Status:** Superseded by [ADR-049](ADR-049-adopt-kb-v3-1.md) for implementation scope

## Status (original)

Accepted for the current inactive frontend boundary.

## Context

The screen inventory labels `/storage-locations` READY, but the approved MVP boundary
classifies storage locations and inventory as post-MVP. The reviewed backend/OpenAPI
snapshot exposes no approved entity, operation, permission, lifecycle, relationship,
or scope contract for the screen.

## Decision

Register a private lazy route so direct-refresh behavior is deterministic, but keep
the `inventory` feature flag off and omit all navigation. The route fails closed with
no API request or persistent state. No permission name or operational DTO is inferred.
All future query keys must contain company, legal entity, brand, outlet, and kitchen.

Activation requires an approved product decision plus implemented and frozen backend
contracts. If only location administration is activated, the UI must not imply stock,
movement, procurement, or other full inventory capabilities.

## Consequences

SCR-23-001 and the scope-key foundation can be completed safely. SCR-23-002 and
SCR-23-003 remain blocked rather than fabricating contracts or permissions.
