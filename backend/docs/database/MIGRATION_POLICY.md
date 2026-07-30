# Migration Policy

The deployed table catalogue and relationship overview are documented in
[Database Schema](DATABASE_SCHEMA.md).

## Purpose

This document is the **migration policy for future schema changes** on the Ikal Operations Management backend.

It explains how Flyway migrations must evolve the PostgreSQL schema **while preserving production data**. Coding agents, reviewers, and engineers must follow this policy whenever they add or change migrations under `src/main/resources/db/migration/`.

Authority:

- **Server Knowledge Base v3 (SKB v3)** — backend implementation authority
- **ADR-004** — Flyway as schema source of truth
- **SKB §11.4** — production backups, no direct DB edits except approved emergency procedure
- **SKB §34** — database rules (UUID, timestamptz, soft delete, money, indexes)
- **SKB §36** — coding agents use Flyway; never destroy durable business truth casually

## Mandatory statement

**Future schema changes must preserve production data.**

Schema evolution is additive and reversible in intent. Migrations must not drop, truncate, or rewrite production rows, columns, or history without an explicit multi-step plan that keeps data recoverable. Flyway versioned SQL is the only supported path for production schema change.

| Field | Value |
|-------|--------|
| **Rule** | Future schema changes must **preserve production data** |
| **Tool** | Flyway versioned migrations only (`V{n}__description.sql`) |
| **Direction** | **Forward-only** after a migration is shared or applied beyond a private workspace |
| **Forbidden** | Direct production SQL edits (except approved emergency procedure); Hibernate `ddl-auto` as schema truth; silent `DROP`/`TRUNCATE` of live data |
| **Status** | **ACTIVE** migration policy |

## Goals

1. Keep production (and production-like) data intact across deploys.
2. Make schema history reviewable, repeatable, and CI-validatable.
3. Allow SKB-aligned model corrections (e.g. legal entity vs brand) without destroying existing rows.
4. Prefer expand → migrate data → contract over big-bang destructive DDL.

## Non-goals

- Local-only experiments that never leave a developer machine (still prefer safe patterns).
- Replacing Flyway with manual production schema management.
- Using seed migrations to overwrite real customer, employee, order, payment, or audit data.

## Core rules

### M-001 — Preserve production data

Every migration that can run in staging or production must be designed so that:

- Existing rows remain readable after the migration.
- Primary keys (UUIDs) are never regenerated for live entities.
- Foreign keys are not broken without a data backfill plan.
- Soft-deleted rows (`deleted_at` / `deleted_by`) remain unless an explicit, approved purge policy applies.
- Append-only audit and security event history is not updated or deleted by routine migrations.

### M-002 — Flyway is schema truth

- All production schema changes go through Flyway under `src/main/resources/db/migration/`.
- Do **not** use Hibernate schema generation (`ddl-auto`) as the source of truth for shared environments.
- Do **not** apply ad-hoc DDL in production consoles except under an approved emergency procedure (SKB §11.4), and then capture a follow-up migration that matches reality.

### M-003 — Forward-only shared migrations

- Once a migration has been merged, shared, or applied outside a private branch, **do not edit it**.
- Corrections use a **new** higher version: `V{n+1}__...sql`.
- Never renumber or rewrite history to “fix” production.

### M-004 — Additive-first schema changes

Prefer, in order:

1. **Add** nullable columns, new tables, new indexes.
2. **Backfill** data in a versioned migration (or controlled job documented with the migration).
3. **Tighten** constraints (`NOT NULL`, FKs, checks) only after backfill proves completeness.
4. **Contract** (drop obsolete columns/tables) only after application code no longer reads/writes them and a deprecation window has passed.

### M-005 — No destructive shortcuts

Unless an explicit deprecation/contract step is approved and documented:

- Do **not** `DROP TABLE` or `DROP COLUMN` that may still hold production data needed for recovery or audit.
- Do **not** `TRUNCATE` business tables.
- Do **not** `DELETE FROM` bulk production tables in migrations without a written retention/purge rationale.
- Do **not** change column types in a way that truncates or fails on existing values without a multi-step conversion.

### M-006 — Backups before production migrate

Production deploys that run Flyway must assume:

- Database **backups** exist and restore has been tested (SKB §11.4).
- Migration is applied in a controlled release window with validation (`flyway migrate` + `flyway validate`).
- Rollback plan is defined **before** deploy (prefer forward-fix migration over restore when possible).

### M-007 — Data migrations are first-class

When schema change requires reshaping data (e.g. moving `brand_id` off `legal_entities`, optional `legal_entity_id` on brands):

1. Expand schema to hold both old and new shapes if needed.
2. Copy/transform existing rows in SQL that is idempotent where practical.
3. Verify row counts and critical invariants in review/CI/staging.
4. Only then switch application reads/writes to the new shape.
5. Contract old columns in a later migration after safe deprecation.

