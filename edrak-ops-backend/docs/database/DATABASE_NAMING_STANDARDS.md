# Database Naming Standards

## General Rules

- Use PostgreSQL.
- Use Flyway for schema changes.
- Use lowercase snake_case names.
- Use plural table names.
- Use singular column names.
- Use UUID primary keys.
- Store timestamps in UTC using `timestamptz`.
- Use `numeric` for money and precise quantities.

## Table Names

Examples:

- `edrak_companies`
- `legal_entities`
- `brands`
- `outlets`
- `kitchens`
- `orders`
- `order_items`
- `stock_movements`
- `journal_entries`
- `payroll_runs`

## Primary Keys

Primary key column:

```text
id uuid primary key
```

## Foreign Keys

Foreign key columns end in `_id`:

- `edrak_company_id`
- `legal_entity_id`
- `brand_id`
- `outlet_id`
- `kitchen_id`
- `created_by`
- `updated_by`
- `deleted_by`

## Ownership Columns

Business records must include ownership columns appropriate to their scope:

- `edrak_company_id`
- `legal_entity_id`
- `brand_id`
- `outlet_id`
- `kitchen_id`

## Audit Columns

Scoped business tables should include:

- `created_at`
- `created_by`
- `updated_at`
- `updated_by`
- `deleted_at`
- `deleted_by`
- `version`

## Status Columns

Status columns should use:

```text
status varchar(50) not null
```

Use Java enums for type safety in application code.

## Monetary Columns

Money uses `numeric`, not floating point.

Recommended pattern:

```text
amount numeric(19, 4) not null
currency varchar(3) not null
```

## JSON Columns

Use `jsonb` for raw provider payloads, details, metadata, and integration records where structure can vary.

Raw payloads must be stored before processing external events.

## Indexes

Add indexes for:

- Ownership scope fields
- Search fields
- Status fields
- External provider IDs
- Idempotency keys
- Created timestamps for audit/reporting queries

## Migrations

Flyway migration names:

```text
V<version>__description.sql
```

Examples:

- `V1__create_foundation_tables.sql`
- `V2__create_security_and_audit_tables.sql`

Migrations must be forward-only after shared or production use.
