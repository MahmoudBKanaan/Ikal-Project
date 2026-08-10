# IFM-BE-035 — HR Request extended workflows

Product must first confirm whether assignment, management replies/conversation, and
employee self-service request creation remain in MVP scope.

If retained, publish separate scoped OpenAPI contracts for:

- assigning and reassigning a request using server-returned eligible assignees;
- posting a privacy-sensitive reply and loading an immutable conversation/history;
- creating an employee-owned request without allowing management impersonation;
- server enums, allowed actions, validation, idempotency, optimistic concurrency,
  audit references, notifications, retention, concealed 404, and safe errors.

Define exact permissions for assignment and reply. Employee self-service creation
must derive employee identity from the authenticated session, not an arbitrary
browser-supplied employee ID. Do not overload `hr.request.manage` without an approved
permission decision.
