# ROUTE-CONTRACT-001: Route-to-Contract Traceability

- Status: Adopted
- Action: A-006
- Recorded date: 2026-08-01
- Authority: Public SPA Knowledge Base sections 7 and 9; Appendix A
- Contract rule: Exact operation IDs, DTO fields, cache policies, and stable errors remain provisional until recorded from the approved release OpenAPI manifest.
- Known mismatches and coding constraints: `CONTRACT_NOTE-001-KB-BACKEND-MISMATCHES.md`.

| Route ID | SPA path | Read/write | Canonical public contract | Readiness and gate | Owning feature |
|---|---|---|---|---|---|
| PUB-01 | `/` | Read | `GET /api/v1/public/pages/home`; `GET /api/v1/public/brands` | Partial; freeze banner projection; offers prohibited | `public-content` |
| PUB-02 | `/about` | Read | `GET /api/v1/public/pages/about` | Approved bilingual content required | `public-content` |
| PUB-03 | `/brands` | Read | `GET /api/v1/public/brands` | Active database records only | `brand` |
| PUB-04 | `/brands/:brandCode` | Read | `GET /api/v1/public/brands/{brandCode}`; approved public brand-menu projection | Omit locations/hours without a public outlet contract | `brand` |
| PUB-05 | `/services` | Read | `GET /api/v1/public/pages/services` | Approved bilingual content required | `public-content` |
| PUB-06 | `/contact` | Read/write | `GET /api/v1/public/pages/contact`; `POST /api/v1/public/contact-messages` | Production write blocked pending CAPTCHA, rate-limit, privacy, and replay evidence | `contact-form` |
| PUB-07 | `/careers` | Read | `GET /api/v1/public/jobs` | Active published jobs only | `job-search` |
| PUB-08 | `/careers/:jobId` | Read | `GET /api/v1/public/jobs/{id}` | Generic unavailable behavior for missing, closed, or unpublished jobs | `job` |
| PUB-09 | `/careers/:jobId/apply` | Write/private upload | Approved CV upload grant/completion operations; `POST /api/v1/public/job-applications` | Production blocked pending exact OpenAPI, CAPTCHA, private storage, malware scan, retention/privacy, and replay evidence | `cv-upload` / application form |
| PUB-13 | `/privacy` | Read | `GET /api/v1/public/legal-documents/{type}` | Qualified legal approval and current published version required | `legal-document` |
| PUB-14 | `/terms` | Read | `GET /api/v1/public/legal-documents/{type}` | Qualified legal approval and current published version required | `legal-document` |
| PUB-15 | `/cookies` | Read/local consent integration | Published legal-document projection plus approved consent integration | Conditional; activate only when approved tracking requires consent | `cookie-consent` |
| PUB-16 | `/faq` | Read | Approved Page FAQ projection or dedicated public FAQ projection | Partial; one authoritative projection must be frozen | `faq` |
| - | `*` | None/public-safe handling | No private or management contract | Generic not-found/unavailable state; no draft or cause disclosure | router/error boundary |

## Explicit no-contract routes

| Route ID | Feature | MVP rule |
|---|---|---|
| PUB-10 | Login/Register | No anonymous applicant contract; route absent |
| PUB-11 | Applicant Profile | No public API; route absent |
| PUB-12 | Application Status | No public API; route absent |

## Release traceability requirement

Before a route is contract-complete, its release manifest must record operation ID, method/path, access class, request/response types, cache policy, stable errors, frontend query key, owning route, test fixture, source commit, and OpenAPI SHA-256.
