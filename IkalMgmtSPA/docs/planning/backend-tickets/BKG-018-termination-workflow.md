# BKG-018 — Server-owned termination workflow

Priority: P0  
Status: BLOCKED  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)  
Affected frontend: Termination Workflow  
Feature flag: `terminationWorkflow` (default false)  
Source dependency: [IFM-BE-033](IFM-BE-033-termination-workflow.md)  
Decision: [ADR-043](../../decisions/ADR-043-bkg-017-020-workflow-report-boundaries.md)

## Blocking authority

P0D-012 has not approved termination states, reasons, approvals, effective timing,
access-disable/session-revocation timing, blocker checks, handoff requirements,
audit, or retention. `security.user.manage` alone cannot authorize termination.

## Closure evidence required

- approved P0D-012 lifecycle, access, retention, and legal policy;
- one server-owned orchestration contract with authoritative states, allowed
  actions, blockers, approvals, versions, idempotency, safe retry, and audit;
- immediate and future-dated access/session behavior governed by server time;
- frozen OpenAPI contract and generated-client compatibility evidence;
- permission, scope, privacy, security, concurrency, and integration evidence;
- named accountable owner and different named reviewer approval.

Until then, the route remains default-off and no destructive browser call chain is
permitted.
