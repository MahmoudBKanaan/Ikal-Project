# Module README: `order`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.order` (SKB §6.4).

## Purpose

Server-owned order lifecycle, line items, status history, and totals.

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.order` |
| **Source tree** | `src/main/java/com/ikal/ops/order/` |
| **MVP status** | Active MVP — implemented foundation (MVP 3) |
| **SKB authority** | SKB §6.4, §20, §32.4 |

## Owns

Order, OrderItem, OrderItemModifier, authoritative pricing, lifecycle services, and
append-only OrderStatusHistory

## API surface

Customer and management order creation, search, detail, and transition APIs
(SKB §31.6–§31.7)

## Database

Order aggregate, line, modifier snapshot, and status-history tables managed by Flyway

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
order/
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

Domain, pricing, service, repository, controller, access-policy, transition, audit,
snapshot, Arabic, and cross-module integration tests

## Related documentation

- [Order lifecycle](ORDER_LIFECYCLE.md)
- [Module documentation index](../README.md)
- [SKB v3 alignment](../architecture/SKB_V3_ALIGNMENT.md)
- [Package structure](../architecture/PACKAGE_STRUCTURE.md)
- Canonical authority: `Server knowledge base V3.txt`

---

*Update this README when module behavior, APIs, or ownership changes.*
