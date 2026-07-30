# Versioned IFM OpenAPI contracts

Only authenticated, validated management-group documents captured from the approved
staging build belong here. A snapshot uses `staging-vN.json` and an adjacent
`staging-vN.metadata.json`. Never store bearer credentials, cookies, or secret headers.

Snapshots are immutable review artifacts. Capture a new version instead of overwriting
an approved file.
