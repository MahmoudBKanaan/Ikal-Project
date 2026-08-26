# ADR-021: Delivery Board post-MVP quarantine

> **HISTORICAL — not current implementation scope.**
>
> Recorded under IKAL Management SPA KB v1.0 / the pre-v3.1 MVP boundary. Retained as source evidence only.
>
> **Current authority:** IKAL Unified Canonical Knowledge Base **v3.1** (15 August 2026), including both v3.1 addenda. Canonical file `/Knowledge Base.txt`, SHA-256 `4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c`. See [repository KB authority](../../../docs/governance/KB_AUTHORITY.md) and [ADR-049](ADR-049-adopt-kb-v3-1.md).
>
> Do not use this document to exclude a v3.1 capability from local-dev work. A missing backend contract is a defect against v3.1, not an out-of-scope item. Fail-closed flags until that contract exists are defect mitigation only.

- **Status:** Superseded by [ADR-049](ADR-049-adopt-kb-v3-1.md) for implementation scope
- Status (original): Proposed
- Date: 2026-07-30
- Tasks: SCR-19-001–SCR-19-004
- Backend dependency: IFM-BE-016

## Context

The screen inventory labels `/delivery` as READY, while the authoritative MVP boundary
classifies delivery orchestration as post-MVP and quarantined. The frozen OpenAPI
baseline contains no approved delivery-board projection, permission codes, lifecycle,
assignment, courier-state, promised-time, delay, route/contact, or privacy contract.

## Decision

Register the private lazy route so direct-refresh behavior is deterministic, but keep
`deliveryOrchestration` false by default and omit all navigation, queries, prefetch,
polling, mutations, and operational controls. The inactive frontend model contains no
persistence entities and invents no permission code. Any future query key must include
company, legal entity, brand, outlet, and kitchen identifiers.

The flag may be enabled only after IFM-BE-016 is complete, an approved OpenAPI snapshot
is generated, permission and scope semantics are approved, and this ADR is accepted.
Backend `403` and safe `404` remain authoritative after activation.

## Consequences

- `/delivery` fails closed with the shared unavailable state and issues no API request.
- The module cannot imply live GPS, courier tracking, assignments, or delivery states.
- Scope transition handling reuses the application-wide cancellation and cache-eviction
  boundary before a functional delivery query can be introduced.
- SCR-19-002 and SCR-19-003 remain blocked rather than being satisfied with invented
  contracts.
