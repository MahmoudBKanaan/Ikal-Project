# Complaints feature

Owns complaint queues and operator actions after workflow policy approval. Complaint
data uses the sensitive server-state policy.

`/complaints` is private and lazy. Reads require `complaint.read`; assign, unassign,
reply, resolve, reject, close, and approved reopen require `complaint.manage` at the
resolved brand/company scope. Queue rows use a privacy-safe `descriptionSnippet`,
server-derived `priority`, assignee, and `validActions`. Detail loads on explicit
selection and includes the ordered staff/customer-visible thread, append-only status
history, and attachment scan state. Download is offered only when the server marks the
file `downloadable` (CLEAN and ACTIVE).

Visible buttons are the intersection of server `validActions` and `complaint.manage`.
Every mutation goes through shared confirmation/text dialogs and is never retried.
Customer-visible replies publish a local in-app notification that contains the
complaint id only. Complaint text is never placed in URLs, persistent storage, logs,
analytics, screenshots, or real-data fixtures.

## API coverage

- `generatedOperationDescriptor("search_3")`: zero-based page/size plus brand, status,
  operational-only, category, and assignee filters. The default operational queue is
  server-filtered to `OPEN`, `IN_REVIEW`, and `WAITING_CUSTOMER`, preserving correct
  pagination while excluding terminal complaints. Complaint text is never placed in
  query URLs.
- `generatedOperationDescriptor("get_7")`: called only after explicit detail selection.
- `generatedOperationDescriptor("createDownloadUrl")`: signed download for scanned files.
- `generatedOperationDescriptor("reply")`, `assign`, `unassign`, `resolve`, `reject`,
  `close`: mutations are never retried.
- `POST /api/v1/complaints/{id}/reopen`: approved reopen of RESOLVED or REJECTED into
  IN_REVIEW. CLOSED cannot reopen.

After mutation, the queue, selected detail, customer complaint view, and dashboard
counters are invalidated for the full active scope.

## Acceptance evidence

Product, backend, security/privacy, accessibility, and QA reviewers are unassigned.
No approval or durable evidence link has been supplied; SCR-20-099 remains blocked.
