# ADR-040 — BKG-001–004 Backend Contracts

Status: PROPOSED  
Date: 2026-07-30  
Owner role: Backend technical lead (accountable person remains unassigned)  
Reviewer role: IFM technical lead (reviewer remains unassigned)

## Context

The KB requires server-authoritative identity, permission, scope, workflow and aggregate
values. BKG-001–004 request concrete contracts where the frontend must not invent
session authority, dashboard aggregates or menu-category behavior.

## Decision

- `GET /api/v1/auth/session` is the canonical IFM bootstrap projection. It rejects
  non-`INTERNAL` identities and returns account/MFA state, effective permissions and
  resolved scopes without credentials.
- Effective permissions, resolved scopes and active-account state are reloaded from the
  database on every authenticated request. The frontend must reload its session
  projection and clear incompatible caches after a role/scope/account mutation.
- `POST /api/v1/auth/session/revoke-all` revokes all current-user refresh-token families
  and invalidates the current server-side browser session when that local/development
  mechanism is enabled.
- `GET /api/v1/dashboard` returns one permission-filtered aggregate. Unauthorized
  module sections are `null`; an authorized evaluated zero is `0`. Requested scope
  identifiers are validated before aggregation.
- `/api/v1/menu/categories` provides read/detail/create/update/reorder/activate/deactivate
  operations with backend permission/scope checks, optimistic versions and audit.

## Consequences

The implementations are present in source but remain unverified until the user permits
the required backend/OpenAPI/integration tests. Feature flags remain default-off, and
the frozen staging OpenAPI baseline remains a separate release gate. No named owner or
reviewer is invented.
