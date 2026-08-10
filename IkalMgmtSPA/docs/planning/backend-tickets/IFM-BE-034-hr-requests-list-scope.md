# IFM-BE-034 — HR Requests list and scope

Publish HR Request operations in the frozen OpenAPI baseline with operation IDs,
schemas, enums, errors, and integration tests.

Define whether list access remains company-wide or supports legal-entity, brand,
outlet, and kitchen filtering/authorization. Add bounded server pagination before
dataset growth makes the current unbounded array unsafe. Define privacy-minimal list
fields or an on-demand detail endpoint so request title/description are not fetched
more broadly than necessary.

Document approve/reject idempotency, stale-state conflicts, allowed actions, audit
references, and concealed 404 behavior.

Extend the management projection or add on-demand detail contracts for brand,
outlet, assignee, conversation/history, and an immutable timeline. Define type,
brand, outlet, and assignee filters. Do not return sensitive conversation content in
queue rows.

Decide whether approve/reject require a reason and/or reply. If required, add typed
request bodies and validation; the frontend must not send unsupported fields or
discard entered text. Return the authoritative updated request plus audit reference.
