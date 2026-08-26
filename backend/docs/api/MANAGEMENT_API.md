# Management API

This guide documents the SKB v3 API used by the Ikal Food Management (IFM) application
and approved internal operators. Management routes are authenticated, permissioned,
scope-aware business APIs. They are not a direct database administration interface.

The common base path is `/api/v1`. Unlike `/api/v1/public/**`, no management endpoint is
anonymous. Frontend role checks may improve navigation, but the backend independently
enforces every operation.

## Authentication and request context

Send a trusted OAuth2/OIDC bearer token:

```http
Authorization: Bearer <access-token>
Accept-Language: ar-SA
Content-Type: application/json
```

The backend validates issuer, signature, audience, expiry, account status, and the
server-side user mapping. Privileged users/actions require MFA according to security
policy. Tokens do not grant arbitrary role or scope claims directly; effective roles,
permissions, and scopes are resolved from active backend assignments.

Every request receives a request ID, correlation ID, locale, direction, client IP under
trusted-proxy rules, user agent, and authenticated actor context. Clients may supply
valid `X-Request-Id`/`X-Correlation-Id`; they cannot supply authoritative company,
legal-entity, brand, outlet, kitchen, or actor context through headers/body fields.

## Authorization model

A protected operation requires all applicable checks:

1. authenticated active user;
2. exact permission code;
3. exact resource scope (company, legal entity, brand, outlet, kitchen, department,
   sales channel, or self) where applicable;
4. field-level permission for sensitive data;
5. current object-state/business rule;
6. required audit event.

The general form is `permission_code @ scope_type`. A parent-looking scope does not
implicitly grant every child unless the operation explicitly defines that alternative.
An inaccessible resource normally returns the same safe `404` as a missing resource to
prevent enumeration. See [Permission Model](../security/PERMISSION_MODEL.md),
[Access Scopes](../security/ACCESS_SCOPES.md), and
[Access Policy](../security/ACCESS_POLICY.md).

CEO broad business scope is explicit and audited; it does not cross the Ikal company
boundary or bypass sensitive permission/state rules. System Admin receives technical
authority only through assigned permissions and is not an automatic HR, financial,
customer, legal-approval, or order superuser.

## Response and error envelope

All operations use `ApiResponse<T>`:

```json
{
  "success": true,
  "data": {},
  "error": null,
  "meta": {
    "requestId": "b369c82e-77d1-45d4-85d0-539f006cb772",
    "timestamp": "2026-07-15T10:00:00Z",
    "locale": "ar-sa",
    "direction": "RTL"
  }
}
```

Failure responses set `success=false`, `data=null`, and contain a stable error code,
localized safe message, Arabic message where defined, and bounded details. Clients must
branch on HTTP status and stable code, never localized message text.

Common statuses are `200`, `201`, `400`, `401`, `403`, safe `404`, `409`, `422`, `429`,
`502`/`503`, and safe `500`. `401` means authentication failed; `403` means a known
authenticated actor lacks a non-enumerable capability; scoped resource concealment uses
safe `404`.

## Bilingual and Saudi data conventions

Management DTOs return explicit Arabic and English business fields such as `nameAr` and
`nameEn`, not only a locale-selected public display field. The IFM client can edit both.
`Accept-Language` still controls localized validation/errors and `meta.direction`.

- Preserve display text as entered after Unicode/security validation.
- Use Arabic-aware normalized columns only for search; never display normalized text.
- Instants are ISO-8601 UTC. Saudi presentation uses `Asia/Riyadh` in the client.
- Date-only values use `YYYY-MM-DD`.
- Money is an exact decimal plus ISO 4217 currency; never use binary floating point.
- Enums are documented uppercase strings.

## Pagination, filtering, searching, and sorting

Management collections use the shared bounded pagination contract where implemented:

| Parameter | Meaning |
| --- | --- |
| `page` | Zero-based page number |
| `size` | Page size, bounded by server maximum |
| `sort` | Endpoint-allowlisted field/direction only |

