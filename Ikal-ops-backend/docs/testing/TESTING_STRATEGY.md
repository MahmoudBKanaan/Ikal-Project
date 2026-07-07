# Testing Strategy

## Goals

Testing must prove business correctness, security enforcement, scope isolation, audit creation, migration validity, and API contract behavior.

## Test Layers

| Layer | Purpose |
| --- | --- |
| Unit tests | Domain methods, value objects, helpers, mappers |
| Service tests | Business rules, permissions, scopes, state transitions, audit |
| Repository tests | Scope-safe queries and persistence behavior |
| Controller integration tests | API envelope, validation, auth, OpenAPI behavior |
| Migration tests | Flyway migration validity against PostgreSQL |
| Access policy tests | Permission failure, scope failure, field-level rules |
| Local pipeline | Docker Compose, Flyway, Maven test, verify, package |

## Required Cases Per Module

- Happy path
- Validation failure
- Permission failure
- Scope failure
- State transition failure
- Audit event creation
- Database migration validity

## Test Profile

Spring tests use:

```text
spring.profiles.active=test
```

Configuration file:

```text
src/test/resources/application-test.yml
```

## Testcontainers

Repository and integration tests should use PostgreSQL Testcontainers support where database behavior matters.

The local Maven test command remains compatible when Docker is unavailable; Docker-backed integration tests should be marked or configured so they fail only in the full local pipeline when Docker is required.

## Full Local Check

Run:

```powershell
.\scripts\full-local-check.ps1
```

The full local check runs:

1. Docker Compose for PostgreSQL and Redis
2. Flyway migrate
3. Flyway validate
4. Maven test
5. Maven verify
6. Maven package

Tests must not be skipped.
