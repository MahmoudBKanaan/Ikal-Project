# Conditional Local Dependencies, Hostnames, and Credentials

- Record ID: INFRA-002
- Status: Configured and workstation-verified
- Actions: D-008 through D-012
- Recorded date: 2026-08-01
- Scope: Fake/resettable local development only

## Deterministic malware scanner

The local/dev profiles enable an in-process `FileMalwareScanner`. It runs synchronously after object metadata verification and before the upload-completion response is returned. `DEV_SCANNER_DEFAULT_OUTCOME=AUTO` provides deterministic behavior:

| Fake filename | Scan state | File state |
|---|---|---|
| Ordinary filename | `CLEAN` | `ACTIVE` |
| Prefix `pending-` | `PENDING` | `PENDING` |
| Prefix `rejected-` or `infected-` | `INFECTED` | `REJECTED` |
| Prefix `failure-` or `failed-` | `FAILED` | `QUARANTINED` |

The global outcome may be set to `CLEAN`, `PENDING`, `REJECTED`, or `FAILURE` for a controlled scenario. The adapter is profile-guarded and carries no production-readiness claim.

Full operator procedures (including stop backend / DB / MinIO, scanner drills, and CAPTCHA provider-unavailable) are in `LOCAL_FAILURE_INJECTION.md` (INFRA-004, V-001–V-005).

## Conditional services

| Capability | Decision | Evidence |
|---|---|---|
| Email sink | Not Applicable | Public Contact and Job Application submission do not invoke `EmailNotificationGateway` or `PasswordResetEmailSender`. Candidate status notifications are only persisted to the database outbox and are outside anonymous submission acceptance. |
| Queue/broker | Not Applicable | Domain events use Spring `ApplicationEventPublisher`; outbox/inbox records use PostgreSQL. No Kafka, RabbitMQ, or external dispatcher dependency is present in the dev profile. |

Revisit these decisions only if a retained tested flow begins invoking an actual provider or dispatcher.

## Predictable hostnames

The Compose network has the stable name `ikal-local`.

| Dependency | Host-run backend/browser | Backend container on `ikal-local` |
|---|---|---|
| PostgreSQL | `localhost:5433` | `postgres:5432` |
| Redis | `localhost:6380` | `redis:6379` |
| MinIO API | `localhost:10000` | `object-storage:9000` |
| MinIO console | `localhost:10001` | `object-storage:9001` |

For a containerized backend, `OBJECT_STORAGE_ENDPOINT=http://localhost:10000` is the browser-visible signing origin while `OBJECT_STORAGE_INTERNAL_ENDPOINT=http://object-storage:9000` is used for backend metadata calls. The controlled container template is `.env.dev.container.example`.

For the normal host-run backend, use `scripts/dev/Start-PublicSpaDevBackend.ps1`. It loads the ignored `.env.dev` without printing values and then starts the Maven Wrapper with the `dev` profile; setting only `SPRING_PROFILES_ACTIVE` does not load an env file.

## Development credentials

- Committed templates contain conspicuously fake, resettable credentials only.
- `.env.dev` and all `.env.*` developer overrides are ignored; `git check-ignore` verified the rule.
- No production PII, tokens, provider credentials, secrets, or applicant files are permitted.
- Scanner, email, and queue decisions introduce no new credentials.

## Verification

Backend production sources compiled successfully for Java 21. A standalone Java smoke harness executed all four deterministic scanner outcomes successfully. Compose configuration validated. PostgreSQL, Redis, and MinIO are healthy. Host TCP checks use ports 5433, 6380, and 10000. A disposable container on `ikal-local` resolves `postgres`, `redis`, and `object-storage` through Docker DNS.
