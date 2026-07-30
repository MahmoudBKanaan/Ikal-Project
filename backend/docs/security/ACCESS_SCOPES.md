# Access Scopes

Access scopes constrain **where** an authenticated permission may be exercised. They
complement atomic permissions; neither one is sufficient alone.

See [Permission Model](PERMISSION_MODEL.md) for the complete authorization formula and
[Authentication](AUTHENTICATION.md) for trusted identity construction.

## Core rule

Authorization is evaluated as:

```text
required permission + required exact scope + ownership/state/field rules
```

For example, `orders.order.read` does not grant access to every order. The actor must
also satisfy the order service’s required company, legal-entity, brand, outlet, or
kitchen scope and any ownership/sensitive-data rule.

Scopes must never be accepted from a request as authority. A filter/search parameter
may select a requested scope, but the service must verify that exact scope against the
trusted `CurrentUser` before querying or returning data.

## Data model

An `AccessScope` is a company-owned catalog record:

| Field | Meaning |
| --- | --- |
| `ikalCompanyId` | Tenant/company that owns the catalog record. |
| `scopeType` | Stable `ScopeType` enum value. |
| `scopeId` | UUID of the exact company/business object. |
| `nameEn`, `nameAr` | Bilingual administrative display labels. |

The unique identity is `(ikalCompanyId, scopeType, scopeId)`. `UserAccessScope` links
one user to one access-scope catalog record. Duplicate assignments are prevented by a
database uniqueness constraint.

Catalog labels are not authorization inputs. Renaming a brand/outlet or scope label
must not change the scope’s type/ID identity.

## Supported scope types

| Type | Resource ID | Typical use |
| --- | --- | --- |
| `IKAL_COMPANY` | Ikal company UUID | Company-wide configuration, organization, security administration, cross-brand business work. |
| `LEGAL_ENTITY` | Legal entity UUID | Legal documents, certificates, accounting/tax/payment boundaries, legally scoped employees/orders where present. |
| `BRAND` | Brand UUID | Menus, customers/orders/complaints, content, and operations for one brand. |
| `OUTLET` | Outlet UUID | Branch operations, availability, orders, and outlet-managed kitchens. |
| `KITCHEN` | Kitchen UUID | Routed production/order actions for one kitchen. |
| `SELF` | Authenticated `AppUser` UUID | Customer/applicant/employee self-service where supported. |
| `DEPARTMENT` | Department UUID | Department-limited workforce workflows when implemented. |
| `SALES_CHANNEL` | Sales-channel UUID | Channel-limited operations/integration access when required. |

Scope types are stored as strings, never database ordinals. Adding a new type requires
a migration/data-policy review, service enforcement, API/admin UI changes, and tests.

## Derived scopes

### Company scope

`IKAL_COMPANY` is the tenant boundary and is derived from
`CurrentUser.ikalCompanyId`. It matches only that exact company ID. A user cannot gain
cross-company access from an access-scope assignment, role name, request header, query
parameter, or JWT claim.

A canonical company scope record is seeded for administration/catalog use, but runtime
company authorization remains tied to the authenticated user’s company.

### Self scope

`SELF` is derived from `CurrentUser.userId` and matches only that user ID. It is not
delegable through `user_access_scopes` and is never bypassed by CEO status.

Where self-service concerns a `Customer`, applicant, or employee record, the service
must first resolve the trusted relationship from the authenticated AppUser; it must not
compare a caller-supplied business ID alone.

## Assigned scopes

`LEGAL_ENTITY`, `BRAND`, `OUTLET`, `KITCHEN`, `DEPARTMENT`, and `SALES_CHANNEL` are
normally satisfied by an exact active assignment on the current user.

Rules:

- The user and scope record must belong to the same company.
- Deleted/inactive catalog relationships do not grant access.
- Assign the narrowest scopes needed for the person’s responsibilities.
- A role assignment does not imply a scope assignment.
- A scope assignment does not imply any permission.
- Do not create one scope record per permission; the permission and scope dimensions
  remain independent.
- Assignment/removal requires `security.scope.manage` at the actor’s company scope and
  creates an audit event.

## No implicit hierarchy

Scopes are exact by default. The following implications are **not automatic**:

```text
LEGAL_ENTITY -> every brand
BRAND -> every outlet
OUTLET -> every kitchen
KITCHEN -> its brand or outlet
IKAL_COMPANY catalog assignment -> another company
```

If an operation accepts a parent scope for a child resource, its module access policy
must resolve and validate the relationship from persistence. Do not infer ancestry from
IDs supplied by the client.

Examples already used by module policies include:

- outlet detail: company, its brand, or the exact outlet;
- kitchen detail/action: company, its outlet, or the exact kitchen;
- order detail/transition: a documented candidate among exact kitchen, outlet, brand,
  optional legal entity, or company;
- employee/document access: optional exact legal entity or brand plus the required HR
  sensitive permission;
- file download: exact legal entity/brand/company scope selected from trusted file
  metadata and purpose.

These are operation-specific alternatives, not a global hierarchy engine.

## Scope selection by resource

The required scope comes from persisted authoritative fields after tenant-safe lookup.
A common candidate order for operational aggregates is:

