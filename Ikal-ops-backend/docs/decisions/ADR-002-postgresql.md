# ADR-002: Use PostgreSQL

## Status

Accepted

## Context

The backend is the system of record for operations, accounting, VAT/ZATCA, payroll, inventory, CRM, and analytics.

## Decision

Use PostgreSQL as the authoritative relational database.

## Consequences

Positive:

- Strong relational integrity.
- Transaction support.
- JSONB support for raw integration payloads.
- Mature indexing and reporting capabilities.
- Strong fit for accounting, inventory, payroll, and scope ownership data.

Tradeoffs:

- Schema changes must be managed carefully through Flyway.
- Query performance requires deliberate indexes for scope and reporting queries.
