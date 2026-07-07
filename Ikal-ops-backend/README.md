# Ikal Operations Management Backend

Spring Boot modular monolith for Ikal Operations Management.

## Stack

- Java 21
- Spring Boot 3
- PostgreSQL
- Flyway
- REST API under `/api/v1`
- OAuth2/OIDC JWT resource server
- OpenAPI via Springdoc
- AWS-ready container deployment

## Module Pattern

Every business module follows:

```text
domain/
repository/
service/
api/
dto/
mapper/
event/
```

The backend owns authentication, authorization, business rules, financial calculations, ZATCA state, inventory ledger state, payroll calculations, audit logging, and integration reliability.

## Local Start

```powershell
docker compose up -d postgres redis
.\mvnw.cmd spring-boot:run
```

API docs are expected at `/swagger-ui.html` after the application starts.

## Local Migration Verification

Run Flyway migrations and validation against the local PostgreSQL container:

```powershell
.\scripts\local-up.ps1
.\scripts\flyway-migrate.ps1
.\scripts\flyway-validate.ps1
```

The full local pipeline also runs migration and validation:

```powershell
.\scripts\full-local-check.ps1
```

CI runs the same migration standard through `.github/workflows/backend-ci.yml`: PostgreSQL 16 starts as a workflow service, Maven `clean verify` runs without skipped tests, and Flyway `migrate` plus `validate` runs against the CI PostgreSQL database.

## Optional Local Object Storage

The root `docker-compose.yml` includes optional S3-compatible object storage through MinIO for local file-module development.

It is disabled by default and starts only when the `object-storage` profile is requested:

```powershell
docker compose --profile object-storage up -d object-storage
```

Local endpoints:

- API: `http://localhost:9000`
- Console: `http://localhost:9001`

The credentials in `.env.example` are local development placeholders only. Do not use real production secrets.