#### SKB v3 foundation alignment (V27)

**Create a new Flyway migration to align the existing schema with SKB v3.**

| Field | Value |
|-------|--------|
| **Migration** | `V27__align_schema_with_skb_v3.sql` |
| **Authority** | SKB §1.3, §18.2–§18.4, §34; this policy’s expand–contract rules |
| **Expand** | **Ensure `Brand` can link to a legal entity when needed** — `brands.legal_entity_id` nullable UUID + FK; **Add indexes for `brands.legal_entity_id`** (`ix_brands_legal_entity_id`) |
| **Migrate data** | Backfill `brands.legal_entity_id` from legacy `legal_entities.brand_id` (oldest LE per brand) |
| **Relax** | **Ensure `legal_entities` has no mandatory brand relationship** (`brand_id` DROP NOT NULL); **Make `outlets.legal_entity_id` nullable** |
| **Contract (later)** | Drop obsolete `legal_entities.brand_id` only after app dual-read window ends |
| **Data impact** | No row deletes; no column drops; existing UUIDs preserved |

#### Ensure a brand can exist without legal entity data

| Field | Value |
|-------|--------|
| **Rule** | **Ensure a brand can exist without legal entity data** (SKB §1.3 / §18.3) |
| **Schema** | `brands.legal_entity_id` is **nullable** (V27 expand; never `NOT NULL` by default) |
| **Create** | Brand constructor and create API leave LE null unless explicitly set |
| **Lifecycle** | Activate/deactivate/rename/menu/order commercial paths do not require LE |
| **Clear** | `clearLegalEntity` returns brand to LE-less state |
| **Forbidden** | Service rules that reject brand create when `legalEntityId` is null |

#### Ensure `Brand` can link to a legal entity when needed

| Field | Value |
|-------|--------|
| **Rule** | **Ensure `Brand` can link to a legal entity when needed** (SKB §1.3 / §18.3) |
| **Expand** | V27 adds nullable `brands.legal_entity_id` + `fk_brands_legal_entity` + index |
| **When to link** | Tax, accounting, VAT, ZATCA, payroll, or official documents require LE data |
| **When not to link** | Ordinary brand / menu / outlet / order flows without legal-tax scope |
| **App** | Create/update accept optional `legalEntityId`; domain `assignLegalEntity` / `clearLegalEntity` |
| **Direction** | Preferred ownership is brand → LE (not mandatory LE → brand identity) |

#### Ensure one legal entity can own multiple brands

| Field | Value |
|-------|--------|
| **Rule** | **Ensure one legal entity can own multiple brands** (SKB §1.3 / §18.3) |
| **Cardinality** | Legal entity **1 → 0..N** brands |
| **Schema** | `brands.legal_entity_id` is a **non-unique** nullable FK (index only; no `UNIQUE`) |
| **Forbidden** | Unique constraint or service invariant that forces one brand per legal entity |
| **Query** | `BrandRepository.findAccessibleByLegalEntityId` / search filter by `legalEntityId` return lists |
| **Comment** | V27 documents multi-brand ownership on the column |

#### Add indexes for `brands.legal_entity_id`

| Field | Value |
|-------|--------|
| **Rule** | **Add indexes for `brands.legal_entity_id`** (SKB §34) |
| **SQL** | `CREATE INDEX IF NOT EXISTS ix_brands_legal_entity_id ON brands (legal_entity_id)` |
| **Migration** | V27 |
| **Not unique** | Supports multi-brand ownership; never `UNIQUE (legal_entity_id)` |

#### Add indexes for `outlets.legal_entity_id`

| Field | Value |
|-------|--------|
| **Rule** | **Add indexes for `outlets.legal_entity_id`** (SKB §34) |
| **SQL** | `CREATE INDEX ix_outlets_legal_entity_id ON outlets (legal_entity_id)` (V23); `CREATE INDEX IF NOT EXISTS …` (V27 ensure) |
| **Migration** | V23 + V27 |
| **Not unique** | One legal entity may own many outlets |

#### Ensure `legal_entities` has no mandatory brand relationship

| Field | Value |
|-------|--------|
| **Rule** | **Ensure `legal_entities` has no mandatory brand relationship** (SKB §1.3 / §18.2) |
| **History** | V1 created `legal_entities.brand_id UUID NOT NULL`; V27 relaxes to nullable |
| **SQL** | `ALTER TABLE legal_entities ALTER COLUMN brand_id DROP NOT NULL` |
| **Meaning** | Legal entity is not brand identity; LE may exist with `brand_id = null` |
| **Preferred link** | `brands.legal_entity_id` (optional ownership); legacy `legal_entities.brand_id` dual-read only |
| **App** | `LegalEntity` constructors allow null brand; create API has no `@NotNull` on `brandId` |
| **Contract** | Do not reintroduce `NOT NULL` on `legal_entities.brand_id` |

