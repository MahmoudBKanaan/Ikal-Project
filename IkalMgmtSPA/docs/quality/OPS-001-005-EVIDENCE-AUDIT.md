# OPS-001–OPS-005 evidence audit

Date: 2026-07-30  
Method: static source/document review only. No tests, monitoring calls, staging
simulation, deployment, failover, smoke check, or rollback exercise was run.

| Task    | Status  | Evidence                                                                                                                                                                | Remaining gate                                                                                                                                    |
| ------- | ------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------- |
| OPS-001 | PARTIAL | An allowlisted dashboard/alert specification covers errors, auth/refresh, API, route, upload, order freshness and deployment health; matching typed metric names exist. | Provider, instrumentation completeness, thresholds/windows, routing, retention, dashboards, alerts and production evidence are unapproved/absent. |
| OPS-002 | PARTIAL | Draft runbooks cover all seven required incidents with safe containment, authority and rollback boundaries.                                                             | Named owners/contacts, alert links, provider/backend procedures, approved thresholds and exercised evidence are absent.                           |
| OPS-003 | PARTIAL | Support procedure permits release/environment and validated request/correlation IDs while explicitly prohibiting secrets and unnecessary PII.                           | Approved contacts/escalation system, training, localization and sampled support evidence are absent.                                              |
| OPS-004 | PARTIAL | Procedure defines scoped query cleanup, sensitive full cleanup, CDN boundaries and backend-authoritative emergency feature disable.                                     | BKG-029 remote configuration, provider purge mechanism, owners/authorization and executed disable/restore evidence are absent.                    |
| OPS-005 | BLOCKED | A structured staging exercise record and required scenarios/evidence now exist.                                                                                         | The staging incident simulation and rollback exercise has not been run and findings have not been closed.                                         |
