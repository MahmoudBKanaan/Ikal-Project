# Ikal Operations Server

Ikal Operations Server is the security-first Spring Boot modular monolith for Ikal, a
food company based in Abha, Saudi Arabia. It is the central REST API and system of
record for connected customer, public, and internal management applications.

This repository follows **Server Knowledge Base v3 (SKB v3)**. The README describes
the approved project scope; it is not a claim that every scoped capability is already
complete. Source code, Flyway migrations, automated tests, and module documentation
remain the evidence for implementation status.

## Authority and scope rules

When requirements conflict, use this order:

1. The Company Knowledge Base controls current business facts.
2. Server Knowledge Base v3 controls backend architecture and implementation.
3. Qualified professionals must validate legal, tax, payment, and privacy behavior
   before production use.

SKB v3 replaces older assumptions about the brand portfolio and legal entities. See
[SKB v3 alignment](docs/architecture/SKB_V3_ALIGNMENT.md) and the
[obsolete knowledge-base registry](docs/architecture/OBSOLETE_KNOWLEDGE_BASES.md).

## Current business scope

The confirmed current brands are:

- SH’Hala
- SHabab
- CheesyPal
- Luqma

Brands are database records and must not be hard-coded in Java enums, controllers,
permissions, routes, or business rules. LasTapas, Papel, and Tillit are not confirmed
current brands; they may be added later through controlled data management.

A legal entity may own one or multiple brands. Brand and outlet workflows must not
require legal-entity data unless accounting, VAT, ZATCA, payroll, official documents,
or another legal/tax boundary requires it. A brand may later become a separate legal
entity without requiring code changes.

## Connected products

The server supports these clients through versioned APIs under `/api/v1`:

- Brand ordering apps for menu browsing, customer accounts, validated ordering,
  payment integration, tracking, ratings, and complaints.
- The Ikal Foods public app for brands, content, contact forms, legal documents,
  recruitment, job applications, and safe file uploads.
- The Ikal Foods Management app (IFM) for authorized operational, content,
  recruitment, HR, security, and audit workflows.
- Optional dynamic brand SPAs. Static brand SPAs remain outside backend scope.

Clients are not trusted to decide prices, totals, discounts, taxes, delivery fees,
payment status, order transitions, customer identity, permissions, scope, HR outcomes,
or recruitment outcomes. Final validation and state changes belong to the server.

## MVP scope

Active MVP modules are:

- Foundation: `common`, `config`, localization, validation, errors, health, OpenAPI,
  logging, rate limiting, and request context.
- Security and governance: `security`, `audit`, roles, permissions, access scopes,
  security events, and sensitive-action auditing.
- Organization: `organization`, `legalentity`, `brand`, `outlet`, and `kitchen`.
- Catalogue: `product`, `menu`, modifiers, specifications, prices, availability, and
  bilingual public catalogue APIs.
- Commerce: `customer`, `order`, `payment` abstraction, complaints, kitchen routing,
  server-side pricing, and order history.
- Public and workforce: `content`, `recruitment`, basic `hr`, basic `notification`,
  and `file`.
- Integration foundation: credential references, inbox/outbox reliability, external
  order ingestion, idempotency, and restricted raw payloads.

Post-MVP capabilities include advanced CRM, loyalty, wallet, coupons, delivery,
marketing/social, analytics, inventory, purchasing, waste, accounting, VAT, ZATCA,
and payroll. These may have planning or package placeholders but must not be treated as
implemented or expanded without an explicit later scope decision.

Their ownership, adjacency with MVP modules, activation gates, and prohibited
premature implementation are defined in
[Post-MVP Module Boundaries](docs/architecture/POST_MVP_MODULE_BOUNDARIES.md).

## Core architecture

- Java 21 and Spring Boot 3.x
- Maven Wrapper (`mvnw` / `mvnw.cmd`)
- PostgreSQL as the authoritative UTF-8 database
- Flyway-only schema evolution with UUID primary keys
- Spring Data JPA, Hibernate, Jakarta Bean Validation, and MapStruct
- OAuth2/OIDC JWT resource server with permission and scope enforcement
- Redis as optional cache/rate-limit infrastructure
- Private S3-compatible object storage for managed files
- Transactional inbox/outbox patterns for asynchronous integrations
- OpenAPI via Springdoc
- JUnit 5, Mockito, and Testcontainers
- Dockerized, environment-driven, AWS-compatible deployment

