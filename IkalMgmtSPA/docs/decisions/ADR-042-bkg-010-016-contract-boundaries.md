# ADR-042 — BKG-010–016 Contract Boundaries

Status: PROPOSED  
Date: 2026-07-30  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)

## Decision

- Expose existing complaint detail, assignment, unassignment, resolution and rejection
  services through stable `/api/v1/complaints/{id}` paths using existing
  `complaint.read` and `complaint.manage` authority.
- Preserve CMS draft/publication work as blocked by P0D-010. Do not invent publication
  roles, legal versioning, cache invalidation, unpublish or reorder semantics.
- Never expose draft preview anonymously. Protected preview remains blocked until its
  audience, expiry, cache and audit contract is approved.
- Expose existing user role/scope removal, effective-access and target-session
  revocation services. Backend effective authority remains database-resolved.
- Keep role-permission assignment/removal and impact projection blocked until
  high-risk/last-admin/session consequences are approved.
- Keep recruitment notes/reply/interview and notification-result contracts blocked by
  P0D-011. Existing list/detail/status capabilities do not authorize those workflows.
- Expose employee-document metadata list/register/revoke under the employee resource.
  Private upload, audited signed download and file deactivation remain owned by the
  existing File API.

No tests were executed at the user's direction. Flags remain default-off until frozen
OpenAPI and review evidence exist.
