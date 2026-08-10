# MVP-ROUTES-001: Canonical MVP Route Inventory

- Status: Adopted / Frozen
- Action: A-003
- Recorded date: 2026-08-01
- Authority: Public SPA Knowledge Base sections 3 and 9; Appendix A
- Change control: Any route addition, removal, path change, disposition change, or API-boundary change requires an approved ADR.

The route IDs, purposes, MVP dispositions, and API boundaries are normative. The paths are the adopted React implementation paths and must remain stable after release.

| ID | Canonical path | Screen | MVP disposition | Readiness / launch gate |
|---|---|---|---|---|
| PUB-01 | `/` | Home | Core MVP | Partial; banner source must be approved; offers prohibited |
| PUB-02 | `/about` | About / Story | Core MVP | Ready subject to approved bilingual content |
| PUB-03 | `/brands` | Brands | Core MVP | Ready; active records are backend-driven |
| PUB-04 | `/brands/:brandCode` | Brand Detail | Core MVP | Partial; omit location/hours without an approved public outlet contract |
| PUB-05 | `/services` | Services | Core MVP | Ready subject to approved content |
| PUB-06 | `/contact` | Contact | Core MVP | Production write blocked pending CAPTCHA, rate-limit, and privacy approval |
| PUB-07 | `/careers` | Careers List | Core MVP | Ready; active published jobs only |
| PUB-08 | `/careers/:jobId` | Job Detail | Core MVP | Ready; generic unavailable response for missing, closed, or unpublished jobs |
| PUB-09 | `/careers/:jobId/apply` | Job Application | Core MVP | Production write blocked pending CAPTCHA, private storage, malware scanning, and privacy approval |
| PUB-13 | `/privacy` | Privacy Policy | Core MVP | Ready after qualified legal approval |
| PUB-14 | `/terms` | Terms and Conditions | Core MVP | Ready after qualified legal approval |
| PUB-15 | `/cookies` | Cookie Policy and Consent | Conditional MVP | Include only when approved tracking requires consent |
| PUB-16 | `/faq` | FAQ | Core MVP | Partial; authoritative backend projection must be frozen |
| - | `*` | Public-safe Not Found / Unavailable | Required shared state | Must not expose drafts, future features, or internal cause |

## Explicitly absent routes

PUB-10 Login/Register, PUB-11 Applicant Profile, and PUB-12 Application Status must not be registered in the MVP router. Direct requests resolve through the same public-safe not-found behavior.

## Routing invariants

- Direct deep links render without prior navigation.
- Back actions have a safe fallback when browser history is empty.
- Careers and FAQ state may use safe query parameters or route state, never PII.
- Missing/inactive brands and missing/closed/unpublished jobs use generic unavailable behavior.
- External destinations have accessible labels and safe failure behavior.

