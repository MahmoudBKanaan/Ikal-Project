# Module README: `brand`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.brand` (SKB §6.4).

## Purpose

Commercial brand identity as data only (never hard-coded). Current portfolio seeded as data later: SH'Hala, SHabab, CheesyPal, Luqma.

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.brand` |
| **Source tree** | `src/main/java/com/ikal/ops/brand/` |
| **MVP status** | Active MVP — domain/services implemented; REST to be completed |
| **SKB authority** | SKB §1.5, §4, §6.4, §18.3 |

## Owns

Brand, BrandType/Status/Positioning, BrandService

## Legal entity link (SKB §18.3)

**Ensure a brand can exist without legal entity data.**  
**Ensure `Brand` can link to a legal entity when needed.**  
**Ensure one legal entity can own multiple brands.**

| Field | Behavior |
|-------|----------|
| Column | `brands.legal_entity_id` (nullable UUID, V27 + FK `fk_brands_legal_entity`) |
| Index | **Add indexes for `brands.legal_entity_id`** — `ix_brands_legal_entity_id` (non-unique) |
| Domain | Constructor leaves LE null; `hasNoLegalEntityData()`; `assignLegalEntity` / `clearLegalEntity` |
| Create API | `legalEntityId` not required — brand may be created with null LE |
| Update API | Non-null `legalEntityId` links; `clearLegalEntity` unlinks; otherwise unchanged |
| Search | Optional `legalEntityId` filter returns **all** brands for that LE (0..N) |
| Repository | `findAccessibleByLegalEntityId` lists multi-brand ownership |
| Response | `BrandResponse.legalEntityId` may be **null** |
| Rule | Brand is commercial identity only; LE data optional unless tax/accounting workflows require it |

## API surface

Planned GET/POST/PATCH /api/v1/brands (SKB §31.4)

## Database

brands (`legal_entity_id` nullable)

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
brand/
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

brand unit tests; BrandModulePlacementTest; BrandNullableLegalEntityIdTest; BrandCanLinkToLegalEntityWhenNeededTest; LegalEntityCanOwnMultipleBrandsTest; BrandCanExistWithoutLegalEntityDataTest; BrandsLegalEntityIdIndexesTest

## Related documentation

- [Module documentation index](../README.md)
- [SKB v3 alignment](../architecture/SKB_V3_ALIGNMENT.md)
- [Package structure](../architecture/PACKAGE_STRUCTURE.md)
- Canonical authority: `Server knowledge base V3.txt`

---

*Update this README when module behavior, APIs, or ownership changes.*
