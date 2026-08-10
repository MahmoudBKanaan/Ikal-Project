# Application Detail

Route: `/recruitment/applications/:applicationId` (private, UUID-only,
lazy-loaded), gated by `applicationDetail`, default `false`.

| Operation         | Path                                                | Authorization                                                                     |
| ----------------- | --------------------------------------------------- | --------------------------------------------------------------------------------- |
| Restricted detail | `GET /api/v1/recruitment/applications/{id}`         | `recruitment.application.read`                                                    |
| Status change     | `POST /api/v1/recruitment/applications/{id}/status` | `recruitment.manage`                                                              |
| CV download URL   | `GET /api/v1/files/{cvFileId}/download-url`         | authenticated + CV-purpose `recruitment.application.read`, company and clean scan |

The strict view model contains opaque IDs, applicant contact, cover letter, status,
CV file ID and branded UTC submission instant only. No persistence entity, storage
key or signed URL is stored.

The implemented detail response does not contain a job summary, status timeline,
internal notes, or audit-information projection. The backend records the sensitive
detail read as `recruitment.application.pii.read`, but that internal audit event is
not returned to the browser. These sections remain explicitly unavailable pending
[IFM-BE-027](../../../docs/planning/backend-tickets/IFM-BE-027-application-detail-history-notes.md)
and P0D-011; the UI never derives a timeline from the current status or invents
notes/audit entries.

Read, status mutation and CV download controls are independent. The backend is final
for 403/concealed 404 and purpose-aware download denial. CV does not use the generic
`file.read` permission; the File service requires the applicant-read permission and
records a sensitive-download audit after authorization.

Each CV action requests a new short-lived grant and opens it immediately. The helper
returns no URL and never caches, persists, logs, or sends it to analytics. Scan
pending/failed/rejected, concealed/deactivated 404, permission denial and expiry are
safe non-downloadable states. Because detail exposes no scan projection, these are
currently derived only from the download endpoint failure.

Status change sends exactly `{status}` after explicit confirmation, validates the
backend enum/result, disables duplicate submission at the UI state boundary, and is
never automatically retried. Reasons and notes are not supported by the request.
The backend audits actual changes and invokes its notification hook, but the result
does not confirm notification delivery; the frontend must not claim that a message
was delivered.

Internal notes, applicant reply and interview scheduling controls are removed.
IFM-BE-027 and P0D-011 must define their data, permissions, privacy, retention,
communications and audit behavior before controls are added.

The query key is
`["recruitment","application-detail",companyId,legalEntityId,brandId,outletId,kitchenId,applicationId]`.
Scope transition cancels and clears sensitive detail.
Permission loss, logout, and terminal session failure do the same. The route must
not prefetch detail, and neither the response nor signed download URL may enter
localStorage, sessionStorage, Cache Storage, logs, analytics, URLs, screenshots, or
real-data fixtures.

Desktop uses detail/privacy columns, tablet collapses them, and mobile stacks
equivalent fields/actions without hover-only behavior. Arabic/English labels,
bidi-safe contact/status/IDs and Asia/Riyadh submission time are supported. Currency
is not applicable.

All requested states plus concealed not-found are accessible. Applicant contact,
cover letter, CV ID and signed URLs are prohibited from persistent storage, logs,
analytics, screenshots, real-data fixtures and stale caches. Only the opaque
application ID appears in the route.

Unit tests cover strict adaptation, independent guards, scopes, privacy, rendering,
states, payload concealment, contract-gated sections and RTL/LTR. Playwright covers
disabled desktop/mobile direct URL, refresh, malformed ID, browser-storage safety
and no API activity. Activated happy, denial, expiry and backend failure remain
PARTIAL pending ADR-031, API-001, AUTH-002, IFM-BE-027 and file workflow activation.
