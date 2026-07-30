# API Standards

General project naming rules are defined in [Naming Conventions](../architecture/NAMING_CONVENTIONS.md).
The cross-cutting bilingual implementation contract is defined in
[Arabic Support](../i18n/ARABIC_SUPPORT.md).

## Base Path

All public backend APIs use:

```text
/api/v1
```

## Protocol

- REST
- JSON
- HTTPS in hosted environments
- JWT bearer authentication for protected endpoints

## REST Contract Summary

These rules apply to every `/api/v1` endpoint unless a stricter module contract is
documented. Module code may narrow this standard but must not weaken its security,
scope, validation, localization, or response-safety requirements.

### Media types and encoding

- JSON request and response bodies use `application/json` and UTF-8.
- File upload endpoints use `multipart/form-data` only through the File module.
- The complete validation, scanning, private-storage, download, and audit contract is
  defined in [File Upload Security](../security/FILE_UPLOAD_SECURITY.md).
- File downloads use an approved concrete media type and safe `Content-Disposition`;
  filenames must support Arabic safely and must not allow header injection.
- Unsupported request media types return `415 Unsupported Media Type` in the standard
  error envelope where an HTTP body is permitted.
- Clients send `Accept-Language` for localization. Arabic and English text is Unicode;
  clients must not send escaped legacy encodings as business text.

### HTTP method semantics

| Method | Use |
| --- | --- |
| `GET` | Safe read/search operation. It must not change business state. |
| `POST` | Create a resource, submit a command, or perform an explicit state transition. |
| `PATCH` | Partial update using a documented request DTO; omitted and explicit-null fields must have unambiguous semantics. |
| `PUT` | Full replacement only when the endpoint explicitly defines replacement semantics. |
| `DELETE` | Rare. Prefer explicit deactivate/cancel/archive commands when history or auditability matters. |

Do not encode business commands in query parameters on `GET`. State-transition routes
use explicit action names such as `/orders/{id}/accept` or
`/hr/requests/{id}/approve`, and the service validates the current state.

### HTTP status codes

| Status | Standard use |
| --- | --- |
| `200 OK` | Successful read, update, action, or search with an `ApiResponse`. |
| `201 Created` | Resource created; include a safe `Location` header when a stable resource URL exists. |
| `202 Accepted` | Durable asynchronous command accepted, normally with an outbox/job reference. It does not claim completion. |
| `204 No Content` | Only for an explicitly bodyless contract; do not return an empty `ApiResponse`. |
| `400 Bad Request` | Malformed JSON, invalid syntax, unsupported query value, or request-level validation failure. |
| `401 Unauthorized` | Missing, invalid, expired, or otherwise untrusted authentication. |
| `403 Forbidden` | Authenticated principal lacks a required permission or non-enumerable global policy. |
| `404 Not Found` | Publicly safe absence, or scoped `not found or access denied` response that prevents enumeration. |
| `409 Conflict` | Unique-key conflict, duplicate resource, stale state, or optimistic-lock conflict. |
| `422 Unprocessable Entity` | Well-formed request violates a business or state-transition rule. |
| `429 Too Many Requests` | Rate or abuse limit exceeded; include a safe `Retry-After` when known. |
| `502 Bad Gateway` | Trusted integration/provider operation failed safely. |
| `503 Service Unavailable` | Required dependency is temporarily unavailable and the operation cannot proceed safely. |
| `500 Internal Server Error` | Unexpected safe failure; never expose internals. |

Authentication failures are not converted to `404`. For scoped resource reads, do not
distinguish “exists but outside your scope” from “does not exist” unless an approved
administrative contract explicitly requires that distinction.

### Standard request and response headers

| Header | Direction | Rule |
| --- | --- | --- |
| `Authorization: Bearer …` | Request | Required for protected endpoints. Never log or echo it. |
| `Accept-Language` | Request | Resolve supported Arabic/English locale with documented fallback. |
| `Content-Type` | Both | Must match the documented representation. |
| `X-Request-Id` | Both | Accept a valid incoming identifier or generate one; echo it and include it in `meta`. |
| `X-Correlation-Id` | Both | Propagate across trusted calls or generate from the request ID. |
| `Idempotency-Key` | Request | Use only on endpoints that document idempotency-key support; validate length/format and scope it to the caller/operation. |
| `Retry-After` | Response | Optional for `429`/`503` when a safe retry time is known. |

Forwarded client-IP headers are untrusted by default. They may influence rate limiting
or audit context only behind an ingress that overwrites them and when trusted-forwarded
header handling is explicitly enabled.

### Resource paths and identifiers

- Use lowercase plural resource nouns and kebab-case multiword path segments.
- Keep the version in the path: `/api/v1/...`.
- Public lookups should prefer stable public codes/slugs where internal UUID exposure
  is unnecessary. Internal UUIDs remain acceptable for authenticated scoped resources.
- Never place emails, phone numbers, applicant data, tokens, credential references, or
  other sensitive values in URL paths or query strings.
- Nested paths express real ownership or commands, not arbitrary database relationships.

### Query, pagination, filtering, and sorting

- Collection endpoints use the shared `PaginationRequest` and `PageResponse<T>` model.
- Page sizes are bounded by the configured maximum; negative/oversized values fail
  validation rather than causing unbounded reads.
- Filters are explicit allowlisted fields with typed parsing. Never translate arbitrary
  client field names into SQL/JPA expressions.
- Sorting uses an endpoint-specific allowlist and deterministic tie-breaker (normally
  `id`) to prevent unstable pages.
- Search terms are length-bounded and normalized separately from display values.
  Arabic normalization is for matching only; never return normalized search text as
  the user’s original display value.
- Empty searches return a bounded page, not every row without pagination.

### Request DTO and update semantics

- Controllers accept request DTOs and return response DTOs; JPA entities never cross
  the API boundary.
- Unknown JSON fields fail deserialization so client/server contract drift is visible.
- `PATCH` DTOs must document whether `null` clears an optional value or is rejected.
- Server-owned fields are never accepted from clients: identifiers, audit timestamps,
  permissions, scope, calculated prices/totals, payment state, order state, reviewer
  identity, and integration processing state.
- Free text is preserved as entered after safety validation and intentional whitespace
  handling. Search normalization is stored/derived separately.

### Dates, time, money, and enums

- API instants use ISO-8601 UTC (for example `2026-01-01T00:00:00Z`).
- Date-only business values use ISO `YYYY-MM-DD` and must not be shifted by timezone
  conversion.
- Saudi business presentation uses `Asia/Riyadh`; persisted technical timestamps remain
  UTC instants.
- Money uses exact decimal values, an explicit ISO 4217 currency, and server-side
  calculation. SAR is the MVP-first currency where the module requires it.
- Enums use documented stable uppercase string values. Never expose JPA ordinal values.
- Adding an enum value is a compatibility change requiring consumer and workflow review.

### Idempotency, duplicates, and concurrency

- External events are deduplicated by trusted provider/account/event identity through
  the inbox boundary.
- External orders are deduplicated by integration account and external order identity;
  raw payload equality alone is not an identity strategy.
- A repeated idempotent request returns the original safe result or a deterministic
  duplicate outcome and must not repeat payment, order, audit, notification, or outbox
  side effects.
- Database uniqueness constraints are the final race-safe duplicate guard; service-only
  “check then insert” logic is insufficient.
- Mutable aggregates use optimistic locking where concurrent updates matter. A stale
  transition returns a safe conflict and never silently overwrites newer state.

### Transactions, audit, notifications, and outbox

- Controllers are HTTP adapters. Services own transactions, authorization/scope checks,
  business validation, state changes, audit creation, and domain event publication.
- Sensitive reads and writes create audit events in the same trusted service boundary.
- Notifications are triggered from domain/application events, not directly from
  controller logic.
- Asynchronous integration work creates an outbox event in the same transaction as the
  business state change. `202 Accepted` is used only after durable acceptance.
- Audit, inbox, outbox, and status-history records that are defined as append-only must
  never be exposed through generic update/delete APIs.

### Public API safety

The endpoint catalogue and public-client contract are documented in the
[Public API Guide](PUBLIC_API.md).

Public endpoints are intentionally anonymous, not accidentally unauthenticated. They:

- expose only active/published brands, menus, content, legal documents, and jobs;
- never expose customer, applicant, employee, credential, integration, audit, or raw
  payload data;
- prefer public codes/slugs over internal identifiers where possible;
- apply rate limits and CAPTCHA/Turnstile hooks to abuse-prone submissions;
- sanitize trusted CMS rich text and reject dangerous markup in plain-text fields;
- return localized public DTOs, never management DTOs or entities.

Public write endpoints must avoid account/resource enumeration and must not reveal
whether a phone number, email, applicant, customer, or employee already exists.

### Files and sensitive downloads

- Upload bytes and downloads flow through the File module; business modules store only
  file IDs and permitted metadata.
- Validate filename, extension, detected content type, size, ownership, purpose, and
  malware-scanning state where configured. A filename extension alone is insufficient.
- CVs, employee documents, legal certificates, customer attachments, and restricted
  payload exports require explicit permission/scope checks and sensitive-read/download
  auditing.
- Signed URLs are short-lived, purpose-bound, and generated only after authorization.
- API/OpenAPI schemas must never model raw card numbers, CVV, passwords, OTP hashes,
  third-party secrets, or private storage credentials.

### Webhooks and integration endpoints

Payment-specific provider, signature, verification, deduplication, and refund rules are
defined in [Payment Integration](../modules/payment/PAYMENT_INTEGRATION.md).

- Verify provider signature/authenticity against the exact raw body before trusting or
  parsing business state.
- Enforce replay protection, event timestamp policy where provided, inbox deduplication,
  payload-size limits, and provider/account binding.
- Payment status becomes trusted only through provider verification or a verified
  webhook. Client-supplied “paid” state is ignored/rejected.
- Return only provider-required acknowledgement details; do not leak internal failures,
  stack traces, secret references, or order/customer data.
- Persist raw external payloads only in the restricted integration boundary with its
  dedicated read permission and retention policy.

### OpenAPI requirements

The IFM endpoint catalogue and authenticated management-client contract are documented
in the [Management API Guide](MANAGEMENT_API.md).

- Every controller operation documents purpose, audience, request DTO, response DTO,
  status codes, authentication, permission/scope expectations, and validation errors.
