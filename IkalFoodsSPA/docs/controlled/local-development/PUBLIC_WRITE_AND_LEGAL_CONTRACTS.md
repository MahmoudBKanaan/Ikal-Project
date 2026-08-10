# Public Write and Legal Contract Audit

- Record ID: PUBLIC-WRITE-001
- Status: Inspected / Dev blockers recorded
- Actions: C-012 through C-014
- Inspection date: 2026-08-01
- Authority for exact shapes: Current backend code; generated public OpenAPI remains unavailable

## C-012 - Legal-document type values

`GET /api/v1/public/legal-documents/{type}` parses case-insensitively after replacing hyphens with underscores. The actual enum values relevant to the Public SPA are:

| Purpose | Actual backend type | Current dev record |
|---|---|---|
| Privacy Policy | `PRIVACY_POLICY` | Published `dev-1.0` exists |
| Terms and Conditions | `TERMS_AND_CONDITIONS` | Draft exists; no published Terms currently available |
| Cookie Policy | `COOKIE_POLICY` | No dev record observed |
| Applicant notice | `APPLICANT_PRIVACY_NOTICE` | No dev record observed |
| Contact notice | No `CONTACT_PRIVACY_NOTICE` type exists | Contract gap |

Other enum values are `CUSTOMER_PRIVACY_NOTICE`, `EMPLOYEE_PRIVACY_NOTICE`, `REFUND_POLICY`, and `DELIVERY_POLICY`. `CUSTOMER_PRIVACY_NOTICE` must not be silently repurposed as a Contact notice without an approved backend/legal decision.

## C-013 - Contact request schema

Endpoint: `POST /api/v1/public/contact-messages`; success status: HTTP 201.

| JSON field | Required | Validation / behavior |
|---|---|---|
| `senderName` | Yes | Nonblank, maximum 255; write-only/PII |
| `senderPhone` | No | Maximum 50; write-only/PII |
| `senderEmail` | No | Valid email, maximum 255; write-only/PII |
| `subject` | No | Free text, maximum 255 |
| `messageBody` | Yes | Nonblank, maximum 5000; write-only/PII |
| `sourcePage` | No | Maximum 500 |
| `sourceApp` | No | Maximum 100 |
| `captchaToken` | No at DTO level | Maximum 4096, write-only; used when CAPTCHA verifier requires it |
| `website` | No | Maximum 255, write-only honeypot; any nonblank value is rejected |

The backend resolves the active company from configured `ikal.public.company-code` (default `IKAL`) and owns tenant, status, and timestamps.

Success data is `{ id, status, submittedAt }`; a new submission starts with `status=NEW`. Sender PII and message content are excluded. Other internal lifecycle values are `IN_REVIEW`, `RESOLVED`, and `SPAM`.

### Topic values

There is no `topic` field, topic enum, or allowlist. The only related field is optional free-text `subject`. Therefore UI topic options from the design/KB cannot be sent as authoritative backend codes. A controlled decision must either:

1. Map approved UI labels to bounded subject text, explicitly treating them as presentation choices; or
2. Add an authoritative backend topic enum/field and regenerate the contract.

## C-014 - CV and Job Application sequence

### 1. Request an upload grant

`POST /api/v1/public/job-applications/cv/upload-request` (HTTP 201)

Request:

```json
{
  "jobPostId": "uuid",
  "originalFilename": "resume.pdf",
  "contentType": "application/pdf",
  "sizeBytes": 12345,
  "captchaToken": null
}
```

Rules:

- Job must be `PUBLISHED`.
- Supported filename/content combinations: PDF, DOC, or DOCX.
- MIME types: `application/pdf`, `application/msword`, or `application/vnd.openxmlformats-officedocument.wordprocessingml.document`.
- Declared size must be positive and at most the configured multipart maximum (default 10 MB).
- Public-form and applicant-CV rate limits are consumed.

Grant data:

```json
{
  "uploadRequestId": "uuid",
  "completionToken": "one-time plaintext token",
  "safeDisplayFilename": "resume.pdf",
  "upload": {
    "uploadUrl": "short-lived private PUT URL",
    "expiresAt": "ISO-8601 instant",
    "requiredHeaders": {
      "Content-Type": "application/pdf",
      "Content-Length": "12345"
    }
  }
}
```

The plaintext completion token is returned once; only its hash is persisted.

### 2. Direct upload

The client sends a PUT directly to `upload.uploadUrl` with every `requiredHeaders` value and the exact declared bytes. This is not a backend multipart upload.

### 3. Complete the upload

`POST /api/v1/public/job-applications/cv/upload-request/{uploadRequestId}/complete`

```json
{ "completionToken": "the one-time token from step 1" }
```

The backend verifies token hash, expiry, private object metadata, exact size, and content type, then creates a file asset. Receipt data is:

```json
{
  "fileId": "uuid",
  "scanStatus": "PENDING",
  "status": "PENDING"
}
```

### 4. Scan state

Actual scan values: `PENDING`, `CLEAN`, `INFECTED`, `FAILED`.

Actual file values: `PENDING`, `ACTIVE`, `QUARANTINED`, `REJECTED`, `DELETED`.

A usable CV must become `scanStatus=CLEAN` and `status=ACTIVE`. The deterministic dev adapter makes ordinary fake filenames clean and supports controlled pending, rejected, and failure markers. There is still no anonymous public scan-status polling operation.

### 5. Submit the application

`POST /api/v1/public/job-applications` (HTTP 200 in the current controller)

| JSON field | Required | Validation |
|---|---|---|
| `jobPostId` | Yes | UUID; referenced job must be published |
| `applicantName` | Yes | Nonblank, maximum 255; write-only |
| `applicantEmail` | Yes | Nonblank valid email, maximum 255; write-only |
| `applicantPhone` | Yes | Nonblank, maximum 50; write-only |
| `cvFileId` | No at DTO/service level | When supplied, must be an accessible CV that passed scan |
| `coverLetter` | No | Maximum 5000; write-only |
| `captchaToken` | No at DTO level | Maximum 4096; used when CAPTCHA is enabled |

Success data is `{ id, jobPostId, status, submittedAt }` with no applicant PII. A new application starts with `status=SUBMITTED`; later backend-owned values are `UNDER_REVIEW`, `SHORTLISTED`, `INTERVIEW`, `ACCEPTED`, `REJECTED`, and `WITHDRAWN`.

### Dev availability conclusion

The endpoint sequence, local MinIO signer/metadata path, and deterministic scan adapter now exist, with direct upload explicitly enabled by the controlled dev environment. Ordinary fake CVs can complete immediately as CLEAN; non-clean simulations are returned by completion but cannot be polled through a separate anonymous operation. Application submission without `cvFileId` remains an invalid acceptance shortcut despite current DTO optionality.
