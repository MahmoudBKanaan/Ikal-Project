# ADR-043 — BKG-017–020 Workflow and Report Boundaries

Status: PROPOSED  
Date: 2026-07-30  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)

## Context

BKG-017 and BKG-018 require server-owned HR lifecycle orchestration. BKG-019
requires a product decision before extending HR requests. BKG-020 requires
permission-filtered reports and controlled exports. The applicable lifecycle,
permission, retention, privacy, and export decisions are not approved.

## Decision

- Keep hire orchestration blocked until P0D-012 approves lifecycle states,
  approvals, access activation, document requirements, recovery, audit, and
  retention. The browser must not coordinate a transaction across employee,
  account, role, scope, document, approval, and activation APIs.
- Keep termination orchestration blocked until P0D-012 approves termination
  states, reasons, approvals, effective timing, access disable/session revocation,
  blockers, document/asset handoff, audit, and retention. The browser must not
  chain destructive lifecycle calls.
- Keep HR-request assignment, replies/conversation, and employee self-service
  creation blocked until product confirms they remain in scope and approves exact
  permissions, privacy, notification, retention, and audit behavior. Existing
  list/approve/reject behavior does not authorize these extensions.
- Keep report aggregates blocked until the MVP report catalogue, exact read/export
  permissions, supported scopes, date bounds, projection semantics, drill-downs,
  and privacy rules are approved.
- Keep exports blocked until P0D-019 approves formats, maximum ranges, masking,
  audit, expiry, secure delivery, and duplicate-submission behavior. The browser
  must not aggregate unrestricted lists or calculate authoritative totals or risk.
- Keep `hireWorkflow`, `terminationWorkflow`, `hrRequests` extended actions, and
  unavailable report capabilities hidden or inert until their server contracts,
  frozen OpenAPI evidence, named review, and required verification exist.

## Consequences

- BKG-017, BKG-018, BKG-019, and BKG-020 remain `BLOCKED`; they are not closed.
- No workflow state, permission, retention period, report rule, or export policy is
  invented in frontend or backend code.
- Accountable owner and reviewer roles are recorded, but named people remain
  unassigned and must be assigned before work enters `IN_PROGRESS`.
- No tests were executed at the user's direction.
