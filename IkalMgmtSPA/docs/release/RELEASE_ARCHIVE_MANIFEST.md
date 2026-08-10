# Final release archive manifest

Status: **INCOMPLETE**

The first commit/migration/build identity record is
[IFM-GOV-20260801-001](RELEASE_EVIDENCE_IFM-GOV-20260801-001.md). It is a development
governance build and is not approved for promotion because its source worktree was
dirty. Unversioned ZIP snapshots are not release evidence.

| Required artifact                           | Current source                                  | Final immutable archive                   |
| ------------------------------------------- | ----------------------------------------------- | ----------------------------------------- |
| Approved OpenAPI snapshot and digest        | Baseline pending API-001/P0D-017                | Missing                                   |
| Route/API/permission matrix                 | `docs/planning/SCREEN_API_PERMISSION_MATRIX.md` | Working draft only                        |
| Test/accessibility/UAT evidence             | quality templates and audits                    | Executed evidence missing                 |
| ADR index and decisions                     | `docs/decisions/`                               | Present but final review pending          |
| Threat model/security/privacy evidence      | `docs/security/`, `docs/privacy/`               | Reviews and penetration evidence missing  |
| Operational runbooks                        | `docs/operations/`                              | Drafts present; exercise evidence missing |
| Release compatibility and artifact digests  | `docs/api/RELEASE_COMPATIBILITY_MATRIX.md`      | No approved pairing                       |
| Release notes/limitations/rollback/contacts | `docs/release/PRODUCTION_RELEASE_NOTES.md`      | Draft only                                |

Final archival requires a read-only release location, manifest checksum/signature,
retention and access policy, owner/reviewer, and links to restricted evidence systems.
