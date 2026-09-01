# ADR-050: Management SPA transformation boundary

- **Status:** Accepted
- **Date:** 2026-08-19
- **Decision owner:** IFM technical lead
- **Approver:** IKAL implementation directive to adopt Knowledge Base v3.1
- **Related tasks/contracts:** Tech-lead baseline; [ADR-049](ADR-049-adopt-kb-v3-1.md); KB §§2, 16, 32, 36–37, 62–65, 66–68
- **Depends on:** [ADR-049](ADR-049-adopt-kb-v3-1.md)

## Context and conflict

ADR-049 makes Knowledge Base **v3.1**, including both addenda, the sole IFM
implementation scope. The remaining conflict is **what work counts as transforming
IFM** and **when a domain is complete**.

Competing practices in this repository:

- Visual prompts, Storybook, shell chrome, and feature-flagged unavailable pages are
  treated as screen progress.
- Feature READMEs record Arabic labels, layout, and component tests while generated
  OpenAPI, permissions, and real-backend E2E remain blocked.
- [OWNERSHIP_AND_EVIDENCE.md](../planning/OWNERSHIP_AND_EVIDENCE.md) leaves people
  unassigned, so ownership of frontend vs backend vs contracts is implicit.
- Older MVP/post-MVP flags and production-hardening checklists are mixed into the
  same “not done” bucket.

KB §62: a feature is not complete because a class, endpoint shell, component, or UI
prompt exists. It is complete only when the entire traceability chain passes. KB §2
and §64 require backend truth, generated contracts, local providers, and real-backend
tests. KB Part XIV ( §§66–68) is production hardening and must not block or inflate
local-dev completion.

Without an explicit boundary, generic UI work can be counted as domain completion,
backend gaps can be treated as IFM out-of-scope, and cloud/MFA work can be treated as
IFM transformation.

## Authority

1. Approved Ikal business decisions and applicable professionally validated law.
2. `/Knowledge Base.txt` v3.1, including both addenda
   (SHA-256 `4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c`).
3. [ADR-049](ADR-049-adopt-kb-v3-1.md) and this ADR.
4. Implemented backend behavior, migrations, and the current OpenAPI contract.
5. Supporting documentation, UI prompts, and visual sources (intent only).

## Named owners

Accountable **owner** and a different **reviewer** are required for every
transformation slice. Role names below are the owners for this workstream. Named
people, when assigned, replace `UNASSIGNED` in
[OWNERSHIP_AND_EVIDENCE.md](../planning/OWNERSHIP_AND_EVIDENCE.md) without changing
these roles.

| Transformation slice                                                | Accountable owner                                                                   | Reviewer                      | May declare domain complete?                                      |
| ------------------------------------------------------------------- | ----------------------------------------------------------------------------------- | ----------------------------- | ----------------------------------------------------------------- |
| Workstream / IFM transformation                                     | IFM technical lead                                                                  | Senior frontend reviewer      | Only against the domain-completion rule in this ADR               |
| Frontend work (screens, adapters, query, i18n, a11y)                | IFM technical lead                                                                  | Senior frontend reviewer      | No, not alone                                                     |
| Backend dependencies (operations, permissions, scopes, seed, audit) | Backend technical lead                                                              | IFM technical lead            | No, not alone                                                     |
| Generated contracts (OpenAPI snapshot, generated client, drift CI)  | Backend technical lead (OpenAPI source) and IFM technical lead (client integration) | Senior frontend reviewer      | No, not alone                                                     |
| Local providers (identity, files/scan, payment, messages, CAPTCHA)  | Backend technical lead                                                              | IFM technical lead            | No. IFM consumes them; it does not own them                       |
| Production-hardening exclusions (KB Part XIV)                       | Release owner                                                                       | Security/privacy owner        | Never for local-dev IFM completion                                |
| Security, privacy, exact-scope, money, publication                  | Security/privacy owner for policy; backend technical lead for enforcement           | Independent security reviewer | Required sign-off on those domains; cannot be waived by UI review |
| Real-backend E2E, Arabic/English, accessibility                     | QA lead                                                                             | Accessibility reviewer        | Required evidence; not a substitute for missing contracts         |

The IFM technical lead is the **workstream owner**. The backend technical lead is the
**contract owner**. Neither may mark an IFM domain complete without the other’s
evidence on that domain.