Responses use `PageResponse<T>` when the endpoint is paged. Some small/catalog endpoints
return a bounded list; their OpenAPI operation is authoritative. Search/filter fields are
explicit and typed—typically status, legal entity, brand, outlet, kitchen, date range,
public/business code, or bounded text query. Unknown sort/filter fields, negative pages,
and oversized page sizes fail validation. Clients cannot send property paths or SQL-like
expressions.

Arabic/English searches normalize separately from display values. Sorting is stable and
uses an allowlisted tie-breaker. Exports are separate permissioned/audited operations,
not an unbounded page-size escape hatch.

## Endpoint groups

This section is an IFM navigation map. Exact request/response schemas and current query
parameters are defined by the management OpenAPI contract.

### Organization and operations structure

| Area | Routes | Typical permissions/scopes |
| --- | --- | --- |
| Company | `GET/PATCH /api/v1/ikal/company` | Organization read/manage at company |
| Departments | `GET/POST /api/v1/departments`, `PATCH /api/v1/departments/{id}` | Organization permission at company/department |
| Cost centers | `GET/POST /api/v1/cost-centers`, `PATCH /api/v1/cost-centers/{id}` | Organization permission at company |
| Legal entities | `GET/POST /api/v1/legal-entities`, `GET/PATCH /api/v1/legal-entities/{id}` | `legal_entity.read/manage` at company/legal entity |
| Brands | `GET/POST /api/v1/brands`, `GET/PATCH /api/v1/brands/{id}`, activate/deactivate actions | `brand.read/manage` at company/brand |
| Outlets | `GET/POST /api/v1/outlets`, `GET/PATCH /api/v1/outlets/{id}` | `outlet.read/manage` at brand/outlet |
| Kitchens | `GET/POST /api/v1/kitchens`, `GET/PATCH /api/v1/kitchens/{id}`, brand assignments | `kitchen.read/manage` at brand/outlet/kitchen |

Create/update/action endpoints validate parent relationships and lifecycle status in
services. A client-supplied legal entity or brand ID is a requested relationship, never
authorization.

### Menus and catalogue

| Route family | Purpose |
| --- | --- |
| `GET/POST /api/v1/menus` and `GET/PATCH /api/v1/menus/{id}` | Search/create/read/update menus |
| `POST /api/v1/menus/{id}/activate|deactivate` | Controlled menu lifecycle |
| `GET/POST /api/v1/menus/{id}/categories` and nested category mutate routes | Menu category tree |
| `GET/POST /api/v1/menu/items` and `GET/PATCH /api/v1/menu/items/{id}` | Item management |
| `POST /api/v1/menu/items/{id}/activate|deactivate` | Controlled item availability state |
| `POST /api/v1/menu/items/{id}/prices` | Server-validated price change |
| `POST /api/v1/menu/items/{id}/availability` | Outlet/branch availability |
| `POST /api/v1/menu/items/{id}/clarifications` | Item clarification/specification data |

Reads require `menu.read`; mutations require `menu.manage` at the relevant brand scope.
Management DTOs retain bilingual names/descriptions. Price and availability changes are
audited and affect new orders only; historical order snapshots/totals remain immutable.

### Orders board

| Method and path | Permission | Purpose |
| --- | --- | --- |
| `GET /api/v1/orders` | `orders.order.read` | Scope-safe order search/board |
| `GET /api/v1/orders/{id}` | `orders.order.read` | Management detail |
| `POST /api/v1/orders/{id}/accept` | `orders.order.accept` | Accept placed order |
| `POST /api/v1/orders/{id}/send-to-kitchen` | `orders.order.manage` | Route accepted order |
| `POST /api/v1/orders/{id}/ready` | `orders.order.manage` | Mark assigned production ready |
| `POST /api/v1/orders/{id}/complete` | `orders.order.complete` | Complete fulfilment |
| `POST /api/v1/orders/{id}/cancel` | `orders.order.cancel` | Guarded cancellation |

