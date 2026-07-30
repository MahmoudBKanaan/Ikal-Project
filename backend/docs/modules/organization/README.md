# Module README: `organization`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.organization` (SKB §6.4).

## Purpose

Ikal company and company-level organization concepts only (not brand/LE/outlet/kitchen).

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.organization` |
| **Source tree** | `src/main/java/com/ikal/ops/organization/` |
| **MVP status** | Active MVP — company admin implemented |
| **SKB authority** | SKB §6.3–§6.4, §18.1 |

## Owns

IkalCompany, company/department/cost-center APIs and DTOs

## API surface

GET/PATCH /api/v1/ikal/company; departments and cost-centers endpoints

## Database

ikal_companies; departments; cost_centers

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
organization/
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

organization unit tests; OrganizationModuleFocusTest

## Related documentation

- [Module documentation index](../README.md)
- [SKB v3 alignment](../architecture/SKB_V3_ALIGNMENT.md)
- [Package structure](../architecture/PACKAGE_STRUCTURE.md)
- Canonical authority: `Server knowledge base V3.txt`

---

*Update this README when module behavior, APIs, or ownership changes.*