## Decision

### 1. Transformation boundary

Transforming the Management SPA to Knowledge Base v3.1 means making every IFM screen
contract in KB §37 (IFM-01 through IFM-48), plus the v3.1 IFM-21 hero-carousel
addendum, **locally operational** against the real backend and local providers.

The boundary has five slices. Work outside a slice does not satisfy that slice.

### 2. Frontend work (in)

Owned by the **IFM technical lead**.

In scope:

- Routes, navigation, query keys, adapters, forms, and states for IFM-01–IFM-48 and
  the hero-carousel management surface.
- Fail-closed permission, exact-scope, concealment, conflict, and error handling.
- Arabic RTL and English LTR, accessibility, desktop-first responsive behavior.
- Session/scope-change cache clearing and privacy-safe logging.
- Consumption of the **generated** OpenAPI client through reviewed adapters only.

Out of this slice (must not be done as IFM frontend work):

- Inventing operations, DTOs, permission codes, scopes, money, tax, or transitions.
- Handwritten duplicate API paths or business DTOs (KB D-007, §16, §32, §64).
- Runtime mock business data, MSW as a runtime source, or fixture fallbacks.
- Treating a feature flag as authorization or as a v3.1 scope exclusion (ADR-049).

### 3. Backend dependencies (in as defects, not as IFM-owned domain logic)

Owned by the **backend technical lead**. Reviewed by the **IFM technical lead**.

A missing migration, permission, exact-scope check, OpenAPI operation, seed row, audit
event, or local-adapter behavior required by an IFM screen is an **implementation
defect** against v3.1 (ADR-049). It is not an IFM frontend gap and not a reason to
build a client-side substitute.

IFM may:

- record the dependency (ticket, matrix, fail-closed flag);
- integrate the operation once it exists.

IFM may not:

- mark the IFM domain complete while the dependency is missing;
- count a disabled/unavailable shell as the IFM-xx screen.

### 4. Generated contracts (in)

Jointly owned: **backend technical lead** (OpenAPI source of truth), **IFM technical
lead** (generated client and adapters).

- Clients are generated or mechanically verified from the backend OpenAPI for the
  management API group (KB D-007, §16).
- Adapters translate transport types to UI models. They must not invent fields or
  state transitions.
- CI must fail on drift, handwritten duplicate paths, or unknown permission codes.
- A screen with only handwritten `api.ts` types is **not** contract-complete.

Until an authenticated management OpenAPI snapshot is frozen, contract work is
incomplete. That incompleteness blocks domain completion. It does not exclude the
screen from transformation scope.

### 5. Local providers (in for local-dev operationality)

Owned by the **backend technical lead**. IFM uses them only through backend APIs.

Required local-dev providers remain those in KB §11 and D-006: local identity/session,
private object storage, malware-scan lifecycle, payment simulator, message gateway,
CAPTCHA simulator, and related signed webhooks. IFM must exercise the IFM-facing
workflows (files, preview, publication, payments/refunds where IFM acts, notifications)
against those adapters.

IFM must not:

- call MinIO, ClamAV, Keycloak, or simulators directly from the browser with secrets;
- skip scan/complete/publication rules because a local adapter exists;
- treat a simulator limitation as a product scope cut.

### 6. Production-hardening exclusions (out)

Owned by the **release owner** and **security/privacy owner**. Explicitly **outside**
this IFM transformation.

Per KB Part XIV / D-012, the following are not IFM transformation work and must not
be used as local-dev completion criteria or as reasons to skip a v3.1 IFM screen:

- Approved external OIDC issuer, production client registrations, issuer-enforced MFA.
- HTTPS-only production hosting, WAF, DDoS, production CORS/HSTS, KMS/HSM.
- Cloud network, managed production datastores, production SLO/on-call, DR drills.
- Production payment, SMS/WhatsApp, CAPTCHA, storage, and scan vendors.
- Qualified legal/PDPL/VAT/ZATCA/employment compliance sign-off.
- Production analytics vendors and real (non-synthetic) operating data.

Local-dev IFM completion is not a production claim. Missing production hardening is
not an IFM domain defect.

### 7. Domain completion rule (generic UI does not count)

An IFM domain (one IFM-xx screen contract, or a tightly bound group such as
IFM-17/IFM-18) is complete **only** when all of the following are true:

