# Applications List

Route: `/recruitment/applications` (private, lazy-loaded), gated by
`applicationsList`, default `false`.

Verified API: `GET /api/v1/recruitment/applications` (`search`) requires
`recruitment.application.read` and exact company scope. The queue returns a
server-paged `ManagementJobApplicationSummary` envelope (`content`, `page`,
`size`, `totalElements`, `totalPages`).

Encoded server query parameters are `jobPostId`, `status`, `hasCv`,
`cvScanStatus`, `hasInterview`, `interviewStatus`, `page`, `size`, `sortBy`
and `sortDirection`. The client uses safe-read retry and never loads
application detail for rows.

The adapter keeps opaque application/job IDs, applicant display name, server
masked email/phone (or immediately masks legacy raw contacts), status,
submission instant, `cvPresent`, safe `cvScanStatus`, and latest interview
status. It rejects `cvFileId`, cover letters, storage keys and signed URLs.

Stable sort is `submittedAt DESC, id DESC`. Allowlisted alternatives are
`status` and `applicantName`. Text search remains unsupported. Page size is
bounded (default 20, maximum 100). `SHORTLISTED` is only the server status.

Detail navigation requires a valid opaque UUID, `recruitment.application.read`,
and an enabled detail route. Return filters live once in memory, never
URLs/storage, and clear on consumption, logout or scope change.

The query key is
`["recruitment","applications",companyId,legalEntityId,brandId,outletId,kitchenId,…extendedScope,jobPostId,status,hasCv,cvScanStatus,hasInterview,interviewStatus,page,size]`.
Scope change cancels requests and clears incompatible sensitive data. Backend
403/concealed 404 remains final.

Desktop uses list/privacy-contract columns, tablet collapses them, and mobile
stacks equivalent card fields without hover-only behavior. Arabic/English
labels, bidi-safe contacts/status/IDs and Asia/Riyadh submission time are
supported. Currency is not applicable.

All requested shared states plus concealed not-found are accessible. Applicant
data is prohibited from persistent storage, URL state, logs, analytics,
screenshots, real-data fixtures and stale caches. Fixtures use reserved UUIDs,
`.invalid` email, invented names and phone numbers.

Unit tests cover rendering, paged adaptation, masking, permission, scope
isolation, pagination, empty/filtered-empty, filters, detail navigation,
privacy and RTL/LTR. Playwright covers disabled desktop/mobile direct URL,
refresh, no API/storage activity and absent navigation.
