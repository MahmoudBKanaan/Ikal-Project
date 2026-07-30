# Timestamp Standards

## Purpose

Timestamp handling must be consistent across the Ikal Operations Management backend so audit trails, reports, integrations, payroll, accounting, and security investigations are reliable across time zones.

## Java Standard

Use `java.time.Instant` for technical timestamps:

- `createdAt`
- `updatedAt`
- `deletedAt`
- API metadata timestamps
- audit event timestamps
- integration event occurrence timestamps

Do not use `LocalDateTime` for persisted technical timestamps because it has no time-zone or offset context.

Use `LocalDate` only for date-only business concepts such as payroll periods, accounting periods, business dates, and report dates.

## Database Standard

Use PostgreSQL `timestamptz` for technical timestamps:

```sql
created_at timestamptz not null default now()
updated_at timestamptz not null default now()
deleted_at timestamptz
```

Do not use plain `timestamp` for persisted technical timestamps.

## UTC Rule

Persist instants as UTC. Application code should treat timestamps as absolute instants and only localize them for presentation in clients or reports.

The default operating timezone for Ikal operations is `Asia/Riyadh`, but storage remains UTC.

### Timezone constants for Asia/Riyadh (mandatory)

**Add timezone constants for Asia/Riyadh.**

Shared constants live in `com.ikal.ops.common.time.IkalTimeZones` (SKB §18.1):

| Constant / API | Value / role |
|----------------|--------------|
| `ASIA_RIYADH_ID` / `DEFAULT_BUSINESS_ZONE_ID` | `"Asia/Riyadh"` |
| `ZONE_ASIA_RIYADH` / `DEFAULT_BUSINESS_ZONE` | `ZoneId.of("Asia/Riyadh")` |
| `UTC_ID` / `ZONE_UTC` | Technical storage zone |
| `resolve` / `resolveId` | Blank → Asia/Riyadh; else valid IANA |
| `requireValid` / `requireValidId` | Strict IANA validation |
| `riyadhClock` / `todayInRiyadh` / `toRiyadh` | Business-local helpers |

```java
// Company / business default
String tz = IkalTimeZones.ASIA_RIYADH_ID;
ZoneId zone = IkalTimeZones.ZONE_ASIA_RIYADH;

// Blank company timezone → Riyadh
String normalized = IkalTimeZones.normalizeCompanyTimezone(request.timezone());
```

Do not hard-code `"Asia/Riyadh"` in new domain code — use `IkalTimeZones`.

## Audit Column Rules

Entity tables follow `BaseEntity`:

- `created_at` is required and not updatable from the application entity mapping.
- `updated_at` is required and refreshed on update.
- `deleted_at` is nullable and set only for soft delete.

Database constraints should prevent impossible ordering:

```sql
updated_at >= created_at
```

### Add `created_by`, `updated_by`, `deleted_by`, `created_at`, `updated_at`, `deleted_at`, and `version` consistently

**Add `created_by`, `updated_by`, `deleted_by`, `created_at`, `updated_at`, `deleted_at`, and `version` consistently.**

Every soft-deletable entity table must carry the full BaseEntity audit set (not a subset):

| Column | DB type |
|--------|---------|
| `created_at` | `TIMESTAMPTZ NOT NULL DEFAULT now()` |
| `created_by` | `UUID` |
| `updated_at` | `TIMESTAMPTZ NOT NULL DEFAULT now()` |
| `updated_by` | `UUID` |
| `deleted_at` | `TIMESTAMPTZ` |
| `deleted_by` | `UUID` |
| `version` | `BIGINT NOT NULL DEFAULT 0` |

**Migration:** `V36__add_base_entity_audit_columns_consistently.sql`  
**Related:** Soft-delete pair CHECKs (V35), version non-negative (V34), `updated_at >= created_at`.

Append-only event tables keep event-specific timestamps only (`created_at`), not the full mutable audit set.

## API Rule

API metadata timestamps use `Instant` and should serialize as ISO-8601 instants.

Clients may display localized time, but the server remains the source of truth for stored timestamps.