#### Make `outlets.legal_entity_id` nullable

| Field | Value |
|-------|--------|
| **Rule** | **Make `outlets.legal_entity_id` nullable** (SKB §18.4) |
| **History** | V23 created `outlets.legal_entity_id UUID NOT NULL`; V27 relaxes to nullable |
| **SQL** | `ALTER TABLE outlets ALTER COLUMN legal_entity_id DROP NOT NULL` |
| **App** | JPA `Outlet.legalEntityId` is optional; create/update allow null; `unlinkLegalEntity` supported |
| **Not relaxed** | `outlets.brand_id` remains `NOT NULL` |

#### Add database constraints for nonblank bilingual names

| Field | Value |
|-------|--------|
| **Rule** | **Add database constraints for nonblank bilingual names** (SKB §8.3 / §34) |
| **SQL pattern** | `CHECK (btrim(name_en) <> '')` / `CHECK (btrim(name_ar) <> '')` (or legal_name_*) |
| **Optional AR** | `CHECK (name_ar IS NULL OR btrim(name_ar) <> '')` when AR is not mandatory |
| **Foundation** | V3 — companies, brands, legal_name_en, roles name_en |
| **Org tables** | V21–V23 — departments, cost centers, outlets, kitchens (EN+AR) |
| **Legal AR** | V26 — `ck_legal_entities_legal_name_ar_not_blank` after backfill |
| **Gap-fill** | **V29__add_nonblank_bilingual_name_constraints.sql** — roles/access_scopes AR nonblank-when-present |

#### Add database constraints for valid status values where practical

| Field | Value |
|-------|--------|
| **Rule** | **Add database constraints for valid status values where practical** (SKB §34; ENUM_STORAGE_STRATEGY) |
| **Baseline** | Non-blank status checks already on foundation/org tables (`ck_*_status_not_blank`) |
| **Allowed values** | `CHECK (status IN (...))` aligned to stable Java `*Status` enums |
| **Migration** | **V30__add_valid_status_value_constraints.sql** |
| **Tables** | companies, brands, legal_entities, app_users, roles, legal_entity_certificates, outlets, kitchens, brand_kitchens |
| **Deferred** | departments, cost_centers until domain status enums exist |
| **Change control** | New Flyway migration required when enum constants change |

#### Add database constraints for latitude and longitude ranges

| Field | Value |
|-------|--------|
| **Rule** | **Add database constraints for latitude and longitude ranges** (SKB §18.4 / §22.2 / §34) |
| **Latitude** | `NULL OR BETWEEN -90 AND 90` |
| **Longitude** | `NULL OR BETWEEN -180 AND 180` |
| **Table today** | `outlets.latitude` / `outlets.longitude` (`NUMERIC(9, 6)`, nullable) |
| **First DDL** | V23 inline `ck_outlets_latitude_range` / `ck_outlets_longitude_range` |
| **Explicit repair** | **V31__add_latitude_longitude_range_constraints.sql** — idempotent ensure + operator comments |
| **Future** | Apply same named CHECK pattern when creating `customer_addresses` or other geo tables |

#### Add database constraints for nonnegative money values

| Field | Value |
|-------|--------|
| **Rule** | **Add database constraints for nonnegative money values** (SKB §34.4; MONEY_COLUMN_STANDARDS) |
| **Default** | Money amount columns: `CHECK (<column> >= 0)` / name `ck_<table>_<column>_non_negative` |
| **Storage** | `NUMERIC(19, 4)` |
| **Reusable domain** | `ikal_nonnegative_money` (`VALUE >= 0`); companion `ikal_currency_code` (length 3) |
| **Migration** | **V32__add_nonnegative_money_value_constraints.sql** |
| **Current tables** | No money amount tables yet — domain established before menu/order/payment DDL |
| **Signed exception** | Journal/adjustment amounts may allow negatives without this domain |
| **App** | `MoneyValues.requireNonNegative` mirrors the default DB rule |

#### Add database constraints for nonnegative quantity values

| Field | Value |
|-------|--------|
| **Rule** | **Add database constraints for nonnegative quantity values** (SKB §18.5 / §20.2 / §34) |
| **Default** | Quantity columns: `CHECK (<column> >= 0)` / name `ck_<table>_<column>_non_negative` |
| **Integer domain** | `ikal_nonnegative_int_quantity` (`INTEGER`, `VALUE >= 0`) |
| **Decimal domain** | `ikal_nonnegative_quantity` (`NUMERIC(19, 4)`, `VALUE >= 0`) |
| **Migration** | **V33__add_nonnegative_quantity_value_constraints.sql** |
| **Current** | `kitchens.capacity_level` — V23 + V33 ensure |
| **Future** | Order item quantities, inventory on-hand, pack sizes |
| **Excluded** | `version` (optimistic lock); signed stock movement deltas |

