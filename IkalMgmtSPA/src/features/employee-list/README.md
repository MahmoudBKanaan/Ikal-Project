# Employee List

Private lazy route `/hr/employees`, guarded by `hr.employee.read` and the
default-false `employeeList` flag.

The authoritative generated operation is `searchEmployees`. It returns a bounded,
server-paged, privacy-minimal `EmployeeSummary`: opaque scope IDs, employee number,
bilingual display names, date-only hire date, status, and aggregate document-expiry
state. Contact, identity, salary, banking, document content, address, and emergency
contact fields are neither requested nor represented in the row model.

The backend owns legal-entity, department, brand, outlet, status, document-expiry,
and normalized Arabic/English text filters. Page size is limited to 100; the UI
renders server totals and navigation flags without simulating client pagination.
Exact assigned scope sets are enforced independently and do not imply access to
descendant scope types.

Search is bounded to 200 characters, held only in component memory, and kept out of
the browser route URL. It is sent only to the canonical API query when filters are
applied. Employee payloads are excluded from browser storage and persistent caches,
and synthetic identifiers are used in tests.

Hire dates and expiry dates remain date-only without timezone conversion. IDs and
employee numbers use bidi isolation. Detail and create controls remain independently
permission-gated by `hr.employee.sensitive.read` and `hr.employee.manage`.

Focused evidence covers strict privacy adaptation, every server filter, pagination
and search, exact scope isolation, and expired-document indicators.
