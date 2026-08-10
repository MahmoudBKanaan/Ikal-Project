# ADR-037 — Termination Workflow contract gap

- Status: Proposed
- Date: 2026-07-30
- Tasks: SCR-35-001–SCR-35-004

## Context

The KB requires a governed employee termination workflow. The implemented
backend/OpenAPI provides employee detail and separate user-management capability,
but no termination operation, exact termination permission, approval lifecycle,
coordinated access-disable/session-revocation operation, handoff model, or immutable
termination audit reference. P0D-012 is unresolved.

## Decision

Register `/hr/termination/:employeeId` as a private, lazy, UUID-only route behind
default-false `terminationWorkflow`, with no navigation entry or disabled-route API
activity. The exact termination permission remains `null`; neither
`hr.employee.manage` nor `security.user.manage` is treated as authorization to
terminate. The latter can only represent a separately authorized access-disable
capability after a backend workflow coordinates it.

Future reads must be keyed by employee ID and all five current-scope identifiers.
Scope change cancels in-flight work, clears sensitive draft/query state, closes the
view, and returns to `/hr/employees`. Backend scope and concealed-resource behavior
remain authoritative.

## Consequences

The route is structurally testable but not a functional production screen.
Activation requires P0D-012, a frozen OpenAPI contract, an exact permission, and
server-owned termination, approval, effective-time, handoff, access/session, audit,
idempotency, and conflict semantics.
