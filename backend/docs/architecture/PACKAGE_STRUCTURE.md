# Package Structure

General project naming rules are defined in [Naming Conventions](NAMING_CONVENTIONS.md).

## Root Package

All Java code belongs under:

```text
com.ikal.ops
```

## Architecture tests (SKB v3 package layout)

**Update architecture tests to enforce SKB v3 package layout.**

Layout is guarded by unit tests under `src/test/java/com/ikal/ops/architecture/`, especially:

- `SkbV3PackageLayoutArchitectureTest` — end-to-end SKB §6.2–§6.5 layout
- `PackageRootTest` / `ModulePackageStructureTest` — root and standard subpackages
- `ActiveMvpModuleStandardSubpackagesTest` — active MVP shells
- `OptionalModuleSubpackagesTest` — optional subpackages where needed
- `ModulePackageInfoDocumentationTest` — module `package-info.java`

See [`SKB_V3_ALIGNMENT.md`](SKB_V3_ALIGNMENT.md) § Architecture tests enforce SKB v3 package layout.

## Post-MVP / non-MVP package quarantine

**Remove or quarantine package placeholders that are not used by MVP if they create confusion.**

**Keep post-MVP package placeholders only if they contain no fake business implementation.**

Non-MVP top-level packages stay in the tree for the SKB map but are **quarantined**: `package-info` forbids implementation until the module is explicitly started. Placeholders may keep only package-info and empty shells—never fake domain/services/APIs. Registry: [`POST_MVP_PACKAGE_QUARANTINE.md`](POST_MVP_PACKAGE_QUARANTINE.md).

## Module package-info documentation

**Ensure each module has package-info documentation.**

Every top-level module directory under `src/main/java/com/ikal/ops/<module>/` must include:

```text
package-info.java
```

The file must declare `package com.ikal.ops.<module>;` and contain Javadoc describing module purpose and ownership. See [`SKB_V3_ALIGNMENT.md`](SKB_V3_ALIGNMENT.md) § Module package-info documentation.

## Top-Level Packages

```text
com.ikal.ops
  common
  config
  security
  audit
  organization
  legalentity
  brand
  outlet
  kitchen
  product
  menu
  order
  platformorder
  delivery
  inventory
  purchasing
  waste
  hr
  attendance
  payroll
  accounting
  vat
  zatca
  cashier
  crm
  loyalty
  wallet
  coupon
  complaint
  marketing
  social
  analytics
  bottleneck
  integration
  file
  notification
  devproject
```

## Foundation packages (must keep)

Per SKB v3 §6.3–§6.4 and [`SKB_V3_ALIGNMENT.md`](SKB_V3_ALIGNMENT.md):

**Keep `common`, `config`, `security`, and `audit`.**

| Package | Keep? | Notes |
|---------|-------|--------|
| `common` | **Required** | Shared infrastructure; must not depend on business modules |
| `config` | **Required** | Application/infrastructure configuration package |
| `security` | **Required** | AuthN/AuthZ, roles, permissions, scopes |
| `audit` | **Required** | Audit events and security events |

These four are permanent foundation packages. Do not delete them when splitting organization responsibilities or when pruning post-MVP placeholders.

## Standard Module Layout

**Create standard subpackages for every active MVP module: `domain`, `repository`, `service`, `api`, `dto`, `mapper`, and `event`.**

Every active MVP module (SKB §6.4) under `com.ikal.ops` must include:

```text
domain/
repository/
service/
api/
dto/
mapper/
event/
```

Active MVP packages: `common`, `config`, `security`, `audit`, `organization`, `legalentity`, `brand`, `outlet`, `kitchen`, `product`, `menu`, `order`, `payment`, `customer`, `complaint`, `content`, `recruitment`, `hr`, `notification`, `file`, `integration`.

## Optional Module Subpackages (where needed)

**Add optional `policy`, `validation`, `command`, `query`, and `integration` subpackages where needed.**

| Subpackage | Purpose |
|------------|---------|
| `policy/` | Module-specific authorization or business policy |
| `validation/` | Module-specific validators |
| `command/` | Write-side commands/handlers (when split from `dto`) |
| `query/` | Read-side queries/handlers (when split from `dto`) |
| `integration/` | Module-local external adapters (not the top-level `integration` module) |