The service checks legal-entity/brand/outlet/kitchen scope and current state. Kitchen
users cannot modify financial totals. See [Order Lifecycle](../modules/order/ORDER_LIFECYCLE.md)
and [Payment Integration](../modules/payment/PAYMENT_INTEGRATION.md).

### Complaints and customers

| Area | Routes | Access |
| --- | --- | --- |
| Complaints | `GET /api/v1/complaints`, `GET /api/v1/complaints/{id}`, reply/close actions | `complaint.read/manage` at brand scope |
| Customers | `GET /api/v1/customers`, `GET /api/v1/customers/{id}/addresses` | `customer.read`, scoped and field-masked |
| Customer export | `GET /api/v1/customers/export` | `crm.customer.export`, explicit audit |

Customer contact/PII fields are returned only when the endpoint-specific sensitive
permission allows them. Complaint access is constrained by customer ownership for
customer APIs and brand scope here. Replies and closure create audit events and domain
notification events.

### Content and contact messages

| Route family | Purpose |
| --- | --- |
| `/api/v1/content/pages` and `/pages/{id}/publish` | Page authoring/publication |
| `/api/v1/content/blocks` | Bilingual content block management |
| `/api/v1/content/banners` | Bilingual banner management |
| `/api/v1/content/faqs` | Bilingual FAQ management |
| `/api/v1/content/legal-documents` | Versioned legal-document management |
| `GET /api/v1/content/contact-messages` | Permissioned contact-message search |

Content mutation requires `content.manage`; contact-message reads require
`content.contact_message.read`. Draft/unpublished data stays management-only. Publication,
legal changes, sensitive reads, and any bulk export are audited.

### Recruitment

| Method and path | Purpose |
| --- | --- |
| `GET/POST /api/v1/recruitment/jobs` | Search/create job posts |
| `PATCH /api/v1/recruitment/jobs/{id}` | Update/publish/close fields under workflow rules |
| `GET /api/v1/recruitment/applications` | Scope-safe applicant search |
| `GET /api/v1/recruitment/applications/{id}` | PII-protected application detail |
| `POST /api/v1/recruitment/applications/{id}/status` | Audited status transition |

Job management uses `recruitment.manage`; application reads use
`recruitment.application.read`. Applicant PII and CV access are separate sensitive
concerns. CV downloads use the File module, exact permission/scope, short-lived URLs,
and audit. Management responses must never leak into public job DTOs.

### HR

| Method and path | Permission |
| --- | --- |
| `GET /api/v1/hr/employees` | `hr.employee.read` |
| `POST /api/v1/hr/employees` | `hr.employee.manage` |
| `GET /api/v1/hr/employees/{id}` | `hr.employee.sensitive.read` |
| `PATCH /api/v1/hr/employees/{id}` | `hr.employee.sensitive.update` |
| `GET /api/v1/hr/requests` | `hr.request.read` |
| `POST /api/v1/hr/requests/{id}/approve|reject` | `hr.request.manage` |

Legal-entity/brand scope is mandatory where applicable. List DTOs mask sensitive fields;
detail/update operations use separate permissions. Sensitive reads/updates and document
downloads are audited. Full payroll is outside MVP unless separately started.

### Users, roles, permissions, and scopes

| Route family | Purpose |
| --- | --- |
| `/api/v1/security/users` and `/internal-users` | Read/create/update/disable users |
| `/api/v1/security/users/{userId}/roles` | Audited role assignment |
| `/api/v1/security/users/{userId}/scopes` | Audited exact-scope assignment |
| `/api/v1/security/roles` | Read/create/update roles |
| `GET /api/v1/security/permissions` | Permission catalogue |
| `GET /api/v1/security/scopes` | Scope catalogue |

