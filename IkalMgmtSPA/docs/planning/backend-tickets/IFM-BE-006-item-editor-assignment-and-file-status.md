# IFM-BE-006: Item Editor assignment and file-status contracts

Status: BLOCKED

Provide frozen OpenAPI management operations for category/product editor destinations
or safe summaries, modifier/specification assignment reads and mutations, and an
authenticated scope-authorized file scan-status read suitable for bounded polling.
Also provide an optimistic item version/ETag contract and a protected draft preview
that renders through the same projection rules as the customer/public item response.

Responses must be permission- and scope-filtered. Mutations require explicit
permissions, audit records, idempotency where retry is permitted, and conflict-safe
version behavior. File responses must exclude storage keys and signed URLs. Add
Arabic/English envelopes plus 403, safe 404, 409, 422, and 429 contract tests.