#### Add database constraints for optimistic-lock version values

| Field | Value |
|-------|--------|
| **Rule** | **Add database constraints for optimistic-lock version values** (SKB §34; OPTIMISTIC_LOCKING_STRATEGY) |
| **Column** | `version BIGINT NOT NULL DEFAULT 0` |
| **CHECK** | `version >= 0` / name `ck_<table>_version_non_negative` |
| **Domain** | `ikal_optimistic_lock_version` |
| **Migration** | **V34__add_optimistic_lock_version_constraints.sql** |
| **Covered tables** | foundation org/security tables, departments, cost centers, outlets, kitchens, brand_kitchens, certificates |
| **Excluded** | Append-only audit/security event tables |
| **App** | `BaseEntity` `@Version`; JPA increments on update |

#### Add database soft-delete columns to every soft-deletable entity table

| Field | Value |
|-------|--------|
| **Rule** | **Add database soft-delete columns to every soft-deletable entity table** (SKB §34.5; SOFT_DELETE_STRATEGY) |
| **Columns** | `deleted_at TIMESTAMPTZ`, `deleted_by UUID` |
| **Pair CHECKs** | `ck_<table>_deleted_by_requires_deleted_at`, `ck_<table>_deleted_at_requires_deleted_by` |
| **Migration** | **V35__add_soft_delete_columns_to_entity_tables.sql** |
| **Covered** | All mutable entity tables (org, security, outlet/kitchen, certificates, …) |
| **Excluded** | `audit_events`, `security_events` (append-only; no soft-delete columns) |
| **Idempotent** | `ADD COLUMN IF NOT EXISTS` + constraint existence checks |
| **App** | `BaseEntity.markDeleted` / `restore` / `isDeleted` |

#### Add `created_by`, `updated_by`, `deleted_by`, `created_at`, `updated_at`, `deleted_at`, and `version` consistently

| Field | Value |
|-------|--------|
| **Rule** | **Add `created_by`, `updated_by`, `deleted_by`, `created_at`, `updated_at`, `deleted_at`, and `version` consistently** (SKB §34; BaseEntity) |
| **Full set** | `created_at`, `created_by`, `updated_at`, `updated_by`, `deleted_at`, `deleted_by`, `version` |
| **CHECKs** | updated_after_created; soft-delete pair; version_non_negative |
| **Migration** | **V36__add_base_entity_audit_columns_consistently.sql** |
| **Covered** | Same soft-deletable entity tables as V35 |
| **Excluded** | Append-only `audit_events`, `security_events` |
| **Idempotent** | `ADD COLUMN IF NOT EXISTS` + constraint existence checks |
| **Related** | V34 (version), V35 (soft-delete columns); this item unifies the full set |

#### Add normalized search columns where SKB v3 requires Arabic search

| Field | Value |
|-------|--------|
| **Rule** | **Add normalized search columns where SKB v3 requires Arabic search** (SKB §8.6) |
| **Column** | `normalized_search_text TEXT` (general); `normalized_phone_search_text TEXT` (phone) |
| **Migration** | **V37__add_normalized_search_columns.sql** |
| **Tables now** | `brands` (names); `app_users` (display_name + phone) |
| **Future** | menu_items, content, job_posts, customers, employees, orders, complaints |
| **Backfill** | `ikal_normalize_arabic_search` / `ikal_normalize_phone_search` SQL helpers |
| **App** | `ArabicSearchNormalizer` on Brand / AppUser write paths |
| **Indexes** | **V38__add_indexes_on_normalized_search_columns.sql** |

#### Add indexes on normalized search columns

| Field | Value |
|-------|--------|
| **Rule** | **Add indexes on normalized search columns** (SKB §8.6 / §34.7) |
| **Migration** | **V38__add_indexes_on_normalized_search_columns.sql** |
| **Indexes** | `ix_brands_normalized_search_text`; `ix_app_users_normalized_search_text`; `ix_app_users_normalized_phone_search_text` |
| **Style** | `CREATE INDEX IF NOT EXISTS` + partial `WHERE <column> IS NOT NULL` |
| **Depends on** | V37 columns |
| **Future** | Match naming when adding normalized columns on menu/content/jobs/orders |

#### Add UUID primary keys for all new tables