Security references: [Authentication](docs/security/AUTHENTICATION.md),
[Security Model](docs/security/SECURITY_MODEL.md),
[Permission Model](docs/security/PERMISSION_MODEL.md),
[Access Scopes](docs/security/ACCESS_SCOPES.md), and
[Access Policy](docs/security/ACCESS_POLICY.md). Audit requirements and operational
handling are defined in [Audit Logging](docs/security/AUDIT_LOGGING.md).
File handling requirements are defined in
[File Upload Security](docs/security/FILE_UPLOAD_SECURITY.md).
Production monitoring, incident response, credential rotation, backup assurance, and
emergency-change procedures are defined in
[Security Operations](docs/security/SECURITY_OPERATIONS.md).
Detailed incident triage, containment, evidence, recovery, and closure guidance is in
[Incident Response Notes](docs/security/INCIDENT_RESPONSE.md).
The authoritative order state machine and cross-module rules are defined in
[Order Lifecycle](docs/modules/order/ORDER_LIFECYCLE.md).
Provider, webhook, verification, and refund requirements are defined in
[Payment Integration](docs/modules/payment/PAYMENT_INTEGRATION.md).
Anonymous catalogue, content, recruitment, and form contracts are documented in the
[Public API Guide](docs/api/PUBLIC_API.md).
Authenticated IFM endpoint groups and integration rules are documented in the
[Management API Guide](docs/api/MANAGEMENT_API.md).
The deployed PostgreSQL table catalogue and relational conventions are documented in
[Database Schema](docs/database/DATABASE_SCHEMA.md).
Forward-only schema evolution, rollout, recovery, and production safety are documented
in the [Migration Policy](docs/database/MIGRATION_POLICY.md).
Required reference/bootstrap records and environment-safe fixture rules are documented
in the [Seed Data Strategy](docs/database/SEED_DATA_STRATEGY.md).
Artifact promotion, environment configuration, migration sequencing, rollout,
verification, and recovery are documented in
[Deployment](docs/deployment/DEPLOYMENT.md).
Production promotion evidence and manual sign-off use the
[Staging Checklist](docs/deployment/STAGING_CHECKLIST.md).
Approved production execution, verification, recovery decisions, and closure use the
[Production Checklist](docs/deployment/PRODUCTION_CHECKLIST.md).
Backup coverage, restore exercises, integrity validation, and recovery reconciliation
are documented in [Backup and Restore Notes](docs/deployment/BACKUP_RESTORE.md).

Business modules use the package root `com.ikal.ops` and normally follow:

The implementation workflow and completion rules for coding agents are in the
[Coding Agent Module Guide](docs/architecture/CODING_AGENT_MODULE_GUIDE.md).

```text
module/
  domain/
  repository/
  service/
  api/
  dto/
  mapper/
  event/
```

Optional `command`, `query`, `policy`, `validation`, and `integration` packages are
used when their responsibilities are real and module-owned.

## Arabic, English, and Saudi context

User-facing business data supports explicit Arabic and English fields. APIs must
support Arabic/English input and output, `Accept-Language`, RTL/LTR response metadata,
Arabic-aware search normalization, Unicode-safe validation, and preservation of
user-entered display text. Money defaults to SAR where the business rule requires it,
and timestamps are stored consistently while Saudi presentation uses Asia/Riyadh.

The canonical persistence, locale, validation, search, RTL, filename, and testing
rules are documented in [Arabic Support](docs/i18n/ARABIC_SUPPORT.md).

Privacy and security controls are designed for Saudi business context and PDPL-aligned
data minimization, access control, auditability, and sensitive-data handling. This is
an engineering baseline, not legal certification.

## API surfaces

Detailed endpoint contracts and review rules are defined in
[API Standards](docs/api/API_STANDARDS.md).

- `/api/v1/public/**`: deliberately anonymous, rate-limited endpoints that expose only
  published and active public data.
- `/api/v1/customer/**`: authenticated customer self-service with ownership checks.
- Other `/api/v1/**` management surfaces: authenticated IFM APIs with permission and
  brand/outlet/kitchen/legal-entity scope checks where applicable.
- `/api-docs/ikal-public-api-v1`: public OpenAPI contract when documentation is enabled.
- Internal and management OpenAPI contracts require authentication and are disabled by
  default in production.

## Local Setup

### Prerequisites

- JDK 21 available through `JAVA_HOME`
- Docker Desktop or Docker Engine with Docker Compose v2
- Git
- PowerShell 7 for the supplied Windows helper scripts
- A local or development OIDC issuer for authenticated API use

Maven does not need to be installed globally. Use the committed Maven Wrapper. Confirm
the required tools from PowerShell:

