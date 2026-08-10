# SEC-001–004 Evidence Audit

Date: 2026-07-30  
Accountable role: Security lead (person unassigned)  
Reviewer role: Independent security reviewer (person unassigned)  
Execution constraint: No tests, builds, scanners, deployments, or penetration
activities were run at the user's direction.

| Task    | Status  | Evidence                                                                                                                                                                                             | Missing completion evidence                                                                                                                                                                                                 |
| ------- | ------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| SEC-001 | PARTIAL | [IFM threat model](IFM_THREAT_MODEL.md) records assets, trust boundaries, authentication/session/XSS/CSRF/clickjacking/permission/scope/file/export/supply-chain threats, controls and blockers      | Named security/product/privacy review, accepted policies, abuse-case validation, findings register and residual-risk acceptance                                                                                             |
| SEC-002 | PARTIAL | Backend API security config uses a strict `default-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'none'` policy without `unsafe-inline` or `unsafe-eval`                          | Deployed SPA asset inventory, approved host CSP directives/nonces/hashes/connect origins, report-only rollout, violation monitoring, browser verification and deployment evidence                                           |
| SEC-003 | PARTIAL | Backend config provides MIME sniffing protection, frame denial, API CSP `frame-ancestors 'none'`, no-referrer policy, restrictive permissions policy, HSTS option and cross-origin isolation headers | Actual static host/CDN/edge configuration, HTTPS redirect and HSTS ownership, SPA response-header capture in every environment, compatibility review and deployment evidence                                                |
| SEC-004 | PARTIAL | Frontend editors currently use text controls; repository search found no `dangerouslySetInnerHTML`; structured audit details render React text; policy prohibits arbitrary backend HTML              | Approved rich-text format and sanitizer/version policy, server-side sanitization at write/publish, client defense-in-depth if HTML is rendered, safe-link/media rules, malicious corpus validation and publication evidence |

## SEC-002 SPA CSP approval fields

- `default-src`, `script-src`, `style-src`, `img-src`, `font-src`, `connect-src`,
  `worker-src`, `object-src`, `base-uri`, `form-action`, `frame-ancestors`, and
  `upgrade-insecure-requests`;
- exact API, monitoring, asset and provider origins;
- nonce/hash strategy if required;
- prohibition of `unsafe-eval` and documented review for any proposed
  `unsafe-inline`;
- report-only rollout, reporting destination, PII scrubbing and incident ownership.

## SEC-004 minimum policy

- Store an approved structured format or sanitized HTML, never arbitrary executable
  markup.
- Sanitize on the authoritative server before persistence/publication.
- Use an allowlist for elements, attributes, URL schemes, link targets and embedded
  media; strip scripts, event handlers, style injection, forms, frames and dangerous
  URLs.
- Version the sanitizer policy and define re-sanitization behavior.
- Render plain text until an approved formatted-rendering path exists.
