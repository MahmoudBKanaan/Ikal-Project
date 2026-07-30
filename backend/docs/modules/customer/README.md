# Module README: `customer`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.customer` (SKB §6.4).

## Purpose

Customer profiles, addresses, and consents for ordering apps.

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.customer` |
| **Source tree** | `src/main/java/com/ikal/ops/customer/` |
| **MVP status** | Active MVP — package shell reserved (MVP 3) |
| **SKB authority** | SKB §6.4, §22.1–§22.3, §32.4 |

## Owns

Customer, CustomerAddress, CustomerConsent (when implemented)

## API surface

Customer profile/address APIs when implemented (SKB §31.6)

## Database

To be added via Flyway when domain is implemented

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
customer/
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
