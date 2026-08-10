# Hiring Post Editor

Route: `/recruitment/jobs/:jobId/edit` (private, UUID-only, lazy-loaded).

The route is gated by `hiringPostEditor`, default `false`; navigation and API traffic
remain absent pending ADR-029.

| Operation                   | Path                                  | Permission           |
| --------------------------- | ------------------------------------- | -------------------- |
| Authorized list/read source | `GET /api/v1/recruitment/jobs`        | `recruitment.manage` |
| Create                      | `POST /api/v1/recruitment/jobs`       | `recruitment.manage` |
| Update content              | `PATCH /api/v1/recruitment/jobs/{id}` | `recruitment.manage` |

Create/update clients use exact backend fields and never retry mutations. Validation
mirrors required bilingual values, Unicode code-point limits, prohibited control
characters, and the server job-type enum. Backend 422 remains final.

The adapter exposes opaque IDs, bilingual title/description/requirements, job type,
server status, and publication/closure instants only. No persistence entity is
exposed. The management API now provides a tenant-scoped single-job endpoint;
the editor loads that projection directly and conceals inaccessible jobs.

Location, privacy notice, applicant count, publish/close actions, and optimistic
version are absent and not rendered.

Backend behavior confirms create always returns `DRAFT`; PATCH edits content only
and accepts no lifecycle field. IFM-BE-025 tracks explicit publish/close,
missing fields, applicant impact, audit and conflict behavior.

The query key is
`["recruitment","hiring-post-editor",companyId,legalEntityId,brandId,outletId,kitchenId,jobId]`.
Scope transition cancels and clears incompatible data. The guard is exactly
`recruitment.manage`; backend 403/concealed 404 is final.

Desktop editor/contract columns collapse on tablet, and mobile stacks equivalent
fields without hover-only behavior. Arabic and English values are retained. IDs,
types and status are bidi isolated; backend instants use Asia/Riyadh. Currency is
not applicable.

Preview uses current protected management-form data only, is labeled “not public,”
and makes no anonymous request. Anonymous job APIs return only genuinely published
records with publication instants.

All requested shared states plus concealed not-found are accessible. Recruitment and
applicant data cannot enter persistent storage, logs, analytics, screenshots,
real-data fixtures, or stale caches. URL state contains only the opaque job ID.

Unit tests cover adaptation, validation, permission, scope keys, states, privacy,
Arabic/English, bidi and Riyadh time. Playwright covers disabled direct URL, refresh,
malformed ID, no API activity, and desktop/mobile. Activated happy, denial, expiry,
and backend failure await ADR-029, API-001 and AUTH-002.

After mutation, editor, management-list and affected public-published projections
are invalidated. Closing warnings/history UI remain blocked because applicant impact
and close contracts are absent, though the database foreign key does not
cascade-delete applications.

## Acceptance evidence

Product, backend, security/privacy, accessibility and QA are BLOCKED/unassigned.
Required evidence includes missing-field/lifecycle approval, frozen OpenAPI,
draft-isolation and applicant-retention review, accessible editor/preview evidence,
and activated create/update/denial/expiry/conflict/failure E2E. No sign-off is
inferred without a named reviewer and durable evidence link.
