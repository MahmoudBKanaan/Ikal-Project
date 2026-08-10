# Public API and Dev Integration Audit

- Record ID: PUBLIC-API-001
- Status: Inspected / Gaps recorded
- Actions: C-006 through C-011
- Inspection date: 2026-08-01
- Sources: Backend controllers, DTOs, request context, error handling, security/CORS configuration, dev seed SQL, running dev API, and database

## C-006 - Dependency classification

| Dependency/capability | Backend process startup | Retained read routes | Contact submission | Job Application without CV | KB-required Job Application with CV |
|---|---|---|---|---|---|
| PostgreSQL 16 | Mandatory | Mandatory | Mandatory | Mandatory | Mandatory |
| Redis 7 | Connection not required merely to create the process, but Redis-backed features degrade | Public reads generally do not require it | Mandatory: public-form rate limiting is fail-closed | Mandatory: job-application rate limiting is fail-closed | Mandatory: form and CV-upload rate limiting are fail-closed |
| Dev OIDC/JWK service | Not required for anonymous startup/health | Not required | Not required | Not required | Not required; needed for authenticated IFM/JWT scenarios |
| CAPTCHA provider | Not required; fallback bean exists | No | Not required when disabled; enabled without adapter fails closed | Same | Same |
| Private object storage adapter | Not required for startup | No | Yes when explicitly enabled | Yes | MinIO dev adapter provides signed upload/download and metadata verification |
| File scanner adapter | Not required for startup | No | No | No | Deterministic dev adapter makes ordinary fake CVs CLEAN and can simulate pending, rejected, and failure outcomes |
| Mail sink/provider | Not required | No | No confirmed dependency | No confirmed dependency | Optional notification concern, not submission dependency |
| Queue/broker | Not required | No | No | No | No committed Kafka/RabbitMQ dependency; database outbox tables do not make a broker a startup dependency |

Operationally, PostgreSQL is the mandatory startup dependency. Redis is mandatory for Contact and Job Application acceptance. Storage and deterministic scanner adapters are configured. No email sink or queue is required by the retained submission flows.

## C-007 - Dev CORS policy

`SecurityConfig` registers CORS for `/**` with:

- Methods: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS`.
- Request headers: `Authorization`, `Content-Type`, `Accept`, `Accept-Language`, `X-Request-Id`.
- Exposed response header: `X-Request-Id`.
- Credentials: only when cookie sessions are enabled.
- Preflight max age: 3600 seconds.
- Origin matching: exact configured origins; no wildcard.

The committed `application-dev.yml` default allowlist includes:

- `http://localhost:6002` - Management SPA
- `http://127.0.0.1:6002` - Management SPA loopback form
- `http://localhost:6001` - Public SPA
- `http://127.0.0.1:6001` - Public SPA loopback form

The committed defaults and `.env.dev.example` list both hostname forms for ports 6002 and 6001. A local `.env.dev` override is not loaded automatically unless the startup workflow imports it.

### Running-backend verification

Observed OPTIONS results on 2026-08-01:

| Origin | Result |
|---|---|
| `http://localhost:6001` | Configured; rerun audit against the current backend |
| `http://127.0.0.1:6001` | Configured; rerun audit against the current backend |
| `http://localhost:6002` | Configured; rerun audit against the current backend |
| `http://127.0.0.1:6002` | Configured; rerun audit against the current backend |

Therefore the configuration source supports the Public SPA origin, but the currently running backend was started with an override that does not. Public SPA browser integration is blocked until the backend is restarted with the documented dev CORS set and preflight is reverified.

## C-008 - Swagger/OpenAPI

Springdoc is enabled outside production with:

- Base document: `http://localhost:8080/api-docs` - authenticated.
- Swagger UI: `http://localhost:8080/swagger-ui.html` - authenticated.
- Intended anonymous public group: `http://localhost:8080/api-docs/ikal-public-api-v1`.
- Public group path selection: `/api/v1/public/**`.

No committed generated OpenAPI JSON/YAML artifact or generation script was found. The running public-group URL returned HTTP 500 during this audit with stable code `internal.error`. Therefore OpenAPI is configured but **not currently operational**, and operation IDs cannot be frozen from a generated contract yet.

## C-009 - Actual retained-route public operations

The following operations exist in backend controller code. Operation IDs are not asserted because the generated public OpenAPI currently fails.

| Method/path | Actual purpose | Retained SPA consumer | State |
|---|---|---|---|
| `GET /api/v1/public/pages/{slug}` | Published localized page and active content blocks | Home, About, Services, Contact content; potentially FAQ only if represented as page blocks | Implemented; canonical slugs/data incomplete |
| `GET /api/v1/public/brands` | Active public brand list | Home, Brands | Implemented |
| `GET /api/v1/public/brands/{brandCode}` | Public brand detail | Brand Detail | Implemented |
| `GET /api/v1/public/brands/{brandCode}/menu` | Public brand menu catalog | Brand Detail menu preview | Implemented |
| `GET /api/v1/public/menu-items/{id}` | Public menu item detail | Not required as a standalone retained SPA route | Implemented but not required by current route inventory |
| `POST /api/v1/public/contact-messages` | Submit Contact message | Contact | Implemented; Redis required; HTTP 201 |
| `GET /api/v1/public/jobs?query={text}` | List/search published jobs | Careers | Implemented; raw list, no public pagination/filter contract |
| `GET /api/v1/public/jobs/{id}` | Published job detail | Job Detail, Job Application context | Implemented |
| `POST /api/v1/public/job-applications/cv/upload-request` | Create CV upload grant | Job Application | Controller and dev MinIO adapter implemented; HTTP 201 requires a restarted backend with object storage enabled |
| `POST /api/v1/public/job-applications/cv/upload-request/{id}/complete` | Verify uploaded object and create pending file asset | Job Application | Controller implemented; dev storage metadata adapter missing |
| `POST /api/v1/public/job-applications` | Submit application | Job Application | Implemented; only CLEAN CV assets pass when CV is supplied |
| `GET /api/v1/public/legal-documents/{type}` | Current published localized legal document | Privacy, Terms, conditional Cookie | Implemented |