- Public, internal, and IFM management groups remain separated as configured by
  Springdoc. Public documentation has no global bearer requirement; internal and
  management contracts do.
- Sensitive persistence fields and credential examples are excluded from generated
  schemas.
- OpenAPI generation is tested from registered MVC operations. Contract changes require
  frontend/client compatibility review.
- Production OpenAPI and Swagger UI remain disabled unless explicitly approved and
  securely exposed.

### Endpoint review checklist

Before merging a new or changed endpoint, verify:

1. The route and HTTP method express the resource or command correctly.
2. Request/response types are DTOs and use the standard envelope.
3. Validation covers Unicode/Arabic, size, control characters, and unsafe markup.
4. Authentication, permission, scope, ownership, and object-state checks occur in the
   service/access-policy boundary.
5. Public data is active/published and contains no sensitive or unnecessary IDs.
6. Pagination, filtering, sorting, and search are bounded and allowlisted.
7. Duplicate, retry, optimistic-lock, and idempotency behavior is deterministic.
8. Audit, history, notification, inbox, and outbox side effects are correctly owned.
9. English/Arabic success and error behavior, request IDs, and RTL/LTR metadata are
   covered by tests.
10. OpenAPI and controller integration tests describe the actual generated contract.

## Request text validation (control characters)

**Add validation against control characters in request text fields where appropriate.**

Per SKB §8.7 (Arabic Validation — reject control characters; do not reject Arabic characters):

| Rule | Behavior |
|------|----------|
| Constraint | `@NoControlCharacters` on free-text request DTO fields |
| Rejects | ISO control characters (C0, DEL, C1), including CR/LF/TAB by default |
| Allows | Arabic letters, spaces, punctuation, Arabic/Western numerals, English text |
| Null | Valid for the constraint (use `@NotNull` / `@NotBlank` when required) |
| Multiline fields | Set `allowNewlines = true` only where intentional |
| Message key | `validation.no_control_characters` (`ValidationMessages.properties`) |

Implementation: `com.ikal.ops.common.validation.NoControlCharacters` + `TextControlCharacterRules`. Apply on names, descriptions, addresses, display names, and similar request fields — not on binary/base64 payloads.

### Arabic-safe string utilities (mandatory)

**Add reusable Arabic-safe string validation utilities.**

Per SKB §8.7, use `com.ikal.ops.common.validation.ArabicSafeStringUtils` for shared checks:

| Utility | Purpose |
|---------|---------|
| `codePointLength` / `isWithinMaxCodePoints` | Length by Unicode **code points**, not bytes |
| `containsArabicScript` / `isArabicLetterOrMark` / `isArabicIndicDigit` | Detect/allow Arabic without rejecting it |
| `normalizeWhitespace` | Delegates to `WhitespaceNormalization.collapse`; **preserve** Arabic spelling |
| `containsDangerousMarkup` / `isSafePlainText` | Delegates to `DangerousHtmlDetection`; reject script/HTML injection on plain-text fields |
| `isAllowedBilingualText` / `isValidArabicSafePlainText` | Combined bilingual plain-text rules |
| `validateArabicSafePlainText` | Returns a structured `FailureReason` |

Bean Validation: `@ArabicSafeText(maxCodePoints = …)` delegates to these utilities. Prefer utilities in services when validating non-DTO strings (search terms, import rows, etc.).

### Validation tests for Arabic names, descriptions, punctuation, numerals, and mixed text (mandatory)

**Add validation tests for Arabic names, Arabic descriptions, Arabic punctuation, Arabic numerals, and mixed Arabic/English text.**

Per SKB §8.7 (must not reject Arabic characters; allow Arabic letters, spaces, punctuation, Arabic numerals, and English text where appropriate), the test suite must include dedicated coverage that:

| Content type | Expected |
|--------------|----------|
| **Arabic names** | Person, brand, product names (with diacritics/tatweel) accepted by utilities and `@ArabicSafeText` |
| **Arabic descriptions** | Longer menu/product/brand copy accepted; code-point length limits still apply |
| **Arabic punctuation** | Arabic comma `،`, semicolon `؛`, question mark `؟`, quotes, dashes, common Latin punctuation |
| **Arabic numerals** | Arabic-Indic `٠-٩` and extended `۰-۹`; mixed with Western digits |
| **Mixed Arabic/English** | Brand-style bilingual strings (`SHabab / شباب`, `Luqma لقمة`, etc.) |

| Cross-cutting | Expected |
|---------------|----------|
| Do not reject Arabic | `containsArabicScript` / `isValidArabicSafePlainText` / Bean Validation all pass for Arabic-only and mixed samples |
| Whitespace | `normalizeWhitespace` preserves Arabic spelling |
| Length | Counted by Unicode **code points**, not bytes |

Primary test class: `com.ikal.ops.common.validation.ArabicContentValidationTest`. Supporting coverage also exists on `ArabicSafeStringUtilsTest` and `ArabicSafeTextValidatorTest`.

### Tests rejecting control characters and unsafe HTML where not allowed (mandatory)

**Add tests rejecting control characters and unsafe HTML where not allowed.**

Per SKB §8.7 (reject control characters; reject dangerous HTML/script unless the field is trusted rich text **and sanitized**), the test suite must include dedicated rejection coverage:

| Layer | Expected rejection |
|-------|--------------------|
| **Control characters** | CR/LF/TAB (default), null byte, C0/C1/DEL rejected by `TextControlCharacterRules`, `@NoControlCharacters`, `ArabicSafeStringUtils` / `@ArabicSafeText` |
| **Unsafe HTML (plain text)** | `<script>`, dangerous URI schemes (`javascript:`, `vbscript:`, `data:text/html`), iframe/object/embed/svg/form/style/link/meta/base, event handlers, img onerror |
| **Bean Validation** | `@NoControlCharacters` and `@ArabicSafeText` fail on controls and dangerous markup |
| **Arabic embedding** | Controls or XSS payloads inside Arabic/mixed strings still rejected |
| **Trusted rich text** | `RichTextSanitizer` removes script/onerror; raw dirty input still fails plain-text validators |
| **Safe content still allowed** | Arabic names, bilingual text, benign `<b>` mentions are not rejected |

| Failure reasons (`ArabicSafeStringUtils`) | Order |
|-------------------------------------------|--------|
| `CONTROL_CHARACTERS` | Checked before markup |
| `DANGEROUS_MARKUP` | When no controls but HTML/script patterns present |

Primary test class: `com.ikal.ops.common.validation.ControlCharactersAndUnsafeHtmlRejectionTest`. Supporting coverage also exists on `TextControlCharacterRulesTest`, `NoControlCharactersValidatorTest`, `DangerousHtmlDetectionTest`, and `RichTextSanitizerTest`.

### Dangerous HTML/script detection utility (mandatory)

**Add reusable dangerous HTML/script detection utility.**

Per SKB §8.7 (reject dangerous HTML/script content unless the field is trusted rich text and sanitized):

| Piece | Purpose |
|-------|---------|
| `DangerousHtmlDetection.containsDangerousHtml` | Detect high-risk HTML/script patterns in plain text |
| `DangerousHtmlDetection.containsDangerousMarkup` | Alias of `containsDangerousHtml` |
| `DangerousHtmlDetection.isSafeFromDangerousHtml` | Negation helper |
| `DangerousHtmlDetection.findFirstDangerousMatch` | First matched substring (diagnostics/tests) |
| `DangerousHtmlDetection.classify` | Coarse `ThreatCategory` for the first match |

Detected patterns (case-insensitive, non-exhaustive):

- `<script>` / `</script>`
- `javascript:` / `vbscript:` / `data:text/html`
- `<iframe>`, `<object>`, `<embed>`, `<link>`, `<meta>`, `<base>`, `<svg>`, `<form>`, `<style>`
- Inline event handlers (`onclick=`, `onerror=`, …)
- `<img … onerror=…>`

Rules:

- Use for **plain-text** request fields (names, notes, subjects, free-text search terms).
- This is **detection**, not sanitization — do not treat a “safe” result as HTML-safe rendering.
- Trusted CMS / rich-text fields must use `RichTextSanitizer` (allowlist sanitization) — see below.
- Arabic and normal bilingual text must not be rejected merely for containing Arabic characters.
- `ArabicSafeStringUtils.containsDangerousMarkup` delegates here for backward compatibility.

### Rich-text sanitizer for trusted CMS fields (mandatory)

**Add reusable rich-text sanitizer for trusted CMS fields.**

Per SKB §8.7 (dangerous HTML/script allowed only when the field is trusted rich text **and sanitized**) and §23.2 (content blocks: rich text must be sanitized):

| Piece | Purpose |
|-------|---------|
| `RichTextSanitizer.sanitize(html)` | Sanitize with default `Profile.CMS` |
| `RichTextSanitizer.sanitize(html, profile)` | Sanitize with an explicit allowlist profile |
| `RichTextSanitizer.sanitizeCmsHtml(html)` | Alias for CMS profile (content blocks, legal bodies, FAQ) |
| `RichTextSanitizer.toPlainText(html)` | Strip all tags to plain text (export/index) |
| `RichTextSanitizer.looksLikeHtml(value)` | Heuristic whether input contains markup |
| `RichTextSanitizer.Profile.CMS` | Formatting + blocks + links + images + tables + lists |
| `RichTextSanitizer.Profile.BASIC` | Formatting + blocks only |
| `RichTextSanitizer.Profile.LINKS` | Formatting + blocks + safe links |

Rules:

- Library: **OWASP Java HTML Sanitizer** (allowlist). Scripts, event handlers, forms, iframes, and dangerous URI schemes are removed.
- Use only for **trusted CMS / management-authored** rich-text fields after permission checks — not for customer free-text, complaints, or names.
- Plain-text fields must **reject** dangerous markup via `DangerousHtmlDetection` / `@ArabicSafeText`, not “clean and accept.”
- Always sanitize at the service boundary before persist or public render.
- Preserve Arabic and English text content inside allowed tags (UTF-8).
- Do **not** enable unrestricted CSS/`style` policies in the default CMS profile (injection risk).

Example (content service):

```java
String safeBodyAr = RichTextSanitizer.sanitizeCmsHtml(request.bodyAr());
String safeBodyEn = RichTextSanitizer.sanitizeCmsHtml(request.bodyEn());
```

### Whitespace normalization utility (mandatory)

**Add reusable whitespace normalization utility.**

Per SKB §8.7 (normalize whitespace; preserve user-intended Arabic spelling in display fields):