```powershell
java -version
docker info
docker compose version
.\mvnw.cmd -version
```

### Environment

The `local` Spring profile and Compose file provide safe development defaults for
PostgreSQL and Redis. To customize them, copy the example file:

```powershell
Copy-Item .env.example .env
```

Docker Compose reads `.env` automatically. Spring Boot does not load `.env` directly;
export any overrides needed by the Java process in the current shell:

```powershell
$env:SPRING_PROFILES_ACTIVE = "local"
$env:OIDC_ISSUER_URI = "http://localhost:18080/realms/ikal-local"
$env:OIDC_AUDIENCE = "ikal-ops-api"
```

The issuer URL must expose valid OIDC discovery metadata. This repository does not
bundle an identity-provider container. Start the approved local provider separately or
point `OIDC_ISSUER_URI` to a trusted development issuer; never use production tokens or
secrets for local work.

### Start infrastructure

The helper starts PostgreSQL 16 and Redis 7 with the expected local values:

```powershell
.\scripts\local-up.ps1
```

The equivalent direct command is:

```powershell
docker compose up -d postgres redis
```

Default connections are:

| Service | Address | Local value |
| --- | --- | --- |
| PostgreSQL | `localhost:5432` | database `ikal_ops`, user `ikal` |
| Redis | `localhost:6379` | no local password |
| Backend | `http://localhost:8080` | `/api/v1` |

Inspect readiness when needed:

```powershell
docker compose ps
docker exec ikal-ops-postgres pg_isready -U ikal -d ikal_ops
docker exec ikal-ops-redis redis-cli ping
```

The Redis command must return `PONG`. The local database uses Docker volumes, so data
survives a normal container restart.

### Apply migrations and start the server

Flyway also runs during normal Spring Boot startup. To apply and validate migrations
explicitly before starting:

```powershell
.\scripts\flyway-migrate.ps1
.\scripts\flyway-validate.ps1
```

Start the application with the local profile:

```powershell
$env:SPRING_PROFILES_ACTIVE = "local"
.\mvnw.cmd spring-boot:run
```

Useful local endpoints are:

- Health: `http://localhost:8080/actuator/health`
- Liveness: `http://localhost:8080/actuator/health/liveness`
- Readiness: `http://localhost:8080/actuator/health/readiness`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/api-docs` (authenticated except the public group)
- Checked-in exact contract: `contracts/openapi/ikal-api.yaml` (Springdoc group `ikal-api-v1`, SHA-256 in `ikal-api.meta.json`). Regenerate with `node scripts/contracts/export-ikal-openapi.mjs`.

Public endpoints may be anonymous, but customer and management endpoints require a JWT
from the configured issuer with the required audience, permissions, and scopes.

### Optional object storage

Local S3-compatible storage is provided through the optional MinIO Compose profile:

```powershell
docker compose --profile object-storage up -d object-storage
```

Set `OBJECT_STORAGE_ENABLED=true` only when exercising file flows. The API is exposed
on `http://localhost:10000` and the console on `http://localhost:10001`. Credentials in
`.env.example` are local placeholders only; never commit real secret material.

### Stop or reset local services

Stop containers while preserving local database and object-storage volumes:

```powershell
docker compose down
```

To intentionally delete all Compose-managed local data and rebuild from migrations:

```powershell
docker compose down -v
```

The `-v` command is destructive to local Docker volumes and must not be used against
shared or production infrastructure.

### Troubleshooting

- If port `5432`, `6379`, `8080`, `10000`, or `10001` is occupied, stop the conflicting
  process or override its corresponding environment variable.
- If startup fails while creating the JWT decoder, verify that `OIDC_ISSUER_URI` is
  reachable and serves correct discovery metadata.
- If Hibernate validation fails, run the Flyway migrate and validate scripts against
  the same database configured for the application.
- If Docker commands fail, start Docker and confirm `docker info` succeeds before
  rerunning the helper script.

## Docker Compose Usage

The root [`docker-compose.yml`](docker-compose.yml) is local development
infrastructure. It does not deploy the Spring Boot application and must not be treated
as a production topology. Run the backend on the host with the Maven Wrapper after its
dependencies are healthy.

### Services and profiles

| Compose service | Container | Image | Profile | Persistent volume |
| --- | --- | --- | --- | --- |
| `postgres` | `ikal-ops-postgres` | PostgreSQL 16 | default | `postgres_data` |
| `redis` | `ikal-ops-redis` | Redis 7 | default | `redis_data` |
| `object-storage` | `ikal-ops-object-storage` | MinIO | `object-storage` | `object_storage_data` |

