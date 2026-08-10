# ADR-032: Employee List scope and pagination boundary

## Status

Proposed.

## Context

The backend exposes a privacy-minimal employee search under `hr.employee.read` with
legal-entity, brand, status, and normalized text filters. It authorizes at company
scope and returns an unbounded list. IFM requires five-level scope isolation and
P0D-012 has not approved employee lifecycle, sensitive access, or retention.

## Decision

Register private lazy `/hr/employees` behind default-false `employeeList`. Strictly
adapt `EmployeeSummary`; do not request contact, document, salary, or detail PII.
Key by all five scope dimensions and supported filters. Preserve hire date as
date-only. Do not invent pagination or narrower server authorization.
Do not send free-text employee search through the implemented GET `q` parameter
because it can expose PII in URLs and infrastructure logs. Keep search input
memory-only pending IFM-BE-028. Do not fabricate outlet or document-expiry fields.
Mark restricted fields visibly and omit them from the model. Detail navigation is
independently gated by `hr.employee.sensitive.read`; creation is independently gated
by `hr.employee.manage`. Both also require an activated destination route, so no dead
control appears before SCR-31/SCR-32 implementation.

## Consequences

The responsive bilingual foundation and all shared states can be tested. Activation
requires P0D-009, P0D-012, frozen OpenAPI, session scope integration, and IFM-BE-028.
