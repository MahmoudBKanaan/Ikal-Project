# BKG-001 — Current-user/session Bootstrap

Status: IMPLEMENTED — VALIDATION BLOCKED  
Priority: P0  
Accountable owner role: Backend technical lead  
Accountable person: UNASSIGNED  
Reviewer role: IFM technical lead  
Reviewer: UNASSIGNED

`GET /api/v1/auth/session` rejects non-INTERNAL identities and returns user/company
identity, account status, MFA state, effective permissions and resolved scopes without
credential material.

Evidence:

- `backend/src/main/java/com/ikal/ops/security/api/CurrentUserSessionController.java`
- `backend/src/main/java/com/ikal/ops/security/service/CurrentUserSessionService.java`
- `backend/src/main/java/com/ikal/ops/security/dto/CurrentUserSessionResponse.java`
- ADR-040

Closure awaits the requested-but-not-run tests, frozen OpenAPI evidence, named
owner/reviewer and approval.
