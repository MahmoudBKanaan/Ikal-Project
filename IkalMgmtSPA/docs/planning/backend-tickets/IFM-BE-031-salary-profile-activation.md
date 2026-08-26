# IFM-BE-031 — Salary Profile activation and restricted API

> **HISTORICAL (post-MVP scope) — not current implementation scope.** Salary / payroll
> (KB IFM-33) is in v3.1 local-dev scope. Remaining work is the contract below. See
> [ADR-049](../../decisions/ADR-049-adopt-kb-v3-1.md).

## Status

Blocked (contract completeness). Original: blocked pending an approved post-MVP payroll decision.

## Required domain decisions

- Base salary, allowance, deduction, and effective-date models.
- Currency, exact-decimal serialization, calculation authority, and rounding.
- Masked payment destination details, banking-provider boundaries, and retention.
- Draft, submit, approve, reject, supersede, and correction lifecycle.
- Separation of duties and dual control for create/change/approval.
- Highly restricted read/write/approve permissions and scope semantics.
- Audit events for access, reveal, change, approval, export, and download.
- Privacy/legal basis, purpose limitation, retention, export, and incident handling.

## Required APIs

- A privacy-minimal Salary Profile projection separate from persistence entities.
- Individually authorized detail/reveal and history operations.
- Versioned, conflict-safe mutations with idempotency and explicit approval actions.
- Server-generated exact totals and immutable audit references.
- Concealed `404`, safe `403`, `409`, `422`, `429`, and integration envelopes.

## Security acceptance

- Independent product, backend, security/privacy, and legal review.
- MFA/step-up and inactivity/session policy for sensitive access.
- No salary or bank details in URLs, logs, analytics, correlation metadata,
  screenshots, fixtures, browser persistence, or persistent caches.
- Tests cover cross-company and cross-scope ID guessing, permission loss, session
  expiry, dual-control violations, concurrent edits, exports, and audit evidence.
- OpenAPI is frozen and the `payroll` flag remains false until activation approval.
