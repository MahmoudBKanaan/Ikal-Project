# Public API

This guide documents the SKB v3 anonymous API used by Ikal public websites and other
approved public clients. The base path is `/api/v1/public`. These routes intentionally
allow anonymous access; all customer, management, HR, security, audit, and integration
data remains outside this contract.

## Protocol and compatibility

- Use HTTPS outside isolated local development.
- JSON is UTF-8 with `Content-Type: application/json`.
- API version `v1` is part of the path. Removing/renaming fields, changing enum meaning,
  or making an optional field required is a breaking change.
- Clients should send `Accept-Language: ar` or `Accept-Language: en`; regional variants
  such as `ar-SA` and `en-US` are supported.
- Clients may send valid `X-Request-Id` and `X-Correlation-Id` values. The response
  echoes/resolves them for support and tracing.
- Public clients do not send a bearer token for these endpoints.

## Response envelope

Every success uses the standard envelope:

```json
{
  "success": true,
  "data": {},
  "error": null,
  "meta": {
    "requestId": "dcbfeec0-cfca-4a47-b20f-29cd81714483",
    "timestamp": "2026-07-15T10:00:00Z",
    "locale": "en",
    "direction": "LTR"
  }
}
```

Failures set `success=false`, `data=null`, and return an `error` with a stable code,
localized safe message, Arabic message where defined, and bounded validation details.
Never parse English message text as a programmatic error code.

Common statuses are `200`, `201`, `400`, `404`, `415`, `422`, `429`, and safe `500`/
`503` responses. A `404` does not distinguish missing, inactive, unpublished, deleted,
or otherwise non-public data. `429` may include `Retry-After`.

## Localization

`Accept-Language` selects localized display fields:

| Header | `meta.locale` | `meta.direction` | Display fields |
| --- | --- | --- | --- |
| `ar`, `ar-SA` | normalized Arabic locale | `RTL` | Arabic, with approved fallback |
| `en`, `en-US` | normalized English locale | `LTR` | English, with approved fallback |
| missing/unsupported | `en` fallback | `LTR` | English fallback |

Brand/menu read DTOs may include explicit `nameEn`/`nameAr` fields plus a localized
`displayName`. Content, legal-document, and job DTOs return localized public fields.
Arabic search normalization is used only for matching; returned display text preserves
the authored value.

## Public content policy

Read endpoints expose only records that are currently public:

- active brands;
- active/published menus, categories, items, prices, modifiers, specifications, and
  applicable availability;
- published pages and current published legal documents;
- published active job posts.

Responses never expose customers, applicants, employees, unpublished drafts, inactive
brands/items/jobs, management notes, access scopes, audit data, integration payloads,
credentials, normalized search columns, or unnecessary internal IDs. Stable public
codes/slugs are used where the contract provides them.

## Endpoint summary

### Brands and menus

| Method and path | Response | Notes |
| --- | --- | --- |
| `GET /api/v1/public/brands` | `PublicBrandResponse[]` | Active brands only |
| `GET /api/v1/public/brands/{brandCode}` | `PublicBrandResponse` | Public code lookup; inactive/unknown is `404` |
| `GET /api/v1/public/brands/{brandCode}/menu` | `PublicMenuCatalogResponse` | Published active catalog for the brand |
| `GET /api/v1/public/menu-items/{id}` | `PublicMenuItemDetailResponse` | Public active item details, prices/options/availability |

`PublicBrandResponse` includes public brand code, English/Arabic names and descriptions,
localized display values, brand type, and positioning. Menu responses contain only
public menu/category/item projections. Prices are informational for browsing; order
pricing is recalculated authoritatively by the backend at checkout.

### Pages and legal documents

| Method and path | Response | Notes |
| --- | --- | --- |
| `GET /api/v1/public/pages/{slug}` | `PublicPageResponse` | Published page, localized title and safe content blocks |
| `GET /api/v1/public/legal-documents/{type}` | `PublicLegalDocumentResponse` | Current published version of requested type |

Page content contains `slug`, localized `title`, page type, publication time, and
sanitized public blocks. Legal documents contain type, version, localized title/body,
and publication time. Clients should display the returned version and must not cache a
legal document indefinitely without revalidation.

### Jobs and applications

| Method and path | Response | Notes |
| --- | --- | --- |
| `GET /api/v1/public/jobs` | `PublicJobResponse[]` | Published jobs; optional bounded `query` search |
| `GET /api/v1/public/jobs/{id}` | `PublicJobResponse` | Published job details |
| `POST /api/v1/public/job-applications` | Minimal submission receipt | Submit to a real published job |

Job responses contain the public job ID, localized title/description/requirements,
job type, and publication time. They never include applications or applicant data.

