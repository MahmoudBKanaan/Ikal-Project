# Management SPA operational acceptance

The Management SPA must not be described as operational merely because it builds or
because synthetic browser tests pass. Operational acceptance requires one fresh,
successful execution of the complete local stack at a clean commit.

The gate is `pnpm acceptance:verify` from `IkalMgmtSPA`. It fails unless:

- IFM-01 through IFM-48 are all present in generated traceability;
- every active screen has an implementation path, purpose, permissions, accepted
  scopes, operation chain, query-key contract, cache policy, and E2E identifiers;
- every operation method/path and operation ID exists in the checked-in OpenAPI index;
- every permission and scope exists in the generated canonical catalogues;
- the stamped Playwright report is from the real-backend suite with zero unexpected
  failures; and
- each screen has passing Arabic and English real-backend workflows, or records an
  approved canonical alternative with an ADR and rationale.

When the gate passes, `pnpm acceptance:snapshot` creates
`IkalMgmtSPA/reports/local-integration-snapshot`. Its manifest records the exact Git
commit and commit time, aggregate production-artifact SHA-256, OpenAPI checksum,
permission/scope catalogue checksums, traceability, seed manifest, service and
performance attestations, and the stamped test report. Modified tracked inputs are
rejected so a snapshot cannot claim a commit while testing different source.

The CI job named `IFM real-backend E2E` builds the artifact, starts PostgreSQL, Redis,
Keycloak, MinIO, ClamAV, Mailpit, payment, and CAPTCHA services, seeds scenarios, runs
the suite, stamps evidence, applies the operational gate, creates the snapshot, and
uploads it as one retained artifact. Failure of this job fails the integrated project
gate.

Until a fresh run produces an `ifm-operational-acceptance.json` whose status is
`OPERATIONAL`, the correct status is **NOT OPERATIONAL**.
