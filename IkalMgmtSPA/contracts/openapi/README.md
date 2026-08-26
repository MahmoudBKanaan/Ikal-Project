# Versioned IFM OpenAPI contracts

Local-dev transport types are generated from the repository
[`ikal-api.yaml`](../../../contracts/openapi/ikal-api.yaml) via `pnpm api:generate`.
That file is not a staging snapshot.

Only authenticated, validated management-group documents captured from the approved
staging build belong **in this folder** as `staging-vN.json` plus adjacent
`staging-vN.metadata.json`. Never store bearer credentials, cookies, or secret headers.

Snapshots are immutable review artifacts. Capture a new version instead of overwriting
an approved file.
