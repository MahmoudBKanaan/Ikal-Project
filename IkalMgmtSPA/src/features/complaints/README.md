# Complaints feature

Owns complaint queues and operator actions after workflow policy approval. Complaint
data uses the sensitive server-state policy.

`/complaints` is private and lazy. `complaints` defaults false, so no MVP navigation
or requests exist. Verified backend operations are search/detail (`complaint.read`) and
reply/close (`complaint.manage`) at brand scope. The strict adapter is separate from
persistence entities. Reads reserve
`["complaints",companyId,legalEntityId,brandId,outletId,kitchenId]`; scope transition
cancels and clears incompatible queries. ADR-022 and IFM-BE-017 block activation.

The layout uses desktop content/sidebar columns and collapses to one column on tablet
and mobile, with identical information and no hover-only behavior. Arabic/English,
`bdi` identifiers, and `Asia/Riyadh` instant formatting are implemented. Currency is
not applicable because the verified complaint projection contains no money field.

Loading, empty, filtered-empty, permission-limited, validation, conflict, rate-limit,
integration-error, offline, disabled, submitting, concealed-not-found, and success
states are defined. Complaint text is never placed in URLs, persistent storage, logs,
analytics, screenshots, or real-data fixtures; detail text is not rendered in queue
cards. Functional E2E scenarios remain blocked while the route is disabled.

## API and queue coverage

- `GET /api/v1/complaints`: zero-based page/size plus supported brand, status,
  category, and assignee filters. Complaint text is never placed in query URLs.
- `GET /api/v1/complaints/{id}`: called only after explicit detail selection.
- `POST /api/v1/complaints/{id}/reply` and `/close`: mutations are never retried.

Priority, order filter, privacy-safe snippet, and reply-thread reads are absent.
Assign, resolve, and reject are not invented; IFM-BE-017 tracks these gaps.

Closure requires a trimmed non-empty reason (maximum 1000 Unicode code points), explicit
confirmation, and an in-flight guard. Rejection is unavailable. The backend exposes no
immutable status-history projection, so the UI cannot display one. After reply/close,
the queue, selected detail, customer complaint view, and dashboard counters are
invalidated for the full active scope.

## Acceptance evidence

Product, backend, security/privacy, accessibility, and QA reviewers are unassigned.
No approval or durable evidence link has been supplied; SCR-20-099 remains blocked.
