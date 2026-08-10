# E2E-002–005 Evidence Audit

Date: 2026-07-30  
Accountable role: End-to-end QA lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)  
Execution constraint: No tests were run at the user's direction.

| Task    | Status  | Source evidence                                                                                                                                                                                                                                  | Missing completion evidence                                                                                                                                                                                                    |
| ------- | ------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| E2E-002 | BLOCKED | Scope-security specifications separate brand cache keys, reject ungranted scopes, require confirmation for mismatched mutation targets, and model guessed/direct/export boundaries                                                               | Approved P0D-009 hierarchy, two real staging brands, a one-brand INTERNAL user, backend-concealed cross-brand reads/mutations/exports, stale-cache setup, every relevant route, and an executed journey                        |
| E2E-003 | BLOCKED | Menu, item, price, exact-money, cache-invalidation, and private-upload component/API specifications exist; disabled-route browser specifications fail closed                                                                                     | Activated category/item/price/availability/lifecycle contracts, approved publication policy, BKG-024 production storage/scanning, clean scan fixture, public projection, scoped menu-manager identity, and an executed journey |
| E2E-004 | BLOCKED | Order API/component specifications map accept, send-to-kitchen, ready, complete, and cancel; permissions are independent; cancellation requires a reason; 409 reload requires explicit retry; affected caches are invalidated                    | Approved P0D-014 state/ownership policy, server-returned valid actions, exact order projection, deterministic concurrent actor, scoped operations identity, staging order fixtures, and an executed journey                    |
| E2E-005 | BLOCKED | Complaint clients model detail/reply/close without automatic mutation retry; mutation helpers validate reasons and invalidate queue/detail/dashboard/customer queries; privacy policy excludes complaint text from persistence/logging/analytics | Approved P0D-013 workflow/history/retention, complete reply-thread/status history, dashboard aggregate, scoped customer-service identity, privacy inspection, staging fixtures, and an executed journey                        |

## Completion rules

- Unit/component/API specifications do not substitute for one integrated browser and
  backend journey.
- A fail-closed disabled route proves quarantine only, not the enabled happy path.
- Backend authorization must prove isolation; frontend guards alone cannot satisfy
  E2E-002.
- E2E-003 cannot use a fake clean scan or anonymous draft preview as production proof.
- E2E-004 must use actions returned or authorized by the backend and include an actual
  concurrency conflict.
- E2E-005 evidence must inspect browser persistence, URLs, logs/analytics capture, and
  cache invalidation without recording complaint text.
- Attach immutable reports with frontend/backend release IDs, environment, scoped test
  identities, fixture provenance, and named review before marking any row `DONE`.
