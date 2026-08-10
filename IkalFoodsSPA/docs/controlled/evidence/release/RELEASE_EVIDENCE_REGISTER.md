# Release Evidence Register

- Record ID: RELEASE-REGISTER-001
- Status: Controlled
- Action: A-010
- Recorded date: 2026-08-01
- Owner: Release/Operations Owner
- Control rule: Add one row per candidate or production release. A release cannot be marked Approved or Complete without resolvable links to every applicable evidence set.
- Current applicability: Preserved for future production-stage work; it is not the current Local Dev Operational completion gate.

## Register

| Release ID | Environment | Release commit | Artifact SHA-256 | OpenAPI SHA-256 | Route/test evidence | Accessibility | Security/privacy | Performance/NFR | SEO/content/legal | Approvals | Exceptions | Status | Release date |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| TBD | TBD | TBD | TBD | TBD | Pending | Pending | Pending | Pending | Pending | Pending | None recorded | Draft | TBD |

## Required evidence references

Each release entry must link to or identify:

1. Immutable source commit and built frontend artifact digest.
2. Approved release OpenAPI checksum and generated-client version/digest.
3. Unit, component, contract, integration, end-to-end, Arabic/English, RTL/LTR, visual, and regression results as applicable.
4. Route-to-contract traceability and completed tracker entries.
5. Accessibility evidence for keyboard/focus, screen reader, contrast, text scaling, touch targets, and form-error announcements.
6. Security/privacy evidence covering CSP, dependencies, secrets, safe rich text, public access boundaries, analytics/logging, and applicable abuse/upload/privacy gates.
7. Performance evidence against approved DEC-022 quantitative NFRs, or an explicit approved blocker preventing a completion claim.
8. SEO, crawlability, dynamic brand/job behavior, legal/content approvals, and public-safe unavailable behavior.
9. Required product, API, frontend, QA, accessibility, security, privacy/legal, and release approvals.
10. Time-bound exceptions, owners, expiry/remediation dates, and accepted-risk approvals.

## Status meanings

- `Draft`: evidence collection has begun.
- `Evidence pending`: build exists but one or more required gates remain open.
- `Rejected`: release candidate failed a gate or approval.
- `Approved for staging`: staging use only; no production authority.
- `Approved for production`: all applicable gates and approvals pass.
- `Released`: approved artifact was deployed and release date recorded.
- `Complete`: post-deployment checks and record reconciliation pass.
- `Superseded` or `Rolled back`: retained for history with successor/rollback reference.
