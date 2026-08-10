# ADR-021: Delivery Board post-MVP quarantine

- Status: Proposed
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
