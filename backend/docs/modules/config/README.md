# Module README: `config`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.config` (SKB §6.4).

## Purpose

Application and infrastructure configuration (environment-driven Spring configuration).

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.config` |
| **Source tree** | `src/main/java/com/ikal/ops/config/` |
| **MVP status** | Active MVP — package reserved; shared config also under common.config |
| **SKB authority** | SKB §6.3–§6.4 |

## Owns

Top-level configuration package for non-domain Spring/infrastructure setup

## API surface

None

## Database

None

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
config/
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

Architecture package-layout tests

## Related documentation

- [Module documentation index](../README.md)
- [SKB v3 alignment](../architecture/SKB_V3_ALIGNMENT.md)
- [Package structure](../architecture/PACKAGE_STRUCTURE.md)
- Canonical authority: `Server knowledge base V3.txt`

---

*Update this README when module behavior, APIs, or ownership changes.*
