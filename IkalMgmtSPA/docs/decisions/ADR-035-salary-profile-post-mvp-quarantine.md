# ADR-035: Salary Profile post-MVP quarantine

## Status

Proposed.

## Context

The KB classifies payroll as post-MVP. The backend has no activated payroll module
or approved Salary Profile OpenAPI, DTO, permission, scope, money, audit, privacy,
or retention contract.

## Decision

Register UUID-only `/hr/employees/:employeeId/salary` behind default-false
`payroll`, with no navigation entry. Define no salary fields or guessed permission
codes. Every access decision fails closed and disabled navigation performs no API
activity.

Reserve a future query key containing all five scope identifiers and employee ID.
Prohibit persistent cache, storage, logging, analytics, screenshots, and salary-data
fixtures. Provide only a responsive bilingual contract-unavailable boundary.
IFM-BE-031 is the required activation contract for compensation components,
payment details, effective dates, lifecycle, masking, dual control, restricted APIs,
audit, retention, security review, and isolation tests. Real salary or bank details
are prohibited from fixtures and evidence.

## Consequences

The route and isolation behavior can be verified without presenting a fake payroll
feature. Activation requires a separately accepted post-MVP decision and complete
backend, legal/privacy, audit, security, exact-money, retention, and operational
contracts.
