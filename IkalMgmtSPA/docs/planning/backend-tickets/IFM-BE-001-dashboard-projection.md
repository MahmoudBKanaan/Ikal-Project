# IFM-BE-001 — Permission-filtered Dashboard Projection

Status: IMPLEMENTED — VALIDATION BLOCKED
Priority: P0  
Frontend flag: `dashboardAggregate` (default `false`)  
Related: SCR-04-002–SCR-04-025, SCR-04-090, ADR-006, P0D-008, P0D-017

## Outcome

Provide one server-generated IFM dashboard projection. The backend, not the browser,
must aggregate and filter all values using the authenticated INTERNAL identity,
effective permissions, and resolved company/legal-entity/brand/outlet/kitchen scope.

## Required projection

- generation timestamp as a UTC instant;
- order count, exact decimal/currency total, and server-defined order-stage counts;
- unresolved complaint, open recruitment application, pending HR-request, and
  security-alert counts;
- quick actions filtered by effective permissions and supported scope;
- supported date-filter metadata and resolved filter range;
- authorized deep-link descriptors only for activated IFM module routes.

An unavailable module must be omitted or represented as unavailable according to an
approved schema. Zero must mean an authorized, evaluated zero—not concealed access.

## Contract work

The backend owner must propose the method/path and schemas in OpenAPI. This ticket does
not pre-authorize a URL, permission code, date range, order state, or deep-link target.
The approved contract must define permission and scope semantics; date limits and
timezone boundaries; stable order-stage codes; exact money; shared errors and
rate-limits; freshness; and suppression rules preventing unauthorized inference.

## Acceptance evidence

- approved P0D-008 and frozen P0D-017 OpenAPI baseline;
- backend authorization and two-brand scope-isolation integration tests;
- tests proving partial permissions reveal only authorized sections/actions;
- Arabic/English, exact-money, Riyadh date-boundary, error and rate-limit fixtures;
- generated frontend types, adapter tests and staging E2E evidence;
- product, backend, security/privacy, accessibility and QA approval.

## Implementation evidence

- `backend/src/main/java/com/ikal/ops/dashboard/api/DashboardController.java`
- `backend/src/main/java/com/ikal/ops/dashboard/service/DashboardService.java`
- `backend/src/main/java/com/ikal/ops/dashboard/dto/`
- server count queries in the order, complaint, recruitment, HR-request and
  security-event repositories
- ADR-040

Implementation was completed without running tests at the user's direction. The
`dashboardAggregate` flag remains false until the frozen OpenAPI snapshot, automated
scope/permission evidence and required reviews exist.
