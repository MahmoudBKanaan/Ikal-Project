# DEP-003–DEP-006 evidence audit

Date: 2026-07-30  
Method: static source/configuration inspection only. No tests, builds, environment
requests, deployments, smoke checks, or rollback exercises were run.

| Task    | Status  | Evidence                                                                                                                                                                       | Remaining gate                                                                                                                               |
| ------- | ------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | -------------------------------------------------------------------------------------------------------------------------------------------- |
| DEP-003 | PARTIAL | Provider-neutral cache rules require revalidation for HTML, no-store for runtime config, immutable hashed assets, and no CDN cache/SPA fallback for API/download/export paths. | Provider mapping, approved release window, deployed response/CDN evidence and sensitive endpoint inspection are absent.                      |
| DEP-004 | PARTIAL | A two-slot/equivalent controlled promotion and immutable rollback procedure defines compatibility, pilot, observation, thresholds and evidence.                                | Hosting provider implementation, approved rollout percentages/windows/thresholds and an executed rollback exercise are absent.               |
| DEP-005 | BLOCKED | A privacy-safe staging smoke record covers login, bootstrap, scope, core read, safe reversible mutation and cleanup.                                                           | No approved deployed staging candidate, synthetic identities/scopes, safe mutation, execution or review evidence exists; tests were not run. |
| DEP-006 | PARTIAL | A machine-readable empty allowlist, fail-closed verifier and human matrix require exact frontend/backend/OpenAPI identities.                                                   | P0D-017/API-001 baseline, approved rows, repository variables, CI execution and staging compatibility evidence are absent.                   |