| Field | Value |
|-------|--------|
| **Rule** | **Add UUID primary keys for all new tables** (SKB §34.2) |
| **DDL** | `id UUID PRIMARY KEY DEFAULT uuid_generate_v4()` |
| **Forbidden** | `BIGSERIAL` / `SERIAL` / integer sequence PKs for entity IDs |
| **Extension** | `uuid-ossp` required for `uuid_generate_v4()` |
| **Migration** | **V39__ensure_uuid_primary_keys_for_all_tables.sql** (policy ensure; existing tables already UUID) |
| **App** | `BaseEntity` `@GeneratedValue(strategy = GenerationType.UUID)` |
| **Tests** | Architecture guards reject sequential PKs in every Flyway SQL file |

#### Ensure all existing foreign keys remain valid after migration

| Field | Value |
|-------|--------|
| **Rule** | **Ensure all existing foreign keys remain valid after migration** (SKB §34; expand–contract) |
| **Applies to** | V27 schema alignment, V28 relationship data migration, and all later Flyway scripts |
| **Must keep** | Pre-existing FKs on foundation, security, audit, org, outlet, kitchen, certificate tables |
| **Allowed** | Add new FKs after valid backfill; drop `NOT NULL` only (FK still valid); null optional FKs |
| **Forbidden in migrations** | `DROP CONSTRAINT` on existing FKs; `DROP TABLE` parents; `TRUNCATE` / bulk `DELETE` of referenced rows; backfill with invented UUIDs not present in parent tables |
| **V27 brand LE** | Backfill `brands.legal_entity_id` only from `legal_entities.id`, then `ADD CONSTRAINT fk_brands_legal_entity` |
| **V28 outlet LE** | Copy only from `brands.legal_entity_id` already constrained by that FK |
| **Relax ≠ break** | `DROP NOT NULL` on `legal_entities.brand_id` / `outlets.legal_entity_id` does not invalidate FKs |

#### Ensure an outlet can exist without legal entity data

| Field | Value |
|-------|--------|
| **Rule** | **Ensure an outlet can exist without legal entity data** (SKB §18.4) |
| **Schema** | `outlets.legal_entity_id` is **nullable** after V27 |
| **Create** | Outlet constructor and create API leave LE null unless explicitly set |
| **Lifecycle** | Activate/deactivate/rename/location updates do not require LE |
| **Clear** | `unlinkLegalEntity` / `clearLegalEntity` return outlet to LE-less state |
| **Required** | `brand_id` remains mandatory |
| **Forbidden** | Service rules that reject outlet create when `legalEntityId` is null |

Do not reintroduce mandatory `legal_entities.brand_id` as brand identity. Prefer `brands.legal_entity_id` for LE ownership.

#### Safe legal entity relationship migration (V27 → V28)

**Migrate existing legal entity relationships safely before removing or relaxing `legal_entities.brand_id`.**

| Field | Value |
|-------|--------|
| **Order (mandatory)** | Expand (`brands.legal_entity_id`) → **backfill data** → only then relax `legal_entities.brand_id` NOT NULL |
| **V27** | Expand + first backfill + relax NOT NULL (dual-read window starts; column retained) |
| **V28** | `V28__migrate_legal_entity_brand_relationships_safely.sql` — idempotent gap-fill |
| **V28 rules** | Only set `brands.legal_entity_id` when NULL; prefer non-deleted LEs; oldest LE wins; never overwrite existing links; leave legacy `legal_entities.brand_id` intact |
| **Outlet convenience** | If outlet has brand + null LE, copy `brands.legal_entity_id` when present |
| **Contract (later)** | `DROP COLUMN legal_entities.brand_id` only after dual-read is unused |
| **Forbidden in V28** | `DROP COLUMN brand_id`, truncates, deletes, overwriting non-null `brands.legal_entity_id` |

Verification (staging/CI): after V28, every active brand that has at least one non-deleted `legal_entities.brand_id` reverse link should have a non-null `brands.legal_entity_id` (or an explicit product decision that the brand remains LE-less).

### M-008 — Seeds must not destroy production facts

- Catalog seeds (permissions, system roles) must use idempotent upserts (`ON CONFLICT`).
- Seed migrations must **not** wipe or replace real brands, customers, orders, wallets, or audit rows.
- Brand portfolio seeds follow SKB: only current brands as data; never hard-code brands in Java; do not seed LasTapas/Papel/Tillit as current brands.
- See [`SEED_DATA_STRATEGY.md`](SEED_DATA_STRATEGY.md).

### M-009 — Idempotent only where safe

Flyway versioned migrations run exactly once in version order. They must not be made universally
idempotent because silently accepting unexpected pre-existing objects can hide schema drift.

- Use `IF NOT EXISTS`, catalog checks, or `CREATE OR REPLACE` only for additive or replace-safe
  operations: extensions, nullable columns, non-unique indexes, constraints after validated
  backfills, and deterministic helper functions.
