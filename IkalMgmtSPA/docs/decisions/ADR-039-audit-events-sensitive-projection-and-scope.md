# ADR-039 — Audit Events sensitive projection and scope

- Status: Proposed
- Date: 2026-07-30
- Tasks: SCR-37-001–SCR-37-006

## Context

The backend implements audit list/search/detail under `audit.read`, with company,
legal-entity, and brand scope checks and bounded limit/offset. The response also
contains IP address, user agent, and raw details JSON. No audit export endpoint or
export permission exists. Outlet and kitchen are not backend audit filters.

## Decision

Register `/audit/events` as private and lazy behind default-false `auditEvents`.
Adapt responses into a privacy-minimal list view that omits IP address, user agent,
and raw details. Keep all five current scopes in cache identity while treating
backend company/legal-entity/brand authorization as final. Export remains absent
with a `null` permission.

Use a desktop table, compact tablet table, and equivalent mobile cards. Isolate
identifiers with `bdi` and format UTC instants in Asia/Riyadh.

## Consequences

Production navigation and data loading remain disabled until frozen OpenAPI,
privacy review, session/scope integration, and IFM-BE-036 define safe detail fields
and outlet/kitchen behavior if required.