1. Backend: KB §63 for the operations that screen requires.
2. Generated contract: operation IDs exist in OpenAPI; IFM uses generated types via
   adapters; no duplicate handwritten path/DTO.
3. Frontend: KB §64 for that screen, including every required state in KB §32.
4. Traceability: KB §62 chain for that IFM ID (route, operation IDs, permissions,
   scopes, real-backend E2E).
5. Owners: IFM technical lead and backend technical lead both record evidence.
   Security/privacy owner records evidence when the screen handles sensitive data,
   files, money, publication, or access administration.

The following **must not** be counted as domain completion, alone or together:

- Design tokens, Material 3 layout, Storybook, or component catalog work.
- Navigation label, breadcrumb, route metadata, or empty/unavailable panel.
- Feature-flagged private lazy route that makes no authorized API call.
- Visual-prompt fidelity, screenshot, or visual-regression of a static shell.
- Component/unit tests that use MSW, JSON fixtures, or invented DTOs as the business
  source.
- Copy, RTL, or accessibility work on placeholder/unavailable content.
- “READY” or “PARTIAL” board labels inherited from a visual inventory.
- Backend controller or DTO shells without permission, scope, audit, seed, and tests.
- Generated-client scaffolding without the screen’s operations and adapters.

Board status `DONE` for an IFM domain requires the domain-completion rule above.
UI-only or shell-only work is at most `PARTIAL` and must name the missing contract,
permission, seed, or real-backend test.

## Consequences

- Security and authorization: UI review cannot close a screen that mutates access,
  money, publication, or files. Security/privacy owner and backend technical lead
  remain on the evidence path.
- Privacy and retention: generic lists and masked fixtures are not customer/HR
  completion.
- Financial/accounting: decimal-string rendering without server totals, refund, or
  payroll operations is not IFM-18/IFM-33/IFM-44/IFM-45 completion.
- Data and migration: hero-carousel and Saudi location addenda are backend-owned
  contracts plus IFM surfaces; a carousel layout without IFM-21 operations is UI only.
- API and compatibility: handwritten `api.ts` progress is not generated-contract
  completion.
- UI and accessibility: required, but insufficient without the traceability chain.
- Operations and observability: production runbooks, WAF, and on-call are excluded
  from this transformation; local request IDs and fail-closed errors remain in.

## Alternatives considered

- Count each IFM feature README “implemented” section as complete: rejected. KB §62
  forbids completion by component or prompt.
- Keep frontend-only ownership of IFM transformation: rejected. Backend dependencies
  and OpenAPI are half of every IFM screen.
- Include production hardening in the IFM transformation: rejected. KB D-012 / Part
  XIV separates it; including it would block local-dev operationality.
- Leave owners as unassigned people only: rejected. This ADR must name owners so
  generic UI work cannot be signed off as domain completion.

## Rollout and recovery

Use this ADR on every IFM domain pull request and board `DONE` request. If a domain
was previously marked complete on UI evidence alone, reopen it to `PARTIAL` and list
the missing traceability items. Feature flags may stay fail-closed until the contract
exists; that remains defect mitigation (ADR-049), not completion.

Supersede this ADR only with a later KB version adoption or an explicit revision of
the completion rule.

## Evidence

- Scope: [ADR-049](ADR-049-adopt-kb-v3-1.md), [KB_AUTHORITY.md](../governance/KB_AUTHORITY.md).
- Owner register: [OWNERSHIP_AND_EVIDENCE.md](../planning/OWNERSHIP_AND_EVIDENCE.md).
- Screen inventory: KB §37; [SCREEN_API_PERMISSION_MATRIX.md](../planning/SCREEN_API_PERMISSION_MATRIX.md)
  (MVP class column is historical).
- Client/backend DoD: KB §§62–65.
- Production exclusions: KB §§66–68.
- Traceability: [contracts/traceability.yaml](../../../contracts/traceability.yaml).
- Status inventory: [IFM_SCREEN_STATUS_INVENTORY.md](../planning/IFM_SCREEN_STATUS_INVENTORY.md).
- Delivery sequence: [ADR-052](ADR-052-vertical-slice-milestones.md),
  [VERTICAL_SLICE_MILESTONES.md](../planning/VERTICAL_SLICE_MILESTONES.md).
