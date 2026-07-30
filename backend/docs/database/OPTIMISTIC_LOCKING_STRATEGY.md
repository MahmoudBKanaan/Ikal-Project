# Optimistic Locking Strategy

## Purpose

Optimistic locking protects Ikal Operations Management records from silent lost updates when two users, services, integrations, or background jobs modify the same row at nearly the same time.

## Field

All normal JPA entity tables use the `BaseEntity` version field:

```java
@Version
@Column(name = "version", nullable = false)
protected Long version;
```

The database column is:

```sql
version bigint not null default 0
```

## Rules

- New persisted records start at version `0`.
- Each successful JPA update increments the version.
- Stale updates must fail instead of overwriting newer data.
- API clients should treat optimistic locking failures as conflict responses.
- Services must not bypass JPA version checks for normal business updates.

## Database Rule

The database enforces non-negative versions:

```sql
check (version >= 0)
```

### Add database constraints for optimistic-lock version values

**Add database constraints for optimistic-lock version values.**

| Rule | Behavior |
|------|----------|
| **Column** | `version BIGINT NOT NULL DEFAULT 0` |
| **CHECK** | `version >= 0` |
| **Naming** | `ck_<table>_version_non_negative` |
| **Reusable domain** | `ikal_optimistic_lock_version` — `BIGINT` with `VALUE >= 0` (**V34**) |
| **Start value** | `0` for new rows |
| **Increment** | JPA `@Version` on successful update (application-owned) |
| **Not a quantity** | Distinct from business quantity constraints (V33) |
| **Tables today** | companies, brands, legal entities, users, roles, permissions, role/user assignments, access scopes, departments, cost centers, outlets, kitchens, brand_kitchens, legal_entity_certificates |
| **Excluded** | Append-only `audit_events` / `security_events` (no version unless mutable later) |
| **History** | V4 / V9–V12 / V21–V23 / V25 inline CHECKs; **V34** domain + idempotent ensure + comments |
| **SKB** | §34; BaseEntity audit model |

**Migration:** `V34__add_optimistic_lock_version_constraints.sql`

## Scope

Optimistic locking applies to mutable business and configuration entities such as companies, brands, legal entities, users, roles, permissions, orders, inventory records, payroll records, and accounting records.

Append-only event tables such as audit events may use event-specific columns and do not require optimistic locking unless they become mutable.
