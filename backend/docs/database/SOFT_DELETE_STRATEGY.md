# Soft Delete Strategy

## Purpose

Soft delete keeps business records available for audit, reporting, legal traceability, and future restore workflows. Ikal Operations Management must not physically remove normal business records during standard application flows.

## Columns

Entity tables use the soft-delete columns defined by `BaseEntity`:

```sql
deleted_at timestamptz
deleted_by uuid
```

`deleted_at` records when the row was marked deleted. `deleted_by` records the user or system actor that performed the delete action.

### Add database soft-delete columns to every soft-deletable entity table

**Add database soft-delete columns to every soft-deletable entity table.**

| Rule | Behavior |
|------|----------|
| **Required columns** | `deleted_at TIMESTAMPTZ`, `deleted_by UUID` on every soft-deletable entity table |
| **Pair consistency** | Both null (active) or both non-null (deleted) — see Consistency Rule |
| **Naming** | `ck_<table>_deleted_by_requires_deleted_at`, `ck_<table>_deleted_at_requires_deleted_by` |
| **App** | `BaseEntity.markDeleted` / `restore` / `isDeleted` |
| **Soft-deletable today** | companies, brands, legal entities, users, roles, permissions, role/user assignments, access scopes, departments, cost centers, outlets, kitchens, brand_kitchens, legal_entity_certificates |
| **Not soft-deletable** | Append-only `audit_events`, `security_events` (no `deleted_at` / `deleted_by`) |
| **History** | V4/V5 foundation; V9–V12 / V21–V23 / V25 table-inline; **V35** idempotent ensure + comments |
| **SKB** | §34.5 soft delete |

**Migration:** `V35__add_soft_delete_columns_to_entity_tables.sql`

Future mutable entity tables must include soft-delete columns at create time (or in the same feature migration). Do not invent soft-delete on append-only event tables.

## Consistency Rule

The columns must be set together:

```sql
deleted_at is null and deleted_by is null
```

or:

```sql
deleted_at is not null and deleted_by is not null
```

Rows with only one of the two values are invalid.

## Application Rule

Domain entities expose soft-delete behavior through:

- `markDeleted(UUID userId)`
- `restore(UUID userId)`
- `isDeleted()`

Services must use these methods instead of direct field updates.

## Query Rule

Normal business reads must exclude soft-deleted rows unless the use case explicitly needs deleted history.

Repository methods should include:

```sql
deleted_at is null
```

for active business records.

## Restore Rule

Restore clears both soft-delete columns and updates the normal audit fields:

- `deleted_at = null`
- `deleted_by = null`
- `updated_at = now`
- `updated_by = restoring user`

## Physical Delete Rule

Physical deletion is reserved for approved maintenance, test cleanup, or legally approved data purge workflows. It is not the default behavior for business features.