Use the exact `security.*` permission shown in OpenAPI/code. Assignment services validate
same-company identity, active roles/scopes, grant authority, separation of duties, and
privileged MFA. The UI must not manufacture permission or scope codes.

### Audit and security events

| Method and path | Permission |
| --- | --- |
| `GET /api/v1/audit/events` | `audit.read` |
| `POST /api/v1/audit/events/search` | `audit.read` |
| `GET /api/v1/audit/events/{id}` | `audit.read` |
| `GET /api/v1/audit/security-events` | `audit.security.read` |
| `POST /api/v1/audit/security-events/search` | `audit.security.read` |
| `POST /api/v1/audit/security-events/{id}/resolve` | `audit.security_event.resolve` |

Audit searches are company/scoped, bounded, newest-first, and themselves audited. Audit
events cannot be updated/deleted. Security events allow only the authorized resolution
marker. See [Audit Logging](../security/AUDIT_LOGGING.md).

### Supporting management capabilities

- `/api/v1/files/**` provides permissioned private upload, completion, signed download,
  and deactivation; see [File Upload Security](../security/FILE_UPLOAD_SECURITY.md).
- `/api/v1/notifications/templates` provides bilingual template list/create/update with
  `notification.read/manage`.
- Payment intent/verification/refund capabilities are exposed only through approved
  customer/management operations and never accept client payment state.

These supporting routes are internal authenticated APIs even when they are not part of
the core IFM navigation group.

## Mutations, concurrency, and idempotency

Controllers accept DTOs and call services; they never accept JPA entities or arbitrary
status/permission fields. Services validate state and create audit/domain/outbox events.
Mutable aggregates use optimistic locking. A stale write returns a safe conflict rather
than overwriting another operator.

Use `Idempotency-Key` only on operations whose OpenAPI contract explicitly supports it.
External events/orders use inbox/external identity deduplication. Retrying a mutation
without documented idempotency can repeat work, so IFM must reconcile using the returned
resource/request ID before retrying after an uncertain network outcome.

## Sensitive data and exports

- List endpoints default to summary/masked DTOs.
- Applicant, customer, employee, document, integration payload, and financial details
  require separate sensitive permissions where defined.
- File downloads use short-lived signed URLs after permission/scope/scan checks.
- Raw integration payloads require `integration.raw_payload.read` and restricted access.
- Exports require dedicated permission, bounded filters, and audit.
- Never place PII, bearer tokens, signed URLs, credential references, or free-text
  sensitive values in URL query strings, logs, analytics, or client error reports.

## OpenAPI

When documentation is enabled, the management group is `ikal-management-api-v1`. With
the configured Springdoc path, its JSON is:

```text
/api-docs/ikal-management-api-v1
```

It includes the configured legal-entity, brand, outlet, kitchen, menu, order, complaint,
customer, content, recruitment, HR, security, and audit route families and retains the
global `bearerAuth` requirement. Supporting internal routes may appear in
`ikal-internal-api-v1`. Production OpenAPI/Swagger UI is disabled unless explicitly
approved and access-controlled.

Generated OpenAPI is the schema-level source for IFM client generation, while this guide
defines cross-cutting policy. A generated client does not replace runtime permission,
scope, state, or audit enforcement.

## IFM integration checklist

1. Authenticate with a trusted token and never persist/log it outside approved storage.
2. Render navigation from effective capabilities, but handle backend `403`/safe `404`.
3. Send `Accept-Language`; edit and preserve both Arabic and English management fields.
4. Use bounded pagination and only documented filters/sorts.
5. Treat money, timestamps, enums, and server-owned state exactly as documented.
6. Do not send calculated totals, payment state, actor IDs, permission decisions, or scope authority.
7. Require explicit confirmation for destructive/sensitive actions and preserve reason codes.
8. Handle `409` optimistic-lock conflicts by reloading rather than overwriting.
9. Keep PII and signed file URLs out of client logs/analytics.
10. Regenerate and review IFM clients when the management OpenAPI contract changes.