- Use `ON CONFLICT` only for controlled catalog/seed rows with stable keys and non-destructive
  update semantics.
- Data backfills must have a restrictive `WHERE` predicate and must not overwrite an already
  populated authoritative value. Re-running a safe backfill must produce the same result.
- Do not combine destructive operations with retry guards. `DROP ... IF EXISTS`, `TRUNCATE`, bulk
  `DELETE`, or a catch-all exception handler can conceal drift or destroy production truth.
- Baseline object creation should normally fail on an unexpected existing object. That failure is
  evidence to investigate, not a condition to suppress.
- Never edit an already-shared migration merely to add an idempotency guard. Add a forward repair
  migration after verifying the existing database state.

Historical note: V13 contains a narrowly scoped `DROP COLUMN IF EXISTS` from the pre-policy
foundation alignment. It is retained because shared Flyway history is immutable; new migrations
must not repeat that pattern.

### M-010 — Sequential and descriptive migration names

- Versioned migrations use exactly `V<number>__<description>.sql`.
- Versions start at `V1`, increase by one, and contain no gaps or duplicate numbers.
- Descriptions use lowercase `snake_case`, begin with an action verb, and identify the schema or
  data responsibility being changed (for example, `V40__create_order_tables.sql`).
- Approved action verbs are `create`, `add`, `align`, `enforce`, `ensure`, `finalize`, `migrate`,
  and `seed`. Extend this list only through a reviewed policy and test change.
- Generic descriptions such as `update`, `fix`, `changes`, `migration`, `schema`, or `misc` are not
  descriptive enough.
- Choose the next version from the highest committed migration. Never fill an old gap by renaming
  or inserting a migration into already-shared history.

The version in an example is illustrative only. Always inspect the committed migration directory
and choose the next number at implementation time; concurrent branches must coordinate before
merge so two files never claim the same version.

## Expand–contract pattern (required for breaking changes)

```text
Expand  →  Migrate data  →  Switch app  →  Contract
```

| Phase | Allowed actions | Production data impact |
|-------|-----------------|------------------------|
| **Expand** | Add tables/columns/indexes; keep old columns | No loss |
| **Migrate data** | `UPDATE`/`INSERT…SELECT` backfill; dual-write if needed | Transform only; keep old values until verified |
| **Switch app** | Deploy code that reads/writes new shape | No DDL loss |
| **Contract** | Drop obsolete columns/tables after deprecation | Only after data is copied and app no longer needs old shape |

## Safe change catalog

| Change type | Safe approach |
|-------------|----------------|
| New table | `CREATE TABLE` with UUID PK, audit/soft-delete columns as required by entity rules |
| New nullable column | `ADD COLUMN ... NULL` then backfill then optional `NOT NULL` |
| New required column | Add nullable → backfill → set default if needed → `SET NOT NULL` |
| Rename column | Add new → backfill → switch code → drop old later |
| Change nullability to NOT NULL | Backfill zeros/empties first; fail CI if nulls remain |
| New FK | Backfill invalid refs or set NULL; then add FK |
| Drop column/table | Multi-release deprecation; never same release as last reader |
| Enum / status values | Prefer string storage; expand allowed values before code emits them; migrate old codes before removing them |
| Index | Concurrent-friendly where operationally required; never drop unique indexes protecting live identity without a replacement |

## Forbidden patterns

- Editing an already-applied Flyway checksum/history by hand to force validate.
- `flyway repair` as a substitute for a correct forward migration (repair only with ops approval after understanding drift).
- Relying on `CASCADE` drops that silently delete dependent production rows.
- Regenerating UUIDs for existing business entities.
- Hard-deleting soft-deletable production entities in migrations for “cleanup” without policy.
- Using local `docker/.data` or developer dumps as a reason to write unsafe migrations (local data is disposable; production is not).

## Environment expectations

| Environment | Data sensitivity | Migration rules |
|-------------|------------------|-----------------|
| **local** | Fake data only | Reset allowed; still practice safe SQL |
| **dev** | Fake data; may reset | Forward-only once shared |
| **staging** | Production-like shape; no unmasked production PII | Same safety as production; validate here first |
| **production** | Real operations data | Preserve data; backups; manual deploy approval; no direct DB edits |

## Migration delivery lifecycle

Every schema change follows this delivery path:

1. **Discover** — inspect the latest migration version, deployed schema variants, table size,
   constraints, indexes, query patterns, and code readers/writers.
2. **Design** — classify the change as additive, data backfill, constraint/index, or contract;
   document expand–contract phases, compatibility window, locks, recovery, and verification.
3. **Implement** — add one or more new versioned SQL files. Update JPA/domain/repository code and
   schema documentation in the release phase that can safely use the new shape.
