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

## Seed data classifications

Every proposed row belongs to exactly one class:

| Class | Shared Flyway migration | Production allowed | Examples |
| --- | --- | --- | --- |
| Required reference catalogue | Yes | Yes | Permission codes, required roles, sales-channel codes, notification template codes |
| Controlled bootstrap business data | Yes, only with explicit SKB/product authority | Yes | Canonical Ikal company and approved initial brand portfolio |
| Environment configuration | No | No | OIDC issuer, bucket, endpoints, feature flags, secret references supplied by deployment |
| Local/demo fixture | No shared migration | No | Fake users, outlets, kitchens, customers, orders |
| Test fixture | Test resources/Testcontainers only | No | Scenario-specific entities and edge cases |
| Operational/transactional data | No | No | Real users, role assignments, orders, payments, applications, HR requests, audit events |

“Useful for a demo” is not enough to make a row production seed data. If runtime administrators
can create/manage it safely and the application does not require an initial instance, prefer the
management API or controlled setup process.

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

### Production controls

- Production uses only the reviewed shared location `classpath:db/migration`; it must not load a
  local/dev/demo seed location.
- Approved production seed targets are limited to reviewed required catalog/bootstrap tables:
  currently `ikal_companies`, `permissions`, `roles`, `role_permissions`, `access_scopes`,
  `brands`, `sales_channels`, and `notification_templates`. Adding another table requires an
  explicit update to this policy and proof that it is reference/bootstrap data rather than
  configuration or operational state.
- Every production seed change requires a new forward-only Flyway migration, code review, stable
  conflict keys, and automated seed-policy coverage.
- Production seeds must never create user accounts, user-role/scope assignments, operational
  transactions, PII, secrets, or environment configuration.
- Broad sample datasets and scenario fixtures are never production seed data.

Local and dev fake data may be larger, but must remain clearly fake and must not include real personal, payroll, banking, tax, or customer data.

Test data should live in test fixtures, Testcontainers setup, or test-only SQL resources unless the application requires the records in every environment.

Production migrations are not a mechanism for environment-specific activation. Optional provider
channels, integrations, notification delivery adapters, and features remain inactive until an
authorized operational/configuration workflow enables them.

## Current Brand Portfolio

Brand records are data, never Java enums or hard-coded business rules. If current brands are seeded,
only SH’Hala, SHabab, CheesyPal, and Luqma may be inserted as the current SKB v3 portfolio.

Seeded brands are ordinary editable `Brand` records. Authorized management operations may rename,
reposition, activate/deactivate, update descriptions, or change their optional legal-entity link.
The seed establishes an initial record; it must not create an immutable portfolio.

LasTapas, Papel, and Tillit must not be inserted by Flyway as current seed brands. They may only be
created later as normal `Brand` records following an explicit business decision.

## Security Rules

Seed data must not bypass the security model.

- Permissions and roles may be seeded as catalog data.
- Seeded role permissions follow least privilege: CEO receives business permissions without
  technical administration; System Admin receives an explicit technical allowlist without
  financial, HR-sensitive, legal, or approval authority.
- Role-permission seeds must select one company-scoped role by stable code, grant named permissions
  only, and use conflict-safe inserts. Wildcard grants and broad cross joins are forbidden.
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

Reference rows use the narrowest real ownership. A permission is global catalogue data when its
schema defines it that way; roles/access scopes and business records are company-scoped. Never use
an arbitrary first row, hard-coded environment UUID, or cross join to choose ownership.

## Stable identity and dependencies

- Prefer an immutable stable business code protected by a unique constraint (`code`,
  `permission_code`, `brand_code`, or template code).
- Use a documented fixed UUID only when another seed, external contract, fixture, or operational
  process genuinely depends on that UUID. Otherwise resolve the parent by stable code.
- A seed migration must fail if a required parent code is missing or non-unique; it must not insert
  a dangling/null relationship silently.
- Later seeds select parents by stable keys and specify exact intended rows. Broad cross joins,
  “first company/role”, name-only joins, and locale-dependent matching are forbidden.
- Stable codes are API/security contracts. Rename through a reviewed forward migration and update
  every permission, role, template, integration, test, and client reference.

## Insert and conflict policy

Choose conflict behavior per field ownership:

| Field kind | Seed behavior on conflict |
| --- | --- |
| Immutable identity/code | Match; never silently replace with another identity |
| SKB-owned catalogue description/name | Update only when the migration intentionally corrects canonical catalogue text |
| Operator-owned status/configuration | Preserve existing value |
| User-edited brand/content text | Preserve unless an explicit approved correction owns that field |
| Role-permission join | Insert exact allowlisted pair; do not revoke unrelated grants implicitly |
| Secret/credential/configuration | Never seeded |

`ON CONFLICT DO NOTHING` is preferred when an existing valid row must be preserved. `DO UPDATE`
must list only seed-owned columns; it must not reset activation status, optional legal-entity links,
operator edits, or lifecycle fields. Do not use `REPLACE`, delete-and-reinsert, truncate-and-reload,
or an upsert that changes UUID identity.

Flyway normally executes a versioned seed once, but conflict safety still matters for clean
recovery, controlled reconciliation, tests, and unusual pre-existing schemas. It is not permission
to rerun historical SQL manually in production.

