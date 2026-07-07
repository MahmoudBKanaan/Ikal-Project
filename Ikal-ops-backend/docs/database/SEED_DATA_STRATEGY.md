# Seed Data Strategy

## Purpose

Seed data gives the Ikal Operations Management backend the minimum reference records needed to run consistently across local, dev, test, staging, and production-like environments.

Seed data must be deterministic, reviewable, safe to rerun through Flyway, and free of real secrets or real personal data.

## Scope

Allowed seed data includes:

- Stable permissions and permission codes
- Stable system roles where the role catalog is part of the product
- Static lookup values required by code or APIs
- Local and dev-only fake organizations, users, outlets, kitchens, menu records, suppliers, employees, or customers
- Test data required by automated tests

Do not seed:

- Real passwords, API keys, OAuth secrets, access tokens, refresh tokens, private keys, or signing keys
- Real customer personal data
- Real employee personal data
- Real payroll, salary, VAT, ZATCA, supplier, banking, or accounting data
- Production deployment configuration
- AWS resources or AWS credentials

## Flyway Rules

Seed data that is required for the application to function must be inserted through versioned Flyway migrations.

Use explicit migration names:

```text
V<n>__seed_<area>_<purpose>.sql
```

Examples:

- `V6__seed_security_permissions.sql`
- `V7__seed_system_roles.sql`

Shared Flyway migrations are forward-only. After a migration has been shared, corrections must be added through a new migration instead of editing history.

## Idempotency

Seed statements must be deterministic and safe when deployments are repeated.

Preferred PostgreSQL patterns:

- Use stable codes as natural keys for reference data.
- Use `INSERT ... ON CONFLICT DO NOTHING` for immutable reference records.
- Use `INSERT ... ON CONFLICT DO UPDATE` only when the update is intentional and reviewed.
- Keep generated UUIDs out of reference seed data when stable IDs are required by tests or documentation.

## Environment Rules

Production and staging seed data must be limited to required reference data.

Local and dev fake data may be larger, but must remain clearly fake and must not include real personal, payroll, banking, tax, or customer data.

Test data should live in test fixtures, Testcontainers setup, or test-only SQL resources unless the application requires the records in every environment.

## Security Rules

Seed data must not bypass the security model.

- Permissions and roles may be seeded as catalog data.
- User-role assignments for real users must not be seeded into production migrations.
- OAuth/JWT configuration stays in environment configuration, not seed data.
- Secret references may be stored only as references, never as secret values.

## Ownership And Scope

Seeded business records must include the correct ownership columns:

- `ikal_company_id`
- `legal_entity_id`
- `brand_id`
- `outlet_id`
- `kitchen_id`

Fake local/dev data must still follow the same ownership and access-policy model as real data.

## Review Checklist

Every seed-data change must answer:

- Is this data required in every environment?
- Is it deterministic and safe to apply through Flyway?
- Does it avoid real secrets and real personal data?
- Does it preserve tenant, legal entity, brand, outlet, and kitchen scope?
- Does it use stable codes or identifiers where future migrations depend on it?
- Is it covered by unit, architecture, or integration tests where practical?

## Current State

The current foundation migrations create schema, constraints, indexes, and audit columns. They do not insert business seed data yet.

The first seed migrations should be limited to security catalog data, such as permission codes and system role definitions, when those modules are ready.
