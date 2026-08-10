# IFM-BE-030 — Employee Form extended fields and lifecycle contract

## Problem

The approved employee requests support legal entity, brand, bilingual names,
phone/email, and hire date; employee number is create-only. They do not support
outlet assignment, status mutation, optional account creation, a document checklist,
or optimistic version/conflict metadata required by SCR-32-020.

## Required decision and contract

- Decide whether outlet belongs to employee assignment and define its scope rules.
- Keep status server-owned or publish explicit authorized lifecycle operations.
- Define optional internal-account creation, permissions, MFA/session consequences,
  duplicate identity behavior, and audit result.
- Define required-document checklist records and their relationship to the private,
  scanned employee-document workflow.
- Add version/conflict semantics if concurrent edit recovery is required.
- Publish generated OpenAPI types and Arabic/English error envelopes.

## Acceptance

- Backend authorization remains final at the target scope.
- Each operation is separately permissioned, audited, idempotent where applicable,
  and integration-tested.
- No sensitive value, token, storage key, or signed URL enters audit details.
- The frontend flag remains false until frozen OpenAPI and session/scope tests pass.
