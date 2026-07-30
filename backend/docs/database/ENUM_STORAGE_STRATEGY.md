# Enum Storage Strategy

## Purpose

Enums represent stable business states and classifications across security, organization, orders, kitchen, inventory, accounting, payroll, CRM, marketing, integrations, files, notifications, and analytics.

Enum storage must remain readable, migration-friendly, and safe when enum declarations are reordered in Java.

## Java Standard

JPA enum fields must use string storage:

```java
@Enumerated(EnumType.STRING)
@Column(name = "status", nullable = false, length = 50)
private OrderStatus status;
```

Never use ordinal enum storage:

```java
@Enumerated(EnumType.ORDINAL)
```

Do not rely on the implicit JPA default for enums. Always declare `EnumType.STRING`.

## Database Standard

Enum-like values are stored in text columns:

```sql
status varchar(50) not null
order_type varchar(50) not null
scope_type varchar(50) not null
```

Use `varchar(50)` by default for status, type, category, severity, method, and provider-code style enum values unless a documented integration requirement needs a longer value.

## Naming Standard

Use clear column names:

- `status`
- `<domain>_status`
- `<domain>_type`
- `<domain>_method`
- `<domain>_severity`
- `provider_code`
- `scope_type`

Enum constants use uppercase snake case:

```java
RECEIVED
IN_PROGRESS
LEGAL_ENTITY
SYSTEM_ADMIN
```

## Constraint Standard

Use simple check constraints for non-empty enum storage:

```sql
check (btrim(status) <> '')
```

### Add database constraints for valid status values where practical

**Add database constraints for valid status values where practical.**

Allowed-value constraints are added when a status column is backed by a **stable** Java enum:

```sql
check (status in ('ACTIVE', 'INACTIVE'))
```

| Rule | Behavior |
|------|----------|
| **When** | Domain `*Status` enum exists and is not expected to churn frequently |
| **Naming** | `ck_<table>_status_valid` |
| **Migration** | `V30__add_valid_status_value_constraints.sql` |
| **Practical set** | companies, brands, legal entities, users, roles, certificates, outlets, kitchens, brand_kitchens |
| **Not yet** | departments / cost_centers (string status without domain enum) |
| **Must update** | Allowed-value constraints **must** be updated by Flyway whenever enum values change |

Services still own complex state transitions; database CHECKs only reject values outside the known set.

## API Standard

APIs expose enum values as strings, not numeric ordinals.

Clients must not infer business rules from enum order. Services own state transitions.

## Compatibility Rule

Changing enum names is a database and API compatibility change. It requires:

- Flyway data migration when stored values change
- API compatibility review
- frontend compatibility review
- tests for old and new state behavior
