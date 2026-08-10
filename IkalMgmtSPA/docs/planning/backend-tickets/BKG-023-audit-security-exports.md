# BKG-023 — Audit and security exports

Priority: P1  
Status: BLOCKED  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)  
Affected frontend: Audit Log, Security Log  
Decision: [ADR-044](../../decisions/ADR-044-bkg-021-026-platform-contract-boundaries.md)

## Blocking authority

It is not approved whether these exports remain in scope. P0D-019 has not defined
formats, maximum ranges, masking, audit, expiry, or secure delivery.

## Closure evidence required if retained

- explicit audit-export and security-export permissions and scopes;
- bounded filters/ranges and server-side generation;
- approved masking and privacy-minimal content;
- immutable export audit record, idempotency, progress, expiry, secure delivery,
  no-store behavior, and safe filename;
- frozen OpenAPI, security/privacy evidence, and named review.

No export control or endpoint is authorized until these gates are satisfied.
