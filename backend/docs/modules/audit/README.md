# Module README: `audit`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.audit` (SKB §6.4).

## Purpose

Append-oriented audit events and security events for sensitive and suspicious actions.

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.audit` |
| **Source tree** | `src/main/java/com/ikal/ops/audit/` |
| **MVP status** | Active MVP — substantially implemented |
| **SKB authority** | SKB §6.4, §9.8, §17 |

## Owns

AuditEvent, SecurityEvent, AuditService, audit query APIs

## API surface

POST /api/v1/audit/events/search, GET /api/v1/audit/events/{id}, security-events search

## Database

audit_events, security_events

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
audit/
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

audit unit tests; append-only migration tests

## Related documentation

- [Audit logging](../../security/AUDIT_LOGGING.md)
- [Module documentation index](../README.md)
- [SKB v3 alignment](../architecture/SKB_V3_ALIGNMENT.md)
- [Package structure](../architecture/PACKAGE_STRUCTURE.md)
- Canonical authority: `Server knowledge base V3.txt`

---

*Update this README when module behavior, APIs, or ownership changes.*