1. exact kitchen, when the action is kitchen-routed;
2. exact outlet, when an outlet is assigned;
3. exact brand;
4. exact legal entity, only when present and relevant;
5. exact Ikal company for explicitly company-wide permissions.

The service must choose candidates appropriate to the action. For example, a kitchen
user may mark an assigned order preparing/ready but cannot change totals or approve a
refund merely because the order has that kitchen ID.

Creation operations may require company/brand scope based on trusted parent objects
because the new object ID does not exist yet. After creation, reads/updates use the
persisted scope context.

## Legal entity optionality

SKB v3 does not assume every brand is a legal entity. `legalEntityId` may be absent on
brands, outlets, orders, or employees where the workflow does not require a legal/tax
boundary.

Therefore:

- never reject a non-legal workflow solely because legal-entity scope is absent;
- never fabricate a legal-entity ID to make authorization pass;
- require `LEGAL_ENTITY` scope when accessing certificates, tax/accounting data, or
  another workflow that explicitly depends on that legal entity;
- prefer available brand/outlet/kitchen/company scope candidates for operational work
  when the entity is legitimately nullable.

## CEO broad business scope

An authenticated CEO with the required business permission may satisfy non-company,
non-self business scopes without an explicit assignment. This is an intentional broad
business-view policy, not a generic superuser bypass.

Every such use is audited when no exact assigned scope supplied access. CEO broad scope:

- remains inside the exact Ikal company;
- never satisfies `SELF` for another user;
- does not create missing permissions;
- does not bypass object state, field-level restrictions, MFA, or legal rules;
- does not grant excluded technical security/system/audit administration.

System Admin does not receive CEO broad business scope.

## Search and collection queries

Collection endpoints must constrain results before mapping responses:

- A company-wide authorized query filters by exact `ikal_company_id`.
- A requested legal entity/brand/outlet/kitchen filter requires that exact allowed scope
  (or an explicitly accepted parent/CEO policy).
- A narrowly scoped user must not receive rows from other scopes and then rely on
  response filtering.
- Unfiltered searches remain paginated and use the union of explicitly allowed scopes
  only when the module has implemented that union safely.
- Search totals/counts must use the same scope predicate as returned rows to avoid
  metadata leakage.

Repository methods should express the boundary (`searchAccessible`,
`findAccessibleById`, scope predicates) and remain internal to services.

## Request context

`RequestContext` may carry trusted resolved company/legal-entity/brand/outlet/kitchen
context for auditing and downstream policy. It is context, not a replacement for
`PermissionService.require` and object relationship checks.

Headers or DTO fields that suggest a brand/outlet/kitchen must be validated against the
authenticated user and persisted target before being placed into trusted context.

## Scope catalog and assignment APIs

- `GET /api/v1/security/scopes` lists the current company’s accessible scope catalog
  and requires `security.scope.read` at company scope.
- `POST /api/v1/security/users/{userId}/scopes` assigns scopes through user
  administration and requires `security.scope.manage` at company scope.

Management responses may return bilingual labels and internal IDs needed for IFM
administration. Public/customer APIs never expose the scope catalog or another user’s
assignments.

Assignment services validate actor permission, target company, scope existence/type,
duplicate state, and audit requirements. Controllers are not the final authority.

## Denial behavior

Wrong-company access is always denied. For a protected business object, wrong scope is
normally indistinguishable from absence and returns the standard not-found-or-access-
denied response to prevent enumeration.

Do not return the actor’s allowed scope list, target’s hidden scope IDs, role membership,
or “exists in another brand” details in an error. High-risk denied attempts are audited
with safe request context.

## Auditing scope changes and use

Audit:

- access-scope creation/reactivation/deactivation where supported;
- user-scope assignment and removal;
- attempted cross-company assignment;
- CEO broad-scope use;
- sensitive reads/downloads/exports with the authorized scope;
- repeated or high-risk wrong-scope attempts.

Audit metadata may contain safe scope type/ID and action code but must not contain
tokens, secret values, raw sensitive payloads, or unnecessary PII.

## Implementation patterns

Exact scope requirement:

```java
permissionService.require(
        currentUser,
        "complaint.read",
        RequiredScope.brand(complaint.getBrandId()));
```

Explicit alternative candidates:

```java
if (permissionService.hasPermission(user, permission, RequiredScope.outlet(outletId))) {
    return;
}
permissionService.require(user, permission, RequiredScope.brand(brandId));
```

Alternative checks must use trusted IDs from the same persisted aggregate/relationship
and must finish with a denying `require` path. Never default to allow when all
candidates are absent.

## Scope test matrix

Every scoped module should cover:

1. exact permission plus exact scope succeeds;
2. permission without scope fails;
3. scope without permission fails;
4. wrong resource ID of the same type fails;
5. wrong company fails even with matching-looking IDs/roles;
6. inactive/deleted assignment does not grant access;
7. parent-scope alternative succeeds only where explicitly supported;
8. unrelated parent/child relationship fails;
9. nullable legal entity chooses an approved non-legal candidate without bypass;
10. self access succeeds only for the authenticated owner;
11. CEO broad business access is allowed/audited only with the required permission;
12. System Admin receives no implicit business scope;
13. searches, totals, details, updates, downloads, and audits use the same boundary;
14. denial does not reveal protected existence or hidden scope details.
