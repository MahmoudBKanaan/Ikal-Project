# Edrak Operations Management Backend

Spring Boot modular monolith for Edrak Operations Management.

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
