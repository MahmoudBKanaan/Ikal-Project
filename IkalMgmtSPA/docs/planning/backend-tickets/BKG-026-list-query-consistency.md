# BKG-026 — Consistent pagination, filtering, and sorting

Priority: P1  
Status: PARTIAL  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)  
Affected frontend: Brands, menus, applications, employees, audit, and applicable lists  
Decision: [ADR-044](../../decisions/ADR-044-bkg-021-026-platform-contract-boundaries.md)

## Verified foundation

Some resources expose bounded pagination or filters, while applications, employees,
and other inventories still document unbounded or incomplete contracts. Client-side
slicing cannot be represented as server pagination.

## Remaining closure evidence

- one documented zero-based page envelope and bounded default/maximum sizes;
- per-resource search/filter/sort allowlists and stable deterministic tie-breakers;
- scope identifiers included in authorization and query semantics;
- consistent malformed/out-of-range validation and localized error envelopes;
- migration/deprecation mapping for every affected endpoint;
- updated frozen OpenAPI, generated clients, compatibility report, performance and
  cross-scope evidence, and named review.
