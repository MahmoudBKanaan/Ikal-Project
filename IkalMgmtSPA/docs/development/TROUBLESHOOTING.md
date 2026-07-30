# Troubleshooting

## Installation rejects the lockfile

Use the pinned Node/pnpm versions. Do not regenerate the lockfile to bypass CI. If a
dependency change is intentional, update `package.json` and the lockfile together and
review the diff.

## Local API requests fail

Confirm the backend readiness endpoint is healthy and `.env.devlocal` points to the
expected public API origin. A `401` may indicate missing/expired authentication; `403`
may indicate permission or MFA; a safe `404` may conceal an inaccessible scoped
resource.

## Environment validation fails

Only supported `VITE_*` values are accepted. Deployment placeholders use `.invalid`
domains intentionally and must be replaced through an approved environment change.

## Build or bundle budget fails

Fix the reported type/lint/test/import issue or reduce the affected production asset.
Do not raise a safety or size threshold without review and evidence.
