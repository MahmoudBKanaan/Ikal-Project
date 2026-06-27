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
docker compose -f docker/docker-compose.local.yml up -d
mvn spring-boot:run
```

API docs are expected at `/swagger-ui.html` after the application starts.

