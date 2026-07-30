# Module README: `file`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.file` (SKB §6.4).

## Purpose

Secure file upload, scan workflow, and download for images/CVs/documents.

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.file` |
| **Source tree** | `src/main/java/com/ikal/ops/file/` |
| **MVP status** | Active MVP — implemented foundation |
| **SKB authority** | SKB §6.4, §9.6, §27 |

## Owns

FileAsset, upload tickets, private signed URLs, validation policies, scan state,
purpose-aware access, and FileService

## API surface

Upload request/completion, signed download URL, and deactivation endpoints (SKB §27)

## Database

`file_assets` and `file_upload_tickets`, managed through Flyway

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
file/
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

Domain, service, controller, access-policy, upload validation, signed URL, scan-state,
download audit, and migration tests

## Related documentation

- [File upload security](../../security/FILE_UPLOAD_SECURITY.md)
- [Module documentation index](../README.md)
- [SKB v3 alignment](../architecture/SKB_V3_ALIGNMENT.md)
- [Package structure](../architecture/PACKAGE_STRUCTURE.md)
- Canonical authority: `Server knowledge base V3.txt`

---

*Update this README when module behavior, APIs, or ownership changes.*
