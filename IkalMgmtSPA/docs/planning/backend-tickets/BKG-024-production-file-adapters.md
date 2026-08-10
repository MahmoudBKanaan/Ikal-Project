# BKG-024 — Production object storage and malware scanning

Priority: P0  
Status: BLOCKED  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: Security/privacy lead (person unassigned)  
Affected frontend: Content, applicants, employee files, menu images  
Decision: [ADR-044](../../decisions/ADR-044-bkg-021-026-platform-contract-boundaries.md)

## Blocking authority

P0D-018 has not approved production object-storage or malware-scanning providers.
Existing file-domain boundaries and scan-state vocabulary are not production
adapter evidence.

## Closure evidence required

- approved providers, regions, credentials/secrets ownership, encryption, retention,
  deletion, availability, and incident policy;
- one-time upload grants, opaque keys, private storage, completion verification,
  authentic asynchronous scan results, quarantine, retry, timeout, and failure
  handling;
- short-lived authorized downloads with audit, expiry, no-store/referrer controls;
- provider health/monitoring without secret leakage;
- staging evidence, frozen OpenAPI, security review, and named approval.

Production file feature flags remain disabled.
