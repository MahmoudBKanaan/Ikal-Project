# IFM and Backend API Release Coordination

## Authority and current gate

The backend/OpenAPI contract is authoritative. P0D-017 and API-001 remain blocked
until the first immutable staging OpenAPI baseline, owner, reviewer, version and
changelog policy are approved. This procedure does not invent a deprecation duration.

## Compatible changes

Additive optional fields and new operations may ship backend-first. The staging
snapshot, compatibility report, generated client and representative adapter contract
tests must be updated in the same reviewed change before IFM consumes them. The IFM
must tolerate additive response fields but must not infer new workflow states.

## Breaking changes

1. The backend owner proposes the change with affected operation IDs, consumers,
   rollout, rollback, security/data impact and replacement contract.
2. Structural OpenAPI comparison runs against the last approved baseline. A detected
   break fails CI unless an approved cross-system ADR and migration plan are linked.
3. A replacement operation or version ships before the old contract is withdrawn.
4. IFM deploys compatibility code and telemetry-free operational evidence first.
5. Backend withdrawal occurs only after all supported IFM releases have migrated and
   staging integration evidence is approved.

Frontend and backend releases remain independently deployable. A coordinated release
uses backend-expand → frontend-migrate → backend-contract, never the reverse.

## Deprecation

Deprecated operations are marked in OpenAPI and in
`config/api-compatibility.json` with owner, replacement, announcement date and
approved removal date. CI reports deprecated usage. New usage is prohibited.

The minimum deprecation period is **BLOCKED pending P0D-017 approval**. Until approved,
an operation used by any supported IFM release must not be removed. Emergency security
withdrawal requires an incident decision, replacement/disable strategy, explicit
consumer notification and rollback evidence.

## Evidence and release gate

- approved current and candidate OpenAPI snapshots with digests;
- generated-client drift and breaking-change reports (`pnpm api:verify`, `pnpm api:breaking`);
- API compatibility report with no missing operations (`pnpm api:compatibility` fails CI);
- Arabic/English success and failure adapter tests;
- staging integration and rollback evidence;
- linked changelog, ADR, backend release and IFM release identifiers.
