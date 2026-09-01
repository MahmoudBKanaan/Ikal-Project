# IFM vertical-slice delivery milestones

- **Date:** 2026-08-19
- **Owner:** IFM technical lead
- **Reviewer:** Senior frontend reviewer (ADR-050); backend technical lead on contract layers
- **Authority:** Knowledge Base v3.1 §§62–65, [ADR-049](../decisions/ADR-049-adopt-kb-v3-1.md), [ADR-050](../decisions/ADR-050-ifm-transformation-boundary.md), [ADR-052](../decisions/ADR-052-vertical-slice-milestones.md)
- **Status inventory:** [IFM_SCREEN_STATUS_INVENTORY.md](IFM_SCREEN_STATUS_INVENTORY.md)
- **Client DoD:** [IFM_CLIENT_DOD_EVIDENCE.md](../quality/IFM_CLIENT_DOD_EVIDENCE.md)

This is the **local-dev delivery plan**. Each milestone is one operator outcome
that closes backend contract, generated client, SPA workflow, and real-backend
E2E **together**. It is not a list of routes.

Promotion (dev → staging → pilot → production) remains
[RELEASE_MILESTONES.md](RELEASE_MILESTONES.md) and is historical as **scope**.
Do not use those stages as the implementation backlog.

## Slice exit (all required)

A slice is **closed** only when the named **demonstrable outcome** is true in
local-dev with seeded synthetic data. UI pages without the outcome leave it open.

| Layer            | Closed means                                                                          | Does not close the slice                                 |
| ---------------- | ------------------------------------------------------------------------------------- | -------------------------------------------------------- |
| Backend contract | Domain operations for the outcome meet KB §63 (not final completeness shims, ADR-051) | Controller shell, JDBC stub, `management_documents` list |
| Generated client | Outcome operations in OpenAPI; adapters use generated types; CI drift fails           | Handwritten `api.ts` only; unused generated folder       |
| SPA workflow     | Dedicated runtime performs the outcome (ADR-050)                                      | Route, `OpsModule`, Storybook, unavailable panel         |
| Real-backend E2E | `pnpm test:e2e:real` Arabic and English for the outcome                               | `pnpm test`, `pnpm test:e2e:synthetic`                   |

Record the exit in the table at the bottom. `clientDodSatisfied` stays false in
the committed classifier until an **executed** real-backend report exists; mapping
`e2e-real` files is not a pass.

## Sequence

Dependencies run downward. Do not start a later slice’s SPA as a page wave while
an earlier slice’s E2E is still synthetic-only. Completeness slices (VS-11+) may
proceed in parallel with each other after VS-02 (scope) exists, but each still
exits on its own outcome.

### VS-01 Identity session

|             |                                                                                                                                                                                                                                                   |
| ----------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Screens     | IFM-01 Login, IFM-02 Password reset, IFM-03 Authentication policy                                                                                                                                                                                 |
| **Outcome** | An INTERNAL operator signs in with the local password adapter, refresh restores the session, password reset completes, and `/settings/security/authentication` shows non-secret provider health. Wrong user type and revoked session fail closed. |
| Depends on  | ADR-048 local cookie/password; running Postgres/Redis                                                                                                                                                                                             |
| Current gap | Login/reset UIs exist; generated client and bilingual real-backend E2E for the full outcome do not. IFM-03 is partial. `/auth/otp` is quarantined (not in this slice).                                                                            |

### VS-02 Exact scope

|             |                                                                                                                                                                                                                                                                                             |
| ----------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Screens     | IFM-05 Brand selector, IFM-06 Legal entity selector, IFM-07 Outlet/kitchen selector                                                                                                                                                                                                         |
| **Outcome** | Operator selects an exact brand, legal entity, and outlet/kitchen they are granted. The active scope is visible. Changing scope cancels in-flight queries, clears private cache, and subsequent list requests carry the new exact scope (no implicit inheritance). Guessed IDs 404/conceal. |
| Depends on  | VS-01 session                                                                                                                                                                                                                                                                               |
| Current gap | Selectors are operational for primary load; generated types, outlet-count/hours projection, and bilingual E2E of cache/scope switch remain open.                                                                                                                                            |

### VS-03 Menu to catalog

