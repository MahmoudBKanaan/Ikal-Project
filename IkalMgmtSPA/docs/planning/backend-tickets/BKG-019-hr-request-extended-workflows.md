# BKG-019 — HR request extended workflows

Priority: P1  
Status: BLOCKED  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)  
Affected frontend: HR Requests  
Feature flag: `hrRequests` (extended actions remain unavailable)  
Source dependency: [IFM-BE-035](IFM-BE-035-hr-request-extended-workflows.md)  
Decision: [ADR-043](../../decisions/ADR-043-bkg-017-020-workflow-report-boundaries.md)

## Blocking authority

Product has not confirmed assignment, management replies/conversation, or employee
self-service request creation as enabled scope. Exact permissions, privacy,
notification, retention, and audit behavior are also unresolved.

## Closure evidence required

- approved product scope decision for each optional capability;
- separate scoped contracts for assign/reassign, reply/history, and authenticated
  employee self-service creation where retained;
- server-returned eligible assignees, allowed actions, enums, validation, versions,
  idempotency, concealed access, audit, and notification results;
- employee identity derived from the authenticated session, never an arbitrary
  browser-supplied employee ID;
- frozen OpenAPI and permission/scope/privacy/integration evidence;
- named accountable owner and different named reviewer approval.

Unsupported actions remain absent rather than simulated.
