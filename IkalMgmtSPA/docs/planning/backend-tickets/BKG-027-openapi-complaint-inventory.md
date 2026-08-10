# BKG-027 — OpenAPI complaint-path and inventory correction

Priority: P0  
Status: PARTIAL  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)  
Affected frontend: API client, Complaints  
Decision: [ADR-045](../../decisions/ADR-045-bkg-027-030-edge-contract-boundaries.md)

## Verified foundation

The backend source separates management complaints at `/api/v1/complaints` from
customer complaints at `/api/v1/customer/complaints`. Management detail and extended
workflow routes use stable complaint-ID paths.

## Remaining closure evidence

- retrieve and archive OpenAPI from the actual staging backend build;
- prove every complaint method/path and operation ID is unique and unambiguous;
- reconcile generated-client inventory discrepancies, duplicate schemas, envelopes,
  permissions, pagination, filters, errors, and deprecated operations;
- publish reviewed before/after OpenAPI diff and compatibility decision;
- update the screen/API/permission matrix and generated clients;
- named accountable owner and different named reviewer approval.

No OpenAPI generation or compatibility tests were run for this update.