PostgreSQL is initialized as UTF-8 and all services define health checks. MinIO is
optional and remains stopped unless its profile is selected.

### Validate and start

Review the fully resolved Compose configuration before starting services, especially
after changing `.env`:

```powershell
docker compose config
```

Start the required services in the background:

```powershell
docker compose up -d postgres redis
docker compose ps
```

Start all local infrastructure, including optional object storage:

```powershell
docker compose --profile object-storage up -d
docker compose --profile object-storage ps
```

Compose reads these local overrides from `.env`:

| Variable | Default | Purpose |
| --- | --- | --- |
| `DB_NAME` | `ikal_ops` | PostgreSQL database |
| `DB_USER` | `ikal` | PostgreSQL user |
| `DB_PASSWORD` | `ikal_dev_password` | Local PostgreSQL password |
| `DB_PORT` | `5432` | Host PostgreSQL port |
| `REDIS_PORT` | `6379` | Host Redis port |
| `OBJECT_STORAGE_API_PORT` | `10000` | Host MinIO API port |
| `OBJECT_STORAGE_CONSOLE_PORT` | `10001` | Host MinIO console port |
| `OBJECT_STORAGE_ACCESS_KEY` | local placeholder | Local MinIO user |
| `OBJECT_STORAGE_SECRET_KEY` | local placeholder | Local MinIO password |

These defaults are for an isolated developer machine only. Do not reuse them in
staging or production, commit real secrets, or expose the ports to an untrusted
network.

### Observe and operate

Inspect status and health:

```powershell
docker compose ps
docker inspect --format='{{json .State.Health}}' ikal-ops-postgres
docker inspect --format='{{json .State.Health}}' ikal-ops-redis
```

Follow all logs or one service at a time:

```powershell
docker compose logs -f
docker compose logs -f postgres
docker compose logs -f redis
docker compose --profile object-storage logs -f object-storage
```

Restart an individual dependency without deleting its data:

```powershell
docker compose restart postgres
docker compose restart redis
```

### Stop, remove, or reset

Stop containers without removing them:

```powershell
docker compose stop
```

Remove containers and the Compose network while preserving named volumes:

```powershell
docker compose down
```

Reset all local Compose data only when a destructive rebuild is intentional:

```powershell
docker compose down -v
docker compose up -d postgres redis
```

After a volume reset, Flyway recreates the schema when the application starts or when
`.\scripts\flyway-migrate.ps1` runs. Never copy local Docker volumes into source
control and never run destructive Compose commands against shared infrastructure.

## Environment Variables

Spring configuration is profile-driven through `application.yml` and
`application-{profile}.yml`. Environment variables override those files. Local Docker
Compose also reads `.env`; the Java process receives only variables exported by its
shell or deployment platform.

Use `.env.example` as a local template. `.env`, credentials, private keys, tokens, and
real third-party secrets must never be committed. Staging and production values must
come from the approved deployment secret/configuration system. Values described below
as placeholders are not valid production credentials.

### Runtime, database, identity, and networking

| Variable | Local/default value | Purpose |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `local` in `.env.example` | Selects `local`, `dev`, `staging`, `production`, or `test` configuration. |
| `SERVER_PORT` | `8080` | Backend HTTP port. |
| `DATABASE_URL` | unset | Complete production JDBC URL; overrides the composed DB host/port/name URL. |
| `DB_HOST` | `localhost` | PostgreSQL host. |
| `DB_PORT` | `5432` | PostgreSQL port. |
| `DB_NAME` | profile-specific | PostgreSQL database name. |
| `DB_USER` | local `ikal` | PostgreSQL username; required from secure configuration outside local use. |
| `DB_PASSWORD` | local placeholder | PostgreSQL password; secret outside local use. |
| `REDIS_HOST` | `localhost` | Redis host. |
| `REDIS_PORT` | `6379` | Redis port. |
| `OIDC_ISSUER_URI` | local issuer on port `18080` | Trusted issuer discovery URL; must be reachable and environment-specific. |
| `OIDC_AUDIENCE` | `ikal-ops-api` | Required JWT audience. |
| `CORS_ALLOWED_ORIGINS` | local frontend origins | Comma-separated exact trusted origins; never use `*` with credentials. |
| `COOKIE_SESSIONS_ENABLED` | `false` | Enables browser cookie sessions and CSRF protection; bearer JWT remains the default. |
| `IKAL_TRUST_FORWARDED_HEADERS` | `false` | Trusts proxy client-IP headers only when a trusted ingress overwrites them. |

