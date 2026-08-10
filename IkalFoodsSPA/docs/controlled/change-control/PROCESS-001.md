# PROCESS-001: Frontend Change-Control Process

- Status: Adopted
- Action: A-008
- Recorded date: 2026-08-01
- Applies to: Route scope, API operations, PII, legal text, public claims, security controls, content publication, file handling, consent, navigation, frozen inventories, and completion criteria.

## Workflow

1. **Raise** - Create a change record using `CHANGE_REQUEST_TEMPLATE.md`; assign an ID and accountable owner.
2. **Classify** - Mark affected controlled baselines, routes, contracts, data, security/privacy/legal controls, compatibility, migration, and releases.
3. **Analyze** - Identify competing sources, implementation impact, rollback needs, and required test evidence. Never resolve authority conflicts only in code.
4. **Decide** - Create or link an ADR. Obtain every approval required by `OWNERSHIP-001.md`.
5. **Plan** - Link implementation work, updated traceability, migration/compatibility work, and evidence gates.
6. **Implement** - Reference the change and ADR in commits and review material. Do not bundle secrets, PII, or private artifacts in evidence.
7. **Verify** - Produce the specified tests and reviews; update affected controlled records and the tracker.
8. **Release** - Record commit, artifact digest, OpenAPI checksum, evidence, approvals, exceptions, and rollback information.
9. **Close** - Mark the change implemented only when evidence passes and the controlled index reflects supersession/status changes.

## Change classes

| Class | Examples | Minimum disposition |
|---|---|---|
| Material | Route/API/scope, PII, legal, security, claims, publication, upload, consent | ADR plus domain approvals and full impact/evidence plan |
| Controlled baseline | Frozen navigation, tokens, responsive scope, completion contract | ADR plus baseline owner/approver and regression evidence |
| Compatible implementation | Internal refactor with no contract or behavior change | Peer review, automated tests, traceability check |
| Emergency | Active security/privacy/availability incident | Authorized emergency approval, minimized change, recorded rollback, retrospective ADR/change record |

## Enforcement gates

- No unapproved material change may be marked Ready or Released.
- CI/review must fail when a route contract changes without traceability and OpenAPI-manifest updates.
- Superseded records remain preserved and linked; controlled history is not deleted.
- Exceptions are time-bound, owned, approved, and visible in release evidence.

