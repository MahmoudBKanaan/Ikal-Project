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

### Add UUID primary keys for all new tables

**Add UUID primary keys for all new tables.**

| Rule | Behavior |
|------|----------|
| **DDL** | `id UUID PRIMARY KEY DEFAULT uuid_generate_v4()` |
| **Named form** | `CONSTRAINT pk_<table> PRIMARY KEY (id)` with `DEFAULT uuid_generate_v4()` is also valid |
| **Extension** | `uuid-ossp` (`CREATE EXTENSION IF NOT EXISTS "uuid-ossp"`) — V1 + **V39** ensure |
| **JPA** | `BaseEntity`: `@Id @GeneratedValue(strategy = GenerationType.UUID)` |
| **Forbidden** | `BIGSERIAL`, `SERIAL`, numeric sequence PKs for entity/public IDs |
| **Applies to** | All new entity and event tables (orders, menu, customers, …) |
| **Current** | All existing `CREATE TABLE` migrations already use UUID PKs |
| **Migration** | **V39__ensure_uuid_primary_keys_for_all_tables.sql** |
| **SKB** | §34.2 Use UUID primary keys |

## Required Columns

Mandatory business fields must be `not null`.

User-facing names must support English and Arabic where required by the knowledge base:

- `name_en`
- `name_ar`
- `legal_name_en`
- `legal_name_ar` where legally available
- `description_en`
- `description_ar` where descriptive text is user-facing

### Add database constraints for nonblank bilingual names

**Add database constraints for nonblank bilingual names.**

| Rule | Behavior |
|------|----------|
| **Pattern** | `CHECK (btrim(<column>) <> '')` for required bilingual name columns |
| **Optional AR** | When `name_ar` may be null: `CHECK (name_ar IS NULL OR btrim(name_ar) <> '')` |
| **Rejects** | Empty string and whitespace-only values (spaces/tabs), not only SQL `NULL` |
| **Required pairs (NOT NULL + nonblank)** | `ikal_companies`, `brands`, `legal_entities` (legal names), `outlets`, `kitchens`, `departments`, `cost_centers` |
| **Migrations** | V3 foundation checks; V21–V23 table-inline checks; V26 legal_name_ar; **V29** roles/access_scopes AR + documentation comments |
| **SKB** | §8.3 explicit AR/EN columns; §34 database integrity |

Constraint names follow `ck_<table>_<column>_not_blank` (e.g. `ck_brands_name_en_not_blank`, `ck_brands_name_ar_not_blank`).

## Foreign Keys

Foreign keys enforce ownership and parent-child integrity at the database boundary.

Use foreign keys for required relationships between scoped tables, such as:

- Brand to Ikal company
- Legal entity to Ikal company
- Brand to legal entity (optional, SKB v3 — `brands.legal_entity_id`)
- Legal entity to brand (legacy optional reverse link only)
- Outlet to brand (required) and legal entity (optional after V27)
- Kitchen to outlet where the operational model requires it

Foreign key columns must use the `_id` suffix and should be indexed when they are used in joins or scoped repository filters.

### Ensure all existing foreign keys remain valid after migration

**Ensure all existing foreign keys remain valid after migration.**

| Rule | Behavior |
|------|----------|
| Expand–contract | Add nullable FKs / backfill from valid parents / then constrain; never invent orphan UUIDs |
| Preserve FKs | Do not `DROP CONSTRAINT` existing foreign keys in alignment migrations |
| Parents | Do not `DELETE`/`TRUNCATE` parent rows that children still reference |
| SKB v3 (V27/V28) | Brand LE values come only from `legal_entities.id`; outlet LE copies only valid brand LE links |
| Relaxation | `DROP NOT NULL` on optional FK columns does not invalidate the FK itself |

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

### Add database soft-delete columns to every soft-deletable entity table

**Add database soft-delete columns to every soft-deletable entity table.**

