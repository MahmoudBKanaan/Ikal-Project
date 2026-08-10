# TEST-013–015 and E2E-001 Evidence Audit

Date: 2026-07-30  
Accountable role: Frontend QA lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)  
Execution constraint: No tests were run at the user's direction.

| Task     | Status  | Source evidence                                                                                                                                                                                                                       | Missing completion evidence                                                                                                                                                                                                         |
| -------- | ------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| TEST-013 | PARTIAL | Shared form conflict helpers compare versions and require explicit field reapplication; order detail reloads latest state after a 409 and requires explicit retry; multiple features represent conflict/stale states                  | Approved version contracts for every mutation, server concurrency integration coverage, cache invalidation checks, and an executed report                                                                                           |
| TEST-014 | PARTIAL | File orchestration specifications cover grant acquisition, private direct upload, completion, scan-pending display, expired grant rejection, fresh signed CV access, scan-pending failure mapping, and unauthorized download handling | Direct-upload failure recovery, completion retry/idempotency, scan rejection/deactivation, signed-URL expiry across each file purpose, production adapters, backend integration evidence, and an executed report                    |
| TEST-015 | PARTIAL | Shared transport parses `Retry-After`, blocks repeated actions, and maps 429; Login and OTP specifications exercise rate-limit state and resend blocking; many feature specifications render rate-limit states                        | Complete applicable search/mutation action inventory, HTTP-date and malformed-header cases, countdown/re-enable behavior across routes, staging rate-limit behavior, and an executed report                                         |
| E2E-001  | BLOCKED | Separate browser specifications exist for Login, OTP, brand/outlet selectors, and Dashboard quarantine                                                                                                                                | One activated integrated journey with an INTERNAL user, approved MFA/session contract, effective permissions/resolved scopes, authorized brand/outlet data, enabled dashboard aggregate, staging environment, and executed evidence |

## Completion rules

- Source presence is not passing evidence.
- A disabled-route or isolated mock specification does not satisfy the integrated
  E2E-001 journey.
- Conflict behavior must be verified against server-owned optimistic versions; a UI
  label alone is insufficient.
- File tests cannot claim production readiness while BKG-024 is blocked.
- Rate-limit completion requires the server response and `Retry-After` contract, not
  client-only timers.
- Attach immutable reports with release/environment identifiers and named review
  before changing any task to `DONE`.
