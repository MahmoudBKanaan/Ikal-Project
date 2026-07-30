# Module README: `payment`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.payment` (SKB §6.4).

## Purpose

Payment intents, provider verification, webhooks, and refunds (no raw card storage).

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.payment` |
| **Source tree** | `src/main/java/com/ikal/ops/payment/` |
| **MVP status** | Active MVP — implemented integration foundation (MVP 3) |
| **SKB authority** | SKB §6.4, §9.7, §21, §32.4 |

## Owns

Payment, provider abstraction/registry, intents, provider verification, signed webhook
processing, capture/failure services, and refund request/approval

## API surface

Service/API contracts for intents, verification, trusted webhooks, capture/failure, and refunds

## Database

Payment metadata plus integration inbox/outbox support, managed through Flyway

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
payment/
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

Domain, provider abstraction, intent, verification, webhook signature/deduplication,
refund permission/scope, audit, sensitive-data, and integration tests

## Related documentation

- [Payment integration](PAYMENT_INTEGRATION.md)
- [Order lifecycle](../order/ORDER_LIFECYCLE.md)
- [Module documentation index](../README.md)
- [SKB v3 alignment](../architecture/SKB_V3_ALIGNMENT.md)
- [Package structure](../architecture/PACKAGE_STRUCTURE.md)
- Canonical authority: `Server knowledge base V3.txt`

---

*Update this README when module behavior, APIs, or ownership changes.*