### Missing operations/projections required by retained routes

- No public FAQ list/search operation exists.
- Active FAQ rows are separate from page content and are not included by `PublicPageResponse`.
- No canonical mapping from route purpose/page type to page slug is enforced.
- No separate public banner operation exists; Home must rely on approved page blocks or a later contract.
- No public outlet/hours operation exists; Brand Detail must omit those fields.
- Public Careers returns `List<PublicJobResponse>` and supports only optional `query`; the KB's richer filters/pagination are not implemented.

## C-010 - Actual envelope and shared wire behavior

### Response envelope

```json
{
  "success": true,
  "data": {},
  "error": null,
  "meta": {
    "requestId": "uuid",
    "timestamp": "ISO-8601 instant",
    "locale": "en",
    "direction": "LTR"
  }
}
```

Failures set `success=false`, `data=null`, and provide:

```json
{
  "code": "stable.dot_code",
  "message": "localized request-language message",
  "messageAr": "Arabic catalog message",
  "details": [],
  "fieldErrors": [
    { "field": "fieldName", "code": "validation.code", "message": "message", "rejectedValue": null }
  ]
}
```

`X-Request-Id` is accepted when it is a valid UUID, generated otherwise, placed in metadata, and echoed as a response header. Correlation ID is maintained in request context/logging and echoed as `X-Correlation-Id`, but it is not part of `ApiMeta`.

### Locale handling

- Source: first `Accept-Language` range; quality factors after the first range are ignored.
- Normalization: lowercase with `_` converted to `-`.
- Missing, blank, or `*`: defaults to `en`.
- Arabic `ar`/`ar-*`: `direction=RTL`.
- English and other non-Arabic locales: `direction=LTR`.
- Public content, jobs, brands, and legal documents resolve localized display fields through the request locale with backend fallback behavior.

Live checks confirmed `meta.locale=en/direction=LTR` and `meta.locale=ar-sa/direction=RTL`.

### Pagination

The shared backend type is `PageResponse<T>` with `content`, zero-based `page`, `size`, `totalElements`, `totalPages`, `first`, `last`, `empty`, `hasNext`, and `hasPrevious`. Defaults are page 0 and size 20; the common maximum is 100 and oversized requests are rejected.

However, the actual retained public list operations for brands and jobs currently return raw lists, not `PageResponse`. Management-only response advice explicitly excludes `/api/v1/public/**`. The frontend must not assume public pagination metadata until the public contract changes.

### Standard stable error codes

| Code | Suggested HTTP status |
|---|---:|
| `validation.failed` | 400 |
| `request.invalid` | 400 |
| `request.body_too_large` | 413 |
| `security.authentication_failed` | 401 |
| `security.access_denied` | 403 |
| `resource.not_found` | 404 |
| `resource.not_found_or_access_denied` | 404 |
| `resource.conflict` | 409 |
| `business.rule_violation` | 422 |
| `integration.error` | 502 |
| `upload.failed` | 400 |
| `rate_limit.exceeded` | 429 |
| `internal.error` | 500 |

## C-011 - Page slugs and types

### Supported page-type values

The backend enum supports `HOME`, `ABOUT`, `BRANDS`, `SERVICES`, `CONTACT`, `CAREERS`, `FAQ`, `PRIVACY_POLICY`, `TERMS`, `COOKIE_POLICY`, `REFUND_POLICY`, and `DELIVERY_POLICY`.

The public page endpoint does **not** query by page type; it queries an arbitrary normalized slug. Consequently, page types do not establish actual public URLs.

### Observed dev data

| Purpose | Observed slug/type/status | Publicly usable now |
|---|---|---|
| Home | `dev-home` / `HOME` / `PUBLISHED` | Yes at `/pages/dev-home`, but not the expected canonical `home` slug |
| About | `dev-about` / `ABOUT` / `DRAFT` | No; public query returns generic 404 |
| Services | No row | No |
| Contact content | No row | No; write endpoint exists separately |
| FAQ page | No row | No |
| FAQ records | Two ACTIVE rows in `faqs` | No public projection exposes them |

Legal types accepted by the public endpoint are enum names case-insensitively with hyphens normalized to underscores. Retained legal values are `PRIVACY_POLICY`, `TERMS_AND_CONDITIONS`, and conditional `COOKIE_POLICY`. Current dev data has published `PRIVACY_POLICY` and draft `TERMS_AND_CONDITIONS`; no Cookie document was observed.

### Required decision

Canonical local page slugs for Home, About, Services, Contact, and FAQ are **not confirmed by the backend**. Freeze explicit slugs (recommended alignment: `home`, `about`, `services`, `contact`, `faq`) or add a type-based projection, update seed/publishing workflows, and provide a public FAQ projection before marking those routes ready.
