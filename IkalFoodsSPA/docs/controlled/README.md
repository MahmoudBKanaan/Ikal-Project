# Ikal Foods Public SPA - Controlled Documentation

This directory is the controlled evidence and decision record for the Public SPA.
The canonical implementation baseline is `../../Ikal_Foods_Public_SPA_Knowledge_Base.docx`.

## Control rules

- Do not silently resolve conflicts involving scope, APIs, PII, legal text, public claims, security, publication, file handling, or consent.
- Record such changes as an ADR in `decisions/` before implementation.
- Treat release OpenAPI artifacts and their checksums as authoritative for exact DTOs and operation IDs.
- Keep approvals attributable to an owner and approval date.
- Store evidence by release identifier; never store secrets, PII, signed URLs, private credentials, or production payloads.
- Update `CONTROL_INDEX.md` whenever a controlled record is added, superseded, or withdrawn.
- Preserve superseded records with their status; do not delete historical decisions.

## Tree

```text
docs/controlled/
  CONTROL_INDEX.md
  authority/
  decisions/
  contracts/openapi/
  traceability/
  approvals/
  change-control/
  evidence/
    tests/
    accessibility/
    security/
    performance/
    release/
  templates/
```

