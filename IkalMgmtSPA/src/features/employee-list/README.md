# Employee List

Private lazy route `/hr/employees`, guarded by `hr.employee.read` and the
default-false `employeeList` flag.

The authoritative operation is `GET /api/v1/hr/employees`. It supports
`legalEntityId`, `brandId`, `status`, and normalized Arabic/English `q` filters and
returns privacy-minimal `EmployeeSummary` rows. The strict UI model includes only
opaque IDs, employee number, bilingual names, date-only hire date, and status.
The page visibly marks contact, identity, salary, banking, document, address, and
emergency-contact fields as restricted. They are neither requested nor represented
in the row model.

The current projection does not contain outlet assignment or document-expiry
indicators. Those fields remain unavailable pending IFM-BE-028. Search input is
validated, bounded to 200 characters, kept in memory, and never synchronized
to the browser URL. Although the backend supports GET `q`, employee search text may
contain sensitive personal data; it is not sent until an approved URL-safe search
contract exists.

The query key includes company, legal entity, brand, outlet, kitchen, and every
filter. Scope/logout/permission changes cancel and clear the non-persistent HR
query. Hire date remains date-only without timezone conversion; IDs and employee
numbers use bidi isolation. Currency is not applicable.

Employee payloads and search text are prohibited from URLs, browser storage,
persistent caches, logs, analytics, screenshots, and real-data fixtures. Tests use
synthetic identifiers only and verify fail-closed storage state.

The backend currently authorizes the search at company scope and returns an
unbounded list. Activation therefore remains blocked by P0D-009, P0D-012, frozen
OpenAPI, session scope integration, and IFM-BE-028. The frontend does not pretend
client pagination or narrower scope authorization is authoritative.

Detail navigation requires the independent `hr.employee.sensitive.read` permission
and an activated Employee Detail route. Add Employee requires `hr.employee.manage`
and an activated Employee Form route. Neither destination exists yet, so both
controls fail closed and are absent; no dead navigation or fake action is rendered.
The UUID-only detail-path helper is ready for SCR-31 activation.

Unit/component evidence covers strict adaptation, filter validation, permission,
five-scope keys, privacy/contract boundaries, all shared states, responsive content,
and RTL/LTR. Playwright covers desktop/mobile direct URL, refresh, no API activity,
and empty browser storage. Activated happy path, server denial, session expiry, and
backend failure remain partial pending authentication and IFM-BE-028.
