# Package Structure

General project naming rules are defined in [Naming Conventions](NAMING_CONVENTIONS.md).

## Root Package

All Java code belongs under:

```text
com.ikal.ops
```

## Top-Level Packages

```text
com.ikal.ops
  common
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

## Standard Module Layout

Every business module uses:

```text
domain/
repository/
service/
api/
dto/
mapper/
event/
```

## Package Responsibilities

- `domain`: entities, enums, value objects, and domain methods.
- `repository`: Spring Data repositories and scope-safe query methods.
- `service`: use cases, business rules, authorization, scope checks, transactions, audit.
- `api`: REST controllers.
- `dto`: request, response, summary, search, and command records.
- `mapper`: MapStruct mappers.
- `event`: immutable Java record events.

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

Avoid circular dependencies between business modules. Use events or service facades for cross-module workflows.
