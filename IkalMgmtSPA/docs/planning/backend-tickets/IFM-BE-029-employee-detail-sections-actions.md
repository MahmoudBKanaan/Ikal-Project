# IFM-BE-029 — Employee Detail sections, documents and lifecycle actions

## Gap

The base sensitive profile exists and is audited. Employee document metadata has a
service/DTO but no HTTP controller. IFM lacks document list/upload composition,
download/deactivate, HR requests, account status, timeline, safe audit projection,
contact reveal, hire, and termination contracts.

## Required contracts

- Add separately authorized lazy subresources for documents, HR requests, account
  status, lifecycle timeline, and privacy-safe audit references.
- Define employee-document list/registration HTTP operations at exact scope.
- Compose private upload, scan, audited on-demand download, and deactivation.
- Approve masking/reveal rules and an audited reveal operation if raw display is needed.
- Define edit, hire, and termination states, permissions, approvals, reasons,
  access-disable timing, idempotency, conflicts/version, and audit.
- Freeze OpenAPI and add scope, concealed-404, scan, retention, concurrency, audit,
  Arabic, and English tests.

## Activation

P0D-012 and file dependencies are approved; subresources use lazy, non-persistent
sensitive queries; all required disciplines sign off.
