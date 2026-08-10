# IFM-BE-027 — Application Detail history, notes and audit projection

## Problem

`GET /api/v1/recruitment/applications/{id}` returns restricted applicant detail,
job-post ID, cover letter, CV file ID, current status and submission time. It does
not return a privacy-minimal job summary, status timeline, internal notes, or audit
information. The server records the PII read internally, but exposes no safe audit
projection. P0D-011 has not approved notes, communications, access or retention.

## Required contract

- Define separately authorized, company/scope-safe projections for job summary,
  immutable status history, internal notes and safe audit references.
- Define exact read/write permissions for notes and audit information; do not reuse
  `recruitment.manage` without approval.
- Define note authorship, edit/delete rules, retention, redaction and audit policy.
- Decide whether applicant reply and interview scheduling remain in scope. If retained,
  define channel/provider, consent, templates, delivery-result semantics, scheduling
  lifecycle, permissions, idempotency and audit; otherwise approve permanent removal.
- Decide which status transitions require a reason and add a validated reason taxonomy
  and notification-result projection if the frontend must display delivery outcome.
- Return concealed 404 for inaccessible applications and avoid resource existence
  disclosure across company and scope boundaries.
- Provide bounded/lazy subresources where history can grow; do not expand the base
  PII response without privacy review.
- Keep audit authority server-side and return only support-safe references/metadata.
- Add OpenAPI schemas plus authorization, tenant isolation, retention, audit and
  Arabic/English contract tests.

## Acceptance

P0D-011 is approved; OpenAPI is frozen; product, backend, security/privacy and QA
approve the projections; frontend adapters and integration tests pass without
persisting applicant, notes, audit or signed-file data.
