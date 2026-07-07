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

## Scope

Optimistic locking applies to mutable business and configuration entities such as companies, brands, legal entities, users, roles, permissions, orders, inventory records, payroll records, and accounting records.

Append-only event tables such as audit events may use event-specific columns and do not require optimistic locking unless they become mutable.
