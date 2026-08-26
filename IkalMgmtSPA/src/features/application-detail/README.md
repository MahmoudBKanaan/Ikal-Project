# Application Detail

Route: `/recruitment/applications/:applicationId` (private, UUID-only,
lazy-loaded), gated by `applicationDetail`, default `false` and enabled in
local-dev.

## Verified contracts

| Operation          | Generated id                         | Authorization                                                               |
| ------------------ | ------------------------------------ | --------------------------------------------------------------------------- |
| Restricted detail  | `getRecruitmentApplication`          | `recruitment.application.read` (server-audited PII read)                    |
| Status change      | `changeRecruitmentApplicationStatus` | `recruitment.application.manage`                                            |
| Notes list         | `applicationNotes`                   | `recruitment.application.read` or `recruitment.manage`                      |
| Create note        | `createApplicationNote`              | `recruitment.manage`                                                        |
| Interviews         | `listApplicationInterviews`          | `recruitment.application.manage`                                            |
| Schedule interview | `createApplicationInterview`         | `recruitment.application.manage`                                            |
| Update interview   | `updateApplicationInterview`         | `recruitment.application.manage`                                            |
| Applicant message  | `sendApplicantCommunication`         | `recruitment.application.manage`                                            |
| CV scan            | `getFileScanStatus`                  | `file.sensitive.download` or `file.manage`                                  |
| CV download URL    | `createFileDownloadUrl`              | file download permission, then purpose-aware `recruitment.application.read` |

Generated operation IDs only. Strict adapters never persist signed URLs,
applicant payloads, notes, or messages.

## Separately permissioned sections

| Section       | UI guard                                    | Backend truth                                                         |
| ------------- | ------------------------------------------- | --------------------------------------------------------------------- |
| Identity      | `recruitment.application.sensitive.read`    | Detail GET still uses `.read`; UI conceals PII without sensitive read |
| Answers       | `recruitment.application.sensitive.read`    | Cover letter only; job-question answers are not projected             |
| CV            | sensitive read + file download permission   | Audited short-lived signed URL; scan state from file scan             |
| Notes         | read to view, `recruitment.manage` to write | Completeness note family                                              |
| Interviews    | `recruitment.application.manage`            | List/create/update                                                    |
| Timeline      | `recruitment.application.read`              | Current status and submission instant only; history is not inferred   |
| Communication | `recruitment.application.manage`            | Send receipt only; no message list                                    |

Missing permission hides that section. Backend `403` and concealed `404`
remain authoritative. Cross-scope IDs fail closed as not-found.

## Mutations

Writes use `retryMode: "none"` and idempotency keys where the generated
contract requires them. Status, interview, and communication confirmations
state applicant-visible consequence. The frontend never claims email/SMS
delivery: SHORTLISTED, INTERVIEW, ACCEPTED, and REJECTED enqueue a backend
notification; communication returns `QUEUED` until the server records `SENT`.

Each CV click requests a new grant through `createFileDownloadUrl` and opens
it immediately. The helper returns no URL and never caches it. Scan
pending/failed/rejected, concealed 404, permission denial, and expiry fail
closed.

The query key is
`["recruitment","application-detail",companyId,legalEntityId,brandId,outletId,kitchenId,applicationId]`.
Scope change cancels and clears sensitive detail. Only the opaque application
ID appears in the route.
