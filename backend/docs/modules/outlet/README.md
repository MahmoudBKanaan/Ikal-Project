# Module README: `outlet`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.outlet` (SKB §6.4).

## Purpose

Physical branch / operating locations for brands.

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.outlet` |
| **Source tree** | `src/main/java/com/ikal/ops/outlet/` |
| **MVP status** | Active MVP — domain/services implemented; REST to be completed |
| **SKB authority** | SKB §6.4, §18.4 |

## Owns

Outlet, OutletType, OutletStatus, OutletService

## Legal entity link (SKB §18.4)

**Ensure an outlet can exist without legal entity data.**  
**Make `outlets.legal_entity_id` nullable.**

| Field | Behavior |
|-------|----------|
| Column | `outlets.legal_entity_id` — **nullable** after V27 (`ALTER COLUMN … DROP NOT NULL`; V23 had NOT NULL) |
| Index | **Add indexes for `outlets.legal_entity_id`** — `ix_outlets_legal_entity_id` (V23 + V27 ensure) |
| Domain | Constructor leaves LE null; `hasNoLegalEntityData()`; `linkLegalEntity` / `unlinkLegalEntity` |
| Create API | `legalEntityId` not required — outlet may be created with null LE; `brandId` required |
| Update API | `clearLegalEntity` unlinks; non-null `legalEntityId` links |
| Response | `OutletResponse.legalEntityId` may be **null** |
| Rule | Outlet operates without LE for ordinary location/ops flows; brand remains required |

## API surface

Planned GET/POST/PATCH /api/v1/outlets (SKB §31.4)

## Database

outlets (`legal_entity_id` nullable + `ix_outlets_legal_entity_id`; `brand_id` required)

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
outlet/
  domain/
  repository/
  service/
  api/
  dto/
  mapper/
  event/
```

Optional when needed: `policy/`, `validation/`, `command/`, `query/`, `integration/` (SKB §6.5).

## Tests

outlet unit/integration tests; OutletModuleImplementationTest; OutletNullableLegalEntityIdTest; MakeOutletsLegalEntityIdNullableTest; OutletCanExistWithoutLegalEntityDataTest; OutletsLegalEntityIdIndexesTest

## Related documentation

- [Module documentation index](../README.md)
- [SKB v3 alignment](../architecture/SKB_V3_ALIGNMENT.md)
- [Package structure](../architecture/PACKAGE_STRUCTURE.md)
- Canonical authority: `Server knowledge base V3.txt`

---

*Update this README when module behavior, APIs, or ownership changes.*