## Deprecating or correcting seeded data

Never edit a shared seed migration. Add a new higher version that identifies the row by stable
code and applies the smallest safe correction.

- Add a catalogue row through a new seed migration.
- Correct canonical bilingual text with an explicit targeted update and audit/release note where
  operationally relevant.
- Deprecate a permission/template/channel by disabling it through its supported status and migrate
  dependencies first; do not hard-delete history-referenced rows.
- Permission removal requires role-grant review and must not leave endpoints unintentionally open
  or operators locked out.
- Role changes preserve least privilege and separation of duties. CEO/System Admin allowlists are
  explicit; never grant all permissions via wildcard/cross join.
- Brand changes after bootstrap are operational business changes through authorized services, not
  repeated seed enforcement.
- Optional HungerStation/Jahez activation is operational integration state. Future reconciliation
  seeds preserve the existing `status`.

For an incorrect production seed, assess affected environments/rows, take a backup for material
changes, add a deterministic forward repair, verify counts/invariants, and follow the
[Migration Policy](MIGRATION_POLICY.md). Do not modify Flyway checksums/history.

## Current shared seed catalogue

| Area | Migration(s) | Seed contract |
| --- | --- | --- |
| Core permissions/roles | V14–V17, V42–V44 and later permission additions | Stable permission codes and least-privilege CEO/System Admin catalogues |
| Canonical company/scope | V24, V41 | Ikal company and required company-level scope |
| Current brands | V40 | SH’Hala, SHabab, CheesyPal, Luqma as editable data |
| Public sales channels | V46 | `IKAL_APP`, `IN_BRANCH`, `DRIVE_THROUGH`, `PHONE`, `WHATSAPP` active |
| Optional platform channels | V47 | `HUNGERSTATION`, `JAHEZ` inactive unless operationally enabled |
| Sensitive/module permissions | V65, V89–V91, V106, V114, V134–V136, V138 | Exact new permission codes required by implemented modules |
| Notification templates | V124–V126 | Bilingual order, complaint, and recruitment template catalogue |

Migration numbers describe current history, not a pattern to copy or edit. The migration directory
and [Database Schema](DATABASE_SCHEMA.md) remain authoritative for deployed state.

## Validation and testing

Seed verification must cover:

1. clean V1-to-latest PostgreSQL migration and Flyway validation;
2. expected stable codes exist exactly once with correct bilingual/nonblank fields;
3. foreign keys and company/scope ownership are valid;
4. seed SQL contains no plaintext secret, credential, token, OTP, card data, or real PII;
5. only the four approved current brands are bootstrapped;
6. the five first-party/public channels are active and optional aggregators start inactive;
7. reconciliation preserves operator-controlled optional-channel status and editable business fields;
8. CEO and System Admin permission sets match explicit allowlists and separation of duties;
9. role-permission joins contain no wildcard/broad cross-join grants;
10. production migration locations contain no fake users, transactions, or sample scenario data;
11. Arabic text is valid UTF-8 and matches the intended authored value;
12. upgrades from the previous release do not overwrite existing operational facts.

Use Testcontainers PostgreSQL for database behavior. Static architecture tests may enforce file
names, target allowlists, forbidden secret/PII patterns, and portfolio/channel rules, but they do
not replace executing the migrations on PostgreSQL.

## Review Checklist

Every seed-data change must answer:

- Is this data required in every environment?
- Is it deterministic and safe to apply through Flyway?
- Does it avoid real secrets and real personal data?
- Does it preserve tenant, legal entity, brand, outlet, and kitchen scope?
- Does it use stable codes or identifiers where future migrations depend on it?
- Is it covered by unit, architecture, or integration tests where practical?
- Is the row classified as required reference/bootstrap data rather than configuration, fixture,
  or operational state?
- Does conflict handling update only seed-owned fields and preserve operator/user-owned state?
- Are parent rows resolved by stable keys with an exact expected cardinality?
- Does a forward correction/deprecation preserve history and existing production facts?
- Has clean-install and previous-release upgrade behavior been verified on PostgreSQL?

## Current State

LasTapas, Papel, and Tillit must not be inserted by Flyway as current seed brands. The four SKB v3
current brands are SH’Hala, SHabab, CheesyPal, and Luqma.

Current shared seed migrations provide the security catalog, canonical Ikal company, the four SKB v3
current brands (SH’Hala, SHabab, CheesyPal, and Luqma), and the five public sales channels
(`IKAL_APP`, `IN_BRANCH`, `DRIVE_THROUGH`, `PHONE`, and `WHATSAPP`). Brand seeds use stable
identifiers and codes and do not create mandatory legal-entity links.

Optional platform sales channels (`HUNGERSTATION` and `JAHEZ`) are seeded as `INACTIVE`. Integration
configuration may activate them; seed conflict reconciliation must preserve that operational status.

Future shared seeds must remain limited to required reference or bootstrap data. Environment-only
sample business records belong in local/dev fixtures rather than production Flyway migrations.

The minimum local/dev bootstrap is the canonical Ikal company, required security catalog and roles,
one company-level access scope, and the four current brand records. Shared migrations must not create
sample users, user role/scope assignments, legal entities, outlets, kitchens, departments, cost centers, customers, employees,
orders, or event history. Add fake scenario data only through explicit local/dev test fixtures.
