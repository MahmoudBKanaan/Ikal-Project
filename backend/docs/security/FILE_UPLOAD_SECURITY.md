# File Upload Security

This document defines the SKB v3 security contract for files accepted, stored, scanned,
linked, and downloaded by the Ikal backend. All modules, including recruitment, HR,
legal entities, content, brands, and menus, must use the File module instead of
creating independent upload or object-storage paths.

## Non-negotiable rules

- Treat every filename, extension, MIME type, byte count, and uploaded byte as untrusted input.
- Enforce size limits, an extension allowlist, MIME validation, magic-byte/file
  signature validation, and malware scanning.
- Reject executable content even when its name or declared MIME type appears safe.
- Store objects in isolated private storage; never expose permanent public object URLs.
- Generate short-lived signed URLs only after authentication, permission, scope,
  ownership/purpose, status, and scan checks.
- Do not make a file available until its malware scan is `CLEAN`.
- Audit downloads of CVs, employee documents, legal-entity certificates, and other
  files classified as sensitive.
- Never log file bytes, document contents, signed URLs, storage credentials, or
  sensitive extracted/OCR text.

## File ownership and purpose

`FileAsset` is the canonical metadata record. Binary content remains in private object
storage. Business modules store a `fileId`; they must not store raw bytes, storage
credentials, or unvalidated external URLs.

Each file has a `FilePurpose`: `MENU_IMAGE`, `BRAND_IMAGE`, `BANNER_IMAGE`, `CV`,
`EMPLOYEE_DOCUMENT`, `LEGAL_ENTITY_CERTIFICATE`, `CONTENT_IMAGE`, or `OTHER`. Purpose is
security-relevant and determines media policy, linking rules, download permission,
scope, auditing, and retention. A client must not relabel an existing file to bypass
these controls.

## Secure upload lifecycle

### 1. Authorize and throttle

Before issuing an upload target, authenticate the caller where required, enforce the
operation permission and exact company/legal-entity/brand scope, validate the purpose,
and apply upload rate limits. Public CV submission uses its dedicated anti-abuse and
CAPTCHA/Turnstile flow; it is not a general anonymous file API.

### 2. Validate metadata

The server sanitizes filenames, preserves safe Arabic and other Unicode display text,
removes path separators and control characters, limits length, and rejects dot/path
tricks. The original filename is display metadata only and must never become the
object key.

The server requires an allowlisted non-executable extension, matching original/display
extensions, an allowlisted MIME type for that extension, a purpose-compatible type,
and a permitted declared size. Extension and client `Content-Type` alone are never
evidence of safe content.

### 3. Issue a constrained upload target

When direct upload is enabled, create a single-use `FileUploadTicket` and an opaque,
server-generated storage key. The signed private `PUT` URL has a short TTL and is bound
to the expected key, MIME type, and size. It targets only the configured private
bucket/prefix. Tickets expire and cannot be completed twice.

Signed URLs are bearer credentials. Never log them, share them with another user,
place them in analytics, or persist them as business data. Direct upload stays disabled
unless the environment explicitly enables it.

### 4. Verify completion and content

Completion is server-side, not a client assertion. Load the company-scoped pending
ticket, verify it is unexpired, inspect private-object metadata, and compare actual
size and content type with the ticket. A mismatch rejects completion.

Metadata verification is not content verification. Before activation, a trusted
server/worker must enforce size against actual bytes, validate magic bytes/file
structure against the declared type, and reject executable signatures and malformed
content. Container formats require format-aware validation where applicable; a ZIP
signature alone is insufficient for high-risk deployments.

### 5. Scan and activate

New assets begin as `status=PENDING`, `scanStatus=PENDING` and are unavailable.

| Scan result | File status | Required behavior |
| --- | --- | --- |
| `CLEAN` | `ACTIVE` | May be linked/downloaded subject to access policy |
| `INFECTED` | `REJECTED` | Deny access and schedule safe removal |
| `FAILED` | `QUARANTINED` | Deny access; retry or review through a trusted workflow |
| `PENDING` | `PENDING` | Deny access while scanning is incomplete |

