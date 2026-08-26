# ADR-049: Adopt Knowledge Base v3.1 as IFM implementation scope

- **Status:** Accepted
- **Date:** 2026-08-19
- **Decision owner:** IFM technical lead
- **Approver:** IKAL implementation directive to adopt Knowledge Base v3.1
- **Related tasks/contracts:** Tech-lead baseline; supersedes ADR-046 for implementation scope
- **Supersedes:** [ADR-046](ADR-046-adopt-ifm-kb-v1.md)

## Context and conflict

IFM currently treats [ADR-046](ADR-046-adopt-ifm-kb-v1.md) and
`IKAL_Management_SPA_Knowledge_Base_v1.0.docx` as implementation authority. That v1.0
document, together with the IFM MVP/post-MVP split, excludes loyalty, delivery,
inventory, payroll, advanced offers, and related IFM-21/IFM-45 capabilities from
local-dev work.

Knowledge Base **v3.1** (15 August 2026) is the unified implementation authority for
backend, Public SPA, IFM, and Luqma. Decision D-001 makes it the single
implementation authority. Decision D-004 requires every documented capability to be
active in the local-dev profile; previously blocked or post-MVP items in older sources
are in scope. Two v3.1 addenda are normative:

1. Backend-managed brand home hero carousels (IFM-21 `/content`).
2. Canonical Saudi city and neighborhood catalogue (addresses and delivery matching).

Keeping IFM KB v1.0, ADR-046, or the MVP/post-MVP quarantine records as live scope
would silently shrink v3.1.

## Authority

1. Approved Ikal business decisions and applicable professionally validated law.
2. `/Knowledge Base.txt` v3.1, including both addenda.
3. This ADR.
4. Implemented backend behavior, migrations, and OpenAPI.
5. Supporting documentation, UI prompts, and visual sources (intent only).

## Decision

Adopt Knowledge Base **v3.1**, including both v3.1 addenda, as the **sole
implementation scope** for IFM and this workstream.

- Canonical file: `/Knowledge Base.txt`
- SHA-256: `4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c`
- Repository record: [docs/governance/KB_AUTHORITY.md](../../../docs/governance/KB_AUTHORITY.md)
- IFM policy: [KB_AUTHORITY.md](../governance/KB_AUTHORITY.md)

ADR-046 and IKAL Management SPA KB v1.0 are **historical source evidence**. They must
not be used to exclude a v3.1 screen, module, or contract from local-dev
implementation.

Older IFM MVP/post-MVP scope documents listed in
[HISTORICAL_IFM_SCOPE.md](../governance/HISTORICAL_IFM_SCOPE.md) are marked historical.
Fail-closed feature flags and unimplemented-contract gates may remain as **defect
mitigation** until the v3.1 contract exists. They are not a scope exclusion.

Production-only hardening (cloud deployment, issuer-enforced MFA) remains outside
this baseline, as Part XIV of the knowledge base records.

## Consequences

- Security and authorization: v3.1 permission and exact-scope rules govern. Older IFM
  documents cannot narrow or invent access.
- Privacy and retention: v3.1 privacy, masking, and file-scan rules govern.
- Financial/accounting: backend remains financial truth; IFM must implement the v3.1
  finance/payroll/VAT/ZATCA simulator screens as local-dev scope, not treat them as
  post-MVP exclusions.
- Data and migration: hero-carousel and Saudi location catalogue addenda are in scope.
- API and compatibility: missing OpenAPI operations for a v3.1 capability are defects.
- UI and accessibility: IFM-01 through IFM-48 in KB section 37 are the screen contract
  set, plus IFM-21 hero-carousel management from the v3.1 addendum.
- Operations and observability: release evidence must record the v3.1 digest above.

## Alternatives considered

- Keep IFM KB v1.0 as IFM-only authority: rejected. D-001 forbids a second
  implementation authority, and v1.0’s post-MVP split conflicts with D-004.
- Adopt v3.0 body without the addenda: rejected. The workstream requires both v3.1
  addenda.
- Delete older IFM scope documents: rejected. They remain audit evidence and must stay
  in the tree, labelled historical.

## Rollout and recovery

Record the v3.1 version and SHA-256 in repository docs. Mark conflicting older IFM
scope documents historical in place. Subsequent IFM work implements against v3.1.
A later KB version is adopted only through a superseding ADR and a new digest.

## Evidence

- Canonical file and SHA-256 in [docs/governance/KB_AUTHORITY.md](../../../docs/governance/KB_AUTHORITY.md).
- Historical inventory in [HISTORICAL_IFM_SCOPE.md](../governance/HISTORICAL_IFM_SCOPE.md).
- This ADR supersedes ADR-046 for implementation scope.
