# BKG-003 — Permission-filtered Dashboard Aggregate

Status: IMPLEMENTED — VALIDATION BLOCKED  
Priority: P0  
Accountable owner role: Backend technical lead  
Accountable person: UNASSIGNED  
Reviewer role: IFM technical lead  
Reviewer: UNASSIGNED

`GET /api/v1/dashboard` returns server-generated order stages, unresolved complaints,
open applications, pending HR requests, unresolved security alerts and authorized quick
actions. Requested scope identifiers must be granted. Unauthorized or unsafe-to-filter
sections are `null`; zero means an authorized evaluated zero.

Evidence: backend `dashboard` package, IFM-BE-001 and ADR-040.

Closure awaits the tests prohibited for this task, frozen OpenAPI, named
owner/reviewer, security review and approval. The frontend flag remains false.
