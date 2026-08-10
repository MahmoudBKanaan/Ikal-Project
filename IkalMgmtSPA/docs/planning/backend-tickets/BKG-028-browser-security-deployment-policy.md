# BKG-028 — Browser security and deployment-origin policy

Priority: P0  
Status: PARTIAL  
Owner role: Security/backend technical lead (person unassigned)  
Reviewer role: Security/privacy reviewer (person unassigned)  
Affected frontend: All authenticated IFM routes  
Decision: [ADR-045](../../decisions/ADR-045-bkg-027-030-edge-contract-boundaries.md)

## Verified foundation

The backend has environment-driven exact CORS origins, conditional credential
support, bearer-mode CSRF disablement, cookie-mode CSRF protection, HTTPS enforcement
option, and security headers. Refresh-token services exist. Current CORS allows and
exposes `X-Request-Id` but not `X-Correlation-Id`.

## Remaining closure evidence

- accepted P0D-004 browser session architecture and P0D-005 privileged MFA policy;
- exact access/refresh credential placement, cookie attributes, CSRF exchange,
  rotation/reuse, concurrent refresh, logout, revocation, and multi-tab behavior;
- approved dev/staging/production origins and redirect targets;
- allow/expose `X-Correlation-Id` with bounded validation where approved;
- edge/CDN/proxy HTTPS and complete security-header ownership;
- staging browser preflight/credential/CSRF/refresh/revocation evidence;
- frozen OpenAPI/configuration evidence and named security review.
