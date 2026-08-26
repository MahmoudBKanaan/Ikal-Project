# IFM MVP Boundary and Feature Flags

> **HISTORICAL — not current implementation scope.**
>
> Recorded under IKAL Management SPA KB v1.0 / the pre-v3.1 MVP boundary. Retained as source evidence only.
>
> **Current authority:** IKAL Unified Canonical Knowledge Base **v3.1** (15 August 2026), including both v3.1 addenda. Canonical file `/Knowledge Base.txt`, SHA-256 `4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c`. See [repository KB authority](../../../docs/governance/KB_AUTHORITY.md) and [ADR-049](../decisions/ADR-049-adopt-kb-v3-1.md).
>
> Do not use this document to exclude a v3.1 capability from local-dev work. A missing backend contract is a defect against v3.1, not an out-of-scope item. Named flags may remain fail-closed technical gates until the contract exists; that is defect mitigation, not a scope exclusion.

## Active MVP areas

IFM may implement active backend-supported capabilities for security and audit,
organization, legal entities, brands, outlets, kitchens, products and menus, orders,
payments, customers, complaints, content, recruitment, basic HR, files,
notifications, and required integrations.

An area being listed here does not grant access or guarantee that every proposed
screen has a complete API. A feature is production-enabled only when all activation
conditions below are satisfied.

The MVP Dashboard is temporarily contract-gated by `dashboardAggregate`. It defaults
to `false` and may be enabled only after IFM-BE-001 and ADR-006 are approved and the
normal activation contract below passes. While disabled it has no navigation link,
functional route content, query, prefetch, or background request.

Brand Selector is temporarily gated by `brandSelector`, defaulting to `false`, until
P0D-009, ADR-007, session permission/scope loading, and the OpenAPI baseline are
approved.

Legal Entity Selector is temporarily gated by `legalEntitySelector`, defaulting to
`false`, until P0D-009, ADR-008, session permission/scope loading, and the OpenAPI
baseline are approved.

Branch Selector is temporarily gated by `branchSelector`, defaulting to `false`, until
P0D-009, ADR-009, both effective read permissions, session scopes, and OpenAPI are
approved.

Menu List is temporarily gated by `menuList`, defaulting to `false`, until ADR-010,
P0D-009, the effective `menu.read` brand scope, session bootstrap, and OpenAPI baseline
are approved.

Customer List is temporarily gated by `customerList`, defaulting to `false`, until
ADR-016, IFM-BE-011, effective `customer.read`/`crm.customer.export` permissions,
the OpenAPI baseline, customer scope semantics, and export policy are approved.

Customer Detail is gated by `customerDetail`, defaulting to `false`, until ADR-017,
IFM-BE-012, the complete detail/history/status OpenAPI operations, exact effective
permissions, and privacy/scope semantics are approved.

Blacklist is gated by `blacklist`, defaulting to `false`, until P0D-006, ADR-018,
IFM-BE-013, privacy-safe HTTP DTOs, exact permissions/scopes, frozen OpenAPI, audit,
and acceptance tests are approved.

Orders Board is gated by `ordersBoard`, defaulting to `false`, until ADR-019,
IFM-BE-014, P0D-014, exact decimal-string totals, effective transition permissions,
scope isolation, and frozen OpenAPI are approved.

Order Detail is gated by `orderDetail`, defaulting to `false`, until ADR-020,
IFM-BE-015, exact decimal-string totals, response-valid actions, scope isolation,
and the frozen OpenAPI baseline are approved.

## Post-MVP areas

The following capabilities default to disabled:

| Capability                  | Flag                    |
| --------------------------- | ----------------------- |
| Wallet                      | `wallet`                |
| Loyalty                     | `loyalty`               |
| Advanced coupons and offers | `advancedCouponsOffers` |
| Delivery orchestration      | `deliveryOrchestration` |
| Inventory                   | `inventory`             |
| Purchasing                  | `purchasing`            |
| Waste                       | `waste`                 |
| Payroll                     | `payroll`               |
| Accounting                  | `accounting`            |
| VAT                         | `vat`                   |
| ZATCA                       | `zatca`                 |
| Advanced analytics          | `advancedAnalytics`     |
| Marketing                   | `marketing`             |
| Social integrations         | `social`                |