|             |                                                                                                                                                                                                                                                                                         |
| ----------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Screens     | IFM-08 Menus, IFM-09 Item editor, IFM-10 Price editor, IFM-11 Modifiers                                                                                                                                                                                                                 |
| **Outcome** | Operator creates or edits a menu, item, CLEAN image, price, and modifier group under the selected brand. Public/Luqma catalog reflects the published result after cache revalidation **without a mobile release**. Overlapping prices and last-image rules are rejected by the backend. |
| Depends on  | VS-02; file upload/scan lifecycle                                                                                                                                                                                                                                                       |
| Current gap | Partial domain runtimes; image/assignment/history incomplete; handwritten adapters; real-backend E2E covers reads more than the publish round-trip.                                                                                                                                     |

### VS-04 Order action

|             |                                                                                                                                                                                                                                                                                     |
| ----------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Screens     | IFM-17 Orders board, IFM-18 Order detail; IFM-04 dashboard **order** tiles only                                                                                                                                                                                                     |
| **Outcome** | Operator opens the scoped board, opens an order, and performs one server-allowed transition (or sees a safe empty/unauthorized board). Dashboard order counts come from `GET /api/v1/dashboard`, not client-composed inventory/payroll lists. Money remains server decimal strings. |
| Depends on  | VS-02; orders domain APIs                                                                                                                                                                                                                                                           |
| Current gap | Board/detail partial; dashboard still composes extra module counts in the browser; refund/delivery actions incomplete.                                                                                                                                                              |

### VS-05 Customer service

|             |                                                                                                                                                                                                                                  |
| ----------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Screens     | IFM-14 Customer list, IFM-15 Customer detail, IFM-20 Complaints                                                                                                                                                                  |
| **Outcome** | Operator searches the masked customer directory, opens a permitted detail, and resolves or replies to a complaint in-scope. List PII stays masked; export (if in the slice) is separately permissioned. Cross-scope IDs conceal. |
| Depends on  | VS-02                                                                                                                                                                                                                            |
| Current gap | Domain list/detail/complaint runtimes partial; five-level visibility, export, and bilingual E2E open. **IFM-16 blacklist is not in this slice** (see VS-11).                                                                     |

### VS-06 Publish content and locations

|             |                                                                                                                                                                                                                                                                      |
| ----------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Screens     | IFM-21 Public content (including v3.1 hero carousel), IFM-22 Brands and locations                                                                                                                                                                                    |
| **Outcome** | Operator publishes a page or legal version and manages 1–10 brand hero images (4970:2297 ±1%, CLEAN assets). Public SPA/Luqma Home shows the new projection after cache revalidation. Operator can maintain brand/legal entity/outlet/kitchen records used by VS-02. |
| Depends on  | VS-02; file.manage + malware scan                                                                                                                                                                                                                                    |
| Current gap | CMS + hero manager partial; generated client missing; bilingual public-round-trip E2E incomplete.                                                                                                                                                                    |

### VS-07 Access administration

|             |                                                                                                                                                                                                                                      |
| ----------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Screens     | IFM-24 Users, IFM-25 Roles, IFM-26 Scopes                                                                                                                                                                                            |
| **Outcome** | An authorized admin creates or disables an internal user, assigns a role and exact scopes, and the target session’s effective access and navigation change without stale cache. Last-admin and unknown permission codes fail closed. |
| Depends on  | VS-01, VS-02                                                                                                                                                                                                                         |
| Current gap | Directory mutations exist; invitation, impact preview, generated client, and bilingual E2E of revocation open.                                                                                                                       |

### VS-08 Recruitment queue

|             |                                                                                                                                                                                                                      |
| ----------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Screens     | IFM-27 Job post editor, IFM-28 Applications list, IFM-29 Application detail                                                                                                                                          |
| **Outcome** | Operator publishes (or closes) a bilingual job; the public careers list matches. Operator opens the masked application queue and a permitted application detail (CV download only with `file` permission and audit). |
| Depends on  | VS-02; file scan for CVs                                                                                                                                                                                             |
| Current gap | Editors/queues partial; lifecycle, scan projection, generated client, bilingual E2E open.                                                                                                                            |

### VS-09 HR cases

|             |                                                                                                                                                                                                                                                               |
| ----------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Screens     | IFM-30–32 Employee list/detail/form, IFM-34 Hire, IFM-35 Termination, IFM-36 HR requests                                                                                                                                                                      |
| **Outcome** | Operator creates or updates an employee (or completes a hire case from a permitted application), handles one HR request to a terminal state, and records a termination with an effective date. Sensitive sections stay permissioned; no persistent PII cache. |
| Depends on  | VS-07 (account/access), VS-08 (hire from application)                                                                                                                                                                                                         |
| Current gap | Dedicated pages partial; hire still presents inactive orchestration; payroll **IFM-33 is not in this slice** (VS-14).                                                                                                                                         |

