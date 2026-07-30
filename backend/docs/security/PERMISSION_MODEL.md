# Permission Model

This document defines authorization for Ikal Operations Server under SKB v3.
Authentication is covered by [Authentication](AUTHENTICATION.md); this model begins
after a trusted identity has been mapped to an internal `CurrentUser`.

## Authorization decision

A protected operation is allowed only when all applicable conditions are true:

```text
authenticated identity
AND active account
AND required atomic permission
AND required object scope
AND ownership/relationship rule
AND object-state rule
AND field-level/sensitive-data rule
```

Roles alone never authorize an operation. A company-wide role does not erase object
scope, ownership, state, field-level, MFA, or audit requirements.

## Model relationships

```text
AppUser --< UserRole >-- Role --< RolePermission >-- Permission
   |
   +--< UserAccessScope >-- AccessScope(scopeType, scopeId)
```

- `Permission` is one stable atomic capability.
- `Role` is a company-owned administrative bundle of permissions.
- `UserRole` assigns a role to a user.
- `AccessScope` identifies one allowed company/legal entity/brand/outlet/kitchen/etc.
- `UserAccessScope` assigns that exact scope to a user.
- `CurrentUser` is the trusted runtime projection of user ID, company ID, effective
  permission codes, and resolved scopes.

Effective permissions are the distinct permissions from active, non-deleted assigned
roles and active role-permission relationships. Effective scopes are active,
non-deleted user-scope assignments. Request bodies and arbitrary JWT role/scope claims
must never populate these sets directly.

## Permission catalog

Permission codes use stable lowercase domain/resource/action semantics. Examples:

```text
orders.order.read
orders.order.manage
security.user.read
security.user.manage
hr.employee.sensitive.read
integration.raw_payload.read
```

The persisted permission also stores `domain`, `resource`, `action`, and bilingual
descriptions. Codes are application contracts and seed/migration data; they are not
free-form UI labels.

Rules:

- Name the capability, never a person or current brand (`brand.manage`, not
  `shabab.manage`).
- Prefer a narrow verb such as `read`, `create`, `update`, `approve`, `refund`,
  `download`, or `export` when risk differs. `manage` is acceptable only for a cohesive
  approved capability.
- Sensitive access uses a separate permission even when a general read permission
  exists.
- New permissions are added through reviewed Flyway seed migrations and are idempotent.
- Permission removal/renaming is a security migration requiring role, API, audit, and
  client review.
- Frontend visibility checks are convenience only; the service remains authoritative.

## Roles

Roles simplify assignment but are not hard-coded business identities. Roles are
company-scoped database records with bilingual names and `ACTIVE`/`INACTIVE` status.
Only active, non-deleted roles contribute permissions.

Role rules:

- Apply least privilege and separation of duties.
- Do not infer scope from a role name such as “Branch Manager”; assign explicit outlet,
  kitchen, or brand scopes separately.
- Deactivating a role removes its effective grants without deleting audit history.
- Role creation/update and role-permission changes require security administration
  permission and audit.
- User-role changes require explicit permission, company boundary validation, MFA for
  privileged administrators, and audit.
- Never allow a user to assign a role/permission they are not authorized to administer.

### CEO role

The seeded `ceo` role receives company-wide business permissions but deliberately
excludes technical `security`, `system`, and audit administration. CEO business access
across legal entities, brands, outlets, and kitchens is a defined broad-scope exception
and is audited when it supplies access beyond an explicit assigned scope.

CEO status does not bypass:

- the Ikal company tenant boundary;
- `SELF` ownership;
- object-state/business rules;
- MFA and sensitive-action audit;
- legal/payment/privacy restrictions;
- an explicit permission excluded from the CEO role.

### System Admin role

The seeded `system.admin` role receives explicit technical/security/configuration and
integration administration permissions. It does **not** automatically receive customer,
order, payment, financial, payroll, or HR-sensitive business access.

System Admin is not an all-data superuser. Database access, deployment access, or the
`system.admin` permission must not become an implicit bypass in repositories/services.

## Access scopes

The management-client application of permissions, scopes, sensitive-field controls,
and endpoint groups is summarized in the
[Management API Guide](../api/MANAGEMENT_API.md).

Detailed scope identity, assignment, resolution, hierarchy, and test rules are in
[Access Scopes](ACCESS_SCOPES.md).

Authorization uses a required scope expressed as:

```text
permission_code @ SCOPE_TYPE/scopeId
```

Supported scope types are:

| Scope | Meaning |
| --- | --- |
| `IKAL_COMPANY` | Exact Ikal company tenant. Derived from the authenticated user’s company ID. |
| `LEGAL_ENTITY` | One legal entity where the workflow has a legal/tax/accounting boundary. |
| `BRAND` | One brand. |
| `OUTLET` | One physical/operating outlet. |
| `KITCHEN` | One kitchen/production location. |
| `SELF` | The authenticated `AppUser` only; derived from user ID and not delegable. |
| `DEPARTMENT` | One department for applicable workforce operations. |
| `SALES_CHANNEL` | One sales channel for applicable integration/operations access. |

`IKAL_COMPANY` and `SELF` cannot be forged through `user_access_scopes`:

- company scope matches only `CurrentUser.ikalCompanyId`;
- self scope matches only `CurrentUser.userId`.

Other scope types require an exact active assignment, except for the audited CEO broad
business-scope rule. Do not assume that brand scope automatically grants every outlet
or kitchen, or that legal-entity scope automatically grants every brand, unless a
specific policy resolves and validates that hierarchy. Scope expansion must be explicit
and tested.

## Ownership and relationship rules

