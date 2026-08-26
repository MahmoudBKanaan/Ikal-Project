# Release evidence: IFM-GOV-20260801-001

## Identity

| Field                            | Exact value                                                        |
| -------------------------------- | ------------------------------------------------------------------ |
| Release ID                       | `IFM-GOV-20260801-001`                                             |
| Evidence class                   | Development governance build; **not production releasable**        |
| SPA commit                       | `d9a8a990c1f3ffcb5c850f423f259f63801c6218`                         |
| Backend commit                   | `d9a8a990c1f3ffcb5c850f423f259f63801c6218`                         |
| Repository topology              | SPA and backend are directories in the same Git worktree/commit    |
| Build completed (UTC)            | `2026-08-01T18:40:48.285Z`                                         |
| Build command                    | `VITE_RELEASE_ID=IFM-GOV-20260801-001 pnpm build`                  |
| Build result                     | Passed: TypeScript project build and Vite production build         |
| Static artifact manifest SHA-256 | `d6e7d68081cbc4924ef1765f6687bff94c89a343c1d63e13cada69c4bee8f6c9` |
| Working tree at build            | Dirty; this build is evidence only and must not be promoted        |

## Database migration set

- Source directory: `/backend/src/main/resources/db/migration`
- Exact set: V1 through V146, 146 SQL migration files
- Set manifest SHA-256:
  `e425c77e56dbe4d55631747b41fd3bd1f274f9a29f4229366f51bb25dbaaeee6`
- Per-file evidence:
  [MIGRATION_SET_IFM-GOV-20260801-001.md](MIGRATION_SET_IFM-GOV-20260801-001.md)
- Dev Flyway observation at evidence time: 146 SQL migrations recorded, all successful.

The Dev database observation is not production migration evidence. Production release
evidence must record the target environment's Flyway state without exposing secrets.

## Knowledge-base authority

This build recorded IFM KB v1.0. That adoption is **historical**. Do not rewrite the
digest below; later IFM work uses Knowledge Base v3.1
(`4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c`) per
[ADR-049](../decisions/ADR-049-adopt-kb-v3-1.md).

- KB (as recorded for this build): `/IkalMgmtSPA/IKAL_Management_SPA_Knowledge_Base_v1.0.docx`
- KB SHA-256 (as recorded for this build):
  `7058e074837b7c59161abd6896a981bedf70e1010ca12dcb77f9ea4efda79d11`
- Adoption (as recorded for this build): [ADR-046](../decisions/ADR-046-adopt-ifm-kb-v1.md) (superseded)
- Alias resolution: [ADR-047](../decisions/ADR-047-canonical-product-aliases.md)

## Promotion gate

This record deliberately does not hide the dirty worktree. A production candidate
requires a clean source checkout, immutable OpenAPI digest, approved compatibility
pairing, full required checks, artifact/SBOM digests, deployment target, approvers,
and rollback evidence. Generate a new release ID; do not edit this record into a
production claim.

Unversioned ZIP snapshots, copied `dist` folders, screenshots, filenames such as
`latest`, and local directory timestamps are not accepted as release evidence.
