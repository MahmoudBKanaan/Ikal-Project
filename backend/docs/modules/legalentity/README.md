# Module README: `legalentity`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.legalentity` (SKB §6.4).

## Purpose

Legal/tax identity distinct from brands; optional for non-accounting workflows.

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.legalentity` |
| **Source tree** | `src/main/java/com/ikal/ops/legalentity/` |
| **MVP status** | Active MVP — domain/services implemented; REST to be completed |
| **SKB authority** | SKB §1.3, §6.4, §18.2 |

## Owns

LegalEntity, certificates, LegalEntityService

## Brand relationship (SKB §1.3 / §18.2)

**Ensure `legal_entities` has no mandatory brand relationship.**  
**Ensure one legal entity can own multiple brands.**

| Rule | Behavior |
|------|----------|
| Legal entity ≠ brand | Separate commercial vs legal/tax identity |
| No mandatory brand | LE identity does **not** require a brand; `brand_id` may be null |
| Multi-brand ownership | **One LE → 0..N brands** via non-unique `brands.legal_entity_id` |
| `legal_entities.brand_id` | **Optional** legacy reverse link only (V1 NOT NULL → V27 `DROP NOT NULL`) |
| Domain | `@Column(name = "brand_id", nullable = true)`; constructors allow null |
| Preferred ownership | `brands.legal_entity_id` (nullable, **not unique**) |
| Create API | `CreateLegalEntityRequest.brandId` is optional (not `@NotNull`) |

### Safe relationship migration (V27 / V28)

**Migrate existing legal entity relationships safely before removing or relaxing `legal_entities.brand_id`.**

| Step | Migration | Action |
|------|-----------|--------|
| Expand | V27 | Add `brands.legal_entity_id` |
| Migrate data | V27 then **V28** | Backfill `brands.legal_entity_id` from legacy `legal_entities.brand_id` (idempotent; never overwrite) |
| Relax | V27 | **Ensure `legal_entities` has no mandatory brand relationship** (`brand_id` DROP NOT NULL); **Make `outlets.legal_entity_id` nullable** |
| Contract | later | Drop `legal_entities.brand_id` only after app dual-read ends |

V28 (`V28__migrate_legal_entity_brand_relationships_safely.sql`) prefers non-soft-deleted LEs, keeps the oldest LE when multiple reverse links exist, and may copy brand LE onto outlets that still have null `legal_entity_id`.

### Foreign key validity after migration

**Ensure all existing foreign keys remain valid after migration.**

- V27/V28 do not drop existing FKs or parent rows.
- `brands.legal_entity_id` is backfilled only from existing `legal_entities.id`, then constrained by `fk_brands_legal_entity`.
- Outlet LE convenience copy only reuses already-valid brand LE values.

## API surface

Planned GET/POST/PATCH /api/v1/legal-entities (SKB §31.4)

## Database

legal_entities, legal_entity_certificates (`brand_id` on legal_entities is optional)

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
legalentity/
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

legalentity unit tests; LegalEntityModulePlacementTest; LegalEntityBrandIdNotMandatoryTest; LegalEntitiesNoMandatoryBrandRelationshipTest; LegalEntityCanOwnMultipleBrandsTest; LegalEntityRelationshipSafeMigrationTest; ExistingForeignKeysRemainValidAfterMigrationTest

## Related documentation

- [Module documentation index](../README.md)
- [SKB v3 alignment](../architecture/SKB_V3_ALIGNMENT.md)
- [Package structure](../architecture/PACKAGE_STRUCTURE.md)
- Canonical authority: `Server knowledge base V3.txt`

---

*Update this README when module behavior, APIs, or ownership changes.*