`DATABASE_URL`, database credentials, issuer, audience, and CORS origins must be set to
real environment values before production deployment. Production HTTPS enforcement
and forwarded-header strategy are profile policy rather than optional local settings.

### Object storage and upload limits

| Variable | Default | Purpose |
| --- | --- | --- |
| `OBJECT_STORAGE_ENABLED` | `false` | Enables the object-storage adapter. |
| `OBJECT_STORAGE_DIRECT_UPLOAD_ENABLED` | `false` | Enables signed direct uploads where the File module permits them. |
| `OBJECT_STORAGE_ENDPOINT` | local `http://localhost:10000` | S3-compatible endpoint. |
| `OBJECT_STORAGE_REGION` | local `local` | Storage region. |
| `OBJECT_STORAGE_BUCKET` | profile-specific | Private application bucket. |
| `OBJECT_STORAGE_ACCESS_KEY` | local placeholder | Secret/reference supplied by the deployment platform. |
| `OBJECT_STORAGE_SECRET_KEY` | local placeholder | Secret/reference supplied by the deployment platform. |
| `OBJECT_STORAGE_SIGNED_UPLOAD_TTL` | `PT5M` | Signed upload lifetime. |
| `OBJECT_STORAGE_SIGNED_DOWNLOAD_TTL` | `PT2M` | Signed download lifetime. |
| `OBJECT_STORAGE_API_PORT` | `10000` | Compose-only MinIO API host port. |
| `OBJECT_STORAGE_CONSOLE_PORT` | `10001` | Compose-only MinIO console host port. |
| `MAX_UPLOAD_FILE_SIZE` | `10MB` | Maximum individual multipart file size. |
| `MAX_REQUEST_BODY_SIZE` | `10MB` | Maximum multipart request and application request-body size. |

Storage must remain private. Database records store file metadata and credential
references, not raw cloud secrets or public permanent object URLs. ISO-8601 duration
syntax is required for TTL and rate-window values (`PT5M`, `PT1H`, and similar).

### Public forms, documentation, pagination, and login

| Variable | Default | Purpose |
| --- | --- | --- |
| `PUBLIC_FORM_CAPTCHA_ENABLED` | `false` globally, `true` in production | Requires the configured CAPTCHA/Turnstile verifier for public forms. |
| `OPENAPI_ENABLED` | `false` in production | Enables production OpenAPI JSON only by explicit decision. |
| `SWAGGER_UI_ENABLED` | `false` in production | Enables production Swagger UI only by explicit decision. |
| `IKAL_API_DEFAULT_PAGE_SIZE` | `20` | Default page size. |
| `IKAL_API_MAX_PAGE_SIZE` | `100` | Maximum accepted page size. |
| `GOOGLE_OAUTH_CLIENT_ID` | empty | Trusted Google client ID when Google login is enabled. |
| `APPLE_OAUTH_CLIENT_IDS` | empty | Comma-separated trusted Apple client IDs when Apple login is enabled. |
| `LOGIN_THROTTLE_MAXIMUM_FAILURES` | `5` | Failures allowed inside the login throttle window. |
| `LOGIN_THROTTLE_WINDOW` | `PT15M` | Login throttle window. |
| `LOGIN_RISK_MAXIMUM_FAILURES` | `5` | Failures allowed before a risk lock. |
| `LOGIN_RISK_LOCK_DURATION` | `PT30M` | Risk lock duration. |

Enabling public CAPTCHA protection without a provider fails closed. Social client IDs
identify trusted applications and are configuration values; provider secrets, tokens,
authorization codes, raw card data, and CVV values must never be stored in plaintext.

### Rate limits

All windows use ISO-8601 durations. Defaults are conservative starting points and must
be reviewed against deployment capacity and abuse risk.

