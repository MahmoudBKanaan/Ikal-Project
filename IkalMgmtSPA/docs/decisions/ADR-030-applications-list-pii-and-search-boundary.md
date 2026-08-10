# ADR-030: Applications List PII and search boundary

## Status

Proposed.

## Context

The backend provides company-scoped application search guarded by
`recruitment.application.read`, with optional job-post and status filters. Its
summary contains applicant name, full email and phone, status and submission instant,
while CV and cover letter are intentionally detail-only.

There is no pagination, text search, sort contract, CV indicator, or separate
privacy-minimized masked-contact projection.

## Decision

Register private lazy `/recruitment/applications` and use a strict page adapter that
masks contact values immediately. Raw contacts never enter the view model. Use only
the exact application-read permission and key reads by all five current-scope
dimensions plus server-supported filters.

Keep `applicationsList` disabled pending frozen OpenAPI, session/scope integration,
and privacy approval. Do not fabricate CV state, pagination, search, or sort.

Detail navigation requires exact permission, enabled detail route and opaque UUID.
Preserve supported return filters only in one-time memory. CV scan state and bounded
results remain blocked by IFM-BE-026.

## Consequences

The responsive bilingual privacy-minimal list and state contract can be tested.
Live applicant access remains gated.