| Rule | Behavior |
|------|----------|
| **Columns** | `deleted_at TIMESTAMPTZ`, `deleted_by UUID` |
| **Pair CHECKs** | deleted_by requires deleted_at; deleted_at requires deleted_by |
| **Soft-deletable** | All mutable BaseEntity-backed tables |
| **Excluded** | Append-only `audit_events`, `security_events` |
| **Migration** | **V35__add_soft_delete_columns_to_entity_tables.sql** |
| **SKB** | §34.5; [Soft Delete Strategy](SOFT_DELETE_STRATEGY.md) |

### Add `created_by`, `updated_by`, `deleted_by`, `created_at`, `updated_at`, `deleted_at`, and `version` consistently

**Add `created_by`, `updated_by`, `deleted_by`, `created_at`, `updated_at`, `deleted_at`, and `version` consistently.**

| Column | Type / nullability |
|--------|--------------------|
| `created_at` | `TIMESTAMPTZ NOT NULL DEFAULT now()` |
| `created_by` | `UUID` (nullable) |
| `updated_at` | `TIMESTAMPTZ NOT NULL DEFAULT now()` |
| `updated_by` | `UUID` (nullable) |
| `deleted_at` | `TIMESTAMPTZ` (nullable) |
| `deleted_by` | `UUID` (nullable) |
| `version` | `BIGINT NOT NULL DEFAULT 0` |

| Companion CHECKs | Rule |
|------------------|------|
| `ck_<table>_updated_after_created` | `updated_at >= created_at` |
| soft-delete pair | both null or both non-null |
| `ck_<table>_version_non_negative` | `version >= 0` |

| Field | Value |
|-------|--------|
| **Applies to** | Every soft-deletable / BaseEntity-backed entity table |
| **Excluded** | Append-only event tables (`audit_events`, `security_events`) |
| **App** | `com.ikal.ops.common.domain.BaseEntity` |
| **Migration** | **V36__add_base_entity_audit_columns_consistently.sql** |
| **SKB** | §34 timestamps, soft delete, optimistic lock |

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
- Valid status values where practical (allowed-value `IN (...)` lists aligned to stable Java enums)
- Latitude and longitude ranges (WGS-84 bounds; nullable columns)
- Nonnegative money values (default `amount >= 0`; signed only for journals/adjustments)
- Nonnegative quantity values (counts/capacity/inventory; default `>= 0`)
- Optimistic-lock version values (`version >= 0`, default `0`)
- Timestamp ordering such as `updated_at >= created_at`
- Soft-delete consistency such as `deleted_by` requiring `deleted_at`
- Positive quantities and non-negative money where applicable

Complex state transitions remain in services and must be covered by unit tests.

### Add database constraints for optimistic-lock version values

**Add database constraints for optimistic-lock version values.**

| Rule | Behavior |
|------|----------|
| **Column** | `version BIGINT NOT NULL DEFAULT 0` |
| **CHECK** | `CHECK (version >= 0)` |
| **Naming** | `ck_<table>_version_non_negative` |
| **Domain** | `ikal_optimistic_lock_version` (**V34**) |
| **App** | JPA `@Version` on `BaseEntity` |
| **Not** | Business quantity (see nonnegative quantity constraints) |
| **SKB** | §34; [Optimistic Locking Strategy](OPTIMISTIC_LOCKING_STRATEGY.md) |

**Migration:** `V34__add_optimistic_lock_version_constraints.sql`

### Add database constraints for nonnegative quantity values

The concrete kitchen guard is `ck_kitchens_capacity_level_non_negative` in V33.

**Add database constraints for nonnegative quantity values.**

| Rule | Behavior |
|------|----------|
| **Default** | Quantity columns are **non-negative**: `CHECK (<column> >= 0)` (nullable: `IS NULL OR >= 0`) |
| **Integer counts** | Order qty, capacity levels — `INTEGER` / domain `ikal_nonnegative_int_quantity` |
| **Precise quantities** | Weights, fractional units — `NUMERIC(19, 4)` / domain `ikal_nonnegative_quantity` |
| **Naming** | `ck_<table>_<column>_non_negative` |
| **Current** | `kitchens.capacity_level` (V23; **V33** ensure + comments) |
| **Future** | `order_items.quantity`, inventory quantities, stock on-hand balances |
| **Not quantity** | `version` (optimistic lock — separate rule); signed stock movement deltas |
| **App** | Domain validation mirrors DB (e.g. `Kitchen.changeCapacityLevel`) |
| **Services may tighten** | e.g. order line `quantity > 0` while DB allows `>= 0` |
| **SKB** | §18.5 capacityLevel; §20.2 OrderItem.quantity; §34 |