| Limit | Maximum variable (default) | Window variable (default) |
| --- | --- | --- |
| General API | `RATE_LIMIT_DEFAULT_MAXIMUM_REQUESTS` (`100`) | `RATE_LIMIT_DEFAULT_WINDOW` (`PT1M`) |
| OTP request | `OTP_REQUEST_RATE_LIMIT_MAXIMUM_REQUESTS` (`5`) | `OTP_REQUEST_RATE_LIMIT_WINDOW` (`PT15M`) |
| OTP verify | `OTP_VERIFY_RATE_LIMIT_MAXIMUM_REQUESTS` (`10`) | `OTP_VERIFY_RATE_LIMIT_WINDOW` (`PT15M`) |
| Contact form | `CONTACT_FORM_RATE_LIMIT_MAXIMUM_REQUESTS` (`5`) | `CONTACT_FORM_RATE_LIMIT_WINDOW` (`PT1H`) |
| Job application | `JOB_APPLICATION_RATE_LIMIT_MAXIMUM_REQUESTS` (`3`) | `JOB_APPLICATION_RATE_LIMIT_WINDOW` (`PT1H`) |
| Complaint form | `COMPLAINT_FORM_RATE_LIMIT_MAXIMUM_REQUESTS` (`10`) | `COMPLAINT_FORM_RATE_LIMIT_WINDOW` (`PT1H`) |
| Rating form | `RATING_FORM_RATE_LIMIT_MAXIMUM_REQUESTS` (`10`) | `RATING_FORM_RATE_LIMIT_WINDOW` (`PT1H`) |
| Internal login | `INTERNAL_LOGIN_RATE_LIMIT_MAXIMUM_REQUESTS` (`10`) | `INTERNAL_LOGIN_RATE_LIMIT_WINDOW` (`PT15M`) |
| Customer login | `CUSTOMER_LOGIN_RATE_LIMIT_MAXIMUM_REQUESTS` (`15`) | `CUSTOMER_LOGIN_RATE_LIMIT_WINDOW` (`PT15M`) |
| Google login | `GOOGLE_LOGIN_RATE_LIMIT_MAXIMUM_REQUESTS` (`20`) | `GOOGLE_LOGIN_RATE_LIMIT_WINDOW` (`PT15M`) |
| Apple login | `APPLE_LOGIN_RATE_LIMIT_MAXIMUM_REQUESTS` (`20`) | `APPLE_LOGIN_RATE_LIMIT_WINDOW` (`PT15M`) |
| Applicant CV upload | `APPLICANT_CV_UPLOAD_RATE_LIMIT_MAXIMUM_REQUESTS` (`3`) | `APPLICANT_CV_UPLOAD_RATE_LIMIT_WINDOW` (`PT1H`) |
| Customer attachment | `CUSTOMER_ATTACHMENT_UPLOAD_RATE_LIMIT_MAXIMUM_REQUESTS` (`10`) | `CUSTOMER_ATTACHMENT_UPLOAD_RATE_LIMIT_WINDOW` (`PT1H`) |
| Content image | `CONTENT_IMAGE_UPLOAD_RATE_LIMIT_MAXIMUM_REQUESTS` (`30`) | `CONTENT_IMAGE_UPLOAD_RATE_LIMIT_WINDOW` (`PT1H`) |
| Sensitive document | `SENSITIVE_DOCUMENT_UPLOAD_RATE_LIMIT_MAXIMUM_REQUESTS` (`10`) | `SENSITIVE_DOCUMENT_UPLOAD_RATE_LIMIT_WINDOW` (`PT1H`) |

`RATE_LIMIT_DEFAULT_FAIL_CLOSED` defaults to `false`. Set it according to the approved
availability/security policy for the deployed rate-limit backend; public form and
sensitive endpoint limits must never be bypassed merely because a client is trusted.

### Test-only variables

CI and the `test` profile use isolated values:

- `TEST_DB_URL`, `TEST_DB_USER`, and `TEST_DB_PASSWORD`
- `TEST_OIDC_ISSUER_URI` and `TEST_OIDC_AUDIENCE`

These are test configuration, not fallbacks for staging or production. CI placeholder
passwords and `.invalid` endpoints carry no authority outside their ephemeral test
environment.

## Spring Profiles

The base [`application.yml`](src/main/resources/application.yml) defines shared secure
defaults: PostgreSQL/Flyway/JPA behavior, strict JSON input, hidden error details,
health probes, localization, upload limits, API pagination, security, and rate limits.
An environment profile adds its own endpoints and operational policy. The base file by
itself is not a production deployment configuration.

| Profile | Intended use | Data policy | Important behavior |
| --- | --- | --- | --- |
| `local` | Individual developer workstation | Disposable local developer data | Local PostgreSQL/Redis/OIDC defaults, local frontend CORS, OpenAPI enabled, optional private MinIO. |
| `dev` | Shared or isolated development environment | `fake-data-only`, resettable | Separate `ikal_ops_dev` default database, dev OIDC audience, local-compatible storage, OpenAPI enabled. |
| `staging` | Production-like validation | `fake-data-only`; never unmasked production PII | Hidden error details, required smoke/security tests and manual validation, staging-specific issuer/audience/bucket. |
| `production` | Approved real operations | Real data under production controls | HTTPS required, trusted ingress headers, CAPTCHA enabled, OpenAPI/Swagger disabled by default, backups/audit/monitoring/manual approval required, direct DB edits forbidden. |
| `test` | Automated unit/integration verification | Isolated deterministic test data | Test database and issuer variables, Flyway enabled, JPA schema validation, detailed health for diagnostics. Never deploy this profile. |

