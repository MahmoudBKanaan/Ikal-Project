# Deployment

This document defines the SKB v3 deployment contract for the IKAL backend. It covers
artifact creation, environment promotion, configuration, schema migration, rollout,
verification, rollback, and production governance. It does not claim that production
infrastructure or automatic deployment exists in this repository.

Operational monitoring, incident response, credential rotation, backup/restore, and
emergency-access procedures are defined in
[Security Operations](../security/SECURITY_OPERATIONS.md). Database changes follow the
[Migration Policy](../database/MIGRATION_POLICY.md).
Detailed backup coverage, restore exercises, validation, and point-in-time
reconciliation are defined in [Backup and Restore Notes](BACKUP_RESTORE.md).

## Deployment principles

- Build once and promote the same immutable artifact through staging to production.
- Select exactly one environment profile; do not combine environment profiles.
- Supply environment configuration and secrets at runtime. Never bake production
  values into source, the JAR, container image, command line, or `.env` files.
- Production changes require review, CI evidence, manual approval, an owner, a rollback
  or forward-fix plan, and post-deployment verification.
- Flyway is the only production schema-change mechanism. Never edit an applied
  migration or use Hibernate schema generation as schema truth.
- Deployments must preserve business, audit, security, payment, and integration truth.
- No direct production database edit is allowed outside the approved emergency process.

## Environments

| Profile | Purpose | Data policy | Deployment policy |
| --- | --- | --- | --- |
| `local` | Individual developer workstation | Fake/disposable data only | Docker Compose infrastructure; local OIDC; OpenAPI enabled |
| `dev` | Shared or isolated unstable development | Fake, resettable data only | CI deployment may be added; no production authority |
| `staging` | Production-like release validation | No unmasked production personal data | Production-like configuration, smoke/security tests, and manual validation |
| `production` | Approved real operations | Real data under production controls | Manual approval, backups, audit, monitoring, secret manager, safe errors |
| `test` | Automated test execution | Generated fixtures/containers | Never used to serve application traffic |

Local and development defaults are not production fallbacks. Staging and production
must use distinct databases, caches, object-storage buckets, identity-provider clients,
provider credentials, CAPTCHA configuration, encryption keys, and network boundaries.

## Deployable artifacts

The supported application artifact is the Spring Boot executable JAR produced under
`target/`. The root `Dockerfile` packages that JAR on Eclipse Temurin Java 21, exposes
port `8080`, and starts it with `java -jar app.jar`.

The CI container workflow currently builds and inspects a local validation image; it
does not publish to a registry. A hosted deployment must add an approved registry and
promotion mechanism before production use.

Every promoted artifact must be traceable to:

- source commit and reviewed change;
- CI run and test/migration/security-scan evidence;
- artifact version and cryptographic digest;
- build toolchain/base-image identity;
- approving release record.

Tagging is informational; deployment must pin the immutable digest. Do not rebuild the
same source independently for each environment.

## Build and CI gates

Use JDK 21 and the committed Maven Wrapper. The authoritative application verification
command is:

```powershell
.\mvnw.cmd clean verify "-Dspring.profiles.active=test"
```

The committed workflows cover unit tests, integration tests, Flyway validation,
format/checkstyle policy, dependency vulnerability scanning, container-image build,
test reports, and clean-checkout verification. A release candidate must not be
promoted when a required gate is missing, cancelled, stale, or failing.

After successful verification, package the JAR and build the image:

```powershell
.\mvnw.cmd clean package "-Dspring.profiles.active=test"
docker build --tag ikal-ops-backend:<version> .
```

These commands are developer equivalents, not authorization to publish or deploy. CI
should produce the release artifact so provenance is retained.

## Runtime topology

The backend requires:

- Java 21 application runtime;
- PostgreSQL as the durable system of record;
- Redis for configured cache/rate-limit/runtime concerns;
- trusted OAuth2/OIDC issuer for bearer-token validation;
- private S3-compatible object storage for enabled file flows;
- secret manager and encryption/key service;
- centralized logs, metrics, alerts, and audit evidence;
- approved payment, CAPTCHA, notification, and platform integrations when enabled.

