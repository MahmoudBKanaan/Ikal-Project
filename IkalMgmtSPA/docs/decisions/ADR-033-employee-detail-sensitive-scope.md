# ADR-033: Employee Detail sensitive scope

## Status

Proposed.

## Context

The backend exposes restricted employee contact detail under
`hr.employee.sensitive.read`. Authorization succeeds only at the employee legal
entity or brand scope, inaccessible records are concealed, and successful reads are
audited. The response has no outlet, document, salary, lifecycle history, or version.

## Decision

Register UUID-only private lazy `/hr/employees/:employeeId` behind default-false
`employeeDetail`. Strictly adapt `EmployeeResponse`, key it by all five current
scopes plus employee ID, prohibit prefetch/persistence, and treat backend
authorization and concealed 404 as final.
Only the opaque employee UUID may appear in the route. Contact and response data are
prohibited from browser persistence, logs, analytics, screenshots and real-data
fixtures. Hire date remains date-only without Riyadh conversion; no currency field
exists.
Mask contact immediately in the adapter and retain no raw contact in the view model;
explicit reveal requires a future audited policy/contract. Keep documents, HR
requests, account status, timeline, and audit trail unavailable until IFM-BE-029.
Do not expose edit/hire/termination links without exact permission, implemented
workflow, and an activated destination route.
Treat the backend as audit authority. Profile reads use
`hr.employee.sensitive_data.read`; authorized, scan-clean employee-document grants
use `file.sensitive.downloaded`. Neither event may contain sensitive values,
document metadata/content, storage keys, or signed URLs. Download execution remains
blocked until IFM-BE-029.

## Consequences

The responsive bilingual sensitive-detail foundation can be tested. Activation
requires P0D-009/P0D-012, frozen OpenAPI, session/scope integration, privacy review,
and verified cache clearing.
