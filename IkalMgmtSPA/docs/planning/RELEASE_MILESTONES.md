# IFM Release Milestones

> **HISTORICAL (post-MVP scope lane) — not current implementation scope.**
>
> The post-MVP activation lane below recorded the pre-v3.1 IFM split. Knowledge Base
> **v3.1** D-004 places those capabilities in local-dev implementation scope. See
> [repository KB authority](../../../docs/governance/KB_AUTHORITY.md) and
> [ADR-049](../decisions/ADR-049-adopt-kb-v3-1.md).
>
> Production promotion stages (dev → staging → pilot → production) remain process,
> not a reason to exclude a v3.1 capability from local-dev work.
>
> **Local-dev delivery plan:** vertical slices with a demonstrable operator outcome
> (backend + generated client + SPA workflow + real-backend E2E together). See
> [VERTICAL_SLICE_MILESTONES.md](VERTICAL_SLICE_MILESTONES.md) and
> [ADR-052](../decisions/ADR-052-vertical-slice-milestones.md). This file is not
> that backlog.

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
