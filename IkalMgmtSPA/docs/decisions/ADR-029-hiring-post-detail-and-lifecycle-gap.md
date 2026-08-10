# ADR-029: Hiring Post detail and lifecycle gap

## Status

Proposed.

## Context

The backend provides recruitment job list/create/update guarded by
`recruitment.manage`. Its management projection has bilingual title, description and
requirements, job type, server-owned status, and publication/closure instants.

There is no single-job GET, location, privacy-notice link, applicant count, explicit
publish/close operation, or optimistic version.

## Decision

Register private lazy `/recruitment/jobs/:jobId/edit` for UUID identifiers and use a
strict page adapter. Until a detail operation exists, the selected job may only come
from the authorized management list. Key reads by company, legal entity, brand,
outlet, kitchen, and job ID. Use only `recruitment.manage` as the UI guard, with
backend denial final.

Keep `hiringPostEditor` disabled pending frozen OpenAPI and session/scope integration.
Do not fabricate missing fields, lifecycle actions, or version behavior.

Create/update adapters may be implemented without retry. Create is server-owned
`DRAFT`; update is content-only. Draft preview uses protected form state and never
calls anonymous endpoints. Lifecycle and applicant impact remain blocked by
IFM-BE-025.

## Consequences

The responsive bilingual editor projection and state contract can be tested. Live
editing and lifecycle behavior remain gated.
