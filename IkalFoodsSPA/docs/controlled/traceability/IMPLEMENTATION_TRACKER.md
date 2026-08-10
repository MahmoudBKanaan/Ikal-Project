# Public SPA Implementation Tracker

- Status: Controlled
- Action: A-009
- Completion contract: During the current implementation phase, a tracker item is `Complete` only when every applicable route gate below passes and its dependencies support the final `Local Dev Operational` gate in `LOCAL_DEV_OPERATIONAL_CHECKLIST.md`. Code completion or mock-only behavior is insufficient.
- Current final gate: `Local Dev Operational`, not `Production Ready`.
- Allowed states: `Not started`, `Blocked`, `In progress`, `In review`, `Evidence pending`, `Complete`, `Not applicable`.

## Completion contract

An item may be marked `Complete` only when:

1. **Scope and contract** - It matches the frozen MVP disposition; uses release-OpenAPI-generated or verified types; introduces no duplicate ownership of backend business rules.
2. **UX states** - Applicable loading, empty/unavailable, error, offline, disabled, success, and rate-limit states pass; safe deep links and state restoration work.
3. **Content integrity** - No lorem ipsum, invented claims, unsupported hours/locations, offers, placeholder legal text, or mock production business content remains.
4. **Localization and accessibility** - Arabic RTL and English LTR pass; mirrored affordances, keyboard/focus, screen-reader semantics, contrast, text scaling, touch targets, and form-error announcements pass.
5. **Security and privacy** - Approved public contracts only; safe rich text; no secrets, PII, signed artifacts, or management access in bundles/logs/cache/analytics; applicable CSP, dependency, secret, abuse, upload, and privacy gates pass.
6. **SEO and delivery** - Applicable metadata/crawlability passes; dynamic brands/jobs are authoritative; unavailable routes leak no details; release evidence records commit, artifact digest, OpenAPI checksum, tests, accessibility, and approvals.
7. **Controlled records** - Applicable ADR/change record, route-contract traceability, approvals, and evidence links are current.

For local completion, these gates are evaluated against fake, resettable development data and real local backend APIs. Mocks may satisfy isolated component-test evidence but cannot satisfy route or local-operational completion. Production-only provider approval, legal activation, production credentials, production capacity, and production-release approval remain separate and must not be represented as locally complete.

Explicit dev adapters, test modes, or emulators may satisfy Contact and Job Application local acceptance when they run behind the real local backend API contract and their development-only status is documented. Every completion claim must also reproduce from a clean clone using the controlled local runbook.

PUB-10, PUB-11, and PUB-12 are complete only by verified absence from the router and public navigation. Offers are complete only by verified absence from Home and navigation.

## Dependency-order rule

A route cannot be marked `Complete` while its required local backend contract, deterministic seed data, or development adapter is absent. A conditional item may be `Not applicable` only when both the running development profile and a controlled decision prove that disposition.

## Route tracker

| ID | Route | Baseline readiness | Implementation state | Contract evidence | Test/a11y/security evidence | Approval/blocker | Completion |
|---|---|---|---|---|---|---|---|
| PUB-01 | Home | Partial | Not started | Pending | Pending | Banner projection | No |
| PUB-02 | About | Content approval required | Not started | Pending | Pending | Bilingual content | No |
| PUB-03 | Brands | Ready | Not started | Pending | Pending | - | No |
| PUB-04 | Brand Detail | Partial | Not started | Pending | Pending | Outlet/hours contract or omission | No |
| PUB-05 | Services | Content approval required | Not started | Pending | Pending | Bilingual content | No |
| PUB-06 | Contact | Write blocked | Not started | Pending | Pending | CAPTCHA/rate-limit/privacy | No |
| PUB-07 | Careers | Ready | Not started | Pending | Pending | - | No |
| PUB-08 | Job Detail | Ready | Not started | Pending | Pending | - | No |
| PUB-09 | Job Application | Write blocked | Not started | Pending | Pending | CAPTCHA/storage/scanner/privacy | No |
| PUB-13 | Privacy | Legal approval required | Not started | Pending | Pending | Published approved legal version | No |
| PUB-14 | Terms | Legal approval required | Not started | Pending | Pending | Published approved legal version | No |
| PUB-15 | Cookie | Conditional | Not started | Pending | Pending | Analytics/consent decision | No |
| PUB-16 | FAQ | Partial | Not started | Pending | Pending | Freeze projection | No |
| Shared | Not Found / Unavailable | Required | Not started | N/A | Pending | - | No |
| PUB-10/11/12 | Explicit absence | Required | Not started | N/A | Pending absence test | - | No |
