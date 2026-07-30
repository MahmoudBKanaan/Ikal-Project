# IFM-BE-008: Modifier management contract

Status: BLOCKED

Add frozen OpenAPI management operations for scoped modifier-group and modifier
list/get/create/update/activate/deactivate, stable ordering, and item-group assignment.
Return bilingual names, required/min/max rules, status, optimistic version/ETag, and
signed price deltas as exact decimal strings.
Return the applicable backend currency code with each price delta or an authoritative
group-level currency projection; the frontend must not assume SAR.

Use `menu.read` for reads and `menu.manage` for mutations. Enforce backend-granted
company/brand scope and validate selection constraints server-side. Define audit,
idempotency, conflict, lifecycle-impact, deactivation, and public-cache invalidation
behavior. Add allowed, denied, safe-404, cross-brand, 409, 422, 429, Arabic/English,
exact-decimal, and assignment tests.

These must be dedicated modifier/specification operations. Do not reuse
`POST /api/v1/menu/items/{id}/clarifications`; clarification semantics do not represent
CRUD, reorder, activation, or assignment.