The scanner callback/worker must be trusted, authenticated, idempotent, and authorized
to transition only pending assets. Never accept scan results from a browser or ordinary
client. A retry must not turn an infected object clean without a new trusted result.

### 6. Link to business data

Before attaching a file ID, the owning service verifies same-company/applicable scope,
`ACTIVE/CLEAN` state, expected purpose, and actor access. Recruitment accepts `CV`, HR
accepts `EMPLOYEE_DOCUMENT`, and legal entities accept `LEGAL_ENTITY_CERTIFICATE`.
Public content must not reference pending, quarantined, rejected, deleted, or
cross-scope assets.

## Download policy

Objects remain private. `GET /api/v1/files/{id}/download-url` performs a tenant-safe
lookup and purpose-aware authorization:

| Purpose | Minimum policy |
| --- | --- |
| General managed file/image | `file.read` at applicable scope |
| CV | Recruitment applicant-PII read policy |
| Employee document | `hr.employee.sensitive.read` at legal-entity or brand scope |
| Legal-entity certificate | `legal_entity.certificate.read` at legal-entity scope |

Only `ACTIVE/CLEAN` assets receive short-lived signed private `GET` URLs. Sensitive
downloads create an audit event with safe identifiers and purpose, never content or
the URL. Unauthorized lookup uses safe not-found/access-denied behavior so another
tenant's file existence is not disclosed.

## Storage and infrastructure

- Block public bucket policies and ACLs at the provider level.
- Separate environments and grant storage/scanner credentials least privilege.
- Supply credentials through secret management; never store them in source, business
  rows, logs, or API responses.
- Encrypt transport and storage and enable provider access logging where appropriate.
- Use opaque keys to prevent traversal and filename collisions.
- Keep proxy/body limits at least as strict as application limits.

Relevant settings include `OBJECT_STORAGE_ENABLED`,
`OBJECT_STORAGE_DIRECT_UPLOAD_ENABLED`, bucket/endpoint/region,
`OBJECT_STORAGE_SIGNED_UPLOAD_TTL`, `OBJECT_STORAGE_SIGNED_DOWNLOAD_TTL`,
`MAX_UPLOAD_FILE_SIZE`, and `MAX_REQUEST_BODY_SIZE`.

## Errors, logging, and audit

Return stable localized errors for size, type, extension, signature, scan, filename,
storage, and access failures. Do not expose object keys, provider responses, bucket
names, signed URL parameters, scanner internals, stack traces, or file content. Metrics
must avoid high-cardinality filenames and PII. Repeated abuse and malware detections
should create security events.

Audit sensitive downloads/deactivation and privileged file actions. Follow
[Audit Logging](AUDIT_LOGGING.md) for safe event contents.

## Deactivation and retention

Normal deletion is service-controlled soft deactivation. Deleted assets cannot receive
signed URLs or new business links. Physical deletion, quarantine cleanup, legal holds,
CV/application retention, and HR/legal retention require purpose-specific policies and
approved background jobs. Cleanup must be tenant-safe, auditable, idempotent, and must
not remove active referenced files accidentally.

## Verification checklist

Tests should prove:

1. permission, scope, purpose, rate-limit, and public anti-abuse rules;
2. filename/path sanitization, including safe Arabic filenames;
3. extension, MIME, magic-byte, executable-signature, and actual-size validation;
4. opaque keys, private storage, short TTLs, and constrained signed uploads;
5. expired, reused, cross-company, and metadata-mismatched tickets are rejected;
6. only trusted scan results can perform valid lifecycle transitions;
7. download/linking is impossible before `ACTIVE/CLEAN`;
8. CV, employee-document, and certificate access remains isolated by permission/scope;
9. sensitive download/deactivation events are audited without payload data;
10. signed URLs, secrets, PII, and content never enter logs or errors;
11. deleted, rejected, infected, and quarantined assets remain inaccessible;
12. migrations and storage configuration enforce the documented invariants.

