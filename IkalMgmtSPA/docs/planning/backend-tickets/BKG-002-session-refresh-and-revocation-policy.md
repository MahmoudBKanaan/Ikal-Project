# BKG-002 — Session Refresh and Revocation Policy

Status: IMPLEMENTED — VALIDATION BLOCKED  
Priority: P0  
Accountable owner role: Backend technical lead  
Accountable person: UNASSIGNED  
Reviewer role: Security reviewer  
Reviewer: UNASSIGNED

Backend active-account, permission and scope authority is reloaded from persistent
state on every authenticated request. Removed access therefore fails closed even if
the frontend projection is stale. The SPA must reload `/api/v1/auth/session` and clear
incompatible caches after role/scope/account changes.

`POST /api/v1/auth/session/revoke-all` revokes all refresh-token families for the
current user and invalidates the current server-side browser session when enabled.
Account disable and password reset continue revoking refresh tokens immediately.

Evidence:

- `backend/src/main/java/com/ikal/ops/security/CurrentUserResolver.java`
- `backend/src/main/java/com/ikal/ops/security/service/SessionRevocationService.java`
- `backend/src/main/java/com/ikal/ops/security/api/CurrentUserSessionController.java`
- ADR-040

Closure awaits the tests prohibited for this task, P0D-004 approval, frozen OpenAPI,
named owner/reviewer and approval.
