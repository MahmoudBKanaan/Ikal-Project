# Module README: `product`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.product` (SKB §6.4).

## Purpose

Internal product/SKU identity reusable across brands.

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.product` |
| **Source tree** | `src/main/java/com/ikal/ops/product/` |
| **MVP status** | Active MVP — package shell reserved (MVP 2) |
| **SKB authority** | SKB §6.4, §19.1–§19.3, §32.3 |

## Owns

ProductCategory, Product, ProductVariant (when implemented)

## API surface

Management product APIs when implemented

## Database

To be added via Flyway when domain is implemented

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
product/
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

Architecture layout tests until domain lands

## Related documentation

- [Module documentation index](../README.md)
- [SKB v3 alignment](../architecture/SKB_V3_ALIGNMENT.md)
- [Package structure](../architecture/PACKAGE_STRUCTURE.md)
- Canonical authority: `Server knowledge base V3.txt`

---

*Update this README when module behavior, APIs, or ownership changes.*