**Migration:** `V33__add_nonnegative_quantity_value_constraints.sql`

### Add database constraints for nonnegative money values

**Add database constraints for nonnegative money values.**

| Rule | Behavior |
|------|----------|
| **Pattern** | `CHECK (<money_column> >= 0)` for default money amounts |
| **Naming** | `ck_<table>_<column>_non_negative` |
| **Domain** | `ikal_nonnegative_money` = `NUMERIC(19, 4)` + `VALUE >= 0` (**V32**) |
| **Currency** | Prefer `char_length(currency) = 3`; domain `ikal_currency_code` available |
| **Signed exception** | Accounting journal / adjustment lines may omit non-negative CHECK |
| **App** | `MoneyValues.requireNonNegative` / `@ValidMoney` |
| **SKB** | §34.4; [Money Column Standards](MONEY_COLUMN_STANDARDS.md) |

**Migration:** `V32__add_nonnegative_money_value_constraints.sql`

### Add database constraints for latitude and longitude ranges

**Add database constraints for latitude and longitude ranges.**

| Rule | Behavior |
|------|----------|
| **Latitude** | `CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90)` |
| **Longitude** | `CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180)` |
| **Nullability** | Coordinates are optional; both may be null independently |
| **Storage** | Prefer `NUMERIC(9, 6)` for degree precision |
| **Naming** | `ck_<table>_latitude_range`, `ck_<table>_longitude_range` |
| **Current** | `outlets` (V23 table-inline; **V31** idempotent ensure + comments) |
| **Future** | Any new geo table (e.g. `customer_addresses` per SKB §22.2) must use the same CHECK pattern |
| **App** | Domain validation mirrors DB bounds (e.g. `Outlet.validateLatitude` / `validateLongitude`) |
| **SKB** | §18.4 Outlet; §22.2 CustomerAddress; §34 integrity |

**Migration:** `V31__add_latitude_longitude_range_constraints.sql`

### Add database constraints for valid status values where practical

**Add database constraints for valid status values where practical.**

| Rule | Behavior |
|------|----------|
| **Baseline** | Every status column keeps `CHECK (btrim(status) <> '')` (non-empty) |
| **Allowed values** | When a domain `*Status` enum is stable, add `CHECK (status IN (...))` matching Java constants |
| **Naming** | `ck_<table>_status_valid` (e.g. `ck_brands_status_valid`) |
| **Where practical (V30)** | `ikal_companies`, `brands`, `legal_entities`, `app_users`, `roles`, `legal_entity_certificates`, `outlets`, `kitchens`, `brand_kitchens` |
| **Deferred** | `departments`, `cost_centers` — free-form string status without a domain enum yet |
| **Change control** | Expanding or renaming allowed values requires a new Flyway migration (see ENUM_STORAGE_STRATEGY) |
| **SKB** | §34 database integrity; enums as string storage |

Allowed sets (must match domain enums):

| Table | Allowed values | Java enum |
|-------|----------------|-----------|
| `ikal_companies` | `ACTIVE`, `SUSPENDED` | `CompanyStatus` |
| `brands` | `ACTIVE`, `INACTIVE` | `BrandStatus` |
| `legal_entities` | `ACTIVE`, `SUSPENDED` | `LegalEntityStatus` |
| `app_users` | `ACTIVE`, `DISABLED` | `UserStatus` |
| `roles` | `ACTIVE`, `INACTIVE` | `RoleStatus` |
| `legal_entity_certificates` | `ACTIVE`, `EXPIRED` | `LegalEntityCertificateStatus` |
| `outlets` | `ACTIVE`, `INACTIVE` | `OutletStatus` |
| `kitchens` | `ACTIVE`, `INACTIVE` | `KitchenStatus` |
| `brand_kitchens` | `ACTIVE`, `INACTIVE` | `BrandKitchenStatus` |

**Migration:** `V30__add_valid_status_value_constraints.sql`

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