### VS-10 Operate and report

|             |                                                                                                                                                                                                                                                                      |
| ----------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Screens     | IFM-39 Reports, IFM-40 Settings, IFM-45 VAT/ZATCA simulator                                                                                                                                                                                                          |
| **Outcome** | Operator runs one scoped report whose totals match the source list, views non-secret settings/provider health, and executes one ZATCA simulator accept/reject path. No secrets in the browser. Dashboard remaining **non-order** tiles wait for their domain slices. |
| Depends on  | VS-02; VS-04 for order-sourced report figures                                                                                                                                                                                                                        |
| Current gap | Partial runtimes; server aggregation and bilingual E2E open.                                                                                                                                                                                                         |

### Completeness-to-domain slices (one outcome each)

Do not batch these as “remaining OpsModule pages.” Each row is a slice. Entry:
owning module un-quarantined (ADR-051). Exit: same four layers.

| Slice                    | Screens        | Demonstrable outcome                                                                    |
| ------------------------ | -------------- | --------------------------------------------------------------------------------------- |
| VS-11 Blacklist cases    | IFM-16         | Create/review/restore a scoped case; ordering eligibility changes; not a document list. |
| VS-12 Offers and coupons | IFM-12         | Publish a promotion/coupon; quote/order snapshot uses server eligibility.               |
| VS-13 Loyalty and wallet | IFM-13         | Adjust or earn/redeem on a seeded account; ledger append-only with reason.              |
| VS-14 Delivery board     | IFM-19         | Assign/reassign a delivery; status transitions are server-owned.                        |
| VS-15 Inventory          | IFM-23, IFM-42 | Receive or waste stock; balance changes only via append-only movement.                  |
| VS-16 Payroll            | IFM-33         | Prepare/approve/post (or fail closed) one seeded run; exact money; maker-checker.       |
| VS-17 Purchasing         | IFM-41         | PO to goods receipt posts stock; amounts exact.                                         |
| VS-18 Attendance         | IFM-43         | Record or correct attendance; raw events immutable.                                     |
| VS-19 Accounting         | IFM-44         | Posted journal balanced and immutable; source posting visible.                          |
| VS-20 Notifications      | IFM-46         | Send one templated message; local inbox shows delivery state.                           |
| VS-21 Integration ops    | IFM-47         | Retry or inspect outbox/inbox without exposing secrets.                                 |
| VS-22 Platform orders    | IFM-48         | Ingest/map one external order; duplicate external ID rejected.                          |

## Anti-patterns (reopen the slice)

- Closing VS-03 because `/menus` renders.
- Closing VS-04 because dashboard cards exist with client-side counts.
- Closing VS-12–VS-22 because `OpsModuleRuntimePage` lists completeness documents.
- Filing `ifm-synthetic-playwright-report` as slice E2E.
- A “generated OpenAPI” milestone with no named outcome.
- A “build IFM-41 through IFM-48” milestone.

## Exit record

Update this table in the same change that claims a slice closed. Evidence must be
commit-specific (ADR-050 / ownership register).

| Slice       | Status         | Outcome demonstrated? | Backend §63                    | Generated client | Dedicated SPA     | Real-backend AR/EN E2E | Commit / report |
| ----------- | -------------- | --------------------- | ------------------------------ | ---------------- | ----------------- | ---------------------- | --------------- |
| VS-01       | Open           | No                    | Partial                        | No               | Partial           | Mapped, not satisfied  | —               |
| VS-02       | Open           | No                    | Partial                        | No               | Partial           | Mapped, not satisfied  | —               |
| VS-03       | Open           | No                    | Partial                        | No               | Partial           | Mapped reads only      | —               |
| VS-04       | Open           | No                    | Partial                        | No               | Partial           | Mapped reads only      | —               |
| VS-05       | Open           | No                    | Partial                        | No               | Partial           | No                     | —               |
| VS-06       | Open           | No                    | Partial                        | No               | Partial           | Mapped subset          | —               |
| VS-07       | Open           | No                    | Partial                        | No               | Partial           | Mapped users read      | —               |
| VS-08       | Open           | No                    | Partial                        | No               | Partial           | No                     | —               |
| VS-09       | Open           | No                    | Partial                        | No               | Partial           | Mapped employees read  | —               |
| VS-10       | Open           | No                    | Partial                        | No               | Partial           | No                     | —               |
| VS-11–VS-22 | Blocked / open | No                    | Completeness or missing domain | No               | Generic or unused | No                     | —               |
