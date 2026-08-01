# ADR-047: Resolve canonical product aliases

- **Status:** Accepted
- **Date:** 2026-08-01
- **Decision owner:** IKAL product authority
- **Approver:** IKAL implementation directive dated 2026-08-01
- **Related tasks/contracts:** IFM-DEC-001, Product P0-3

## Context and conflict

KB v1.0 records “Bookma” and “EatalFood SBA” as unresolved source aliases and requires
the canonical names **Brand Ordering App** and **Ikal Foods Public SPA** until
IFM-DEC-001 is approved.

## Authority

The product decision supplied on 2026-08-01 directs the team to resolve IFM-DEC-001
and use only approved names in code.

## Decision

- “Bookma” means the canonical **Brand Ordering App**.
- “EatalFood SBA” means the canonical **Ikal Foods Public SPA**.
- Source code, routes, configuration, APIs, UI copy, tests, and new documentation use
  only the canonical names.
- Legacy aliases may appear only in this ADR, retained source evidence, migration
  notes, or search mappings explicitly labelled as legacy. They are not product names.

## Consequences

- Security and authorization: no change.
- Privacy and retention: no change.
- Financial/accounting: no change.
- Data and migration: persisted aliases, if later discovered, require an explicit
  migration; do not silently reinterpret unrelated values.
- API and compatibility: new contracts use canonical names.
- UI and accessibility: customer- and operator-visible labels use canonical names.
- Operations and observability: dashboards and support material use canonical names.

## Alternatives considered

- Keep aliases unresolved: rejected by the approved product direction.
- Rename canonical products to the legacy aliases: rejected because it conflicts with
  the KB naming model and creates unnecessary API/UI churn.

## Rollout and recovery

Repository search is the enforcement check. If a legacy alias appears outside
approved historical/decision evidence, replace it with the canonical name or document
the exceptional migration need in a new ADR.

## Evidence

- KB v1.0 IFM-DEC-001 decision row.
- Repository-wide alias search performed 2026-08-01.