### Local profile

Use `local` only on a developer machine. It expects PostgreSQL and Redis from Docker
Compose and an OIDC issuer at the configured local URL. Object storage remains disabled
unless explicitly enabled. Local credentials are placeholders and must never be copied
to a shared environment.

```powershell
$env:SPRING_PROFILES_ACTIVE = "local"
.\mvnw.cmd spring-boot:run
```

### Development profile

The `dev` profile is explicitly resettable and fake-data-only. It is appropriate for
integration work that needs a longer-lived environment than an individual workstation,
but it carries no production authority.

```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"
$env:DB_NAME = "ikal_ops_dev"
$env:OIDC_ISSUER_URI = "https://identity.dev.example.invalid/realms/ikal-dev"
.\mvnw.cmd spring-boot:run
```

Replace `.invalid` examples with approved development endpoints before starting the
application.

### Staging profile

`staging` is production-like for validation, not a source of real operational truth.
It requires environment-specific database credentials, OIDC configuration, CORS, and
storage settings. Smoke tests, security tests, and manual validation are required before
promotion. Do not load unmasked production customer, applicant, or employee data.

```powershell
$env:SPRING_PROFILES_ACTIVE = "staging"
java -jar target\ikal-ops-backend-0.1.0-SNAPSHOT.jar
```

### Production profile

`production` is the only profile intended for real operations. Its checked-in
`change_me` and `example.com` values are deliberate non-secret placeholders and must be
overridden by the deployment platform. Activating the profile alone does not authorize
a release or make placeholder configuration safe.

Production requires, at minimum:

- approved database URL/credentials and completed Flyway deployment checks;
- trusted OIDC issuer and audience;
- exact HTTPS CORS origins and trusted ingress/proxy configuration;
- Redis and private object-storage configuration where enabled;
- a working CAPTCHA provider for protected public forms;
- backup, monitoring, audit logging, secret management, and manual deployment approval;
- disabled OpenAPI/Swagger unless an explicit secure operational decision enables them.

```text
SPRING_PROFILES_ACTIVE=production
```

Never place production secrets in command-line arguments, `.env`, source YAML, logs, or
container images. Inject them using the approved secret manager or deployment runtime.

### Test profile

The `test` profile lives under `src/test/resources` and is selected by Maven/CI. It is
for automated verification only and must use isolated PostgreSQL, OIDC placeholders or
test doubles, and disposable Testcontainers resources where applicable.

```powershell
.\mvnw.cmd clean verify "-Dspring.profiles.active=test"
```

### Profile selection rules

- Select one environment profile intentionally; do not combine `local`, `dev`,
  `staging`, or `production` to merge contradictory policies.
- Prefer deployment environment configuration for deployed profiles. Command-line
  profile selection is suitable for local verification but is visible in process
  metadata.
- A profile configures dependencies; it does not start PostgreSQL, Redis, object
  storage, or the OIDC provider.
- Flyway is enabled in every defined profile and Hibernate uses `ddl-auto=validate`.
  Schema changes belong in migrations, never profile-specific Hibernate generation.
- Shared safe error behavior must not be weakened by profile overrides. Staging and
  production never expose stack traces, SQL errors, tokens, or secret references.

## Maven Commands

Always use the committed Maven Wrapper so local and CI builds use the repository’s
Maven distribution. Use `.\mvnw.cmd` in Windows PowerShell and `./mvnw` on Linux or
macOS. The examples below use PowerShell; replace only the wrapper name on Unix-like
systems.

### Build lifecycle

| Purpose | PowerShell command | Notes |
| --- | --- | --- |
| Show tool versions | `.\mvnw.cmd -version` | Confirms Maven Wrapper and Java 21. |
| Remove generated output | `.\mvnw.cmd clean` | Deletes `target/`. |
| Compile main code | `.\mvnw.cmd compile` | Runs Java compilation and MapStruct annotation processing. |
| Run unit-test lifecycle | `.\mvnw.cmd test "-Dspring.profiles.active=test"` | Runs Surefire tests; does not run Failsafe `*IT` tests. |
| Run complete verification | `.\mvnw.cmd clean verify "-Dspring.profiles.active=test"` | Clean compile, unit tests, integration tests, and verification. |
| Package executable JAR | `.\mvnw.cmd package "-Dspring.profiles.active=test"` | Runs unit tests and creates the Spring Boot JAR under `target/`. |
| Install locally | `.\mvnw.cmd clean install "-Dspring.profiles.active=test"` | Full verification plus installation into the local Maven repository. |

