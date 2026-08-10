# Job application management visibility (S-022)

## Purpose

Confirm that a public SPA submission and its CV remain visible through the **supported local IFM / backend management flow**, without inventing public-SPA admin UI.

## Backend management contract (local)

| Operation | Path | Permission / notes |
|---|---|---|
| List applications | `GET /api/v1/recruitment/applications?jobPostId=&status=` | `recruitment.application.read` |
| Application detail | `GET /api/v1/recruitment/applications/{id}` | `recruitment.application.read`; audits `recruitment.application.pii.read` |
| Status change | `POST /api/v1/recruitment/applications/{id}/status` | `recruitment.manage` |
| CV download grant | `GET /api/v1/files/{cvFileId}/download-url` | authenticated + CV purpose + company scope + **clean scan** |

Submission response from the public path is `{ id, jobPostId, status, submittedAt }` with **no** applicant PII. Management detail is the supported place to read applicant contact, cover letter, and `cvFileId`.

## IFM (IkalMgmtSPA) local surfaces

| Surface | Route | Feature flag (default) |
|---|---|---|
| Applications list | `/recruitment/applications` | `applicationsList` (default off until privacy integration approved) |
| Application detail | `/recruitment/applications/:applicationId` | `applicationDetail` (default off) |

Source READMEs:

- `IkalMgmtSPA/src/features/applications-list/README.md`
- `IkalMgmtSPA/src/features/application-detail/README.md`

List rows expose masked contact only; **CV download is detail-only**, on-demand signed URL, never cached in storage/logs/analytics.

## Local verification checklist

1. Public SPA: complete apply flow with a **clean** CV (ordinary filename under dev scanner AUTO).
2. Note `id` / `jobPostId` from the public submit receipt (or backend logs / DB for local dev).
3. Management: authenticate as a user with `recruitment.application.read` (and company scope).
4. List: `GET /api/v1/recruitment/applications?jobPostId={uuid}` — row appears with status `SUBMITTED`.
5. Detail: `GET /api/v1/recruitment/applications/{id}` — applicant fields + `cvFileId` present.
6. CV: `GET /api/v1/files/{cvFileId}/download-url` — short-lived grant only when scan is clean; open once, do not persist URL.
7. IFM: enable feature flags only in controlled local builds; open list/detail routes and confirm the same application and CV action.

## Non-claims

- Public SPA does not embed management list/detail screens.
- Pending / rejected / failed CVs must not be attachable on submit and are not downloadable as clean.
- No invented audit timeline is shown in IFM until backend projects it (IFM-BE-027).

## Evidence status

Automated public SPA tests cover submit gates and CV scan usability. End-to-end management visibility remains a **local operational check** against a running backend + authenticated IFM session.

Operational sequence: **U-011 / U-012** in
`docs/controlled/local-development/IFM_PUBLIC_SPA_PUBLISH_OPERATIONS.md`.
