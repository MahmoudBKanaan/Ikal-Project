# Backend Development Profile Audit

- Record ID: BACKEND-DEV-001
- Status: Inspected / Controlled
- Actions: C-001 through C-005
- Inspection date: 2026-08-01
- Source root: `${IKAL_WORKSPACE}/backend`

## C-001 - Configuration and conditional-bean inventory

Inspected:

- `src/main/resources/application.yml`
- `src/main/resources/application-dev.yml`
- `pom.xml`
- Dev/local conditional configuration and integration ports under `src/main/java`

`application-dev.properties` does not exist. No other `application-dev.yaml` exists. The YAML profile is therefore the only committed `dev` profile configuration file.

### Dev-profile environment variables

| Variable | Dev default | Purpose |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Must be set to `dev` | Profile activation |
| `SERVER_PORT` | `8080` | Backend HTTP port |
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5433` | PostgreSQL dev host port |
| `DB_NAME` | `ikal_ops_dev` | Dev database |
| `DB_USER` | `ikal` | Database username |
| `DB_PASSWORD` | `ikal_dev_password` | Fake local database password |
| `REDIS_HOST` | `localhost` | Redis host |
| `REDIS_PORT` | `6380` | Redis dev host port |
| `OIDC_ISSUER_URI` | `http://localhost:18080/realms/ikal-dev` | Dev JWT issuer |
| `OIDC_JWK_SET_URI` | `http://localhost:18080/realms/ikal-dev/protocol/openid-connect/certs` | Dev JWT keys |
| `OIDC_AUDIENCE` | `ikal-ops-api-dev` | Token audience |
| `MFA_EXEMPT_EMAILS` | `admin@ikal.test` | Development-only seeded-admin exemption |
| `CORS_ALLOWED_ORIGINS` | Management `6002` and Public `6001`, using localhost and 127.0.0.1 forms | Browser origins |
| `OBJECT_STORAGE_ENABLED` | `false` | Object-storage feature configuration |
| `OBJECT_STORAGE_DIRECT_UPLOAD_ENABLED` | `false` | Signed direct upload gate |
| `OBJECT_STORAGE_ENDPOINT` | `http://localhost:10000` | Conditional emulator endpoint |
| `OBJECT_STORAGE_REGION` | `local` | Conditional region |
| `OBJECT_STORAGE_BUCKET` | `ikal-dev` | Conditional fake bucket |
| `OBJECT_STORAGE_ACCESS_KEY` | `ikal_dev_minio` | Fake local access value |
| `OBJECT_STORAGE_SECRET_KEY` | `ikal_dev_minio_password` | Fake local secret value |
| `OBJECT_STORAGE_SIGNED_UPLOAD_TTL` | `PT5M` | Upload grant TTL |
| `OBJECT_STORAGE_SIGNED_DOWNLOAD_TTL` | `PT2M` | Download grant TTL |

The dev profile inherits base environment variables for upload/body limits, CAPTCHA enablement, rate limits, pagination, forwarded-header trust, session mode, and optional social-login settings. Their committed defaults remain active unless explicitly overridden.

### Conditional/profile beans

| Condition | Bean behavior | Dev impact |
|---|---|---|
| `@Profile({"local", "dev"})` plus `@ConditionalOnMissingBean` | Registers fail-closed storage placeholders only when no adapter is configured | `OBJECT_STORAGE_ENABLED=true` replaces them with the MinIO dev adapter |
| `@ConditionalOnMissingBean(PublicFormCaptchaVerifier.class)` | CAPTCHA disabled returns `notRequired`; enabled without provider returns `providerUnavailable` | No external CAPTCHA is required by default; enabling it without an adapter fails closed |
| `@ConditionalOnBean(ExternalOrderHandler.class)` | Creates external-order processor only when a handler exists | Ordering integration remains inactive and outside Public SPA MVP |

Committed dev beans now implement private object-storage signing/metadata access and deterministic in-process malware-scan outcomes. No production email delivery or message-broker adapter is enabled.

## C-002 - Exact backend start command

From `${IKAL_WORKSPACE}/backend` in PowerShell:

```powershell
$env:SPRING_PROFILES_ACTIVE = 'dev'
.\mvnw.cmd spring-boot:run
```

