# Employee Detail

`/hr/employees/:employeeId` is a private UUID-only route. The base identity request
requires `hr.employee.sensitive.read` at the employee's exact legal-entity or brand
scope. Inaccessible employees are concealed as not found and no subordinate request
starts until that base authorization succeeds.

Assignment, documents, attendance, HR requests, payroll summary, and lifecycle are
independent sections. Each section is requested only when its canonical permission
is present; a denied section is omitted, while an integration failure is reported in
that section without exposing another section's data. Raw phone and email values are
discarded by the adapter and only masked contact reaches the UI.

Document download requests a fresh signed grant from `createFileDownloadUrl`, accepts
only HTTP(S), consumes it immediately, and never returns it to component state or
browser storage. Revoke uses `revokeEmployeeDocument`. Successful download and revoke
show a visible acknowledgement that the server recorded the corresponding audit
event (`file.sensitive.downloaded` or `hr.employee.document.revoked`).

The resource key includes the employee, all five current scopes, user/session status,
resolved scopes, and effective permissions. Route exit, logout, terminal session
failure, scope switch, or permission change aborts in-flight work and clears this
non-persistent sensitive resource. Signed URLs and employee payloads are prohibited
from persistent caches, URLs, browser storage, logs, analytics, and fixtures.
