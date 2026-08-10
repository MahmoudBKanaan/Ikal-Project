# BKG-017 — Server-owned resumable hire workflow

Priority: P0  
Status: BLOCKED  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)  
Affected frontend: Hire Workflow  
Feature flag: `hireWorkflow` (default false)  
Source dependency: [IFM-BE-032](IFM-BE-032-hire-workflow-orchestration.md)  
Decision: [ADR-043](../../decisions/ADR-043-bkg-017-020-workflow-report-boundaries.md)

## Blocking authority

P0D-012 has not approved employee lifecycle states, approvals, account activation,
document requirements, recovery behavior, audit, or retention. These rules cannot
be inferred from existing employee, security, scope, or file operations.

## Closure evidence required

- approved P0D-012 lifecycle and retention decision;
- server-owned atomic or resumable workflow with authoritative states, allowed
  actions, blockers, approvals, versions, idempotency, recovery, and audit;
- safe handling of employee/account/document/role/scope/outlet partial failures;
- frozen OpenAPI contract and generated-client compatibility evidence;
- permission, scope, privacy, security, and integration evidence;
- named accountable owner and different named reviewer approval.

Until then, the route remains default-off and the browser must not orchestrate hire.
