# Module README: `kitchen`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.kitchen` (SKB §6.4).

## Purpose

Kitchen production units and brand–kitchen routing (shared kitchens allowed).

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.kitchen` |
| **Source tree** | `src/main/java/com/ikal/ops/kitchen/` |
| **MVP status** | Active MVP — domain/services implemented; REST to be completed |
| **SKB authority** | SKB §6.4, §18.5–§18.6 |

## Owns

Kitchen, BrandKitchen, KitchenService

## API surface

Planned GET/POST/PATCH /api/v1/kitchens (SKB §31.4)

## Database

kitchens, brand_kitchens

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
kitchen/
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

kitchen unit/integration tests; KitchenModuleImplementationTest

## Related documentation

- [Module documentation index](../README.md)
- [SKB v3 alignment](../architecture/SKB_V3_ALIGNMENT.md)
- [Package structure](../architecture/PACKAGE_STRUCTURE.md)
- Canonical authority: `Server knowledge base V3.txt`

---

*Update this README when module behavior, APIs, or ownership changes.*
