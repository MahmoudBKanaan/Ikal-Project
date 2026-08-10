# IFM-BE-032 — Hire Workflow orchestration

Define an atomic or resumable server-authoritative workflow for application
acceptance, identity, scanned documents, employee/account creation, role/scope and
outlet assignment, approvals, blockers, activation, rollback, and recovery.

Publish stable states/transitions, exact permissions/scopes, idempotency, versioning,
partial-failure recovery, audit references, privacy/retention, concealed access, and
OpenAPI integration tests. The browser must not become workflow authority.

Persist workflow ID, source application/manual-hire marker, current/completed steps,
blockers, version, idempotency/retry tokens, recovery state, and audit references so
refresh and retry are safe. Define explicit compensation or resumable recovery for
employee-created/account-failed, document upload/scan failures, and scope/outlet
assignment failures; never require browser rollback or blind replay.

Every sensitive transition must return server-owned approval status and an immutable
privacy-minimal audit reference. Define actor, time, action, reason/result,
separation-of-duties, and dual-control rules. The frontend must not manufacture
approval or audit evidence.
