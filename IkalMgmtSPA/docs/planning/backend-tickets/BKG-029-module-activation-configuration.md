# BKG-029 — Backend module activation configuration

Priority: P1  
Status: PARTIAL  
Owner role: Platform/backend technical lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)  
Affected frontend: Navigation and routing  
Decision: [ADR-045](../../decisions/ADR-045-bkg-027-030-edge-contract-boundaries.md)

## Verified foundation

The SPA has a typed feature-flag catalogue, fail-closed defaults, and in-memory
application state. Post-MVP capabilities default to disabled. No authoritative
deployment configuration or backend projection currently supplies activated modules.

## Remaining closure evidence

- choose an approved non-secret runtime configuration or permission-filtered backend
  endpoint as activation authority;
- define environment, release, audience/scope, defaults, unknown-key behavior, cache
  lifetime, refresh, rollback, and outage behavior;
- ensure activation cannot expand backend permission or expose unsupported navigation,
  prefetch, queries, mutations, or background polling;
- bind activation to the compatible backend release/module inventory;
- document emergency disable and audit/change-control behavior;
- frozen schema/configuration, staging evidence, and named review.
