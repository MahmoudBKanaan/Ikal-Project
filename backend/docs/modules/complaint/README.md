# Module README: `complaint`

## Active MVP module

This file is the **module README** for the active MVP package `com.ikal.ops.complaint` (SKB §6.4).

## Purpose

Customer complaints, assignment, reply, and closure workflows.

## Package

| Field | Value |
|-------|--------|
| **Java package** | `com.ikal.ops.complaint` |
| **Source tree** | `src/main/java/com/ikal/ops/complaint/` |
| **MVP status** | Active MVP — implemented customer and management workflows |
| **SKB authority** | SKB §6.4, §22.6, §32.4–§32.5 |

## Owns

Complaint creation, customer ownership, assignment, replies, lifecycle actions, and
private scanned complaint attachments.

## API surface

- Customer complaint creation/list APIs under `/api/v1/customer/complaints`.
- Customer attachment upload-request, completion, and complaint-link operations.
- Scoped IFM search/detail/lifecycle APIs under `/api/v1/complaints`.
- Scoped, audited attachment download grants under
  `/api/v1/complaints/{complaintId}/attachments/{attachmentId}/download-url`.

## Database

Flyway migrations own `complaints`, `complaint_replies`, and
`complaint_attachments`. Attachment files remain private File-module assets and are
linked only after the upload, metadata validation, and malware scan complete.

## Access policy

Follow SKB §9: deny by default, permission + scope checks in services, never trust the client for authorization.

## Audit

Sensitive writes/reads in this module must create audit events (and security events when access is denied or suspicious) per SKB §9.8 and §17.

## Standard layout

```text
complaint/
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

Domain, service, controller, repository, access, attachment, and IFM contract tests.

## Related documentation

- [Module documentation index](../README.md)
- [SKB v3 alignment](../architecture/SKB_V3_ALIGNMENT.md)
- [Package structure](../architecture/PACKAGE_STRUCTURE.md)
- Canonical authority: `Server knowledge base V3.txt`

---

*Update this README when module behavior, APIs, or ownership changes.*
