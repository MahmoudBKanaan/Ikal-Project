# Module README: `integration`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.integration` (SKB §6.4).

## Purpose

External providers, accounts, outbox/inbox reliable messaging (basic MVP).

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.integration` |
| **Source tree** | `src/main/java/com/ikal/ops/integration/` |
| **MVP status** | Active MVP — package shell reserved (basic) |
| **SKB authority** | SKB §6.4, §28 |

## Owns

IntegrationProvider, IntegrationAccount, OutboxEvent, InboxEvent (when implemented)

## API surface

Admin/integration management when implemented

## Database

To be added via Flyway when domain is implemented

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
integration/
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