The application request accepts:

| Field | Required | Rule |
| --- | --- | --- |
| `jobPostId` | Yes | Must identify a published job |
| `applicantName` | Yes | Validated private free text, maximum 255 characters |
| `applicantEmail` | Yes | Valid email, maximum 255 characters |
| `applicantPhone` | Yes | Validated phone, maximum 50 characters |
| `cvFileId` | No | Must be an accessible, private `CV` file from the approved upload flow |
| `coverLetter` | No | Validated private free text, maximum 5000 characters |
| `captchaToken` | Environment policy | Required when CAPTCHA/Turnstile is enabled |

The receipt contains only application ID, job ID, initial `SUBMITTED` status, and
submission time. It does not echo PII or reveal existing applications.

### Private CV upload capability

| Method and path | Response | Notes |
| --- | --- | --- |
| `POST /api/v1/public/job-applications/cv/upload-request` | One-time upload grant | Validates published job, filename, MIME, size, CAPTCHA/rate limit |
| `POST /api/v1/public/job-applications/cv/upload-request/{id}/complete` | Scan-pending file receipt | Requires one-time completion token |

The upload request accepts `jobPostId`, `originalFilename`, `contentType`, `sizeBytes`,
and optional/configured `captchaToken`. The grant contains a short-lived private signed
upload URL, required headers, an opaque upload-request ID, and a one-time completion
token. Treat the URL and completion token as secrets and never log or persist them.

Completion accepts only `completionToken`. A successful receipt normally remains
`PENDING/PENDING` until malware scanning marks the asset `ACTIVE/CLEAN`. It cannot be
attached to an application before the File module's purpose, ownership, and scan checks
pass. See [File Upload Security](../security/FILE_UPLOAD_SECURITY.md).

### Contact messages

| Method and path | Response | Notes |
| --- | --- | --- |
| `POST /api/v1/public/contact-messages` | Minimal submission receipt (`201`) | Anonymous, rate-limited, CAPTCHA/honeypot protected |

The request accepts required `senderName` and `messageBody`, optional sender phone/email,
subject, source page/app, CAPTCHA token, and the `website` honeypot field. Automated
clients must leave `website` empty. Source fields are attribution hints, not authority.
The receipt contains only the message ID, server-owned status, and submission time; it
does not echo sender data or message content.

## Public form security

Contact, application, and CV upload routes apply stronger controls than public reads:

- endpoint- and IP-based rate limits;
- CAPTCHA/Turnstile verification when enabled (required in production policy);
- honeypot/anti-spam validation where defined;
- strict DTO size, email/phone, Unicode, control-character, and dangerous-markup checks;
- private PII storage and minimal receipts;
- safe duplicate behavior that does not reveal whether an email, phone, or applicant
  already exists;
- security events for repeated abuse without placing submitted PII in logs.

Default development limits are configuration values, not client entitlement. The broad
public ceiling defaults to 300 requests per minute per resolved client IP; contact forms
default to 5/hour, job applications 3/hour, and applicant CV upload 3/hour. Deployments
may lower them. Clients must handle `429` and must not attempt to bypass limits by
spoofing forwarded headers.

## Caching and freshness

Clients may cache successful public reads only according to actual response cache
headers and business freshness needs. Do not cache form submissions, signed upload
grants, completion tokens, errors containing validation context, or any private field.
Publication/deactivation must take effect without serving stale inactive content beyond
the explicitly approved cache policy.

## OpenAPI

When OpenAPI is enabled, the public group is `ikal-public-api-v1` and contains only
`/api/v1/public/**`. With the configured Springdoc path, its JSON is available at:

```text
/api-docs/ikal-public-api-v1
```

The public group has no global bearer security requirement. Production OpenAPI and
Swagger UI remain disabled unless explicitly approved. Generated schemas must preserve
write-only treatment for PII, CAPTCHA/completion credentials, filenames, and message
content, and must never include management or persistence DTOs.

## Client checklist

1. Use HTTPS, JSON UTF-8, and the `/api/v1/public` base path.
2. Send `Accept-Language` and render using `meta.direction`.
3. Use public codes/slugs where provided and treat `404` as generic unavailability.
4. Parse stable error codes, not localized text.
5. Respect `429`/`Retry-After` and never retry public writes blindly.
6. Do not calculate authoritative order totals from menu browse responses.
7. Keep applicant/contact PII out of URLs, logs, analytics, and client persistence.
8. Treat signed upload URLs and completion tokens as short-lived secrets.
9. Submit only scan-approved CV file IDs through the intended application flow.
10. Regenerate/review clients when the public OpenAPI contract changes.

