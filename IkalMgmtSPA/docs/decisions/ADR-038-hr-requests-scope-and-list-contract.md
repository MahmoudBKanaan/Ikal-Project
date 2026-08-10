# ADR-038 — HR Requests scope and list contract

- Status: Proposed
- Date: 2026-07-30
- Tasks: SCR-36-001–SCR-36-004

## Context

The implemented backend provides list, approve, and reject operations with the
requested permission codes. Listing returns an unpaged array and authorization is
company-scoped. The frontend directive requires all relevant current scopes in
cache identity and safe eviction on scope change.

## Decision

Use backend request/status enums and response fields exactly through a handwritten
validation adapter. Keep read and manage permissions independent and backend
authorization final. Key each read by company, legal entity, brand, outlet, kitchen,
employee filter, and status filter even though the current backend only enforces
company scope.

Keep `hrRequests` default false and omit production navigation until the frozen
OpenAPI baseline and IFM-BE-034 resolve pagination, scope/filter semantics, and
sensitive title/description handling.

## Consequences

The route and model are partial. No narrower authorization is inferred from the
selected UI scope, and differently selected scopes cannot share an unlabeled cache.
