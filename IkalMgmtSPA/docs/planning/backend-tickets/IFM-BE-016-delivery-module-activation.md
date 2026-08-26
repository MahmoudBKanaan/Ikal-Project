# IFM-BE-016: Delivery module activation contract

> **HISTORICAL (post-MVP scope) — not current implementation scope.** Delivery (KB IFM-19)
> is in v3.1 local-dev scope. Remaining work is the contract below. See
> [ADR-049](../../decisions/ADR-049-adopt-kb-v3-1.md).

Status: BLOCKED (contract completeness). Original: BLOCKED — post-MVP activation is not approved.

Frontend flag: `deliveryOrchestration`, default `false`.

Before activation, the backend and product owners must approve and publish:

- a server-authoritative, scope-filtered Delivery Board projection;
- stable delivery permission codes and company/legal-entity/brand/outlet/kitchen scope;
- zones, assignments, courier states, promised times, delay rules, and lifecycle;
- privacy-safe contact and route behavior with explicit PII handling;
- valid server-returned actions, concurrency/version behavior, and audit requirements;
- pagination or realtime/polling semantics, rate limits, and error envelopes;
- OpenAPI operations and representative Arabic/English integration fixtures.

Acceptance requires generated client verification, cross-scope isolation tests, safe
`403`/`404` behavior, no fake GPS data, and approved operational runbooks.

## Domain decisions required before schema design

- Zone identity, geometry source, overlap rules, outlet applicability, status, and
  effective dates.
- Assignment ownership, eligible assignees, accept/reject/reassign rules, concurrency,
  timeout, and audit history.
- Complete courier-state vocabulary and valid server-owned transitions.
- Promised-time source, timezone, recalculation policy, breach definition, and customer
  communication boundary.
- Delay reasons, thresholds, severity, acknowledgement, escalation, and closure.
- Route/contact actions, masking, purpose limitation, step-up needs, access audit,
  retention, and incident response.
- Whether any location source is permitted; its consent, accuracy, freshness, expiry,
  fallback, accessibility alternative, and prohibition on browser-derived inference.

Until these decisions are approved, OpenAPI must expose no production delivery
operations and the frontend flag must remain false.

## Contract deliverables

The backend ticket is complete only with versioned OpenAPI operation IDs, exact request
and response schemas, stable permission codes, all five scope dimensions, server-valid
actions, UTC instants, exact decimal strings/currency codes, pagination/realtime
semantics, idempotency/concurrency behavior, error envelopes, audit references, and
Arabic/English contract fixtures.

Operational activation also requires the
[Delivery operations runbook](../../operations/DELIVERY_BOARD_RUNBOOK.md) to be
approved and exercised in staging.