`clean verify` is the authoritative local correctness command. Do not infer success
from an existing `target/` directory or old Surefire/Failsafe reports.

### Unit and integration tests

Surefire runs tests matching Maven’s unit-test naming conventions during `test`.
Failsafe is configured for `**/*IT.java` and `**/*IntegrationTest.java` and runs during
`integration-test`/`verify` with the `test` Spring profile.

Run one Surefire test class or one method:

```powershell
.\mvnw.cmd test "-Dspring.profiles.active=test" "-Dtest=OpenApiConfigTest"
.\mvnw.cmd test "-Dspring.profiles.active=test" "-Dtest=OpenApiConfigTest#openApiMetadataDescribesIkalApi"
```

Run only the configured Failsafe integration-test lifecycle without first invoking the
Surefire `test` phase:

```powershell
.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify "-Dspring.profiles.active=test"
```

Run one integration-test class:

```powershell
.\mvnw.cmd test-compile failsafe:integration-test failsafe:verify "-Dspring.profiles.active=test" "-Dit.test=OpenApiGenerationIT"
```

Integration and clean-verification commands require the infrastructure described in
[Local Setup](#local-setup). Testcontainers cases also require a functioning Docker
engine.

### Run the application

Run with the local profile:

```powershell
$env:SPRING_PROFILES_ACTIVE = "local"
.\mvnw.cmd spring-boot:run
```

Alternatively, pass the profile to the Spring Boot plugin invocation:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

Package and run the executable JAR:

```powershell
.\mvnw.cmd clean package "-Dspring.profiles.active=test"
java -jar target\ikal-ops-backend-0.1.0-SNAPSHOT.jar --spring.profiles.active=local
```

The local database, Redis service, and configured OIDC issuer must be available before
normal application startup.

### Flyway commands

The Maven Flyway plugin reads `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, and
`DB_PASSWORD` from the process environment and reads migrations from
`src/main/resources/db/migration`.

```powershell
.\mvnw.cmd flyway:info
.\mvnw.cmd flyway:migrate
.\mvnw.cmd flyway:validate
```

Use the helper scripts for local defaults and error handling:

```powershell
.\scripts\flyway-migrate.ps1
.\scripts\flyway-validate.ps1
```

Never run `flyway:clean` against shared, staging, or production databases. Production
schema changes require reviewed migrations and the approved deployment process; direct
database edits are forbidden.

### Dependency inspection and security scan

Inspect the resolved dependency graph:

```powershell
.\mvnw.cmd dependency:tree
```

CI uses the pinned OWASP Dependency-Check scanner. The equivalent local scan is:

```powershell
.\mvnw.cmd org.owasp:dependency-check-maven:12.2.2:check "-DfailBuildOnCVSS=7" "-Dformats=HTML,JSON"
```

An optional NVD API key should be supplied through secure environment/configuration
handling, never committed or embedded in the command history.

### Skipping tests

`-DskipTests` is reserved for workflows that already have an independent successful
test gate, such as the dedicated CI container-image build. It must not be used as proof
of correctness or in the clean verification workflow. `-Dmaven.test.skip=true` also
skips test compilation and should not be part of normal development verification.

## Local Migration Verification

Run local migration checks with:

```powershell
.\scripts\local-up.ps1
.\scripts\flyway-migrate.ps1
.\scripts\flyway-validate.ps1
```

The full local pipeline is:

```powershell
.\scripts\full-local-check.ps1
```

Current correctness requires a fresh execution; existing generated reports are not
proof that the current tree passes. See
[test correctness evidence](docs/testing/TEST_CORRECTNESS.md). In the Ikal Project
monorepo, the executable GitHub Actions definition lives at
`../.github/workflows/ci.yml` and covers clean verification, Flyway validation,
vulnerability scanning, reports, packaging, and container validation. The workflow
files under this backend directory are retained as architecture-test fixtures; GitHub
does not execute nested `.github/workflows` directories.

## Repository Rules

**Generated build output must never be committed**, including Maven `target/`, class
files, packaged JARs, and generated test reports.

**Local PostgreSQL data must never be committed**, including Docker runtime data under
`docker/.data/`. Database structure and controlled seed changes belong in Flyway
migrations, not direct database edits.

See [repository rules](docs/architecture/REPOSITORY_RULES.md) for the complete enforced
policy.
