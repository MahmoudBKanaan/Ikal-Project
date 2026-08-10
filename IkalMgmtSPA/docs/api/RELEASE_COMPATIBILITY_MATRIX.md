# Frontend/backend release compatibility matrix

Machine-enforced source: `config/release-compatibility.json`

There are currently **no approved combinations** because P0D-017 and API-001 are not
complete. Release packaging fails closed unless the frontend release, backend release,
and immutable OpenAPI SHA-256 exactly match an entry whose status is `approved`.

| Frontend release | Backend release | OpenAPI SHA-256 | Status        | Approval/evidence           |
| ---------------- | --------------- | --------------- | ------------- | --------------------------- |
| —                | —               | —               | None approved | P0D-017 and API-001 pending |

Never use ranges such as `latest`, `main`, `compatible`, or an unpinned environment
name. Each approved row must link its changelog, ADR when applicable, contract report,
staging integration evidence, rollback evidence, owner and reviewer.