Target hosted direction is AWS-compatible: RDS PostgreSQL, ElastiCache Redis, S3, KMS,
Secrets Manager, CloudWatch/CloudTrail, WAF, and SQS/EventBridge where asynchronous
integration requires them. These are architectural candidates, not provisioned
resources in this repository.

Run the application behind an approved TLS-terminating ingress/load balancer. Only the
ingress is publicly reachable. Databases, caches, storage administration, and internal
management paths remain private. Configure trusted forwarded headers explicitly so
HTTPS enforcement and client-address controls cannot be spoofed.

## Configuration and secrets

Set `SPRING_PROFILES_ACTIVE` explicitly to `dev`, `staging`, or `production`. Runtime
configuration includes, at minimum:

- server port and trusted proxy behavior;
- PostgreSQL URL/user/credential;
- Redis host/port and credential/TLS policy where applicable;
- OIDC issuer and API audience;
- exact CORS allowlist and cookie/CSRF policy;
- private object-storage endpoint, region, bucket, and credentials;
- upload limits and scan integration;
- CAPTCHA enforcement/provider settings;
- enabled third-party integration references;
- OpenAPI/Swagger policy and observability settings.

The complete variable catalogue is in the
[README environment-variable section](../../README.md#environment-variables).

Non-secret configuration is supplied by the deployment platform. Secret values come
from the approved secret manager through workload identity or a protected injection
mechanism. Application/database rows contain credential references only. Production
startup must fail closed when required identity, CAPTCHA, payment, signature, storage,
or secret configuration is absent or a placeholder.

Never expose values through shell history, process arguments, CI output, actuator
environment endpoints, support bundles, or deployment manifests committed to source.
Record secret references and versions—not values—in the release record.

## Local deployment

The root `docker-compose.yml` is for local infrastructure only and is not a production
topology. It provides PostgreSQL 16, Redis 7, and optional MinIO object storage.

```powershell
.\scripts\local-up.ps1
$env:SPRING_PROFILES_ACTIVE = "local"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

For the full local verification workflow:

```powershell
.\scripts\full-local-check.ps1
```

Never reuse Compose credentials, copy its volumes into hosted environments, or run
`docker compose down -v` against shared/durable infrastructure.

## Release preparation

Before staging deployment, the release owner records:

1. artifact version/digest, source commit, scope, and approvals;
2. completed CI gates and accepted findings with expiry;
3. configuration changes and secret references/rotation needs;
4. Flyway versions, migration risk, expected duration, locks, and data checks;
5. compatibility of application, database, workers, and external contracts;
6. rollout method, capacity, health thresholds, and observation window;
7. rollback/forward-fix decision points and responsible operators;
8. backup/recovery-point evidence for production-risk changes;
9. customer/operator communication and maintenance window if required.

Use expand–migrate–contract for changes spanning application and schema versions.
Deploy backward-compatible schema expansion before code that requires it. Contract old
schema only after all running versions and workers stop using it and the deprecation
window has passed.

## Staging deployment and promotion

Deploy the immutable candidate to staging with staging-specific secret references.
Apply and validate Flyway migrations through the same mechanism planned for production.
Then verify:

- application startup, liveness, and readiness;
- authenticated JWT issuer/audience enforcement and anonymous public access boundaries;
- database/Redis/storage connectivity and critical read/write flows;
- permission, scope, safe-error, localization, and RTL/LTR behavior;
- upload scanning and sensitive-file access where enabled;
- integration/webhook signature and idempotency paths using staging providers;
- audit/security events, request-ID propagation, metrics, logs, and alert delivery;
- critical order, payment, complaint, recruitment, and HR flows applicable to release.

Staging approval requires documented smoke/security results and manual validation. Do
not promote by changing the candidate image. Promote the same digest with production
configuration only.

Record the evidence and promotion decision using the
[Staging Checklist](STAGING_CHECKLIST.md).

## Production rollout

The exact orchestration commands belong to the approved hosting platform runbook.
The platform-independent sequence is:

1. Confirm change window, operators, approval, communication, monitoring, and recovery
   evidence. Freeze unrelated high-risk changes.
2. Confirm the artifact digest and production configuration/secret references without
   displaying values.
3. Validate migration state and apply approved Flyway migrations once through a
   controlled migration job. Do not let unconstrained replicas race migrations.
4. Start new instances without sending traffic. Require successful startup, liveness,
   and readiness before registration.
5. Shift a small portion of traffic when the platform supports canary/rolling rollout.
   Watch errors, latency, saturation, authentication denials, audit writes, queue
   backlog, database health, and business-flow indicators.
6. Continue gradually only while release thresholds remain healthy. Drain old
   instances gracefully so in-flight requests are not terminated.
7. Complete post-deployment verification and maintain the defined observation window.
8. Record final version/digest, migrations, times, operators, evidence, and outcome.

Execute and retain the release evidence using the
[Production Checklist](PRODUCTION_CHECKLIST.md).

Use at least two healthy instances for availability where the hosting design and load
justify it. Application instances must be disposable; durable state belongs in
approved managed dependencies.

## Health and verification

The standard probe paths are:

```text
/actuator/health/liveness
/actuator/health/readiness
```

Liveness answers whether the process should be restarted. Readiness answers whether
it may receive traffic. Do not use a dependency outage to create an uncontrolled
restart loop. Protect actuator exposure: publish only approved health information and
never expose environment, configuration, heap, or sensitive diagnostic endpoints.

Post-deploy verification checks the deployed digest/profile, migration version,
readiness across instances, representative public and protected requests, request IDs,
safe localized errors, audit persistence, enabled integration health, and alert/log
delivery. Use synthetic or specifically approved accounts and avoid real personal data
in verification evidence.

## Rollback and forward recovery

Stop the rollout when health thresholds fail, security controls are absent, migration
invariants fail, audit evidence is unavailable, data integrity is uncertain, or a
critical business flow regresses.

Application-only rollback redeploys the last approved immutable digest and restores its
compatible configuration. Database migrations are forward-only after application.
Never undo them by editing Flyway history or casually running reverse SQL. Prefer a
new forward-fix migration. Restore a database only for an approved recovery scenario
with known data-loss implications and the security-operations restore procedure.

If a new schema is not backward compatible with the previous application, do not
attempt application rollback; contain traffic and execute the pre-approved forward-fix
plan. Reconcile in-flight messages, inbox/outbox state, provider callbacks, uploads,
and partially completed business operations after recovery. Open an incident when
confidentiality, integrity, evidence, or material availability may be affected.

## Production safeguards

- Manual production approval is mandatory; this repository has no automatic
  production deployment.
- Production secrets must come from a secret manager.
- HTTPS, strict CORS, safe errors, CAPTCHA policy, audit logging, monitoring, and
  backups are mandatory.
- OpenAPI/Swagger and debug endpoints are disabled by default.
- Production logs must not contain tokens, OTPs, credentials, card data, document
  contents, or unrestricted personal/provider payloads.
- Sensitive file storage is private and access-controlled.
- Emergency access and direct database actions follow
  [Security Operations](../security/SECURITY_OPERATIONS.md).

## Current repository boundary

This repository provides application profiles, local Compose infrastructure, Flyway
migrations, build/test workflows, a Dockerfile, and documentation. It does not provide:

- provisioned production AWS resources or network topology;
- a production container registry/release-signing configuration;
- deployment manifests for ECS, EKS, Kubernetes, or another runtime;
- real secrets or provider connections;
- automated staging or production deployment;
- organization-specific contacts, alert thresholds, maintenance windows, or legal
  notification procedures.

Those items require an approved infrastructure implementation and restricted
organization runbooks before go-live.
