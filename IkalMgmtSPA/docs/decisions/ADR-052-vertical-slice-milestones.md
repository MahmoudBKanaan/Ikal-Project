# ADR-052: Vertical-slice IFM delivery milestones

- **Status:** Accepted
- **Date:** 2026-08-19
- **Decision owner:** IFM technical lead
- **Approver:** IKAL implementation directive to adopt Knowledge Base v3.1
- **Related tasks/contracts:** Tech-lead milestones; [ADR-049](ADR-049-adopt-kb-v3-1.md); [ADR-050](ADR-050-ifm-transformation-boundary.md); [ADR-051](ADR-051-generic-completeness-temporary.md); KB §§2, 16, 32, 37, 54, 62–65
- **Depends on:** [ADR-049](ADR-049-adopt-kb-v3-1.md), [ADR-050](ADR-050-ifm-transformation-boundary.md)
- **Plan:** [VERTICAL_SLICE_MILESTONES.md](../planning/VERTICAL_SLICE_MILESTONES.md)

## Context and conflict

ADR-050 defines when an IFM **domain** is complete. It does not define **in what
order** work is delivered. The repository still plans around:

- lists of screens and routes (IFM-01–IFM-48 as a backlog of pages);
- historical [RELEASE_MILESTONES.md](../planning/RELEASE_MILESTONES.md) promotion
  stages (dev → staging → pilot → production) that do not describe a local-dev
  operator outcome;
- frontend-only waves (shell, then adapters, then E2E) and backend-only waves
  (completeness shims, then “UI later”);
- a single generated-client epic (P0D-017) treated as a prerequisite that blocks
  every screen, or as work that never ships with a workflow.

KB §62: a feature is complete only when the traceability chain passes. KB §63–§64
require backend domain implementation, a generated client through adapters, the SPA
workflow, and **real-backend** Arabic/English E2E **together**. KB §54: integrated
E2E uses the real backend; synthetic Playwright is not that evidence (Client DoD
report).

A milestone that closes “all remaining pages” or “generated client only” has no
demonstrable end-to-end outcome.

## Authority

1. Approved Ikal business decisions and applicable professionally validated law.
2. `/Knowledge Base.txt` v3.1, including both addenda
   (SHA-256 `4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c`).
3. ADR-049, ADR-050, ADR-051, and this ADR.
4. Implemented backend behavior, migrations, and the current OpenAPI contract.
5. Supporting documentation (intent only).

## Decision

### 1. Local-dev delivery is vertical slices, not page lists

IFM local-dev work is planned as **vertical slices** (VS-01 onward) in
[VERTICAL_SLICE_MILESTONES.md](../planning/VERTICAL_SLICE_MILESTONES.md).

Each slice is one **demonstrable operator outcome** against the real local backend
(for example: “select brand scope and subsequent queries use that exact brand”).
A slice may include more than one IFM-xx ID only when they are one workflow
(IFM-17 with IFM-18; IFM-08 with IFM-09–11). A slice must not be “implement
screens 20–30.”

Dev → staging → pilot → production in RELEASE_MILESTONES.md remains the
**promotion** process for a candidate that already has slice evidence. It is not
the delivery plan.

### 2. A slice is closed only when four layers land together

A slice **exit** requires all of the following for the outcome named in the plan.
Partial layers leave the slice **open**.

| Layer            | Required evidence                                                                                                                                                                         |
| ---------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Backend contract | KB §63 for the operations the outcome uses: domain aggregate (not `IfmCompletenessController` / `management_documents` as final), permission, exact scope, audit, seed, OpenAPI operation |
| Generated client | Those operations present in the OpenAPI index; IFM adapters consume **generated** types; no new handwritten duplicate path/DTO for that outcome (KB D-007, §16, §64)                      |
| SPA workflow     | Dedicated runtime for the outcome (ADR-050). `OpsModuleRuntimePage` over completeness documents is not the workflow                                                                       |
| Real-backend E2E | `pnpm test:e2e:real` (or successor) in Arabic and English for the named outcome. `pnpm test` and `pnpm test:e2e:synthetic` do not close the slice                                         |

Owners: IFM technical lead and backend technical lead both record evidence
(ADR-050). QA lead records the real-backend E2E. Security/privacy owner records
evidence when the outcome mutates access, money, files, publication, or PII.

### 3. Generated client is incremental per slice

Do not wait for a single frozen IFM OpenAPI snapshot of every family before any
slice can exit. Do not ship a generated-client milestone with no operator
outcome.

Each slice adds or regenerates the operations **that outcome uses**, wires
adapters, and fails CI if those operations drift. A later catalogue-wide freeze
(P0D-017) may still happen; it does not replace per-slice generated-type use.

### 4. Completeness-backed screens are their own slices

Screens whose live API is generic completeness (ADR-051) are **not** bundled
into an earlier UI wave. Each such screen (or tightly bound pair) is a slice
that migrates the owning aggregate, then the client and E2E. Until then the
slice is **blocked**, not partially done because a route exists.

### 5. Forbidden milestone shapes

These cannot be accepted as slice exits or as the milestone plan:

- A list of disconnected UI pages or “remaining IFM routes.”
- Frontend-only or backend-only milestones for an IFM workflow.
- Synthetic component/E2E as the slice’s E2E evidence.
- Generic `OpsModule` list as the SPA workflow.
- Generated client, Storybook, or design-system work without a named operator
  outcome.
- Production-hardening (KB Part XIV) as a local-dev slice.

## Consequences

- Security and authorization: access-admin slices (users/roles/scopes) cannot
  exit on UI directory work; revocation and exact-scope E2E are required.
- Privacy and retention: customer/HR slices require masked lists, separate
  sensitive permissions, and real-backend concealment tests.
- Financial/accounting: order, payroll, tax, and accounting slices require
  server money/tax operations, not client-composed totals.
- Data and migration: completeness migration is in the same slice as the SPA
  workflow; a new UI on `management_documents` is not progress.
- API and compatibility: handwritten `api.ts` for a slice’s outcome is
  transitional only until that slice’s generated types exist; it does not exit
  the slice.
- UI and accessibility: required inside the SPA workflow layer, not a separate
  “a11y milestone” that closes screens.
- Operations and observability: promotion stages stay in RELEASE_MILESTONES.md.

## Alternatives considered

- Keep screen-by-screen UI inventory as the plan: rejected. That is a list of
  pages; KB §62 forbids completion by route or component.
- Finish P0D-017 generated client for all 429 families, then start UI: rejected.
  It has no operator outcome and delays every workflow.
- One “backend completeness replacement” epic then one “IFM remaining screens”
  epic: rejected. It disconnects contract from E2E.
- Use only promotion milestones (dev/staging/pilot/production): rejected. Those
  do not define what an operator can do in local-dev.

## Rollout and recovery

Plan and close work against
[VERTICAL_SLICE_MILESTONES.md](../planning/VERTICAL_SLICE_MILESTONES.md). If a
board item was `DONE` for a page without the four layers, reopen it to the
owning slice. Do not invent a fifth layer that allows UI-only exit.

## Evidence

- Domain completion: [ADR-050](ADR-050-ifm-transformation-boundary.md).
- Completeness temporary: [ADR-051](ADR-051-generic-completeness-temporary.md).
- Screen status: [IFM_SCREEN_STATUS_INVENTORY.md](../planning/IFM_SCREEN_STATUS_INVENTORY.md).
- Client DoD classification: [IFM_CLIENT_DOD_EVIDENCE.md](../quality/IFM_CLIENT_DOD_EVIDENCE.md).
- Traceability: [contracts/traceability.yaml](../../../contracts/traceability.yaml).
