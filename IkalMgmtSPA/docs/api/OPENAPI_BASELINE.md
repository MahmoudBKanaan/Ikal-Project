# P0D-017: IFM OpenAPI Baseline and Change Policy

**Priority:** P0  
**Status:** BLOCKED — baseline artifact not yet frozen  
**Expected group:** `ikal-management-api-v1`  
**Expected local endpoint:** `/api-docs/ikal-management-api-v1`

## Current finding

The repository now checks in the **dev** Springdoc aggregate as
[`contracts/openapi/ikal-api.yaml`](../../../contracts/openapi/ikal-api.yaml)
(group `ikal-api-v1`), with SHA-256 and `HEAD:backend/src/main` in
`ikal-api.meta.json`. That artifact is the local-dev contract export. It is **not**
the frozen staging IFM baseline (`ikal-management-api-v1` retrieved from an approved
staging origin). Do not label the local file as staging.

The running local management endpoint still requires authentication. The public or
aggregate anonymous contract must not be substituted for the authenticated IFM
staging baseline.

No staging URL or approved short-lived retrieval credential is present in the
repository or environment. `.env.staging` intentionally contains
`https://api-staging.invalid`; therefore API-001 remains blocked. Do not replace this
with a local snapshot or controller-derived document and label it staging.

Feature implementation must not begin against handwritten assumptions. Freeze the
first baseline only after retrieving the complete management group through an approved
authenticated local/dev process.

## Implemented pipeline

- `pnpm api:fetch:staging` requires `IFM_STAGING_OPENAPI_URL`,
  `IFM_STAGING_OPENAPI_TOKEN`, `IFM_OPENAPI_VERSION`, and `IFM_BACKEND_COMMIT`.
- Retrieval requires HTTPS, refuses redirects, never prints the credential, validates
  the document, canonicalizes it, and writes a versioned immutable snapshot plus
  provenance metadata and SHA-256.
- `pnpm api:generate` validates `contracts/openapi/ikal-api.yaml` (repo root) and
  writes only generated files under `src/shared/api/generated/` (`schema.d.ts`
  transport types, `operations.ts` client catalogue, `index.ts`, provenance).
- `pnpm api:verify` rebuilds those artifacts in memory and fails on checked-in drift.
- `pnpm api:breaking -- <baseline> <candidate>` fails for removed paths, operations,
  schemas, or properties and newly required schema properties. Reviewer
  classification remains mandatory for semantic, authorization, enum, error, and
  workflow changes.

CI treats `contracts/openapi/ikal-api.yaml` as the required local-dev baseline.
`pnpm api:verify`, `pnpm api:breaking`, and `pnpm api:compatibility` are required
gates: a missing baseline or generated/compatibility drift fails the job. They do
not emit an informational “blocked” report and continue. Staging
`ikal-management-api-v1` capture (`pnpm api:fetch:staging`) remains a separate
freeze; API-001/API-002 stay incomplete until that reviewed staging artifact exists.
Pull requests structurally compare the current YAML with the base-ref YAML and fail
for unreviewed removals or newly required properties.

## Freeze procedure

1. Record backend Git commit, build artifact, environment/profile, Java version,
   generation command, OpenAPI group, and generation timestamp.
2. Retrieve the authenticated management OpenAPI JSON without logging or persisting the
   bearer credential.
3. Canonicalize deterministically and validate it as OpenAPI.
4. Verify management operation coverage, security schemes, operation IDs, schemas,
   envelopes, errors, pagination, localization, and relevant permission/scope
   documentation against backend code and tests.
5. Store the reviewed artifact under `contracts/openapi/` with its SHA-256 digest and
   version.
6. Generate or verify frontend types from that exact artifact.
7. Add CI checks for schema validity, deterministic regeneration, digest/drift, type
   generation, and breaking-change classification.
8. Link the baseline version to the screen/API/permission matrix and record reviewer
   approval.

## Versioning and changelog policy

- Use a monotonically increasing IFM contract version independent of frontend package
  version; record the backend commit and artifact digest for every version.
- Every contract change adds a changelog entry with date, owner, affected operation IDs
  and screens, compatibility class, migration steps, rollout order, tests, and evidence.
- **Breaking:** removed/renamed operation or field, newly required request field,
  narrowed enum/state, changed type/format/meaning, incompatible security or error
  behavior. Requires an approved ADR and coordinated rollout.
- **Additive:** new optional field, operation, enum value where clients are required to
  tolerate unknown values, or documented optional behavior. Requires generated-type and
  compatibility review.
- **Documentation-only:** no machine-contract or behavior change. Still regenerate and
  verify the digest.
- Frontend CI fails on unclassified drift. Generated files are never edited manually.
- Backend and frontend changes preserve compatibility through an approved
  expand/migrate/contract sequence when simultaneous deployment is unsafe.

## Baseline register

| Contract version | Backend commit | Artifact     | SHA-256      | Status  | Owner      | Reviewer   |
| ---------------- | -------------- | ------------ | ------------ | ------- | ---------- | ---------- |
| Unassigned       | Unassigned     | Not captured | Not captured | BLOCKED | UNASSIGNED | UNASSIGNED |