| Piece | Purpose |
|-------|---------|
| `WhitespaceNormalization.collapse` | Collapse Unicode whitespace / NBSP runs to a single ASCII space; trim ends (single-line fields) |
| `WhitespaceNormalization.trim` | Trim leading/trailing whitespace only; keep internal spacing |
| `WhitespaceNormalization.collapseHorizontal` | Collapse horizontal whitespace per line; preserve newlines (multiline notes) |
| `WhitespaceNormalization.isBlank` / `isNotBlank` | Null/empty/whitespace-only checks |
| `WhitespaceNormalization.isWhitespaceCodePoint` | Shared whitespace predicate (includes NBSP, NNBSP, figure space) |

Rules:

- Do **not** alter Arabic letters, diacritics, tatweel, or digits when normalizing spaces.
- Prefer `collapse` for names, titles, and other single-line bilingual fields before store/compare.
- Prefer `collapseHorizontal` for multiline free text (comments, notes) where paragraph breaks matter.
- `ArabicSafeStringUtils.normalizeWhitespace` delegates to `collapse` for backward compatibility.
- Search pipelines may use `collapse` as the first step (SKB §8.6 collapse/trim whitespace).

### Unicode code-point length validator (mandatory)

**Add reusable Unicode code-point length validator.**

Per SKB §8.7 (count length by Unicode code points, not bytes):

| Piece | Purpose |
|-------|---------|
| `UnicodeCodePointLength.of` / `isBetween` / `isAtMost` / `isAtLeast` | Programmatic length checks |
| `@CodePointLength(min, max)` | Bean Validation constraint for request DTO fields |
| `CodePointLengthValidator` | Validator implementation |

Rules:

- Length is measured in **Unicode code points** (surrogate pairs = 1).
- Do **not** use `String.length()` alone for max-length validation of user text (UTF-16 units).
- Do **not** use byte length for API field limits.
- Null is valid for the constraint; combine with `@NotBlank` when required.
- Message key: `validation.code_point_length`.

Example: `@CodePointLength(max = 255)` on `nameEn` / `nameAr`.

### Arabic search normalization service (mandatory)

**Add reusable Arabic search normalization service.**

Per SKB §8.6 (Arabic Search):

| Rule | Behavior |
|------|----------|
| Original text | Store exactly as entered (display / AR-EN fields) |
| Search text | Store separately as `normalized_search_text` (or equivalent) |
| Scope | Normalization is for **search only**, never for display responses |
| Service | `ArabicSearchNormalizationService` / `DefaultArabicSearchNormalizationService` |

Normalization pipeline:

1. Collapse/trim whitespace  
2. Remove tatweel (ـ)  
3. Remove optional diacritics (tashkeel)  
4. Alef variants أ إ آ ٱ → ا  
5. Alef Maqsura ى → ي  
6. Teh Marbuta ة → ه  
7. Lowercase Latin only  
8. Phone/order search: Arabic-Indic digits ٠-٩ / ۰-۹ → Western `0-9`

API:

- `normalizeForSearch(original)` — general bilingual text  
- `normalizeForPhoneOrOrderSearch(original)` — digit-aware  
- `matchesNormalized(query, candidate)` — convenience match helper  

Use from brand/menu/customer/order search services when writing or querying normalized columns.

### Phone / order number normalization service (mandatory)

**Add reusable phone/order number normalization service.**

Per SKB §8.6 (normalize Arabic/Western numerals for phone/order search) and Saudi mobile login:

| Piece | Purpose |
|-------|---------|
| `PhoneOrderNumberNormalizationService` | Interface |
| `DefaultPhoneOrderNumberNormalizationService` | Spring `@Service` implementation |

| Method | Behavior |
|--------|----------|
| `normalizePhone` | Map Arabic-Indic digits → Western; strip separators; canonicalize Saudi mobile to `9665…` when recognizable |
| `normalizeOrderNumber` | Digits + uppercase Latin only; strip separators |
| `normalizeDigitsOnly` | Western digits only (after Arabic digit map) |
| `phonesMatch` / `orderNumbersMatch` | Equality on normalized keys |

Saudi mobile examples (all match after normalize):

- `0551234567`
- `+966551234567`
- `00966551234567`
- `٠٥٥١٢٣٤٥٦٧` (Arabic-Indic digits)

Keep original phone/order display values in domain fields; use normalized forms for indexes, OTP rate-limit keys, and lookup.

### Localized display-field resolver (mandatory)

**Add reusable localized display-field resolver.**

Per SKB §8.4 (locale handling) and §8.5 (public response pattern — `displayName` resolved by locale):

| Piece | Purpose |
|-------|---------|
| `LocalizedDisplayFieldResolver.resolve(valueAr, valueEn, locale)` | Prefer AR for `ar*`, EN for `en*` / others; fall back to the other language |
| `LocalizedDisplayFieldResolver.resolve(..., defaultValue)` | Explicit fallback when both blank |
| `LocalizedDisplayFieldResolver.resolve(..., RequestContext)` | Use request locale from context |
| `LocalizedDisplayFieldResolver.displayName` / `displayTitle` / `displayDescription` | Semantic aliases for public DTOs |
| `LocalizedDisplayFieldResolver.BilingualText` | Small value object for mapper/service use |
| `prefersArabic` / `prefersEnglish` / `primaryLanguage` | Locale preference helpers |

Rules:

| Endpoint type | Response fields |
|---------------|-----------------|
| **Public / customer** | May expose `displayName` (and similar) resolved via this utility from the request locale |
| **Management** | Return **both** `nameAr` and `nameEn` (do not replace bilingual fields with a single display string) |

Fallback order:

1. Preferred language for the locale (Arabic for `ar` / `ar-*`, English otherwise)
2. The other language if preferred is blank
3. Optional `defaultValue`, otherwise `null`

Notes:

- Package: `com.ikal.ops.common.i18n.LocalizedDisplayFieldResolver`
- Does **not** apply Arabic search normalization (display spelling stays as stored)
- Trims ends only; does not collapse internal whitespace
- Use with `RequestContext.locale` / `ApiMeta.locale` from `Accept-Language`

Example (public brand projection):

```java
String displayName = LocalizedDisplayFieldResolver.displayName(
        brand.getNameAr(), brand.getNameEn(), requestContext.locale());
```

## Response Envelope

All API responses use the standard envelope:

```json
{
  "success": true,
  "data": {},
  "error": null,
  "meta": {
    "requestId": "uuid",
    "timestamp": "2026-01-01T00:00:00Z",
    "locale": "en",
    "direction": "LTR"
  }
}
```

`ApiMeta` fields (SKB §15.3, §8.8):

| Field | Description |
|-------|-------------|
| `requestId` | Request id for the request (required on every response) |
| `timestamp` | Response time (UTC instant) |
| `locale` | Resolved locale (e.g. `en`, `ar`) |
| `direction` | Text direction: `LTR` or `RTL` |

### Request ID in every response meta (mandatory)

**Ensure request ID is included in every response meta.**

Per SKB §9.5 (Request ID for every request) and §15.3 (`ApiMeta.requestId`):

| Rule | Behavior |
|------|----------|
| Every `ApiResponse` | `meta.requestId` is non-null UUID |
| `ApiMeta` construction | `requestId` is required (cannot build meta without it) |
| Controllers / filters | Prefer `RequestContext.requestId` (from `RequestContextFilter`) |
| Error responses | `GlobalExceptionHandler` always puts a request id on failure meta |
| Fallback | Generate a UUID when no context/header is available |

Do not return an `ApiResponse` whose `meta` omits `requestId`. Clients use this field (with `X-Request-Id`) to correlate support tickets and logs.

### Error message codes for common error categories (mandatory)

**Add error message codes for all common error categories.**

Per SKB §9.5 (consistent error codes; safe error responses) and §15.2–§15.4 (`ApiError.code`, GlobalExceptionHandler categories):

Stable codes live in `com.ikal.ops.common.api.ErrorCodes` and are returned in `error.code`. Each maps to an i18n key via `ErrorCodes.messageKey(code)` for EN/AR catalogs under `i18n/messages_*.properties`.

| API code (`error.code`) | Category | Message key | Suggested HTTP |
|-------------------------|----------|-------------|----------------|
| `validation.failed` | VALIDATION | `error.validation.failed` | 400 |
| `request.invalid` | REQUEST | `error.request.invalid` | 400 |
| `security.authentication_failed` | AUTHENTICATION | `error.security.authentication_failed` | 401 |
| `security.access_denied` | AUTHORIZATION | `error.access.denied` | 403 |
| `resource.not_found` | NOT_FOUND | `error.resource.not_found` | 404 |
| `resource.not_found_or_access_denied` | NOT_FOUND | `error.not_found_or_access_denied` | 404 |
| `resource.conflict` | CONFLICT | `error.resource.conflict` | 409 |
| `business.rule_violation` | BUSINESS_RULE | `error.business.rule_violation` | 422 |
| `integration.error` | INTEGRATION | `error.integration.error` | 502 |
| `upload.failed` | UPLOAD | `error.upload.failed` | 400 |
| `rate_limit.exceeded` | RATE_LIMIT | `error.rate_limit.exceeded` | 429 |
| `internal.error` | INTERNAL | `error.internal` | 500 |

Rules:

- Prefer `resource.not_found_or_access_denied` for scoped business reads (avoid resource enumeration).
- Prefer `resource.not_found` only when revealing absence is safe.
- Module-specific codes (e.g. `order.not_found_or_access_denied`) may exist as message keys; common categories above are the shared API catalog.
- Never put stack traces, SQL, tokens, passwords, OTP values, or internal class names in `message` / `messageAr`.
- Localized handler wiring for each category is expanded in subsequent i18n items; codes and catalog keys are defined here.

Helpers: `ErrorCodes.standardCodes()`, `messageKey`, `category`, `isStandardCode`, `codesForCategory`, `suggestedHttpStatus`.

### Request ID in structured logs (mandatory)

**Ensure request ID is included in structured logs.**

Per SKB §9.5 (Request ID for every request) and operational observability:

| Piece | Behavior |
|-------|----------|
| `RequestContextFilter` | Puts `requestId` (and `correlationId`) into SLF4J **MDC** for the request lifetime |
| `logback-spring.xml` | Uses `LogstashEncoder` with `<includeMdcKeyName>requestId</includeMdcKeyName>` so MDC is emitted as a **top-level JSON field** |
| Every log line during a request | Structured JSON includes `"requestId":"<uuid>"` when the filter has run |
| After request | MDC is cleared so the id does not leak across threads |