The wrapper pins Maven 3.9.10 and currently resolves Java 21. The `.env.dev` file is not automatically loaded by Spring Boot or PowerShell; variables that differ from YAML defaults must be exported by the runbook/script before this command.

## C-003 - HTTP addressing

| Item | Dev value |
|---|---|
| HTTP origin | `http://localhost:8080` by default; `SERVER_PORT` overrides the port |
| Servlet context path | `/` (no `server.servlet.context-path` is configured) |
| API base path | `/api/v1` (`ikal.api.base-path`; controllers currently map concrete `/api/v1/...` paths) |
| Public API base | `http://localhost:8080/api/v1/public` |
| Health endpoint | `http://localhost:8080/actuator/health` |
| Liveness/readiness groups | `/actuator/health/liveness` and `/actuator/health/readiness` |
| OpenAPI document | `/api-docs` (currently access-controlled in the running backend) |
| Swagger UI | `/swagger-ui.html` |

The running workstation returned HTTP 200 with `{"status":"UP","groups":["liveness","readiness"]}` from `/actuator/health` during this audit.

## C-004 - Database contract

| Item | Dev value/behavior |
|---|---|
| Engine | PostgreSQL 16 in authoritative `docker-compose.yml` |
| Host | `${DB_HOST:localhost}` |
| Host port | `${DB_PORT:5433}` mapped to container 5432 |
| Database | `${DB_NAME:ikal_ops_dev}` |
| Username source | `${DB_USER:ikal}` environment/default |
| Password source | `${DB_PASSWORD:ikal_dev_password}` fake local environment/default |
| Persistence | Named `postgres_data` development volume; explicit confirmed reset script |
| Migrations | Flyway enabled on startup from `classpath:db/migration` |
| Schema behavior | Hibernate `ddl-auto: validate`; application code does not generate/update schema |
| Session/time behavior | Open-in-view disabled; Hibernate JDBC timezone UTC |

PostgreSQL is mandatory for backend startup because Flyway, JPA validation, and repositories initialize against it.

## C-005 - Required local dependencies

| Dependency/capability | Backend startup | Local SPA reads | Contact E2E | Job Application/CV E2E | Current dev status |
|---|---|---|---|---|---|
| PostgreSQL 16 | Required | Required | Required | Required | Persistent Compose service healthy on host 5433 / container `postgres:5432` |
| Redis 7 | Backend can start without a live connection, but dependent operations degrade | Not generally required for reads | Required because public-form rate limits fail closed | Required because public-form/file-upload rate limits fail closed | Persistent Compose service healthy on host 6380 / container `redis:6379` |
| OIDC/JWK service | Not required for anonymous startup/health | Not required for anonymous public reads | Not required while CAPTCHA/auth remains disabled | Not required for anonymous submission itself | Endpoint configured at 18080; no local service currently running; required for authenticated IFM/JWT scenarios |
| CAPTCHA adapter | Optional; disabled by default | No | Development fallback reports not required | Development fallback reports not required | No external dependency in default dev mode |
| Private object storage | Optional for process startup | No | Yes, with `OBJECT_STORAGE_ENABLED=true` | Required for the KB-required CV upload flow | MinIO Compose profile, private-bucket initializer, CORS, and signer/metadata adapter are configured and workstation-verified |
| File scanner | Optional for process startup | No | No | Required before a CV can pass `FileAsset::hasPassedVirusScan` | Deterministic synchronous dev adapter supports CLEAN, PENDING, INFECTED/REJECTED, and FAILED/QUARANTINED |
| Mail sink/email provider | Not required | No | No | Not required for submission receipt | Not Applicable until a tested flow invokes an email gateway |
| Queue/message broker | Not required | No | No | No | Not Applicable; Spring events are in-process and outbox/inbox state is PostgreSQL-backed |
| IFM | Not part of backend startup | Conditional | No | No | Start only when fake content/jobs/legal/FAQ data must be created or published |

### Operational conclusion

The backend dev profile has working database, cache, object-storage, and deterministic scan adapters for the retained write flows. An anonymous scan-status polling operation is still absent, so pending/failure progression must not be invented by the frontend; the immediate completion receipt remains the actual contract.
