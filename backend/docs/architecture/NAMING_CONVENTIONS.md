# Naming Conventions

## Purpose

Consistent names make the Ikal Operations Management modular monolith easier to navigate, review, test, secure, and extend module by module.

## Java Packages

All backend Java code uses the package root:

```text
com.ikal.ops
```

Top-level module package names are lowercase and singular where the knowledge base defines them:

- `common`
- `security`
- `audit`
- `organization`
- `legalentity`
- `brand`
- `outlet`
- `kitchen`
- `product`
- `menu`
- `order`
- `platformorder`
- `delivery`
- `inventory`
- `purchasing`
- `waste`
- `hr`
- `attendance`
- `payroll`
- `accounting`
- `vat`
- `zatca`
- `cashier`
- `crm`
- `loyalty`
- `wallet`
- `coupon`
- `complaint`
- `marketing`
- `social`
- `analytics`
- `bottleneck`
- `integration`
- `file`
- `notification`
- `devproject`

Business modules use the standard child packages:

```text
domain
repository
service
api
dto
mapper
event
```

## Java Types

Use PascalCase for classes, records, interfaces, and enums.

Common suffixes:

- Entity: `<Entity>`
- Repository: `<Entity>Repository`
- Service: `<Entity>Service`
- Controller: `<Entity>Controller`
- Mapper: `<Entity>Mapper`
- Event: `<Entity><Action>Event`
- Unit test: `<ClassName>Test`
- Integration test: `<FeatureName>IT` or `<FeatureName>IntegrationTest`

DTO naming follows the knowledge base:

- `Create<Entity>Request`
- `Update<Entity>Request`
- `<Entity>Response`
- `<Entity>SummaryResponse`
- `<Entity>SearchRequest`
- `<Entity>SearchQuery`
- `Approve<Entity>Request`
- `Reject<Entity>Request`
- `Cancel<Entity>Request`

## Java Members

Use camelCase for methods, fields, variables, and parameters.

Boolean methods should read clearly:

- `isDeleted()`
- `hasPermission(...)`
- `belongsToBrand(...)`
- `canApprove(...)`

Constants use uppercase snake case.

## API Paths

Public API paths use:

```text
/api/v1
```

Path segments use lowercase kebab-case:

- `/legal-entities`
- `/security/users`
- `/payroll/runs`
- `/social-integrations/accounts/connect`

JSON fields use camelCase.

## Database Objects

Database names use lowercase snake_case:

- Tables: plural snake_case, such as `ikal_companies`
- Columns: singular snake_case, such as `legal_entity_id`
- Primary keys: `id`
- Foreign keys: `<referenced_resource>_id`
- Audit columns: `created_at`, `created_by`, `updated_at`, `updated_by`, `deleted_at`, `deleted_by`, `version`

Constraint and index naming:

- Primary keys: `pk_<table>`
- Foreign keys: `fk_<table>_<column>`
- Unique constraints: `uq_<table>_<column_or_rule>`
- Check constraints: `ck_<table>_<rule>`
- Indexes: `ix_<table>_<column_or_rule>`

## Flyway Migrations

Migration files use:

```text
V<version>__lowercase_snake_case_description.sql
```

Examples:

- `V1__create_foundation_tables.sql`
- `V2__create_security_and_audit_tables.sql`
- `V5__enforce_soft_delete_columns.sql`

Migrations are forward-only after shared use.

## Documentation

Documentation files use uppercase snake case for cross-module standards:

- `SYSTEM_OVERVIEW.md`
- `PACKAGE_STRUCTURE.md`
- `DATABASE_NAMING_STANDARDS.md`

Module files may use lowercase kebab-case:

- `security-and-audit.md`
- `product-menu-recipe.md`

## Tests

Test names should describe behavior:

- `baseEntityUsesKnowledgeBaseJpaMappingConventions`
- `migrationsUseUuidPrimaryKeysInsteadOfSequentialNumericIds`
- `springDataJpaIncrementsOptimisticLockVersionOnUpdate`

Tests must follow the same package root as production code.
