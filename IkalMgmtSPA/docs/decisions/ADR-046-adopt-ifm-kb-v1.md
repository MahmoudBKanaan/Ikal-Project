# ADR-046: Adopt IKAL Management SPA KB v1.0

- **Status:** Accepted
- **Date:** 2026-08-01
- **Decision owner:** IKAL product and engineering authority
- **Approver:** IKAL implementation directive dated 2026-08-01
- **Related tasks/contracts:** Governance P0-1, REL-014

## Context and conflict

The repository contained the KB file and supporting decisions, but did not have a
single normative adoption record tied to an immutable digest. That allowed
unversioned ZIP snapshots or lower-authority implementation material to be mistaken
for release evidence.

## Authority

The KB identifies itself as the canonical implementation knowledge base and requires
conflicts to be resolved through an owned, dated ADR with impact and release linkage.

## Decision

Adopt `IKAL_Management_SPA_Knowledge_Base_v1.0.docx`, SHA-256
`7058e074837b7c59161abd6896a981bedf70e1010ca12dcb77f9ea4efda79d11`, as the IFM
implementation authority. Preserve it with the source. Every deviation requires an
accepted ADR before implementation. Unapproved conflicts fail closed.

The operational policy is [KB_AUTHORITY.md](../governance/KB_AUTHORITY.md).

## Consequences

- Security and authorization: lower-ranked material cannot broaden access.
- Privacy and retention: deviations require explicit impact and approval.
- Financial/accounting: browser behavior cannot override backend financial truth.
- Data and migration: migration deviations require compatibility and recovery plans.
- API and compatibility: missing or conflicting contracts remain gated.
- UI and accessibility: visual prompts cannot override accessibility or behavior.
- Operations and observability: release evidence records the KB digest and ADR set.

## Alternatives considered

- Treat the KB as advisory: rejected because it permits silent divergence.
- Use copied ZIP snapshots as authority: rejected because they are not immutable,
  attributable release evidence.

## Rollout and recovery

Add the KB, policy, ADR, and pull-request requirement to source control. A future KB
version is adopted through a superseding ADR and retains this version for audit.

## Evidence

- Repository KB path and SHA-256 in `docs/governance/KB_AUTHORITY.md`.
- Release evidence records under `docs/release/`.
