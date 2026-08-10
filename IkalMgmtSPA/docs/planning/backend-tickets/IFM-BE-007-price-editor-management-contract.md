# IFM-BE-007: Price Editor management contract

Status: IMPLEMENTED — VALIDATION BLOCKED

Expose frozen OpenAPI operations for scoped price list/get/update/deactivate and retain
the existing create operation. Represent every monetary amount as an exact decimal
string with backend currency code. Include outlet and sales-channel scope, date-only
validity, tax inclusion, lifecycle status, optimistic version/ETag, deactivation
reason/impact, audit and conflict behavior.

Require `menu.read` for reads and `menu.manage` for mutations. Add allowed, denied,
safe-404, cross-scope, 409, 422, 429, Arabic/English envelope, exact-decimal, and
overlapping-validity tests.

The list operation must expose current, scheduled/future, and relevant historical
prices with bounded pagination and stable ordering.

## Implementation evidence

The backend now exposes list/history, detail, effective-date resolution, update and
deactivate operations. Price responses use exact decimal strings and expose optimistic
versions. Update/deactivate accept the expected version; stale versions and overlapping
active validity ranges map to the shared 409 conflict response. See BKG-006 and ADR-041.

Bounded pagination, frozen OpenAPI, automated validation and named review remain
closure gates. No tests were run at the user's direction.
