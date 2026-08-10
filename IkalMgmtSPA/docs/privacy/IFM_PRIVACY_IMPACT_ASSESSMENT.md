# IFM privacy impact assessment — draft

Status: **DRAFT / NOT APPROVED**  
Date: 2026-07-30

This assessment is an engineering inventory, not legal approval. Applicable law,
approved business decisions, backend authorization, and retention contracts remain
authoritative. Unknown purposes, retention periods, providers, and permissions are
not invented here.

| Module     | Sensitive data in scope                                                            | Browser minimization/control                                                                            | Open decision or dependency                                                       |
| ---------- | ---------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------- |
| Customers  | masked contact, consent, address, order/complaint/rating and account-risk data     | minimal list rows; restricted details should load on demand; no persistent sensitive cache              | P0D-019, BKG-008; lawful purpose, retention, reveal/export permissions            |
| Applicants | contact, cover letter, CV, internal notes, status history                          | masked list; permission-gated detail; short-lived CV grant on demand; URL not persisted                 | P0D-011, BKG-015, BKG-024; audit, retention, communication rules                  |
| Employees  | identity, contact, assignment, documents, lifecycle and HR requests                | minimal list intent; sensitive detail permission; private file workflow; cleanup on session termination | P0D-012, BKG-016–019; retention, masking/reveal, access-disable timing            |
| Complaints | customer/order references, free text, replies and status history                   | privacy-safe snippets; detail on demand; complaint text prohibited from URLs, persistence and telemetry | P0D-013, BKG-010, BKG-027; categories, retention, assignment/rejection rules      |
| Audit      | actor, resource, scope, request identifiers and structured details                 | read-only structured rendering; export fails closed; no arbitrary markup                                | P0D-016, BKG-023, BKG-030; masking, retention, export bounds                      |
| Security   | login/OTP/permission signals, actor/IP/user-agent summaries and resolution history | separate restricted view; server risk authority; masking policy required                                | P0D-005, P0D-008, BKG-023; IP/user-agent visibility, retention, response workflow |

## Common controls

- Backend authorization and scope decisions are final.
- Sensitive data must not enter URLs, browser persistence, analytics, logs, or
  screenshots/fixtures.
- Query caches and registered sensitive state are cleared on terminal session
  failure, logout, or revocation.
- Downloads use a fresh short-lived grant and must not persist the signed URL.
- Exports remain unavailable until an approved bounded, masked, audited,
  expiring-delivery contract exists.
- Copy/reveal interactions remain unavailable unless explicitly classified and
  permissioned.

## Approval record

| Review                                  | Owner      | Decision | Evidence |
| --------------------------------------- | ---------- | -------- | -------- |
| Product purpose/minimization            | Unassigned | Pending  | —        |
| Backend contract/security               | Unassigned | Pending  | —        |
| Privacy/legal and retention             | Unassigned | Pending  | —        |
| Information security/residual risk      | Unassigned | Pending  | —        |
| Accessibility of masking/reveal/copy UX | Unassigned | Pending  | —        |
