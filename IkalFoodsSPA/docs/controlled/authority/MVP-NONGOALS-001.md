# MVP-NONGOALS-001: Explicit MVP Non-Goals

- Status: Adopted / Frozen
- Action: A-005
- Recorded date: 2026-08-01
- Authority: Public SPA Knowledge Base sections 2.4, 3, 8, and 9.15
- Change control: Moving any item into MVP scope requires an approved product decision, applicable backend contract, security/privacy/legal approval, implementation impact assessment, and test evidence plan recorded through an ADR.

The Public SPA MVP must not include:

1. Food checkout, customer orders, payment, wallet, loyalty, coupons, offers, or offer logic.
2. Public review feeds, ratings, or comments.
3. Applicant accounts, login/register, saved applicant profiles, or application-status tracking.
4. Management, content-management, or employee functionality.
5. Anonymous access to unpublished content or CMS previews.
6. Unsupported franchising, investment, wholesale, delivery, branch-hour, or service-guarantee claims.
7. Hard-coded private phone numbers, email addresses, coordinates, employee names, internal identifiers, or internal metrics.
8. Desktop/tablet completion claims before responsive scope and evidence are approved.
9. Invented API operations, DTO fields, publication states, business content, legal language, locations, operating hours, salary data, or company claims.
10. Management credentials, private API tokens, draft content, applicant records, or internal data in the browser bundle or anonymous public flows.

## Router exclusions

- PUB-10 Login/Register: absent.
- PUB-11 Applicant Profile: absent.
- PUB-12 Application Status: absent.

Design artboards or prompt-library material depicting these flows are non-authoritative for MVP implementation.

