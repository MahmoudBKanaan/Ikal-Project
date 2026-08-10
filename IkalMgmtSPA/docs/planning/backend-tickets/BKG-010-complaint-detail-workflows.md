# BKG-010 — Complaint Detail and Workflows

Status: IMPLEMENTED — VALIDATION BLOCKED  
Priority: P1  
Owner role: Backend technical lead; person: UNASSIGNED  
Reviewer role: Customer-service/product reviewer; person: UNASSIGNED

Stable detail, assign, unassign, resolve and reject routes now expose the existing
server-owned services under `/api/v1/complaints/{id}`. Permissions remain
`complaint.read` and `complaint.manage`; service scope and audit remain authoritative.
Closure awaits P0D-013, frozen OpenAPI, prohibited tests and named review.
