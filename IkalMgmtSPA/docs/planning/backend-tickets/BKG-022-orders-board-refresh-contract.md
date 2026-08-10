# BKG-022 — Orders filtering, pagination, and refresh contract

Priority: P1  
Status: PARTIAL  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)  
Affected frontend: Orders Board, Order Detail  
Feature flag: `ordersBoard`  
Source: [IFM-BE-014](IFM-BE-014-orders-board-projection.md)  
Decision: [ADR-044](../../decisions/ADR-044-bkg-021-026-platform-contract-boundaries.md)

## Verified foundation

Order reads and transitions exist, and the frontend has bounded visibility-aware
polling. This does not establish an approved backend refresh or realtime policy.

## Remaining closure evidence

- P0D-014 approval for lifecycle ownership, cancellation, refunds, and alerts;
- bounded zero-based pagination and allowlisted scope/date/status filters;
- stable ordering, exact decimal strings/currency, payment state, elapsed-time
  inputs, exception indicators, and safe labels;
- server-returned valid actions, or an approved sufficient-state contract;
- polling interval/rate-limit/cache validators or approved realtime delivery,
  reconnect, ordering, deduplication, and cursor semantics;
- frozen OpenAPI, conflict/scope/integration evidence, and named review.
