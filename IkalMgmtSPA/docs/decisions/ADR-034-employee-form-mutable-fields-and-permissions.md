# ADR-034: Employee Form mutable fields and permissions

## Status

Proposed.

## Context

The implemented backend separates employee creation, sensitive-profile loading, and
editing. Creation requires `hr.employee.manage`; edit loading requires
`hr.employee.sensitive.read`; saving requires
`hr.employee.sensitive.update`. The update contract does not accept employee number,
company, status, lifecycle state, or an optimistic version.

## Decision

Register the private UUID-only lazy route
`/hr/employees/:employeeId/edit` behind default-false `employeeForm`. Keep load and
save permission checks independent and treat backend authorization and target
legal-entity/brand scope as final.

Adapt only the HTTP employee projection. On edit, submit legal entity, brand,
bilingual names, phone, optional email, and the date-only hire date. Display employee
number as immutable and never invent status, lifecycle, version, or company mutation.
Key the edit read by all five current scope identifiers and employee ID. Do not
persist sensitive form or response data.

The backend supports creation, but SCR-32-001 defines only the edit route; no create
route or control is implied.
Outlet assignment, status mutation, optional account creation, and document
checklist are absent from the approved request contracts and remain unavailable
under IFM-BE-030. The reusable form may model the supported create request, but no
create route is registered until product approves its canonical path and the
remaining workflow boundary.

## Consequences

The form foundation and permission boundary are testable without fabricating a
contract. Activation still requires P0D-009/P0D-012, frozen OpenAPI, current-session
permissions/scopes, privacy-safe cache clearing, and integration evidence.