Flag names are frontend registry keys, not permission codes or proof of backend
capability.

## Activation contract

A post-MVP capability may be enabled only when all of these conditions are true:

1. An approved product decision moves the capability into scope.
2. The knowledge base is updated in the same change.
3. Backend contracts, migrations, authorization, scopes, audit behavior, tests, and
   operational documentation are implemented and approved.
4. The current OpenAPI contract exposes the required operations.
5. The frontend implementation has passed Arabic/English, RTL/LTR, accessibility,
   responsive, security, error-state, and contract tests.
6. An explicit environment configuration enables the capability for that deployment.
7. The authenticated user has the backend-resolved permission and scope required for
   each operation.

These conditions combine with logical AND. A frontend flag alone never activates a
feature, grants authority, or permits an API call.

Delivery Board is gated by `deliveryOrchestration`, defaulting to `false`. ADR-021
and IFM-BE-016 require formal post-MVP activation, approved permission/scope semantics,
and a frozen OpenAPI contract before navigation, queries, polling, or actions exist.

## Fail-closed behavior

Hire Workflow is gated by `hireWorkflow`, defaulting to `false`, until ADR-036 and
IFM-BE-032 provide server-authoritative orchestration, recovery, audit,
permissions/scopes, frozen OpenAPI, and integration evidence.

Employee List is gated by `employeeList`, defaulting to `false`, until ADR-032,
IFM-BE-028, P0D-009/P0D-012, frozen OpenAPI, and session scope integration are
approved.

Employee Detail is gated by `employeeDetail`, defaulting to `false`, until ADR-033,
P0D-009/P0D-012, frozen OpenAPI, sensitive session scopes, and privacy/cache tests
are approved.

Employee Form is gated by `employeeForm`, defaulting to `false`, until ADR-034,
P0D-009/P0D-012, frozen OpenAPI, independent load/save permission checks, session
scope integration, and privacy/cache tests are approved.

Salary Profile is gated by `payroll`, defaulting to `false`. ADR-035 preserves the
KB post-MVP quarantine: no navigation, request, salary projection, permission guess,
or functional UI may exist before separately approved backend activation.

Termination Workflow is gated by `terminationWorkflow`, defaulting to `false`.
ADR-037 preserves the KB authority hierarchy: no navigation, prefetch, API activity,
permission guess, or functional termination control may exist before P0D-012 and
IFM-BE-033 are approved and implemented.

HR Requests is gated by `hrRequests`, defaulting to `false`, until ADR-038,
IFM-BE-034, the frozen OpenAPI baseline, and session/scope/privacy integration are
complete.

Audit Events is gated by `auditEvents`, defaulting to `false`, until ADR-039,
IFM-BE-036, frozen OpenAPI, sensitive-detail privacy review, and session/scope
integration are complete.

- All post-MVP flags default to `false` when configuration is absent, malformed, or
  unavailable.
- Disabled capabilities have no production navigation item, routable functional page,
  actionable control, dashboard metric, scheduled request, prefetch, or background
  polling.
- Direct navigation to a disabled route resolves to the application’s safe
  unavailable/not-found experience and does not call its backend APIs.
- Backend `401`, `403`, safe `404`, `409`, and capability-unavailable responses override
  local flags and cached UI state.
- “Coming soon” messaging may be shown only when product-approved and must not resemble
  a working or access-controlled feature.
- Rollout flags must not be stored in access tokens or treated as authorization.

## Implementation requirement

When the application scaffold is created, define one typed, centrally validated
feature registry using the keys in this document. Route registration, navigation,
queries, mutations, and dashboard composition must consume that registry rather than
scattered environment checks.
