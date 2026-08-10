# BKG-030 — Request/correlation IDs and support-safe errors

Priority: P1  
Status: PARTIAL  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: Security/privacy reviewer (person unassigned)  
Affected frontend: All screens  
Decision: [ADR-045](../../decisions/ADR-045-bkg-027-030-edge-contract-boundaries.md)

## Verified foundation

`RequestContextFilter` generates or accepts request IDs, generates or propagates
correlation IDs, echoes both response headers, and places them in request context and
structured-log MDC. API standards require request IDs in response metadata.

## Remaining closure evidence

- bound and validate correlation identifiers rather than accepting arbitrary
  non-blank values;
- allow and expose the correlation header through approved browser CORS;
- standardize downstream job/provider propagation and retry correlation;
- prove every management success and safe error envelope returns applicable support
  identifiers without stack traces, secrets, internal exceptions, or sensitive data;
- approve localized support wording, contacts, and incident escalation under P0D-016;
- frozen OpenAPI, cross-endpoint integration evidence, log/privacy review, and named
  approval.
