# Hire Workflow

Private lazy `/hr/hire`, gated by default-false `hireWorkflow`.

Verified capability is `POST /api/v1/hr/employees` with `hr.employee.manage`.
Account provisioning and scope assignment are separate operations requiring
`security.user.manage` and `security.scope.manage`; they are not atomic hiring.
Application acceptance, documents, outlet assignment, approvals, recovery, and
activation are absent.

The query key contains all five scopes. Scope change cancels and clears draft/query
data. Desktop uses two columns; tablet/mobile use one with equivalent Arabic/English
content. Activation requires ADR-036 and IFM-BE-032; until then there is no
navigation, API activity, fake stepper, action, or functional screen.

Arabic and English labels are equivalent; any future mixed-direction identifiers
must be bidi-isolated. Backend instants must display in `Asia/Riyadh`. Money must be
an exact backend value with a backend currency code and no client calculation. The
current boundary exposes no identifier, instant, or money value, so these are
non-applicable rather than fabricated.

Loading, empty, filtered-empty, permission-limited, validation, conflict,
stale-version, rate-limit, integration-error, offline, disabled, submitting,
concealed not-found, contract-unavailable, and inert success states are represented.

Applicant, employee, identity, contact, document, account, role, and scope data are
prohibited from URLs, persistent storage/cache, logs, analytics, screenshots, real
fixtures, and stale state. Clear in-memory state on logout, terminal session failure,
permission loss, or scope change.

Component tests cover rendering, independent permissions, five-scope isolation,
privacy/display rules, shared errors/states, and RTL/LTR. Form validation is
non-applicable until IFM-BE-032 defines a workflow form. Playwright covers
desktop/mobile direct URL, refresh, zero API requests, and empty storage. Activated
happy path, denial, session expiry, and backend failure remain blocked by
IFM-BE-032/session activation.

## Contracts and evidence

- Verified API: `POST /api/v1/hr/employees`.
- User creation and scope assignment are separate dependencies and must not be
  chained as a browser transaction.
- Query key:
  `["hr","hire-workflow",companyId,legalEntityId,brandId,outletId,kitchenId]`.
- Permissions: `hr.employee.manage`, plus `security.user.manage` and
  `security.scope.manage` only for their separate capabilities. Their combination
  never authorizes workflow completion.
- Feature flag: `hireWorkflow`, default `false`.
- Fixtures contain structural empty workflow data only.

Required steps are application acceptance/manual hire, identity, documents, employee
creation, account provisioning, roles/scopes, outlet assignment, approvals, and
activation. Statuses/transitions remain undefined pending IFM-BE-032.

IFM-BE-032 must persist workflow/version, progress, blockers, idempotency/retry
tokens, audit references, and resume information. It must define compensation or
resumable recovery when employee creation succeeds but account provisioning or
documents fail. Automatic browser rollback and blind retry are prohibited.

Application acceptance, identity/document confirmation, employee/account creation,
role/scope and outlet assignment, and final activation are sensitive transitions.
Each requires server approval evidence where applicable and an immutable backend
audit reference. The browser cannot create approvals or audit records.

The `hireWorkflow` gate defaults false. Disabled behavior has no navigation,
prefetch, API activity, stepper, mutation, or functional screen. Activation requires
accepted ADR-036, completed IFM-BE-032, frozen OpenAPI, session/scope integration,
and all external sign-offs.
