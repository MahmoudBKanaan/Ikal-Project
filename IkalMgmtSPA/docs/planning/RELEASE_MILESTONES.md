# IFM Release Milestones

## Separation rule

MVP launch and post-MVP activation are separate release decisions. A post-MVP
capability may not be combined with MVP launch unless it has its own approved activation
decision, evidence, owner, reviewer, rollback/forward-fix plan, and go/no-go record.

## Milestones

| Milestone  | Entry criteria                                                                                          | Exit criteria                                                                                                                                                   | Promotion authority                                                 |
| ---------- | ------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------- |
| Dev        | Approved task scope; dependencies identified; owner/reviewer assigned                                   | Build, types, lint, unit/component tests, OpenAPI verification, and relevant integration tests pass; no secrets or sensitive test data                          | IFM technical lead and reviewer                                     |
| Staging    | Immutable candidate from CI; dev exit passed; production-like configuration and integrations available  | Full bilingual/responsive E2E, accessibility, security/privacy, migration/dependency, observability, and operational runbook validation passes; defects triaged | Release owner, QA, security/privacy, backend, and product reviewers |
| Pilot      | Staging sign-off; approved pilot users/scopes/data controls; rollback and support readiness             | Defined observation window passes; critical workflows and audit evidence verified; no unresolved P0 defect or scope/data leak                                   | Ikal product owner and release owner                                |
| Production | Pilot exit passed; DONE-001–DONE-007 evidence complete; backup/restore and production checklist current | Controlled deployment, smoke validation, observation window, final sign-off, and evidence closure complete                                                      | Authorized production approver                                      |

## Post-MVP activation lane

Post-MVP work uses the same dev → staging → pilot → production sequence but carries an
independent capability version, feature-flag change, acceptance plan, evidence set, and
approval. A disabled capability remains excluded from MVP acceptance and production
navigation.
