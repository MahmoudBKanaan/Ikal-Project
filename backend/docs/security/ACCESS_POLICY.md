# Access Policy

The complete roles, permissions, scopes, ownership, sensitive-field, CEO, and System
Admin model is documented in [Permission Model](PERMISSION_MODEL.md).
Detailed scope resolution rules are documented in [Access Scopes](ACCESS_SCOPES.md).

## Mandatory service rule

**Services must enforce permissions and scope.**

That rule is non-negotiable (SKB v3 §9.1–§9.3, §13.2, §16.8). Protected business operations are authorized in the **service layer** using permission codes and required scopes. Controllers must not be the final authority.

| Field | Value |
|-------|--------|
| **Rule** | Services must **enforce permissions and scope** |
| **Mechanism** | `PermissionService` + `RequiredScope` (and module policy helpers that call them) |
| **Policy format** | `permission_code @ scope_type` |
| **Status** | **ACTIVE** |

Primary API (SKB §16.8):

- `PermissionService.require(CurrentUser user, String permissionCode, RequiredScope scope)`
- `PermissionService.hasPermission(...)`
- `PermissionService.requireAny(...)`

Scope types include `IKAL_COMPANY`, `LEGAL_ENTITY`, `BRAND`, `OUTLET`, `KITCHEN`, and `SELF` where applicable.

See [`SKB_V3_ALIGNMENT.md`](../architecture/SKB_V3_ALIGNMENT.md) § Services must enforce permissions and scope.

## Policy Format

Access policies use:

```text
permission_code @ scope_type
```

Examples:

```text
orders.order.read @ LEGAL_ENTITY/BRAND/OUTLET/KITCHEN
payroll.run.approve @ LEGAL_ENTITY/BRAND
accounting.journal.post @ LEGAL_ENTITY
security.user.manage @ IKAL_COMPANY
```

## Enforcement Points

**Services must enforce permissions and scope.**

Access policy enforcement belongs in services and access-policy helpers, not controllers.

Controllers authenticate and validate input, then delegate to services. Services call `PermissionService` with a permission code and `RequiredScope` before protected reads/writes.

## Required Checks

Each protected operation must check:

1. User is authenticated.
2. User has the required permission code.
3. User has the required scope.
4. Target object belongs to the allowed scope.
5. Target object state allows the operation.
6. Field-level access is respected.
7. Sensitive action audit is created where required.

## Repository Rules

### Mandatory statement

**Repositories are internal only.**

Repositories are the module persistence boundary for **services**. They are not a public API. Controllers and external clients must not depend on repository types (SKB v3 §13.5).

| Field | Value |
|-------|--------|
| **Rule** | Repositories are **internal only** |
| **Package** | `com.ikal.ops.<module>.repository` |
| **Callers** | Services (after permission and scope checks) |
| **Status** | **ACTIVE** |

Repositories must provide scope-safe methods:

- `findAccessibleById(...)`
- `searchAccessible(...)`
- `existsByIdAndScope(...)`

Business services must not use unscoped `findById` for protected business objects without an immediate access check.

Repositories must not:

- Be injected into controllers
- Expose HTTP endpoints
- Be returned as API response types
- Live outside the module `repository` subpackage

See [`SKB_V3_ALIGNMENT.md`](../architecture/SKB_V3_ALIGNMENT.md) § Repositories are internal only.

## Audit Requirements

Always audit:

- Role changes
- User scope changes
- Sensitive data reads
- Exports
- Payroll approval
- Journal posting
- Invoice submission
- ZATCA submission
- Refund approval
- Stock adjustment
- Waste approval
- Wallet adjustment
- Loyalty adjustment
- Social token changes
- Biometric device registration

## Denial Behavior

Access denial responses must:

- Use standard API error format.
- Avoid revealing whether a protected resource exists if that would leak data.
- Include request ID metadata.
- Record audit/security events for high-risk denied attempts where appropriate.
