# ADR-045 — BKG-027–030 Edge Contract Boundaries

Status: PROPOSED  
Date: 2026-07-30  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)

## Decision

- Treat `/api/v1/complaints` as the management complaint resource and
  `/api/v1/customer/complaints` as the customer resource. Closure still requires a
  frozen generated OpenAPI inventory proving unique paths and operation identifiers.
- Preserve the implemented bearer-versus-cookie security branches, exact-origin CORS,
  conditional CSRF, and security headers, but do not approve a browser session
  architecture until P0D-004 is accepted and deployment-origin behavior is verified.
- Add `X-Correlation-Id` to browser CORS only through the approved security contract;
  current CORS exposes only `X-Request-Id`.
- Keep all frontend feature flags fail-closed. A local in-memory flag map is not an
  authoritative backend-module activation source.
- Treat backend request IDs as implemented foundation: the request filter propagates
  or generates IDs, returns headers, and supplies request context. Correlation
  validation/bounds, browser CORS, downstream propagation, and uniform safe error
  evidence remain required.

## Consequences

- BKG-027, BKG-028, BKG-029, and BKG-030 remain `PARTIAL`.
- No dependency is closed without frozen OpenAPI/deployment evidence and named review.
- No new session mechanism, deployment origin, feature activation, or support policy
  is invented.
- No tests were executed at the user's direction.