Passing permission and scope checks is necessary but may not be sufficient.

Examples:

- A customer reads only their own customer profile, addresses, orders, ratings, and
  complaints through verified identity linkage.
- An applicant, if applicant login is enabled, reads only their own application status.
- A kitchen user acts only on orders routed to an allowed kitchen and cannot change
  financial totals.
- A complaint links to an order only when the actor can access that order.
- A brand/outlet/kitchen manager accesses an order only when its persisted scope fields
  satisfy the required policy.
- An HR user needs the specific sensitive permission before unmasked employee fields or
  document downloads are returned.

Repository queries should enforce scope predicates where practical, while services
still perform the authoritative permission, relationship, state, and field-level check.
Never load an unscoped object and expose it before authorization.

## Field-level and sensitive permissions

A general resource read permission does not authorize every field. Separate strong
permissions apply to sensitive categories such as:

- customer PII and bulk exports;
- applicant PII and CV downloads;
- employee sensitive details and employee-document downloads;
- legal-entity certificates;
- restricted integration raw payloads;
- payment/refund actions and provider references;
- audit and security-event data;
- secrets/credential references (actual secret values are never returned).

When permission is absent, use a dedicated safe summary DTO, mask approved fields, or
deny the operation. Do not serialize the full entity and remove fields after the fact.
Sensitive reads/downloads and exports require audit events.

## Service-layer enforcement

Controllers may apply coarse route authorities as defense in depth, but services are
the final authorization boundary.

Typical service flow:

```java
permissionService.require(
        currentUser,
        "orders.order.read",
        RequiredScope.brand(order.getBrandId()));
```

`PermissionService.require` checks both the atomic permission and required scope,
records denied attempts, and records CEO broad-scope use where applicable. Module
access-policy helpers should compose this with ownership, relationship, object-state,
and sensitive-field rules.

Required ordering for protected changes:

1. Resolve the authenticated `CurrentUser` from trusted security context.
2. Validate request syntax without exposing protected resource facts.
3. Load through a scope-safe query or load minimal scope identifiers.
4. Require permission and exact scope.
5. Require ownership/relationship, object state, and field-level access.
6. Perform the transaction and create required audit/domain/outbox events.
7. Map only the authorized response DTO.

Controllers must not call repositories, calculate effective permissions, accept scope
from request payload as authority, or create an authorization bypass around services.

## Customer self-service

Customer endpoints normally rely on verified identity-to-customer linkage and `SELF`
ownership rather than management roles. A customer cannot supply another customer ID
to broaden access. Management permissions do not change the contract of `/customer/**`
self-service endpoints.

Use separate management routes/services for authorized staff access to customer data,
with explicit customer permissions, business scope, masking, and audit.

## Permission administration

Security administration endpoints require their own permissions:

- user read/manage;
- role read/manage;
- permission catalog read/manage where supported;
- scope read/manage;
- audit/security-event read or resolution permissions.

Administration rules:

- All referenced user, role, permission, and scope records must belong to the same Ikal
  company where applicable.
- Reject inactive/deleted roles or scopes for new assignments.
- Prevent duplicate assignments with database constraints and idempotent service logic.
- Prevent last-resort administrative lockout according to an approved break-glass
  policy; never create an undocumented hard-coded bypass.
- Audit before/after permission codes, role/scope identifiers, actor, reason, request ID,
  and timestamp without including tokens or sensitive payloads.
- Changes must take effect according to the documented permission-cache/token policy;
  do not depend on stale client claims.

## Denial and enumeration safety

- Missing/untrusted authentication returns `401`.
- Authenticated permission/MFA denial returns `403` when revealing the protected route
  is safe.
- Scoped object reads generally return the standard not-found-or-access-denied outcome
  without revealing whether an inaccessible object exists.
- Denials include request metadata and localized safe errors, not permission internals,
  database IDs, role membership, or scope lists useful to an attacker.
- High-risk denied attempts create audit/security events where appropriate.

Public endpoints do not call permission checks merely because they are anonymous; they
use explicit public-safe projections and active/published filters. Anything not
deliberately public remains authenticated and denied by default.

## Auditing

The canonical event model, required action coverage, safe-detail rules, query access,
and append-only guarantees are documented in [Audit Logging](AUDIT_LOGGING.md).

Always audit:

- user-role and user-scope assignment/removal;
- role creation, deactivation, and permission changes;
- privileged user/account status and MFA changes;
- CEO broad-scope access;
- sensitive reads, downloads, and exports;
- refunds, payment state changes, complaint closure, HR/recruitment state changes, and
  other SKB-defined sensitive actions;
- repeated/high-risk authorization denials.

Audit records are append-only and created by trusted services. They contain safe action
and target metadata, never passwords, OTPs, bearer/refresh/provider tokens, raw card
data, secret values, or unnecessary PII.

## Permission change checklist

Before adding or changing a permission-protected operation, verify:

1. The permission code is stable, generic, and least-privilege.
2. The required scope type/ID comes from trusted persisted context, not client authority.
3. Tenant, ownership, relationship, state, and field-level rules are explicit.
4. CEO and System Admin behavior matches their distinct policies.
5. Customer self-access cannot cross identity ownership.
6. Controller checks are defense in depth and the service still enforces authorization.
7. Repository access is scoped and response mapping cannot expose unauthorized fields.
8. Role/scope changes and sensitive actions create safe audit events.
9. Unit/integration tests cover allowed, missing-permission, wrong-scope, cross-company,
   ownership, inactive-role/scope, and sensitive-field cases.
10. OpenAPI documents required authentication/permission/scope without exposing internal
    security implementation details.
