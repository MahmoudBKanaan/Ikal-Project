# ADR-031: Application Detail PII and CV authorization

## Status

Proposed.

## Context

The backend detail operation returns restricted applicant contact, cover letter and
CV file ID under `recruitment.application.read`. Status change uses
`recruitment.manage`. CV download is authenticated and then purpose-authorized by
the File module using `recruitment.application.read`, company access and clean scan;
it returns an audited short-lived signed URL.

Detail exposes no job summary, CV scan state, status history, internal notes,
audit-information projection or optimistic version. The detail read itself is
audited on the server, but that record is not returned.

## Decision

Register UUID-only private lazy `/recruitment/applications/:applicationId`. Keep
read, status management and CV download usability controls independent. Do not
invent a `file.read` requirement for CVs; backend purpose authorization is final.
Key detail by all five current-scope dimensions and application ID.

Keep `applicationDetail` disabled pending session/scope and sensitive file workflow
activation. Never persist PII or signed URLs. Do not infer a timeline from current
status or expose placeholder notes/audit records. IFM-BE-027 owns the missing
restricted subresource contracts and P0D-011 owns notes, access and retention policy.
Remove internal-note, reply and interview-scheduling controls until those contracts
are approved. Status mutation sends only the supported status after confirmation;
it cannot claim a reason was recorded or a notification was delivered. Each CV click
requests and immediately consumes a new signed URL; scan/deactivated failures fail
closed.

## Consequences

The protected responsive detail and full state contract can be tested. Live status,
CV, job-summary, timeline, notes and audit-information behavior remain gated.
