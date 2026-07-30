# IFM-BE-007: Price Editor management contract

Status: BLOCKED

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