Same request id appears on: response header `X-Request-Id`, response `meta.requestId`, and structured log field `requestId`.

### Correlation ID in structured logs (mandatory)

**Ensure correlation ID is included in structured logs.**

Per SKB §15.5 (`correlationId` on `RequestContext`) and multi-hop observability:

| Piece | Behavior |
|-------|----------|
| `RequestContextFilter` | Puts `correlationId` into SLF4J **MDC** for the request lifetime (propagated or generated from request id) |
| `logback-spring.xml` | Uses `LogstashEncoder` with `<includeMdcKeyName>correlationId</includeMdcKeyName>` so MDC is emitted as a **top-level JSON field** |
| Every log line during a request | Structured JSON includes `"correlationId":"<value>"` when the filter has run |
| After request | MDC is cleared so the id does not leak across threads |

Same correlation id appears on: response header `X-Correlation-Id`, `RequestContext.correlationId()`, and structured log field `correlationId`.

### Direction rules (mandatory)

**Set `direction = RTL` for Arabic.**

Arabic locales (`ar`, `ar-SA`, `ar-sa`, …) must produce `meta.direction = "RTL"`.

**Set `direction = LTR` for English.**

English locales (`en`, `en-US`, `en-GB`, …) must produce `meta.direction = "LTR"`.  
Default / blank locale resolves to English (`en`) and therefore `LTR`. Other non-Arabic locales also use `LTR`.

| Locale examples | `direction` |
|-----------------|-------------|
| `ar`, `ar-SA`, `AR` | `RTL` |
| `en`, `en-US`, `en-GB`, default/blank | `LTR` |

When `direction` is not supplied explicitly on `ApiMeta`, it is derived from `locale` via `ApiMeta.directionForLocale`.

### API tests for ApiMeta.direction (mandatory)

**Add API tests for `ApiMeta.direction`.**

Per SKB §8.8 (RTL/LTR-ready responses) and §15.3 (`ApiMeta.direction`), the test suite must include API-level coverage that:

| Assertion | Expected |
|-----------|----------|
| Success envelope + `Accept-Language: ar` | `meta.direction = "RTL"` |
| Success envelope + `Accept-Language: en` | `meta.direction = "LTR"` |
| Success envelope without language | default locale `en` → `meta.direction = "LTR"` |
| Failure envelope + Arabic | `meta.direction = "RTL"` |
| Failure envelope + English | `meta.direction = "LTR"` |
| Jackson / wire JSON | `meta.direction` present, never blank, only `LTR` or `RTL` |

Primary test class: `com.ikal.ops.common.api.ApiMetaDirectionApiTest` (MockMvc + JSON path + serialization). Supporting coverage also exists on `ApiMetaTest`, `ApiResponseTest`, and `GlobalExceptionHandlerTest`.

### API tests for Arabic error messages (mandatory)

**Add API tests for Arabic error messages.**

Per SKB §8.1 (Arabic error messages), §8.4 (locale handling / localized error messages), §15.2 (`ApiError.message` / `messageAr`), and §15.6 (`MessageService`), the test suite must include API-level coverage that:

| Assertion | Expected |
|-----------|----------|
| Failure + `Accept-Language: ar` | `error.message` = Arabic catalog text (Arabic script) |
| Failure + `Accept-Language: ar` | `error.messageAr` = same Arabic catalog text |
| Failure + `Accept-Language: en` | `error.message` = English catalog text; **`error.messageAr` still Arabic** |
| Failure + `Accept-Language: ar-SA` | Arabic messages; `meta.locale` normalized; `meta.direction = RTL` |
| SKB §15.4 categories | Validation, authn, access denied, not-found-or-access-denied, business rule, integration, upload, rate limit, request invalid, internal |
| Catalog completeness | Every standard `ErrorCodes` message key has non-blank Arabic text with Arabic script |
| Safety | Arabic locale responses never echo raw exception English / credentials |

Primary test class: `com.ikal.ops.common.api.ArabicErrorMessagesApiTest` (MockMvc + real `i18n/messages_ar.properties` via `ResourceBundleMessageSource`). Supporting coverage also exists on `GlobalExceptionHandlerTest` and per-category localizer unit tests.

### RequestContext includes direction and correlationId

**Update `RequestContext` to include `direction`.**

**Update `RequestContext` to include `correlationId`.**

Per-request context (SKB §15.5):

| Field | Notes |
|-------|--------|
| `requestId` | Per-request id (`X-Request-Id`) |
| `locale` | Resolved from `Accept-Language` (default `en`) |
| `direction` | `RTL` for Arabic, `LTR` for English/default (SKB §8.8) |
| `ipAddress` | Client IP from **safe client IP resolution** (see below) |
| `userAgent` | User-Agent from **safe user-agent capture** (see below) |
| `correlationId` | Cross-hop correlation (`X-Correlation-Id`); defaults to `requestId` when omitted |

`RequestContextFilter` builds anonymous context with direction from locale and correlation id from `X-Correlation-Id` (or request id). It also echoes both ids on the response and puts them in MDC (`requestId`, `correlationId`). Use `context.direction()`, `context.correlationId()`, or `context.toApiMeta()` when building responses/logs.

### RequestContext tests for request ID, correlation ID, locale, and direction (mandatory)

**Add RequestContext tests for request ID, correlation ID, locale, and direction.**

Per SKB §15.5 (`RequestContext` fields), §9.5 (request id), §8.4 (locale), and §8.8 (direction), the test suite must include dedicated coverage for the four core context fields:

| Field | Expected test coverage |
|-------|------------------------|
| `requestId` | Required (never null); stable on copies; present on `toApiMeta()`; filter generate/propagate |
| `correlationId` | Explicit value; blank/missing → `requestId` string; independent of request id when set; filter generate/propagate |
| `locale` | Default `en`; normalize case/separators (`AR` → `ar`, `ar_SA` → `ar-sa`); from `Accept-Language` via filter |
| `direction` | `RTL` for Arabic; `LTR` for English/default; explicit override; reject invalid; filter derives from locale |

| Combined assertions | Expected |
|---------------------|----------|
| Anonymous / forUser factories | All four fields populated correctly together |
| `with*` scope copies | Preserve requestId, correlationId, locale, direction |
| Filter path | Headers → context (+ response echo + MDC for ids) |
| `toApiMeta()` | Carries requestId, locale, direction |

Primary test class: `com.ikal.ops.common.context.RequestContextCoreFieldsTest`. Supporting coverage also exists on `RequestContextTest`, `RequestContextFilterTest`, and the per-rule architecture filter guards.

### Safe client IP resolution (mandatory)

**Add safe client IP resolution.**

Per SKB §15.5 (`ipAddress` on `RequestContext`), rate limiting, OTP abuse, and audit/security events:

| Rule | Behavior |
|------|----------|
| Default | **Do not trust** `X-Forwarded-For`, `X-Real-IP`, or `Forwarded` (clients can spoof them) |
| Default source | `HttpServletRequest.getRemoteAddr()` only |
| Trusted proxy mode | Set `ikal.http.trust-forwarded-headers=true` **only** behind a reverse proxy that overwrites forward headers |
| When trusted | Prefer first valid IP in `X-Forwarded-For`, then `X-Real-IP`, then RFC 7239 `Forwarded` `for=`, else `remoteAddr` |
| Validation | Accept IPv4/IPv6 **literals** only; reject hostnames, `unknown`, garbage, values longer than 80 chars |
| Failure mode | Never fail the HTTP request — fall back to `remoteAddr` or omit when unusable |

Implementation: `ClientIpResolver` used by `RequestContextFilter`. Property: `ikal.http.trust-forwarded-headers` (env `IKAL_TRUST_FORWARDED_HEADERS`, default `false`).

### Safe user-agent capture (mandatory)

**Add safe user-agent capture.**

Per SKB §15.5 (`userAgent` on `RequestContext`), audit/security events, and OTP/device abuse signals:

| Rule | Behavior |
|------|----------|
| Source | Standard `User-Agent` header only |
| Control characters | Strip ASCII C0 controls and DEL (including CR/LF/TAB) to prevent log injection |
| Whitespace | Collapse runs to a single space; trim ends |
| Max length | At most **512** characters (`UserAgentCapture.MAX_USER_AGENT_LENGTH`) |
| Missing / blank after sanitize | Store `null` (do not fail the request) |

Implementation: `UserAgentCapture` used by `RequestContextFilter`. Sanitized value is stored on `RequestContext.userAgent` and may be attached to audit/security events.

### RequestContextFilter generates or propagates request ID

**Update `RequestContextFilter` to generate or propagate request ID.**

Per SKB §9.5 (**Request ID for every request**) and §15.5 (`requestId` on `RequestContext`):

| Case | Behavior |
|------|----------|
| Valid `X-Request-Id` (UUID) | **Propagate** — reuse as `RequestContext.requestId` |
| Missing / blank / non-UUID header | **Generate** — new random UUID |
| Always | Set on context, put in MDC (`requestId`), echo on response as `X-Request-Id` |

Clients may send `X-Request-Id` to correlate multi-hop calls; the server never fails a request solely because the header is absent or malformed — it generates a new id instead.

### RequestContextFilter generates or propagates correlation ID

**Update `RequestContextFilter` to generate or propagate correlation ID.**

Per SKB §15.5 (`correlationId` on `RequestContext`):

| Case | Behavior |
|------|----------|
| Non-blank `X-Correlation-Id` | **Propagate** — reuse trimmed value as `RequestContext.correlationId` |
| Missing / blank header | **Generate** — use `requestId` string so every request has a correlation id |
| Always | Set on context, put in MDC (`correlationId`), echo on response as `X-Correlation-Id` |

Upstream services may send `X-Correlation-Id` for multi-hop tracing. When omitted, the filter generates the correlation id from the (already resolved) request id so logs and downstream calls always carry a correlation value.

### RequestContextFilter resolves locale from Accept-Language

**Update `RequestContextFilter` to resolve locale from `Accept-Language`.**

Per SKB §8.4, clients may send `Accept-Language: ar` or `Accept-Language: en` (and regional variants). The filter **must** resolve locale per request from that header:

| Rule | Behavior |
|------|----------|
| Header present | Use the first language range (before `,` and before `;q=…`) as `RequestContext.locale` |
| Examples | `ar` → `ar`; `ar-SA,ar;q=0.9,en;q=0.8` → `ar-SA` (normalized to `ar-sa`); `en-US,en;q=0.9` → `en-us` |
| Missing / blank / `*` | Default locale `en` (via `RequestContext` / `ApiMeta`) |
| Direction | Derived from resolved locale: Arabic → `RTL`, English/default → `LTR` |

Locale is resolved only from `Accept-Language` in `RequestContextFilter` — not from query params, cookies, or hard-coded brand settings.

### RequestContextFilter resolves text direction from locale

**Update `RequestContextFilter` to resolve text direction from locale.**

Per SKB §8.8, the filter must set `RequestContext.direction` from the resolved locale (not from a client layout header):

| Resolved locale | Direction |
|-----------------|-----------|
| Arabic (`ar`, `ar-SA`, `ar-sa`, …) | `RTL` |
| English (`en`, `en-US`, `en-GB`, …) | `LTR` |
| Missing / blank / other non-Arabic | `LTR` (default) |

Implementation: after `resolveLocaleFromAcceptLanguage`, the filter calls `resolveTextDirectionFromLocale` (backed by `ApiMeta.directionForLocale`) and passes the result into `RequestContext`. Clients must not send authoritative layout instructions; direction is server-derived metadata for RTL/LTR-ready clients.

### ApiResponse factories must include direction

**Update all `ApiResponse.success` and `ApiResponse.failure` factory methods to include direction.**

Every success/failure factory must produce `meta` with a non-blank `direction` (`LTR` or `RTL`):

| Factory | Direction behavior |
|---------|-------------------|
| `success(data)` | Default locale `en` → `LTR` |
| `success(data, meta)` | Requires `meta.direction` already set |
| `success(data, requestId, locale)` | Derives direction from locale |
| `success(data, requestId, locale, direction)` | Explicit direction |
| `failure(error)` | Default locale `en` → `LTR` |
| `failure(error, meta)` | Requires `meta.direction` already set |
| `failure(error, requestId, locale)` | Derives direction from locale |
| `failure(error, requestId, locale, direction)` | Explicit direction |

Do not return an `ApiResponse` whose `meta` omits `direction`.

Failure responses use:

```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "validation.failed",
    "message": "Validation failed",
    "messageAr": "فشل التحقق",
    "details": []
  },
  "meta": {}
}
```

## DTO Rules

Controllers must use DTOs only.

### Mandatory statement

**Entities must never be exposed directly in API responses.**

JPA domain entities (`@Entity` types) must never be returned from REST controllers or serialized as the API response body. Controllers return DTOs inside `ApiResponse`. Services/mappers map entities to response DTOs (SKB v3 §13.3, §13.4).

| Field | Value |
|-------|--------|
| **Rule** | Entities must **never** be exposed **directly** in API responses |
| **Response envelope** | `ApiResponse<T>` where `T` is a DTO (or list of DTOs), never an `@Entity` |
| **Source** | SKB v3 §13.3, §13.4, §15.1 |
| **Status** | **ACTIVE** |

Required DTO patterns:

- `Create<Entity>Request`
- `Update<Entity>Request`
- `<Entity>Response`
- `<Entity>SummaryResponse`
- `<Entity>SearchRequest`
- `<Entity>SearchQuery`
- Action DTOs such as `Approve<Entity>Request`, `Reject<Entity>Request`, `Cancel<Entity>Request`

DTOs should be Java records where possible.

See [`SKB_V3_ALIGNMENT.md`](../architecture/SKB_V3_ALIGNMENT.md) § Entities must never be exposed directly in API responses.

## Controller Rules

### Mandatory statement

**Controllers must not call repositories directly.**

That rule is non-negotiable (SKB v3 §13.2, §13.3, §13.5). Controllers are HTTP adapters only. Persistence access goes through the service layer.

| Field | Value |
|-------|--------|
| **Rule** | Controllers must **not** call repositories **directly** |
| **Call chain** | Controller → Service → Repository |
| **Source** | SKB v3 §13.2–§13.5 |
| **Status** | **ACTIVE** |

Controllers must:

- Use constructor injection.
- Validate request DTOs.
- Delegate to services.
- Return DTO responses in the standard API envelope.
- Include OpenAPI documentation.

Controllers must not:

- Contain business logic.
- **Call repositories directly** (no repository injection, no repository method calls, no controller-owned JPA/`EntityManager` business access).
- **Expose JPA entities** — **entities must never be exposed directly in API responses.**
- Enforce final security decisions outside the service layer.

**Repositories are internal only.** Scope-safe queries (`findAccessibleById`, `searchAccessible`, …) are used from **services**, never from controllers or public API contracts.

See also:

- [`SKB_V3_ALIGNMENT.md`](../architecture/SKB_V3_ALIGNMENT.md) § Controllers must not call repositories directly  
- [`SKB_V3_ALIGNMENT.md`](../architecture/SKB_V3_ALIGNMENT.md) § Repositories are internal only

## Public and Internal OpenAPI Contracts

OpenAPI documentation is split along the SKB v3 endpoint boundary:

- `ikal-public-api-v1` documents only `/api/v1/public/**` and has no global bearer requirement.
- `ikal-internal-api-v1` documents `/api/v1/**` except `/api/v1/public/**` and inherits JWT bearer security.
- `ikal-api-v1` remains the combined compatibility contract for existing tooling.

Public endpoints must never leak internal management schemas, permissions, or operational details.
Internal endpoints must document authentication, permission, and scope expectations.

## Validation

Request DTOs must use Jakarta Bean Validation.

Validation failures must return a standard error response with field-level details. Error responses must not reveal stack traces or sensitive internals.

## Localization

User-facing messages must support English and Arabic where applicable. API errors should use server-side message localization.

### Expanded Arabic and English message bundles (mandatory)

**Expand Arabic and English message bundles.**

Per SKB §8.1 (Arabic error messages / bilingual support), §8.4 (locale handling), and §15.6 (`MessageService`):

| Bundle | Path | Role |
|--------|------|------|
| English application messages | `src/main/resources/i18n/messages_en.properties` | Default / `en` catalog |
| Arabic application messages | `src/main/resources/i18n/messages_ar.properties` | `ar` catalog |
| Spring basename | `i18n/messages` (`application.yml` → `spring.messages.basename`) | Resolved by `MessageService` |
| English Bean Validation | `ValidationMessages.properties` | Constraint messages (default) |
| Arabic Bean Validation | `ValidationMessages_ar.properties` | Constraint messages for Arabic locale |

Rules:

- **Key parity:** every key in the English application bundle must exist in the Arabic bundle (and vice versa).
- **Expanded groups** (minimum catalog via `MessageCatalog.requiredKeys()`):
  - Common `ErrorCodes` message keys (`error.*`)
  - Field/detail helpers (`error.field.*`)
  - Security / auth / OTP / token messages (`security.*`) — never include secrets, OTP values, or raw tokens
  - Scoped not-found-or-access-denied (`order.*`, `brand.*`, `user.*`, …)
  - Business rule helpers (`business.*`)
  - Upload / file (`upload.*`)
  - Rate limits (`rate_limit.*`)
  - Integration (`integration.*`)
  - Validation helpers (`validation.*`)
  - Request limits (`request.*`) and generic operational (`common.*`)
- Bean Validation constraint messages are expanded for common Jakarta constraints in both languages.
- Prefer message codes / catalog keys in API error construction; resolve text with `MessageService` for the request locale.
- Keep AR/EN keys in sync so fallback is rarely needed; see English fallback below when a key is still missing in Arabic.

### Fallback-to-English when Arabic message is missing (mandatory)

**Add fallback-to-English behavior when Arabic message is missing.**

Per SKB §15.6 (`MessageService` — support Arabic and English; provide fallback to English if Arabic message missing):

| Rule | Behavior |
|------|----------|
| Arabic present | Return the Arabic catalog text for the key |
| Arabic missing, English present | Return the **English** text (fallback) |
| Both missing | Return the **message code** (stable; clients may display/map it) |
| Locale null / blank | Treat as English |
| Regional Arabic (`ar-SA`, …) | Same fallback rules as `ar` |
| Other non-English locales | Also fall back to English when their translation is missing |

Implementation: `com.ikal.ops.common.i18n.MessageService`

```java
// Request locale ar, key only defined in English catalog:
messageService.getMessage("security.login.failed", Locale.forLanguageTag("ar"));
// → English text, not the raw code (when EN exists)
```

