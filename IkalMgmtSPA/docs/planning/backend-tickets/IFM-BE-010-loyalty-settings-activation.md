# IFM-BE-010 — Loyalty Settings activation

> **HISTORICAL (post-MVP scope) — not current implementation scope.** Loyalty (KB IFM-13)
> is in v3.1 local-dev scope. Remaining work is the contract below. See
> [ADR-049](../../decisions/ADR-049-adopt-kb-v3-1.md).

Status: BLOCKED (contract completeness). Original: BLOCKED — post-MVP activation decision required.

Before the IFM Loyalty Settings route can be enabled, the backend must activate the
quarantined loyalty module and publish an approved management contract covering:

- server-owned settings projection and optimistic version;
- company/legal-entity/brand/outlet/kitchen scope semantics;
- backend-defined settings read and high-risk mutation permissions;
- approved dual-control workflow with distinct proposer/reviewer authority,
  separation-of-duties, approval/rejection, request expiry, conflict handling, and
  immutable audit evidence;
- enable/disable, earning, redemption, tier, expiry, and eligible-brand rules;
- earning basis, rounding, caps, exclusions, reversals, and effective dates;
- redemption thresholds, increments, caps, exclusions, expiry, and reversal rules;
- tier qualification, transitions, benefits, downgrade/grace, and effective dates;
- eligible-brand inclusion/exclusion with authoritative scope validation;
- audit actor, reason, before/after version, approval, and retention policy;
- server-generated change-impact and safe test-preview request/response contracts;
- server-authoritative loyalty points, eligibility, and any monetary values;
- validation, conflict, rate-limit, audit, privacy, and safe error behavior;
- OpenAPI operations and integration/isolation tests.

Seeded `loyalty.account.read`, `loyalty.points.adjust`, and
`loyalty.transaction.read` codes do not imply permission to manage program settings.
The settings authority must be explicitly approved and returned through effective
session permissions. The frontend must not infer a new code or reuse an unrelated
one.
