# E2E-006–009 Evidence Audit

Date: 2026-07-30  
Accountable role: End-to-end QA lead (person unassigned)  
Reviewer role: IFM technical lead (person unassigned)  
Execution constraint: No tests were run at the user's direction.

| Task    | Status  | Source evidence                                                                                                                                                                                                            | Missing completion evidence                                                                                                                                                                                                                                                   |
| ------- | ------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| E2E-006 | BLOCKED | Content specifications cover bilingual validation, draft privacy, publish confirmation requirements, and the rule that public endpoints return published content only; unavailable preview/publication actions fail closed | P0D-010 publication roles/versioning/cache policy, complete CMS and protected-preview contracts, production file adapters if assets are used, scoped content-manager identity, public-projection comparison, and an executed staging journey                                  |
| E2E-007 | BLOCKED | Application-list adapters immediately mask contacts; detail specifications separate read/manage/download permissions, request fresh signed CV URLs, map scan/authorization failures, and validate status changes           | P0D-011 status/notes/CV/communication/retention policy, bounded privacy-minimal list projection, clean production-scanned CV, complete history/audit projection, production file/messaging adapters, scoped recruiter identity, and an executed staging journey               |
| E2E-008 | BLOCKED | Employee specifications separate list/create/sensitive-read/update permissions, prohibit persistence, invalidate after save, and document server audit event requirements                                                  | P0D-012 lifecycle/document/retention policy, employee document HTTP contracts, production file adapters, exact backend audit evidence for reads/downloads, scoped HR identities with positive/negative permissions, and an executed staging journey                           |
| E2E-009 | BLOCKED | User/role/scope API specifications cover assignment calls, explicit confirmation, self-lockout warnings, cache invalidation, and current-session refresh requirements; disabled routes fail closed                         | P0D-008 exact high-risk semantics/bootstrap administrator, complete role/scope removal and impact contracts, last-critical-admin concurrency enforcement, affected-session revocation evidence, scoped security-admin/target-user identities, and an executed staging journey |

## Completion rules

- Fail-closed or disabled-route tests prove quarantine, not an enabled happy path.
- Public content verification must compare anonymous public output against the
  server-published version and prove drafts remain inaccessible.
- Audit requirements must be demonstrated with backend evidence, not frontend
  constants or labels.
- Signed URLs must be short-lived, requested on demand, absent from persistence/logs,
  and backed by an approved clean scan.
- Security access removal must be observed from the affected session; refreshing only
  the administrator's current session is insufficient.
- Attach immutable reports with frontend/backend release IDs, environment, scoped
  identities, fixture provenance, audit references, and named review before marking
  any row `DONE`.
