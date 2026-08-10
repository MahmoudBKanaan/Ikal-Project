# BKG-021 — Permissioned settings/read models

Priority: P1  
Status: PARTIAL  
Owner role: Backend technical lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)  
Affected frontend: Settings  
Feature flag: `settings` (default false)  
Source: [IFM-BE-039](IFM-BE-039-settings-information-architecture.md)  
Decision: [ADR-044](../../decisions/ADR-044-bkg-021-026-platform-contract-boundaries.md)

## Verified foundation

`GET /api/v1/auth/session` supplies current-user/effective-access data. Existing
notification-template and content operations may own their respective sections.
These do not constitute a complete Settings contract.

## Remaining closure evidence

- approved distributed section ownership, exact permissions, and scope;
- company/profile, MFA/session inventory and revocation, preferences/templates,
  app/content defaults, privacy/support, and safe integration-health projections;
- allowlisted health data with no secrets, credentials, tokens, private endpoints,
  or raw provider errors;
- mutation audit, version/conflict, idempotency, permission-refresh, and cleanup;
- frozen OpenAPI, generated client, integration evidence, and named review.
