# Database Indexes Strategy

## Purpose

Indexes keep the Ikal Operations Management modular monolith responsive as tenant-scoped data grows across companies, legal entities, brands, outlets, and kitchens.

Indexes support repository access patterns, reporting filters, audit lookups, integrations, and idempotent processing. They do not replace scoped repositories, `PermissionService`, access policies, or application-level validation.

## Naming

Use explicit lowercase snake_case names:

```text
ix_<table>_<column_or_rule>
```

Examples:

- `ix_brands_ikal_company_id`
- `ix_legal_entities_brand_id` (legacy reverse link; ownership prefers `brands.legal_entity_id`)
- `ix_brands_legal_entity_id` (SKB v3 V27 — optional brand → legal entity)
- `ix_outlets_legal_entity_id` (SKB v3 V23 + V27 — optional outlet → legal entity)
- `ix_audit_events_ikal_company_id_created_at`
- `ix_audit_events_request_id`
- `ix_ikal_companies_deleted_at`

### Add indexes for `brands.legal_entity_id`

**Add indexes for `brands.legal_entity_id`.**

| Field | Value |
|-------|--------|
| **Rule** | **Add indexes for `brands.legal_entity_id`** (SKB §34 brand/LE scope) |
| **Index name** | `ix_brands_legal_entity_id` |
| **Migration** | `V27__align_schema_with_skb_v3.sql` — `CREATE INDEX IF NOT EXISTS ix_brands_legal_entity_id ON brands (legal_entity_id)` |
| **Purpose** | Efficient multi-brand ownership lookups (`findAccessibleByLegalEntityId`, LE-scoped brand search) |
| **Cardinality** | Non-unique (one LE may own many brands) |
| **FK companion** | Pairs with `fk_brands_legal_entity` |

### Add indexes for `outlets.legal_entity_id`

**Add indexes for `outlets.legal_entity_id`.**

| Field | Value |
|-------|--------|
| **Rule** | **Add indexes for `outlets.legal_entity_id`** (SKB §34 outlet scope) |
| **Index name** | `ix_outlets_legal_entity_id` |
| **Migration** | V23 creates `CREATE INDEX ix_outlets_legal_entity_id ON outlets (legal_entity_id)`; V27 reaffirms with `IF NOT EXISTS` |
| **Purpose** | Efficient LE-scoped outlet filters/joins after optional LE linkage (nullable after V27) |
| **Cardinality** | Non-unique (one LE may have many outlets) |

## Required Index Categories

Add indexes for columns used by common repository filters, joins, and audit/reporting flows:

- Ownership and scope columns: `ikal_company_id`, `legal_entity_id`, `brand_id`, `outlet_id`, `kitchen_id`
- Foreign keys used in joins
- Status enum columns used in list and workflow filters
- Soft-delete columns such as `deleted_at`
- Audit and reporting timestamps such as `created_at`
- Audit actor and request correlation fields
- External provider identifiers
- Idempotency keys
- Search fields only when a real query requires them
- Normalized Arabic search columns (`normalized_search_text`, `normalized_phone_search_text`) — columns V37; indexes **V38**

### Add normalized search columns where SKB v3 requires Arabic search

**Add normalized search columns where SKB v3 requires Arabic search** (column storage).

| Field | Value |
|-------|--------|
| **Rule** | SKB §8.6 — store `normalized_search_text` separately from display fields |
| **Migration** | `V37__add_normalized_search_columns.sql` |
| **brands** | `normalized_search_text` from `name_ar` + `name_en` |
| **app_users** | `normalized_search_text` from `display_name`; `normalized_phone_search_text` from `phone` |

### Add indexes on normalized search columns

**Add indexes on normalized search columns.**

| Index | Table / column | Notes |
|-------|----------------|-------|
| `ix_brands_normalized_search_text` | `brands(normalized_search_text)` | Partial `WHERE IS NOT NULL` |
| `ix_app_users_normalized_search_text` | `app_users(normalized_search_text)` | Partial `WHERE IS NOT NULL` |
| `ix_app_users_normalized_phone_search_text` | `app_users(normalized_phone_search_text)` | Partial `WHERE IS NOT NULL` |

| Field | Value |
|-------|--------|
| **Rule** | **Add indexes on normalized search columns** (SKB §8.6 / §34.7) |
| **Migration** | **`V38__add_indexes_on_normalized_search_columns.sql`** |
| **Type** | B-tree (PostgreSQL default); partial to skip null search keys |
| **Future** | Same `ix_<table>_normalized_search_text` pattern for menu_items, content, job_posts, … |

## Compound Indexes

Prefer compound indexes when the query shape consistently filters by multiple fields together.

Examples:

- Scope plus timestamp for audit reports: `(ikal_company_id, created_at)`
- Scope plus status for active operational lists: `(brand_id, status)`
- Actor plus timestamp for user activity review: `(actor_user_id, created_at)`

Column order must follow query selectivity and filtering order. Scope columns normally come first because access policies and repositories filter by scope before returning records.

## Soft Delete

Tables using soft delete should index `deleted_at` when active-record filters or cleanup/reporting queries use it regularly.

Partial indexes such as `WHERE deleted_at IS NULL` may be introduced through a future Flyway migration when query volume proves the need.

## Integration And Idempotency

Provider identifiers and idempotency keys must be indexed when they are used to detect duplicates, process callbacks, reconcile external state, or prevent repeated command execution.

Unique constraints remain the source of truth for uniqueness. Indexes exist to keep lookups efficient.

## Operational Rules

- Add indexes through forward-only Flyway migrations.
- Do not rewrite shared migrations to change indexes.
- Do not add speculative indexes without a repository, integration, audit, or reporting query that needs them.
- Avoid index sprawl on write-heavy tables.
- Prefer a useful compound index over several overlapping single-column indexes when it matches the actual query.
- Validate index creation with PostgreSQL Testcontainers.
- Keep index names aligned with [Database Naming Standards](DATABASE_NAMING_STANDARDS.md) and [Database Constraints Strategy](DATABASE_CONSTRAINTS_STRATEGY.md).

## Foundation Indexes

The foundation schema currently defines indexes for:

- Brand and legal entity scope
- Brand, legal entity, user, and role status filters
- Audit event scope and timestamp queries
- Audit request correlation
- Soft-delete columns on foundation entity tables
