# Applications List

Route: `/recruitment/applications` (private, lazy-loaded), gated by
`applicationsList`, default `false`.

Verified API:

`GET /api/v1/recruitment/applications?jobPostId={uuid}&status={status}` requires
`recruitment.application.read`.

The client sends only encoded `jobPostId` and `status` and uses safe-read retry. It
never loads application detail for rows.

The strict adapter exposes application/job IDs, applicant display name, immediately
masked email/phone, server status and branded UTC submission instant. It excludes raw
contacts, persistence entities, CV and cover letter.

Only job and status filters are server-supported. Pagination, text search, sorting,
CV indicator and unrestricted client-side aggregation are absent.
`SHORTLISTED` is represented only by the server status.

Detail navigation requires a valid opaque UUID, the exact application-read
permission, and an enabled detail route. Return job/status filters live once in
memory, never URLs/storage, and clear on consumption, logout or scope change.

Detail contains a CV file ID but no scan state; list contains neither. Pending and
rejected CV indicators stay absent. Signed URLs are on-demand detail-only and never
persisted. IFM-BE-026 tracks bounded rows and CV state.

The query key is
`["recruitment","applications",companyId,legalEntityId,brandId,outletId,kitchenId,jobPostId,status]`.
Scope change cancels requests and clears incompatible sensitive data. Backend
403/concealed 404 remains final.

Desktop uses list/privacy-contract columns, tablet collapses them, and mobile stacks
equivalent card fields without hover-only behavior. Arabic/English labels, bidi-safe
contacts/status/IDs and Asia/Riyadh submission time are supported. Currency is not
applicable.

All requested shared states plus concealed not-found are accessible. Applicant data
is prohibited from persistent storage, URL state, logs, analytics, screenshots,
real-data fixtures and stale caches. Fixtures use reserved UUIDs, `.invalid` email,
invented names and phone numbers.

Unit tests cover rendering, strict adaptation, masking, permission, scopes, errors,
privacy and RTL/LTR. Playwright covers disabled desktop/mobile direct URL, refresh,
no API/storage activity and absent navigation. Activated happy, denial, expiry and
failure evidence awaits ADR-030, API-001 and AUTH-002.

## Acceptance evidence

Product, backend, security/privacy, accessibility and QA are BLOCKED/unassigned.
Evidence requires queue/filter/sort approval, frozen OpenAPI and IFM-BE-026,
applicant/CV privacy review, accessible RTL/reflow testing, and activated
happy/denial/expiry/failure E2E. No sign-off is inferred without named reviewers and
durable evidence links.
