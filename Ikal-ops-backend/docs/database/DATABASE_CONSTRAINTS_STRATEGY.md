# Database Constraints Strategy

## Purpose

Database constraints protect the Ikal Operations Management system of record from invalid data, even when data is inserted by migrations, integrations, background jobs, or future services.

The application must still enforce business rules, validation, permissions, and scope checks. Database constraints are the final integrity boundary.

## Constraint Naming

Use explicit snake_case names for constraints and indexes:

- Primary keys: `pk_<table>`
- Foreign keys: `fk_<table>_<column>`
- Unique constraints: `uq_<table>_<column_or_rule>`
- Check constraints: `ck_<table>_<rule>`
- Indexes: `ix_<table>_<column_or_rule>`

## Primary Keys

Every persisted entity table uses:

```sql
id uuid primary key default uuid_generate_v4()
```

Sequential numeric identifiers are not allowed for public or entity IDs.

## Required Columns

Mandatory business fields must be `not null`.

User-facing names must support English and Arabic where required by the knowledge base:

- `name_en`
- `name_ar`
- `legal_name_en`
- `legal_name_ar` where legally available
- `description_en`
- `description_ar` where descriptive text is user-facing

## Foreign Keys

Foreign keys enforce ownership and parent-child integrity at the database boundary.

Use foreign keys for required relationships between scoped tables, such as:

- Brand to Ikal company
- Legal entity to Ikal company
- Legal entity to brand
- Outlet to legal entity and brand
- Kitchen to outlet where the operational model requires it

Foreign key columns must use the `_id` suffix and should be indexed when they are used in joins or scoped repository filters.

## Ownership And Scope Constraints

Scoped business tables must include the ownership columns required by their scope:

- `ikal_company_id`
- `legal_entity_id`
- `brand_id`
- `outlet_id`
- `kitchen_id`

Foreign keys must point to the owning table. Business reads still require scoped repositories and `PermissionService`; database constraints only enforce referential integrity.

## Audit Columns

Business tables should include the audit columns defined by `BaseEntity`:

- `created_at timestamptz not null default now()`
- `created_by uuid`
- `updated_at timestamptz not null default now()`
- `updated_by uuid`
- `deleted_at timestamptz`
- `deleted_by uuid`
- `version bigint not null default 0`

Audit event tables are append-only event records and may use event-specific audit columns such as `created_at`.

## Uniqueness

Use unique constraints for stable business identifiers:

- Company codes
- Brand codes
- Role codes
- Permission codes
- External identity provider subjects
- External provider event identifiers

Uniqueness should be scoped when a code is only unique inside a company, legal entity, brand, outlet, or kitchen.

## Check Constraints

Use check constraints for simple invariant rules that do not require external data:

- Non-blank codes and names
- ISO country code length
- ISO currency code length
- Non-empty status values
- Timestamp ordering such as `updated_at >= created_at`
- Soft-delete consistency such as `deleted_by` requiring `deleted_at`
- Positive quantities and non-negative money where applicable

Complex state transitions remain in services and must be covered by unit tests.

## Indexes

Add indexes for:

- Ownership and scope columns
- Foreign keys used in joins
- Status columns used in filters
- `created_at` for audit/reporting queries
- External provider identifiers
- Idempotency keys

Indexes must support the access patterns of repositories without bypassing scoped access rules.
Detailed index rules are defined in [Database Indexes Strategy](DATABASE_INDEXES_STRATEGY.md).

## Flyway Rules

Schema changes are delivered through forward-only Flyway migrations.

Existing migrations must not be rewritten after they are shared. Constraint improvements after initial creation should use a new migration such as:

```text
V<n>__add_<module>_constraints.sql
```

Every migration must pass:

- Flyway validation
- PostgreSQL Testcontainers migration tests
- Structural tests for UUID primary keys and constraint conventions
