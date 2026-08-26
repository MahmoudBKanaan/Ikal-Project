# IFM-36 HR requests

The feature owns `/hr/requests` and the concealed UUID detail route
`/hr/requests/:requestId`. Queue content remains masked; detail uses the dedicated
projection containing employee/requester context, ordered messages, and immutable
history.

Management replies and approve/reject actions use dedicated generated operations,
idempotency keys, no automatic retry, and required action reasons. Successful
submission, reply, approval, and rejection enqueue a durable
`HR.RequestNotificationRequested` event. Employees submit through the authenticated
`POST /api/v1/hr/requests/self` operation; employee ownership is resolved from the
backend session identity rather than a client-supplied employee ID.

Focused evidence is in `hr-requests.test.tsx`, `HRRequestWorkflowCompletionTest`,
and the existing approval/rejection service and controller tests.