Do not fail the request solely because an Arabic translation row is missing. Prefer complete AR/EN parity in bundles (`MessageCatalog` / item #66); fallback is a safety net.

### API tests for English fallback behavior (mandatory)

**Add API tests for English fallback behavior.**

Per SKB §15.6 (`MessageService` — fallback to English if Arabic message missing) and §15.2/§15.4 (localized API error envelopes), the test suite must include API-level coverage that:

| Assertion | Expected |
|-----------|----------|
| Arabic `Accept-Language` + key **only in English** | `error.message` = English catalog text (fallback) |
| Same case for `messageAr` path | Arabic resolution also falls back to English when AR missing |
| `Accept-Language: ar-SA` | Same English fallback as `ar` |
| Arabic **present** for key | Arabic text returned — **no** English override |
| Both AR and EN missing | `MessageService` returns the **message code**; domain localizers may map to generic catalog text on the API envelope |
| English `Accept-Language` + EN-only key | English text; LTR meta |
| SKB §15.4 categories | Access denied, authn, validation (AR present), not-found, upload, rate limit, integration, business rule, request invalid, internal |
| Safety | Fallback path still never echoes raw exception / credential text |

Primary test class: `com.ikal.ops.common.api.EnglishFallbackApiTest` (MockMvc + controlled `StaticMessageSource` + `GlobalExceptionHandler`). Unit coverage also exists on `MessageServiceTest` and `EnglishMessageFallbackTest`.

### Localized validation error responses (mandatory)

**Add localized validation error responses.**

Per SKB §8.4 (localized validation messages), §9.5 (consistent error codes / safe errors), §15.2 (`ApiError`), and §15.4 (validation errors in `GlobalExceptionHandler`):

| Piece | Behavior |
|-------|----------|
| Trigger | `MethodArgumentNotValidException`, `ConstraintViolationException` |
| `error.code` | Always `validation.failed` (`ErrorCodes.VALIDATION_FAILED`) |
| `error.message` | Localized via `MessageService` using `error.validation.failed` and the **request locale** |
| `error.messageAr` | Always the Arabic catalog text for `error.validation.failed` |
| `error.fieldErrors[]` | Each field has `field`, `code` (constraint), `message` localized when a catalog mapping exists |
| HTTP status | `400 Bad Request` |
| Locale source | `RequestContext.locale`, else `Accept-Language` |
| Fallback | English when Arabic (or other non-EN) field/top-level text is missing (`MessageService`) |

Field message resolution order (`ValidationErrorLocalizer`):

1. If the validator default message is already a catalog key (`validation.*` / `jakarta.validation.*`), resolve it for the request locale  
2. Else map common constraint codes (`NotBlank`, `Email`, `NoControlCharacters`, …) to application keys  
3. Else use the validator’s default message  
4. Else `error.field.invalid`

Implementation: `GlobalExceptionHandler` + `ValidationErrorLocalizer` + `MessageService`.

Example (Arabic request):

```json
{
  "success": false,
  "error": {
    "code": "validation.failed",
    "message": "فشل التحقق من صحة البيانات.",
    "messageAr": "فشل التحقق من صحة البيانات.",
    "fieldErrors": [
      { "field": "name", "code": "NotBlank", "message": "يجب ألا يكون فارغاً" }
    ]
  },
  "meta": { "locale": "ar", "direction": "RTL", "requestId": "…" }
}
```

### Localized access denied responses (mandatory)

**Add localized access denied responses.**

Per SKB §8.4 (localized error messages), §9.3 (authorization), §9.5 (consistent error codes), §15.2 (`ApiError`), and §15.4 (`GlobalExceptionHandler` — access denied):

| Piece | Behavior |
|-------|----------|
| Trigger | `AccessDeniedException` (and equivalent authorization denials mapped to this handler) |
| `error.code` | Always `security.access_denied` (`ErrorCodes.SECURITY_ACCESS_DENIED`) |
| `error.message` | Localized via `MessageService` using `error.access.denied` and the **request locale** |
| `error.messageAr` | Always the Arabic catalog text for `error.access.denied` |
| HTTP status | `403 Forbidden` |
| Locale source | `RequestContext.locale`, else `Accept-Language` |
| Fallback | English when Arabic text is missing (`MessageService`) |
| Safety | Do **not** echo internal permission codes, stack traces, or sensitive scope details in the public message |

Helpers (for services that need finer copy without changing the stable API code):

- `AccessDeniedErrorLocalizer.permissionDeniedMessage` → `security.permission.denied`
- `AccessDeniedErrorLocalizer.scopeDeniedMessage` → `security.scope.denied`

Implementation: `GlobalExceptionHandler` + `AccessDeniedErrorLocalizer` + `MessageService`.

Example (Arabic request):

```json
{
  "success": false,
  "error": {
    "code": "security.access_denied",
    "message": "تم رفض الوصول.",
    "messageAr": "تم رفض الوصول."
  },
  "meta": { "locale": "ar", "direction": "RTL", "requestId": "…" }
}
```

### Localized not-found-or-access-denied responses (mandatory)

### NotFoundOrAccessDeniedException (mandatory)

**Add `NotFoundOrAccessDeniedException`.**

Per SKB §9.3 (scopes / least privilege), §13.5 (scoped repository access), §8.4 (localized errors), §9.5 (consistent codes; safe errors), and §15.2–§15.4:

Services throw `NotFoundOrAccessDeniedException` when a scoped resource is not visible to the caller. Prefer a **single client-facing outcome** — do not reveal whether the id is missing vs the caller lacks access (anti-enumeration).

| Piece | Behavior |
|-------|----------|
| Trigger | `NotFoundOrAccessDeniedException` (services throw when a scoped read/update is not visible) |
| `error.code` | Always `resource.not_found_or_access_denied` (`ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED`) |
| `error.message` | Localized via request locale for `resolvedMessageKey()` |
| `error.messageAr` | Always Arabic catalog text for the same message key |
| HTTP status | `404 Not Found` |
| Generic catalog key | `error.not_found_or_access_denied` |
| Resource-specific keys | `{resource}.not_found_or_access_denied` (e.g. `order.not_found_or_access_denied`) when present; otherwise fall back to the generic key |
| Locale source | `RequestContext.locale`, else `Accept-Language` |
| Fallback | English when Arabic missing (`MessageService`); generic key when domain key missing |
| Safety | Do **not** echo whether the row exists, permission codes, SQL, or stack traces |

Factories:

- `NotFoundOrAccessDeniedException.generic()`
- `NotFoundOrAccessDeniedException.forResource("order")` (resource token: lowercase snake_case)
- `NotFoundOrAccessDeniedException.forMessageKey("order.not_found_or_access_denied")`
- `resolvedMessageKey()` — explicit key, else `{resource}.not_found_or_access_denied`, else generic

Implementation: `GlobalExceptionHandler` + `NotFoundOrAccessDeniedErrorLocalizer` + `MessageService`.

Also covered as: **Add localized not-found-or-access-denied responses.**

Example (Arabic, order resource):

```json
{
  "success": false,
  "error": {
    "code": "resource.not_found_or_access_denied",
    "message": "لم يتم العثور على الطلب أو لا تملك صلاحية الوصول.",
    "messageAr": "لم يتم العثور على الطلب أو لا تملك صلاحية الوصول."
  },
  "meta": { "locale": "ar", "direction": "RTL", "requestId": "…" }
}
```

### Localized upload error responses (mandatory)

### UploadException (mandatory)

**Add `UploadException`.**

Per SKB §8.9 (file name / upload validation), §9.5 (consistent codes; safe errors), §15.2–§15.4 (`ApiError`, upload exception), and §27 (File module):

Services throw `UploadException` when file size, type, extension, content signature, virus scan, filename sanitization, storage, or completion checks fail. This is distinct from Bean Validation of request DTOs and from authorization denials.

| Piece | Behavior |
|-------|----------|
| Trigger | `UploadException` |
| `error.code` | Always `upload.failed` (`ErrorCodes.UPLOAD_FAILED`) |
| `error.message` | Localized via request locale for `resolvedMessageKey()` |
| `error.messageAr` | Always Arabic catalog text for the same message key |
| HTTP status | `400 Bad Request` |
| Generic catalog key | `error.upload.failed` |
| Reason-specific keys | e.g. `upload.file.too_large`, `upload.file.type_not_allowed`, `upload.file.scan_failed` (when present; otherwise fall back to the generic key) |
| Locale source | `RequestContext.locale`, else `Accept-Language` |
| Fallback | English when Arabic missing (`MessageService`); generic key when reason-specific key missing |
| Safety | Do **not** echo storage keys, filesystem paths, scan engine internals, or raw filenames that may contain control characters |

Factories / reasons:

- `UploadException.generic()`
- `UploadException.of(UploadFailureReason.FILE_TOO_LARGE)` / `tooLarge()`, `typeNotAllowed()`, `extensionNotAllowed()`, `signatureMismatch()`, `scanFailed()`, `scanPending()`, `nameInvalid()`, `storageFailed()`, `downloadDenied()`
- `UploadException.forMessageKey("upload.file.too_large")`
- `resolvedMessageKey()` — explicit key, else reason key, else generic

Implementation: `GlobalExceptionHandler` + `UploadErrorLocalizer` + `MessageService`.

Also covered as: **Add localized upload error responses.**

Example (Arabic, file too large):

```json
{
  "success": false,
  "error": {
    "code": "upload.failed",
    "message": "يتجاوز الملف الحد الأقصى المسموح للحجم.",
    "messageAr": "يتجاوز الملف الحد الأقصى المسموح للحجم."
  },
  "meta": { "locale": "ar", "direction": "RTL", "requestId": "…" }
}
```

### Localized rate-limit error responses (mandatory)

### RateLimitException (mandatory)

**Add `RateLimitException`.**

Per SKB §9.2 (login/OTP throttling), §9.5 (consistent codes; safe errors), and §15.2–§15.4 (`ApiError`, rate limit exception):

Services and filters throw `RateLimitException` when login, OTP, public form, file upload, password reset, or other throttled endpoints exceed allowed rates. This is distinct from authentication failures and business-rule violations.

| Piece | Behavior |
|-------|----------|
| Trigger | `RateLimitException` |
| `error.code` | Always `rate_limit.exceeded` (`ErrorCodes.RATE_LIMIT_EXCEEDED`) |
| `error.message` | Localized via request locale for `resolvedMessageKey()` |
| `error.messageAr` | Always Arabic catalog text for the same message key |
| HTTP status | `429 Too Many Requests` |
| Generic catalog key | `error.rate_limit.exceeded` |
| Category-specific keys | e.g. `rate_limit.login`, `rate_limit.otp`, `rate_limit.public_form`, `rate_limit.file_upload`, `rate_limit.password_reset`, `rate_limit.generic` (when present; otherwise fall back to the generic key) |
| Locale source | `RequestContext.locale`, else `Accept-Language` |
| Fallback | English when Arabic missing (`MessageService`); generic key when category-specific key missing |
| Safety | Do **not** echo internal rate-limit bucket keys, raw IP/device fingerprints, remaining counters that aid abuse, or stack traces |

Factories / categories:

- `RateLimitException.generic()`
- `RateLimitException.of(RateLimitCategory.LOGIN)` / `login()`, `otp()`, `publicForm()`, `fileUpload()`, `passwordReset()`, `genericRetry()`
- `RateLimitException.forMessageKey("rate_limit.otp")`
- `resolvedMessageKey()` — explicit key, else category key, else generic

Implementation: `GlobalExceptionHandler` + `RateLimitErrorLocalizer` + `MessageService`.

Also covered as: **Add localized rate-limit error responses.**

Example (Arabic, OTP throttled):

```json
{
  "success": false,
  "error": {
    "code": "rate_limit.exceeded",
    "message": "طلبات رمز التحقق كثيرة جداً. يُرجى المحاولة لاحقاً.",
    "messageAr": "طلبات رمز التحقق كثيرة جداً. يُرجى المحاولة لاحقاً."
  },
  "meta": { "locale": "ar", "direction": "RTL", "requestId": "…" }
}
```

### Localized integration error responses (mandatory)

### IntegrationException (mandatory)

**Add `IntegrationException`.**

Per SKB §9.5 (consistent codes; safe errors), §15.2–§15.4 (`ApiError`, integration exception), and §28 (Integration module):

Services throw `IntegrationException` when an external provider is unavailable or times out, a webhook signature is invalid or duplicated, or an outbox delivery is scheduled for retry. This is distinct from Bean Validation, authorization denials, and domain business-rule violations.

| Piece | Behavior |
|-------|----------|
| Trigger | `IntegrationException` |
| `error.code` | Always `integration.error` (`ErrorCodes.INTEGRATION_ERROR`) |
| `error.message` | Localized via request locale for `resolvedMessageKey()` |
| `error.messageAr` | Always Arabic catalog text for the same message key |
| HTTP status | `502 Bad Gateway` |
| Generic catalog key | `error.integration.error` |
| Reason-specific keys | e.g. `integration.provider.unavailable`, `integration.provider.timeout`, `integration.webhook.invalid_signature`, `integration.webhook.duplicate`, `integration.outbox.retry_scheduled` (when present; otherwise fall back to the generic key) |
| Locale source | `RequestContext.locale`, else `Accept-Language` |
| Fallback | English when Arabic missing (`MessageService`); generic key when reason-specific key missing |
| Safety | Do **not** echo provider secrets, raw webhook bodies, signatures, internal account ids, SQL, or stack traces |

Factories / reasons:

- `IntegrationException.generic()`
- `IntegrationException.of(IntegrationFailureReason.PROVIDER_UNAVAILABLE)` / `providerUnavailable()`, `providerTimeout()`, `webhookInvalidSignature()`, `webhookDuplicate()`, `outboxRetryScheduled()`
- `IntegrationException.forMessageKey("integration.provider.timeout")`
- `resolvedMessageKey()` — explicit key, else reason key, else generic

Implementation: `GlobalExceptionHandler` + `IntegrationErrorLocalizer` + `MessageService`.

Also covered as: **Add localized integration error responses.**

Example (Arabic, provider unavailable):

```json
{
  "success": false,
  "error": {
    "code": "integration.error",
    "message": "مزود الخدمة الخارجي غير متاح مؤقتاً.",
    "messageAr": "مزود الخدمة الخارجي غير متاح مؤقتاً."
  },
  "meta": { "locale": "ar", "direction": "RTL", "requestId": "…" }
}
```

### Production never returns stack traces (mandatory)

**Ensure production never returns stack traces.**

Per SKB §15.4 (Production: never expose stack trace) and §9.5 (safe error responses):

| Layer | Rule |
|-------|------|
| Spring Boot `server.error` | `include-stacktrace: never`, `include-exception: false` (base `application.yml` + explicit `application-production.yml` / staging) |
| `GlobalExceptionHandler` | Builds `ApiError` from catalogs / localizers only; unexpected errors log stack **server-side**, client gets `internal.error` catalog text |
| `ApiError` | No stack-trace field; never put frames or `Caused by` in `message` / `messageAr` / `details` |
| Forbidden in client JSON | `at com.…`, `Caused by:`, multi-line stack dumps, raw exception class dumps for unexpected errors |

Stacks may appear only in **server logs** (structured logging), never in the HTTP body for production clients.

### Production never returns SQL errors (mandatory)

**Ensure production never returns SQL errors.**

Per SKB §15.2 (`ApiError`: do not reveal SQL errors) and §9.5 (safe error responses):

| Layer | Rule |
|-------|------|
| Spring Boot `server.error` | `include-message: never`, `include-exception: false` (base `application.yml` + explicit production/staging) so default error pages never echo JDBC/PSQL text |
| `GlobalExceptionHandler` | Dedicated handlers for `DataAccessException`, `SQLException`, and `PersistenceException` return catalog `internal.error` only; unexpected path also never echoes exception text |
| `ApiError` | No SQL field; never put SQL statements, constraint names, table/column names, bind parameters, or vendor codes in `message` / `messageAr` / `details` |
| Forbidden in client JSON | `SELECT`/`INSERT`/`UPDATE`/`DELETE` fragments from failures, `PSQLException`, `ERROR: relation …`, `duplicate key value`, `could not extract ResultSet`, raw SQLState codes as the user message |

SQL and vendor diagnostics may appear only in **server logs**, never in the HTTP body for production clients.

### Production never returns token contents (mandatory)

**Ensure production never returns token contents.**

Per SKB §15.2 (`ApiError`: do not reveal token contents) and §9.5 / §10.2 (safe errors; logs must not store tokens — client body likewise):

| Layer | Rule |
|-------|------|
| Spring Boot `server.error` | `include-message: never`, `include-exception: false` so default error pages never echo Bearer/JWT material from exception text |
| `GlobalExceptionHandler` | `AuthenticationException` and `JwtException` → catalog `security.authentication_failed` only; unexpected failures → catalog `internal.error` only — never exception text that embeds tokens |
| `ApiError` | Never put access/refresh/JWT compact form, Bearer strings, OTP values, or password-reset token **values** in `message` / `messageAr` / `details` |
| i18n catalogs | Auth copy may say “token” as a concept (e.g. invalid session); must never interpolate the secret value |
| Forbidden in client JSON | `eyJ…` JWT segments, `Bearer eyJ…`, raw refresh tokens, OTP digit sequences from exceptions, signed URL secrets, API keys masquerading as tokens in error text |

Token **values** must never appear in the HTTP body for production clients. Success paths that intentionally issue tokens (login response) are out of scope for this error-envelope rule.

### Production never returns internal secret references (mandatory)

**Ensure production never returns internal secret references.**

Per SKB §15.2 (`ApiError`: do not reveal internal secrets) and §9.5 / §10.2 / §11.1 (safe errors; no production secrets in client-visible surfaces):

| Layer | Rule |
|-------|------|
| Spring Boot `server.error` | `include-message: never`, `include-exception: false` so default error pages never echo passwords, ARNs, keys, or connection strings from exception text |
| `GlobalExceptionHandler` | All failure paths build `ApiError` from catalogs / localizers only (`catalogApiError`, category localizers, `safeInternalError`) — never `exception.getMessage()` |
| `ApiError` | Never put secret-manager ARNs/paths, KMS key ARNs, raw passwords, credentialed JDBC URLs, API keys, private-key PEM, cloud access-key ids, or webhook signing secrets in client fields |
| Domain exceptions | `IntegrationException` and peers localize via catalog keys only; do not put secret refs in client-facing detail |
| Forbidden in client JSON | `arn:aws:secretsmanager:…`, `arn:aws:kms:…`, `password=…` / `PWD=…` in URLs, `AKIA…` access keys, `-----BEGIN … PRIVATE KEY-----`, `sk_live_…` / `api_key=…`, `/run/secrets/…`, `secrets/production/…` |

Internal secret **values and references** must never appear in the HTTP error body for production clients. Configuration and secret managers remain server-side only.

### GlobalExceptionHandler SKB v3 coverage (mandatory)

**Update `GlobalExceptionHandler` to handle all SKB v3 exception types.**

Per SKB §15.4, the handler must map every listed exception group to a safe `ApiResponse` / `ApiError` envelope (with `meta.requestId`, locale, and direction). Never expose stack traces, SQL, tokens, or internal secret references.

| SKB §15.4 type | Trigger | HTTP | `error.code` |
|----------------|---------|------|--------------|
| Validation errors | `MethodArgumentNotValidException`, `ConstraintViolationException` | 400 | `validation.failed` |
| Access denied | `AccessDeniedException` | 403 | `security.access_denied` |
| Authentication failure | `AuthenticationException` (+ subclasses), `JwtException` | 401 | `security.authentication_failed` (catalog only; **never token contents** — SKB §15.2) |
| Not found | `NotFoundOrAccessDeniedException` (preferred anti-enumeration not-found) | 404 | `resource.not_found_or_access_denied` |
| Business rule exception | `BusinessRuleException` | 422 | `business.rule_violation` |
| Integration exception | `IntegrationException` | 502 | `integration.error` |
| Upload exception | `UploadException` | 400 | `upload.failed` |
| Rate limit exception | `RateLimitException` | 429 | `rate_limit.exceeded` |
| Unexpected exception | any other `Exception` | 500 | `internal.error` |

Additional safe mapping:

| Trigger | HTTP | `error.code` |
|---------|------|--------------|
| `IllegalArgumentException` | 400 | `request.invalid` (catalog message only; no raw exception text) |
| `DataAccessException`, `SQLException`, `PersistenceException` | 500 | `internal.error` (catalog only; **never SQL** — SKB §15.2) |

Implementation: `com.ikal.ops.common.exception.GlobalExceptionHandler` + category localizers / `MessageService`.

### BusinessRuleException (mandatory)

**Add `BusinessRuleException`.**

Per SKB §13.1–§13.2 (entities/services protect invariants), §8.4 (localized errors), §9.5 (consistent codes), and §15.2–§15.4 (`ApiError`, business rule exception):

Services throw `BusinessRuleException` when a domain rule fails (invalid state transition, duplicate code, client-provided totals, empty order, payment state, …). This is **not** Bean Validation of request shape and **not** authorization.

| Piece | Behavior |
|-------|----------|
| Trigger | `BusinessRuleException` |
| `error.code` | Always `business.rule_violation` (`ErrorCodes.BUSINESS_RULE_VIOLATION`) |
| `error.message` | Localized via request locale for the resolved catalog key |
| `error.messageAr` | Always Arabic catalog text for the same message key |
| HTTP status | `422 Unprocessable Entity` |
| Generic catalog key | `error.business.rule_violation` |
| Violation-specific keys | e.g. `business.state.invalid_transition`, `business.pricing.client_total_rejected`, `business.order.empty` (when present; otherwise fall back to the generic key) |
| Locale source | `RequestContext.locale`, else `Accept-Language` |
| Fallback | English when Arabic missing (`MessageService`); generic key when violation-specific key missing |
| Safety | Do **not** echo internal stack traces, SQL, or secrets |

Factories / violations:

- `BusinessRuleException.generic()`
- `BusinessRuleException.of(BusinessRuleViolation.INVALID_TRANSITION)` / `invalidTransition()`, `alreadyActive()`, `duplicateCode()`, `clientTotalRejected()`, `orderEmpty()`, `paymentNotVerified()`, …
- `BusinessRuleException.forMessageKey("business.order.empty")`

Implementation: `GlobalExceptionHandler` + `BusinessRuleErrorLocalizer` + `MessageService`.

Example (Arabic, invalid transition):

```json
{
  "success": false,
  "error": {
    "code": "business.rule_violation",
    "message": "هذا الانتقال في الحالة غير مسموح.",
    "messageAr": "هذا الانتقال في الحالة غير مسموح."
  },
  "meta": { "locale": "ar", "direction": "RTL", "requestId": "…" }
}
```

### Pagination request and response utilities (mandatory)

**Add pagination request and response utilities.**

Per SKB §9.5 (pagination limits) and §13.4 (DTO patterns), list/search endpoints use shared pagination types in `com.ikal.ops.common.api`:

| Type | Role |
|------|------|
| `PaginationRequest` | Zero-based `page` + `size` request utility; defaults, validation, `offset()`, `toPageable()` |
| `PageResponse<T>` | Paginated `content` list of **DTOs** plus `page`, `size`, `totalElements`, `totalPages`, `first`, `last`, `empty`, `hasNext`, `hasPrevious` |

#### Request (`PaginationRequest`)

| Parameter | Default | Rules |
|-----------|---------|--------|
| `page` | `0` | Must be `>= 0` |
| `size` | `20` (`DEFAULT_PAGE_SIZE`) | Must be `>= 1` and `<= 100` (`MAX_PAGE_SIZE`) |

Factories / helpers:

- `PaginationRequest.of(page, size)` — nulls → defaults; invalid values → `IllegalArgumentException` (maps to `request.invalid` via handler)
- `PaginationRequest.defaults()`
- `offset()` / `offsetAsLong()` — `page * size`
- `toPageable()` — Spring Data `Pageable` (unsorted; sorting allowlist is a separate concern)
- `validate(page, size)` — same rules without boxing defaults

#### Response (`PageResponse<T>`)

Envelope shape (as `ApiResponse.data`):

```json
{
  "success": true,
  "data": {
    "content": [ /* response DTOs only — never JPA entities */ ],
    "page": 0,
    "size": 20,
    "totalElements": 42,
    "totalPages": 3,
    "first": true,
    "last": false,
    "empty": false,
    "hasNext": true,
    "hasPrevious": false
  },
  "meta": { "requestId": "…", "locale": "en", "direction": "LTR", "timestamp": "…" }
}
```

Factories / helpers:

- `PageResponse.of(content, page, size, totalElements)`
- `PageResponse.of(content, paginationRequest, totalElements)`
- `PageResponse.emptyPage()` / `PageResponse.emptyPage(request)`
- `PageResponse.from(springPage)` / `PageResponse.from(springPage, mapper)`
- `pageResponse.map(mapper)`
- `PageResponse.totalPages(size, totalElements)`

Rules:

- Controllers return `ApiResponse<PageResponse<Dto>>`, never raw entity lists.
- Prefer composing module search requests with `PaginationRequest` rather than re-implementing page/size.
- Sort allowlists may extend these utilities separately.

### Maximum page-size enforcement (mandatory)

**Add maximum page-size enforcement.**

Per SKB §9.5 (pagination limits): clients must not pull unbounded or excessively large pages.

| Piece | Behavior |
|-------|----------|
| Policy | **Reject** oversized `size` / `limit` — do **not** silently clamp |
| Default max | `100` (`PageSizeEnforcer.DEFAULT_MAX_PAGE_SIZE` / `PaginationRequest.MAX_PAGE_SIZE`) |
| Default size | `20` when omitted |
| Config | `ikal.api.pagination.max-page-size` / `default-page-size` (env: `IKAL_API_MAX_PAGE_SIZE`) |
| Core utility | `PageSizeEnforcer.enforce` / `enforceDefault` / `enforceLimit` / `isWithinLimit` |
| Request utility | `PaginationRequest` construction and `of(...)` call `PageSizeEnforcer` |
| Bean Validation | `@MaxPageSize` on Integer/`int` size or limit DTO fields (`validation.max_page_size`) |
| Spring bean | `PageSizeEnforcer` from `PaginationConfiguration` + `PaginationProperties` |
| Invalid size | `IllegalArgumentException` → HTTP 400 `request.invalid` (catalog message only) |

Examples:

```java
// Service / shared request
PageSizeEnforcer.enforceDefault(size);           // reject if size > 100 or size < 1
PaginationRequest.of(page, size);                // same rules + defaults

// DTO field
public record SearchRequest(
    @MaxPageSize Integer size
) {}
```

```yaml
ikal:
  api:
    pagination:
      max-page-size: 100
      default-page-size: 20
```

### Sorting allowlist utilities (mandatory)

**Add sorting allowlist utilities.**

Per SKB §9.5 (safe list endpoints) and security hygiene: clients must not choose arbitrary `ORDER BY` columns (SQL injection, sort-by-secret-field). Only **allowlisted** API field names may be used.

| Type | Role |
|------|------|
| `SortAllowlist` | Per-endpoint allowlist + default sort; resolve client `sort` / `direction` |
| `AllowedSortField` | API name → internal property/column mapping (safe identifiers only) |
| `ResolvedSort` | Validated field + direction; `toSpringSort()` / `toSqlOrderBy()` |
| `SortDirection` | `ASC` / `DESC` parsing |

#### Rules

| Rule | Behavior |
|------|----------|
| Allowlist only | Unknown sort fields → `IllegalArgumentException` (HTTP 400 `request.invalid`) |
| Reject, do not ignore | Invalid field is an error (not silently replaced) |
| Default sort | Null/blank client field → allowlist default |
| Direction | `ASC` / `DESC` (case-insensitive); blank → `ASC` |
| Multi-sort | Comma-separated fields (`createdAt,nameEn`); each must be allowlisted; max clauses configurable (default 3) |
| Identifier safety | API and property names: `[A-Za-z][A-Za-z0-9_]*` only |
| SQL | Use `ResolvedSort.toSqlOrderBy()` only after allowlist resolution — never concatenate raw client input |
| Spring Data | `SortAllowlist.toPageable(pagination, sort, direction)` or `PaginationRequest.toPageable(resolvedSort)` |

#### Example

```java
private static final SortAllowlist BRAND_SORT = SortAllowlist.builder()
    .allow("createdAt", "created_at")
    .allow("nameEn", "name_en")
    .allow("nameAr", "name_ar")
    .defaultSort("createdAt", SortDirection.DESC)
    .build();

// In service / controller mapping:
ResolvedSort sort = BRAND_SORT.resolve(request.sort(), request.direction());
Pageable pageable = BRAND_SORT.toPageable(PaginationRequest.of(page, size), request.sort(), request.direction());
```

Sensitive columns (passwords, tokens, secret refs, raw PII used only for internal keys) must **never** appear on an allowlist.

### Money value validation utilities (mandatory)

**Add money value validation utilities.**

Per SKB §34.4 (`numeric(19, 4)`) and [Money Column Standards](../database/MONEY_COLUMN_STANDARDS.md):

| Piece | Role |
|-------|------|
| `MoneyConstants` | Scale **4**, precision **19**, `HALF_UP` rounding, scale-4 zero |
| `MoneyValues` | Validate / normalize / parse money `BigDecimal` amounts; basic add/subtract/multiply |
| `@ValidMoney` | Bean Validation on request DTO money fields |

| Rule | Behavior |
|------|----------|
| Type | `BigDecimal` only — never `double` / `float` |
| Scale | At most 4 decimal places on input validation |
| Precision | Must fit `numeric(19, 4)` |
| Sign | Non-negative by default; `@ValidMoney(allowNegative = true)` / `requireSigned` for adjustments |
| API errors | Invalid construction via `MoneyValues.require*` → `IllegalArgumentException` → `request.invalid`; Bean Validation → `validation.failed` |

```java
@NotNull
@ValidMoney
BigDecimal unitPrice;
```

### Currency validation for SAR-first behavior (mandatory)

**Add currency validation for SAR-first behavior.**

Per SKB §18.1 (company `defaultCurrency = SAR`), §34.4 (ISO currency, default SAR), and [Money Column Standards](../database/MONEY_COLUMN_STANDARDS.md):

| Piece | Role |
|-------|------|
| `CurrencyCodes` | `SAR` default constant, ISO well-formed / JDK ISO 4217 checks |
| `Currencies` | SAR-first `resolve`, `requireValidIso`, `resolveSarFirst`, `requireSar` |
| `@ValidCurrency` | Request DTO validation (`sarOnly`, `sarFirstSupportedOnly`) |

| Rule | Behavior |
|------|----------|
| Default | **`SAR`** when currency omitted (`Currencies.resolve`) |
| Format | Exactly 3 letters, normalized uppercase |
| ISO | Must be known ISO 4217 alphabetic code |
| SAR-first MVP | `resolveSarFirst` / `@ValidCurrency(sarFirstSupportedOnly = true)` → **SAR only** |
| Errors | `IllegalArgumentException` → `request.invalid`; Bean Validation → `validation.failed` |

```java
@NotBlank
@ValidCurrency
String currency;

// Service:
String code = Currencies.resolve(request.currency()); // null/blank → SAR
```

### Timezone constants for Asia/Riyadh (mandatory)

**Add timezone constants for Asia/Riyadh.**

Per SKB §18.1 (company `timezone = Asia/Riyadh`) and [Timestamp Standards](../database/TIMESTAMP_STANDARDS.md):

| Piece | Role |
|-------|------|
| `IkalTimeZones.ASIA_RIYADH_ID` | Canonical IANA id `"Asia/Riyadh"` |
| `IkalTimeZones.ZONE_ASIA_RIYADH` | Shared `ZoneId` instance |
| `IkalTimeZones.ZONE_UTC` | Technical/API instant storage |
| `resolve` / `requireValid` | Blank → Riyadh; invalid IANA rejected |

API `meta.timestamp` remains an **UTC** `Instant`. Clients may convert with Riyadh for display; company profile `timezone` defaults to Asia/Riyadh via these constants.

```java
ZoneId business = IkalTimeZones.defaultBusinessZone(); // Asia/Riyadh
ZonedDateTime local = IkalTimeZones.toRiyadh(Instant.now());
```

## Versioning

The initial API version is `v1`.

Breaking API changes require:

- Versioning decision
- OpenAPI update
- Frontend compatibility review
- Migration/release notes

## Required Endpoint Security

Every protected endpoint must enforce:

- Authentication
- Permission
- Object scope
- Object state rule
- Audit when required

Controllers delegate enforcement to services and access-policy helpers.
