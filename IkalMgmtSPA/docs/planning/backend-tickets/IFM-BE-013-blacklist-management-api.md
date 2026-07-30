# IFM-BE-013 — Blacklist management API

Status: BLOCKED — P0D-006 decision required

If Blacklist remains in MVP, expose privacy-safe DTOs and OpenAPI operations for:

- case model with opaque ID, customer summary, approved reason code and restricted
  narrative, applicable scope, lifecycle status, version and timestamps;
- approved reason taxonomy with localized labels, evidence requirements and no
  frontend-defined fraud/risk classification;
- creator/reviewer projections, separation-of-duties and review requirements;
- scoped, paginated `list`, `detail`, `create`, and `restore` operations;
- create case with customer, reason, evidence, scope, confirmation and idempotency;
- restore with confirmation, restoration reason, optimistic conflict and audit receipt;
- creator display projection, timestamps, status, version and safe impact messaging;
- exact list/detail/create/review/restore permissions and five-level scope semantics;
- server-generated effective-customer-status projection; the browser must not derive it;
- retention, expiry, deletion/anonymization, legal-hold and audit-access policy;
- immutable audit rules for creation, review, restoration and sensitive reads;
- safe 403/404 concealment, masking, retention and audit tests.

HTTP responses must never expose `BlacklistRecord` persistence entities directly.
