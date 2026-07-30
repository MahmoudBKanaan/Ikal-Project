# Database Naming Standards

General project naming rules are defined in [Naming Conventions](../architecture/NAMING_CONVENTIONS.md).

## General Rules

- Use PostgreSQL.
- Use Flyway for schema changes.
- Use lowercase snake_case names.
- Use plural table names.
- Use singular column names.
- Use UUID primary keys.
- Store timestamps in UTC using `timestamptz`.
- Use `numeric` for money and precise quantities.

Timestamp behavior is defined in [Timestamp Standards](TIMESTAMP_STANDARDS.md).

## Table Names

Examples:

- `ikal_companies`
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

### Add UUID primary keys for all new tables

**Add UUID primary keys for all new tables.**

| Rule | Behavior |
|------|----------|
| **Standard** | `id UUID PRIMARY KEY DEFAULT uuid_generate_v4()` |
| **Forbidden** | Sequential numeric IDs (`BIGSERIAL`, `SERIAL`, …) for entity IDs |
| **JPA** | `GenerationType.UUID` on `BaseEntity.id` |
| **SKB** | §34.2 |
| **Ensure migration** | `V39__ensure_uuid_primary_keys_for_all_tables.sql` |

## Normalized search columns (Arabic search)

### Add normalized search columns where SKB v3 requires Arabic search

**Add normalized search columns where SKB v3 requires Arabic search.**

| Column | Purpose |
|--------|---------|
| `normalized_search_text` | General Arabic/Latin search key (names, titles) |
| `normalized_phone_search_text` | Phone/order digit search key (Western digits) |

| Rule | Behavior |
|------|----------|
| **Originals** | Keep `name_en` / `name_ar` / `display_name` / `phone` exactly as entered |
| **Search only** | Normalized columns are never returned as display labels |
| **App** | `ArabicSearchNormalizer` / `ArabicSearchNormalizationService` |
| **SKB** | §8.6 Arabic Search |
| **Today** | `brands.normalized_search_text`; `app_users.normalized_search_text` + `normalized_phone_search_text` |
| **Future** | menu_items, content, job_posts, customers, employees, orders, complaints |
| **Migration** | `V37__add_normalized_search_columns.sql` |
| **Indexes** | `ix_<table>_normalized_search_text` / `ix_<table>_normalized_phone_search_text` (**V38**) |

## Foreign Keys

Foreign key columns end in `_id`:

- `ikal_company_id`
- `legal_entity_id`
- `brand_id`
- `outlet_id`
- `kitchen_id`
- `created_by`
- `updated_by`
- `deleted_by`

## Ownership Columns

Business records must include ownership columns appropriate to their scope:

- `ikal_company_id`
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

Soft-delete behavior is defined in [Soft Delete Strategy](SOFT_DELETE_STRATEGY.md).

Optimistic locking behavior is defined in [Optimistic Locking Strategy](OPTIMISTIC_LOCKING_STRATEGY.md).

## Status Columns

Status columns should use:

```text
status varchar(50) not null
```

Use Java enums for type safety in application code.

Enum storage behavior is defined in [Enum Storage Strategy](ENUM_STORAGE_STRATEGY.md).

## Monetary Columns

Money uses `numeric`, not floating point.

Money and precise quantity behavior is defined in [Money Column Standards](MONEY_COLUMN_STANDARDS.md).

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

Detailed index rules are defined in [Database Indexes Strategy](DATABASE_INDEXES_STRATEGY.md).
Constraint naming rules are defined in [Database Constraints Strategy](DATABASE_CONSTRAINTS_STRATEGY.md).

## Migrations

Flyway migration names:

```text
V<version>__description.sql
```

Examples:

- `V1__create_foundation_tables.sql`
- `V2__create_security_and_audit_tables.sql`

Migrations must be forward-only after shared or production use.

Seed-data rules are defined in [Seed Data Strategy](SEED_DATA_STRATEGY.md).