Create these only when a module needs them. Do not force all five onto every empty MVP placeholder. See [`SKB_V3_ALIGNMENT.md`](SKB_V3_ALIGNMENT.md) § Optional module subpackages.

## Module ownership (coding agents)

**Add module ownership documentation for coding agents.**

Which package owns which domain concepts, tables, and APIs is documented for coding agents in:

[`MODULE_OWNERSHIP.md`](MODULE_OWNERSHIP.md)

Use that map when placing new entities, services, or APIs. Do not put domain types in the wrong module (for example Brand under `organization`). Per-module README § Owns and each module `package-info.java` complement the ownership map.

## Package Responsibilities

- `domain`: entities, enums, value objects, and domain methods. **Entities must never be exposed directly in API responses.**
- `repository`: Spring Data repositories and scope-safe query methods. **Repositories are internal only**—used by services, never by controllers or public clients (SKB §13.5).
- `service`: use cases, business rules, authorization, scope checks, transactions, audit; maps entities to DTOs for API use.
- `api`: REST controllers (return DTOs in `ApiResponse` only).
- `dto`: request, response, summary, search, and command records (API contract types).
- `mapper`: MapStruct mappers (entity ↔ DTO).
- `event`: immutable Java record events.

### Entities must never be exposed directly in API responses

**Entities must never be exposed directly in API responses.**

| Field | Value |
|-------|--------|
| **Rule** | Entities must **never** be exposed **directly** in API responses |
| **API types** | `dto` package response records |
| **Domain types** | Stay in `domain`; not controller return types |
| **Source** | SKB v3 §13.3, §13.4 |

See [`SKB_V3_ALIGNMENT.md`](SKB_V3_ALIGNMENT.md) § Entities must never be exposed directly in API responses.

### Repositories are internal only

**Repositories are internal only.**

| Field | Value |
|-------|--------|
| **Rule** | Repositories are **internal only** |
| **Home** | `com.ikal.ops.<module>.repository` |
| **Callers** | Services only (not `api` controllers) |
| **Source** | SKB v3 §13.5 |

See [`SKB_V3_ALIGNMENT.md`](SKB_V3_ALIGNMENT.md) § Repositories are internal only.

## Organization family (SKB-aligned split)

Do **not** nest brand, legal entity, outlet, or kitchen permanently under `organization`.

**Keep `organization` focused on IkalCompany and company-level organization concepts only.**

**Move LegalEntity implementation from `organization` to `legalentity`.**

**Move Brand implementation from `organization` to `brand`.**

| Top-level package | Owns |
|-------------------|------|
| `organization` | **IkalCompany and company-level organization concepts only** (company admin, company-level departments/cost centers) |
| `legalentity` | **LegalEntity implementation** (domain, DTO, mapper, repository, service)—must not remain under `organization` |
| `brand` | **Brand implementation** (domain, DTO, mapper, repository, service)—must not remain under `organization` |
| `outlet` | **Outlet implementation** (domain, DTO, mapper, repository, service)—physical branch / operating location |
| `kitchen` | **Kitchen and BrandKitchen implementation** (domain, DTO, mapper, repository, service)—production unit + brand–kitchen routing |

See [`SKB_V3_ALIGNMENT.md`](SKB_V3_ALIGNMENT.md) § Organization module split / Organization module focus and [`docs/modules/organization.md`](../modules/organization.md).

## Common Package

`common` contains reusable infrastructure:

- API envelope classes
- Base entities
- Exceptions
- Validation helpers
- Request context
- Localization
- Configuration
- Shared audit helpers

Common code must not depend on business modules.

## Dependency Direction

Allowed direction:

```text
api -> service -> repository/domain
service -> common/security/audit
domain -> common.domain only
```

### Controllers must not call repositories directly

**Controllers must not call repositories directly.**

The `api` layer depends on `service` only for business operations. Controllers must not inject or call `repository` types. Repositories are internal to the service layer (SKB §13.2–§13.5).

Avoid circular dependencies between business modules. Use events or service facades for cross-module workflows.

See [`SKB_V3_ALIGNMENT.md`](SKB_V3_ALIGNMENT.md) § Controllers must not call repositories directly.
