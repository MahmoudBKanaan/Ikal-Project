# BKG-020 — Permission-filtered report aggregates and exports

Priority: P0  
Status: BLOCKED  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)  
Affected frontend: Reports  
Feature flag: unavailable report capabilities remain default false  
Source dependency: [IFM-BE-038](IFM-BE-038-reports-hub-contract.md)  
Decision: [ADR-043](../../decisions/ADR-043-bkg-017-020-workflow-report-boundaries.md)

## Blocking authority

The MVP report catalogue, exact report permissions, scope/date bounds, aggregate
semantics, drill-downs, and privacy projections are not approved. P0D-019 has not
approved export formats, limits, masking, audit, expiry, or secure delivery.

## Closure evidence required

- approved report catalogue and per-report read/export permissions;
- server-filtered order, complaint, recruitment, HR, and security projections with
  explicit scopes, date bounds, exact money/currency, and authorized drill-downs;
- approved P0D-019 export policy with bounded asynchronous delivery, masking,
  expiry, audit, duplicate-submission behavior, and safe filenames/downloads;
- no browser aggregation of unrestricted lists or calculation of authoritative
  totals, lifecycle states, or risk;
- frozen OpenAPI and permission/scope/privacy/performance/integration evidence;
- named accountable owner and different named reviewer approval.

Reports without an approved aggregate remain hidden or explicitly unavailable.
