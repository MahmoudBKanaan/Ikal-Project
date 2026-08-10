# Employee Detail

Private UUID-only lazy route `/hr/employees/:employeeId`, guarded by
`hr.employee.sensitive.read` and default-false `employeeDetail`.

`GET /api/v1/hr/employees/{id}` returns a permissioned UI projection with opaque
employee/legal-entity/brand IDs, employee number, bilingual names, phone, optional
email, date-only hire date, and status. No persistence entity is exposed.
The adapter immediately replaces phone/email with masked values and does not retain
raw contact in the view model. No reveal control exists because no approved reveal
policy or operation exists.

The backend requires the sensitive permission at the employee legal-entity or brand
scope, conceals inaccessible records, and audits every successful sensitive read.
The query key contains all five current scopes plus employee ID. Detail is
non-persistent, never prefetched, and cleared on logout, permission/scope change, or
terminal session failure.

Identity, assignment, masked contact, and employment status come from the base
detail. Documents, HR requests, account status, timeline, and audit trail are
contract-required and are not fetched or fabricated. The document metadata service
has no HTTP controller; IFM-BE-029 owns list/upload, scan-aware download, and
deactivation contracts.

Edit requires `hr.employee.sensitive.update`, but its frontend route is absent. Hire
and termination have no approved endpoint or exact permission. All three actions
fail closed and no dead controls are rendered.

Audit evidence is server-owned. Each successful profile load records
`hr.employee.sensitive_data.read` after authorization, including actor, employee,
scope and permission but no sensitive values. The File service requires
`hr.employee.sensitive.read`, exact scope, and a clean scan before issuing an
employee-document grant, then records `file.sensitive.downloaded` with purpose
`EMPLOYEE_DOCUMENT` and no filename, storage key, URL, metadata, or content.
Frontend document download remains unreachable until IFM-BE-029 supplies the HTTP
composition.

Desktop uses detail/privacy columns, tablet collapses them, and mobile stacks the
same fields. Arabic/English metadata, bilingual names, bidi-safe contact/identifiers,
and date-only formatting are supported. `Asia/Riyadh` is the instant-display policy,
but hire date is date-only and is deliberately not timezone-converted. Currency is
not applicable because the response contains no money field.

Only the opaque employee UUID is allowed in the route. Names, phone, email and the
response payload are prohibited from URLs, browser storage, persistent caches, logs,
analytics, support breadcrumbs, screenshots, and real-data fixtures. Non-success
states do not render stale contact data.

Unit/component evidence covers strict adaptation, nullable fields, permission,
five-scope key, concealed errors, all shared states, payload concealment, date-only
display, privacy, and RTL/LTR. There is no form or mutation on this screen, so form
validation is not applicable. Playwright covers desktop/mobile direct URL, refresh,
malformed ID, no API activity, and empty browser storage. Activated happy path,
denial, session expiry, and backend failure remain partial pending authentication.

Activation awaits P0D-009, P0D-012, frozen OpenAPI, session/scope integration, and
ADR-033.