4. **Static review** — review SQL for data loss, unbounded statements, unsafe casts, unexpected
   implicit locks, secret/PII seeds, missing scope columns, and naming/constraint conventions.
5. **Clean PostgreSQL verification** — migrate an empty supported PostgreSQL instance from V1,
   run `flyway validate`, start the application with schema validation, and exercise migration tests.
6. **Upgrade verification** — restore a production-shaped sanitized snapshot at the previous
   release, apply only new migrations, compare row counts/invariants, and run compatibility tests.
7. **Staging rehearsal** — record duration, lock behavior, disk/WAL growth, and post-migration
   checks using production-like volume without unmasked production PII.
8. **Production approval** — confirm backup/point-in-time recovery, restore evidence, monitoring,
   capacity, operator, maintenance/rolling strategy, and a written forward-fix/restore decision tree.
9. **Deploy and observe** — apply Flyway once through the approved release actor, verify checksums
   and application health, monitor errors/locks/replication, and retain evidence.
10. **Contract later** — remove an old shape only after every deployed reader/writer and rollback
    version has stopped depending on it and the retention/recovery window is approved.

Do not use existing `target`, Surefire reports, a developer database, or a previously migrated
container as proof that a clean checkout can build the current schema.

## Application and schema compatibility

Rolling and rollback-capable deployments require at least one compatible release boundary:

- Expand migrations run before code begins writing the new shape.
- During dual-read/dual-write periods, old and new application versions can operate safely against
  the expanded schema.
- A new enum value/check constraint is deployed before code emits that value. Removing/renaming a
  value happens only after data and all readers are migrated.
- A column is not made required until all writers populate it and the backfill is verified.
- Renames use new columns or compatibility views rather than a same-release destructive rename.
- Contract migrations are separate releases and cannot be needed to roll back application code.

The application must use schema validation in shared environments. A successful Flyway migration
does not prove the JPA mappings, repository SQL, public/management DTOs, or older rolling instances
remain compatible; verify each layer explicitly.

## PostgreSQL operational safety

### Transactions and failure behavior

Prefer a transaction for each migration when PostgreSQL supports the statements. If a statement
cannot run in a transaction (for example an approved concurrent index operation), isolate it in a
dedicated migration and document its partial-failure cleanup/retry procedure. Never mix a
non-transactional long operation with unrelated DDL.

On migration failure:

1. stop application rollout and additional migration runners;
2. preserve the error, Flyway history, database logs, and observed schema state;
3. determine whether PostgreSQL rolled back the transaction completely;
4. never edit `flyway_schema_history` or run `repair` reflexively;
5. choose an approved forward repair, cleanup/retry, or restore based on actual state;
6. add a migration that makes repository history match the recovered production state.

### Locking and large tables

- Identify the PostgreSQL lock level and expected duration for every altered live table.
- Set reviewed `lock_timeout`/`statement_timeout` locally in high-risk migrations where appropriate;
  a timeout must fail the release safely rather than leave an assumed change incomplete.
- Avoid a single unbounded update on a large/hot table. Use a controlled idempotent batch job or
  staged backfill with progress/restart evidence when one transaction would create excessive locks,
  WAL, replication lag, vacuum debt, or disk use.
- Add expensive constraints with a staged backfill and, where supported/appropriate,
  `NOT VALID` followed by `VALIDATE CONSTRAINT`; set `NOT NULL` only after proof.
- Consider `CREATE INDEX CONCURRENTLY` for large hot tables, but only in an isolated
  non-transactional migration with invalid-index cleanup instructions.
- Adding a column default or changing a type requires review of the supported PostgreSQL version's
  rewrite behavior; never assume metadata-only execution.

### Capacity and observability

Estimate temporary disk, WAL, replica lag, and index-build space before production. Monitor Flyway
duration, blocked sessions, database CPU/IO, connection saturation, replication, storage, error
rates, and application health during and after migration. Define abort thresholds and the person
authorized to stop the rollout.

## Backfills and invariant verification

A data migration must state:

- source and target columns/tables and authoritative conflict rule;
- exact predicate selecting rows and expected affected count/range;
- null, duplicate, orphan, invalid enum/format, and soft-deleted-row handling;
- deterministic ordering/tie-breaking when several sources could supply one target;
- whether it is safe to rerun and how progress is checkpointed;
- before/after SQL used to prove completeness and preservation;
- how the application behaves while the backfill is incomplete.

Never backfill unknown facts with fabricated UUIDs, empty strings, zero money, or a convenient
brand/legal entity merely to satisfy `NOT NULL`. Use a genuinely correct derivation, leave the
field nullable, quarantine the row for reviewed remediation, or stop the migration.

