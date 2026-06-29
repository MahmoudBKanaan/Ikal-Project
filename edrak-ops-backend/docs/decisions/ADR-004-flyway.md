# ADR-004: Use Flyway for Database Migrations

## Status

Accepted

## Context

The schema must support many regulated and auditable domains. Schema drift between environments would create high operational risk.

## Decision

Use Flyway for database migrations.

## Consequences

Positive:

- Repeatable schema creation.
- Versioned database history.
- CI/local validation through `flyway:validate`.
- Clear deployment migration path.

Tradeoffs:

- Migrations require discipline and review.
- Shared or production migrations should be forward-only.
- Hibernate schema generation must not be used as the source of truth.
