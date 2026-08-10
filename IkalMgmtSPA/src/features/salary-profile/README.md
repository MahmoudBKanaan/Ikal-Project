# Salary Profile

Post-MVP UUID-only private route `/hr/employees/:employeeId/salary`, gated by
default-false `payroll`.

The KB classifies payroll as post-MVP and the backend exposes no approved payroll
module, OpenAPI operation, DTO, permission code, lifecycle, audit policy, or exact
money contract. The model therefore has no salary fields, access always fails
closed, and no API request, prefetch, mutation, or navigation entry exists.

The future query key reserves all five scope identifiers plus employee ID. Scope
change cancels and clears sensitive state. Salary data is prohibited from persistent
cache/storage, logs, analytics, screenshots, and fixtures.

Arabic and English labels are equivalent, document direction follows the application
and backend metadata, and UUIDs are bidi-isolated. Future backend instants use
`Asia/Riyadh`. Future money must be exact server values with backend currency codes;
the browser performs no financial calculation. Since no contract exists, time and
currency values are currently non-applicable.

Loading, empty, filtered-empty, permission-limited, validation, conflict,
stale-version, rate-limit, integration-error, offline, disabled, submitting,
concealed not-found, contract-unavailable, and inert success states are represented.

Desktop uses a two-column activation boundary; tablet/mobile collapse to one column
with equivalent Arabic/English content and a bidi-isolated UUID.

Activation requires an approved post-MVP decision, exact permissions/scopes, frozen
OpenAPI, exact decimal/currency rules, privacy/audit/retention policy, session
integration, and all required sign-offs.

## Evidence

- API calls: none while quarantined.
- Query key:
  `["payroll","salary-profile",companyId,legalEntityId,brandId,outletId,kitchenId,employeeId]`.
- Permissions: none approved; access always fails closed.
- Feature flag: `payroll`, default `false`.
- Fixtures: structural empty data only; no salary/business values.
- Tests cover permission denial, scope/privacy/display policy, RTL/LTR, shared
  states, desktop/mobile direct URL, refresh, malformed UUID, absent navigation,
  zero API requests, and empty browser storage. Form validation is non-applicable.

Activated happy path, backend denial, session expiry, and backend failure await
separately approved and implemented payroll contracts.

## Activation gate

Salary Profile remains absent from navigation and produces no prefetch, API call, or
functional screen unless the payroll module, exact permissions/scopes, security
review, and IFM-BE-031 are approved. Before UI work, owners must decide base salary,
allowances, deductions, payment details, effective dates, workflow approvals,
masking, dual control, audit, retention, exact currency/decimal rules, and lifecycle.

Dedicated APIs must separate projections from persistence entities, provide
restricted reveal/history and conflict-safe approval mutations, conceal inaccessible
records, and produce privacy-minimal audit references. Real salary values, IBANs,
bank/account details, and production screenshots are prohibited in fixtures, tests,
analytics, logs, and screenshots. Current tests use structural empty data only.
