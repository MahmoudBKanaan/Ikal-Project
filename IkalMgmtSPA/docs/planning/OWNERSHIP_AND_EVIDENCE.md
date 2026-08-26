# Ownership and Evidence Register

Transformation-boundary owners, reviewers, and the rule that generic UI work is not
domain completion are defined in
[ADR-050](../decisions/ADR-050-ifm-transformation-boundary.md). Screen status
(operational / partial / scaffold-only / backend-blocked) is
[IFM_SCREEN_STATUS_INVENTORY.md](IFM_SCREEN_STATUS_INVENTORY.md). Local-dev delivery
sequence is [VERTICAL_SLICE_MILESTONES.md](VERTICAL_SLICE_MILESTONES.md) (ADR-052).
This register does not override those records.

## Assignment rule

Each group requires exactly one named accountable owner and one different named
reviewer. Role labels below identify the required authority but are not substitutes for
people. Because no names were supplied, PLAN-002 remains `BLOCKED`.

| Task group                | Required owner role    | Accountable person | Required reviewer role             | Reviewer   | Evidence location          |
| ------------------------- | ---------------------- | ------------------ | ---------------------------------- | ---------- | -------------------------- |
| Decisions (`DEC-*`)       | Ikal product owner     | UNASSIGNED         | Architecture lead                  | UNASSIGNED | `docs/decisions/`          |
| Design (`P0D-*`)          | Product/design owner   | UNASSIGNED         | Accessibility/engineering reviewer | UNASSIGNED | `docs/design/`             |
| Planning (`PLAN-*`)       | IFM delivery lead      | UNASSIGNED         | Ikal product owner                 | UNASSIGNED | `docs/planning/`           |
| Frontend implementation   | IFM technical lead     | UNASSIGNED         | Senior frontend reviewer           | UNASSIGNED | Pull request and CI        |
| Backend dependencies      | Backend technical lead | UNASSIGNED         | IFM technical lead                 | UNASSIGNED | Linked backend tickets/PRs |
| Security and privacy      | Security/privacy owner | UNASSIGNED         | Independent security reviewer      | UNASSIGNED | Security gate evidence     |
| Quality and accessibility | QA lead                | UNASSIGNED         | Accessibility reviewer             | UNASSIGNED | Test reports and sign-off  |
| Release and operations    | Release owner          | UNASSIGNED         | Operations/on-call reviewer        | UNASSIGNED | Release evidence register  |

## Evidence-link requirements

Completion evidence must be durable and version-specific. Acceptable evidence includes
an approved ADR, repository file, immutable CI report, test artifact, reviewed pull
request, deployed-version dashboard, signed checklist, or ticket linked to the exact
release. Chat messages, screenshots without provenance, and statements such as “tested
manually” without test steps and result are insufficient.

Every board item must link:

- acceptance criteria;
- implementation or decision artifact;
- automated and manual validation as applicable;
- reviewer approval;
- release candidate or version when release-dependent.