Row-count checks alone are insufficient. Verify business invariants such as tenant alignment,
foreign-key validity, uniqueness, totals, timestamp ordering, bilingual nonblank fields, lifecycle
state, and hash/reference formats. Checks should fail visibly when expectations are violated.

## Checksums, baselines, and repair

- Committed versioned migration checksums are immutable. `flyway validate` must fail on drift.
- Do not use `flyway clean` in shared/staging/production environments.
- A Flyway baseline is allowed only for a formally adopted pre-Flyway database with an inventoried
  and verified schema. It is not a shortcut around failed historical migrations.
- `flyway repair` changes metadata, not business schema. It requires database-operations approval,
  captured before/after history, root-cause analysis, and proof that every applied object matches
  the repository migration. Prefer a forward migration.
- Out-of-order migrations are disabled by policy. Never insert a missed lower version into a
  database that already passed it; use the next version.
- Repeatable migrations, if introduced later, are limited to safely replaceable derived objects
  such as approved views/functions. Business tables, seeds, and data transformations remain
  versioned. Their checksum-triggered reruns must be explicitly tested.

## Emergency production procedure

An emergency does not erase schema history. Any direct production action requires the approved
incident/change authority, named operator/reviewer, backup/PITR confirmation, exact scoped SQL,
transaction/timeout controls, captured evidence, and continuous monitoring. Never expose secrets
or PII in incident artifacts.

After stabilization:

1. record the incident, reason, actor, time, affected databases, and exact result;
2. add a forward Flyway migration representing or safely reconciling the emergency state;
3. validate clean-install and upgraded databases;
4. confirm all environments and repository history converge;
5. complete root-cause and preventive-action review.

Emergency SQL must never become an undocumented permanent fork of production.

## Verification matrix

| Check | Local/CI | Staging | Production |
| --- | --- | --- | --- |
| Clean V1-to-latest PostgreSQL migrate + validate | Required | Optional rehearsal | Not a production operation |
| Previous-release/sanitized upgrade | Required for material changes | Required | Rehearsed result reviewed |
| JPA/application startup schema validation | Required | Required | Required after migrate |
| Constraint/index/append-only migration tests | Required where affected | Required smoke/inspection | Post-check only |
| Backup and restore proof | Not applicable | Environment policy | Required before high-risk migrate |
| Lock/duration/capacity measurement | Estimate | Required for material changes | Monitor against approved thresholds |
| Business invariant SQL | Required | Required | Required safe post-check |
| Rollback/forward-fix decision tree | Required for high risk | Rehearsed | Approved before execution |

## Review checklist (every migration PR)

- [ ] Migration is a **new** versioned file (not an edit of applied history).
- [ ] Filename uses the next sequential version and a descriptive action-based snake_case name.
- [ ] Production rows remain queryable after migrate.
- [ ] No unexpected `DROP` / `TRUNCATE` / bulk `DELETE`.
- [ ] Backfill exists before `NOT NULL` or new FKs that would reject live rows.
- [ ] UUIDs and audit history preserved.
- [ ] Idempotent only where re-run is safe; unexpected schema drift still fails visibly.
- [ ] Staging migrate + validate plan documented for release.
- [ ] Rollback / forward-fix approach stated for high-risk DDL.
- [ ] Aligns with SKB brand and legal-entity rules when touching those tables.
- [ ] Does not introduce hard-coded brand enums or obsolete six-brand seeds.
- [ ] Clean V1-to-latest PostgreSQL migrate/validate and application schema validation are planned.
- [ ] Previous-release upgrade path and business invariant queries are included where material.
- [ ] Lock level, duration, transaction boundary, timeouts, WAL/disk/replica impact are reviewed.
- [ ] Rolling application compatibility and later contract release are documented.
- [ ] Partial-failure, Flyway-history, forward-fix, and restore handling are explicit.
- [ ] No plaintext secret, payment card data, OTP/token value, or production PII enters SQL/history.
- [ ] Schema catalogue and affected database standards documentation are updated.

## Related documents

- SKB v3: `Server knowledge base V3.txt` (§11 environments, §34 database rules, §36 agents)
- [`SKB_V3_ALIGNMENT.md`](../architecture/SKB_V3_ALIGNMENT.md) — alignment map
- [`ADR-004-flyway.md`](../decisions/ADR-004-flyway.md) — Flyway decision
- [`SEED_DATA_STRATEGY.md`](SEED_DATA_STRATEGY.md) — seed safety
- [`SOFT_DELETE_STRATEGY.md`](SOFT_DELETE_STRATEGY.md) — retention of deleted rows
- [`REPOSITORY_RULES.md`](../architecture/REPOSITORY_RULES.md) — do not commit `target/` or `docker/.data/`

---

*This policy is the single database entry point for production-safe schema evolution. Expand examples here as real contract migrations appear; do not invent parallel migration authorities.*
