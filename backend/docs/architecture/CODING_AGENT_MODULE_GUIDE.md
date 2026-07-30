# Coding Agent Module Guide

This guide translates SKB v3 into a repeatable workflow for coding agents and
engineers changing an IKAL backend module. SKB v3 is the implementation authority;
existing code is evidence of current state, not permission to preserve a conflict.

Use this guide with [Module Ownership](MODULE_OWNERSHIP.md),
[Package Structure](PACKAGE_STRUCTURE.md), and `docs/modules/<module>/README.md`.

## 1. Establish the requested scope

Before editing:

1. Read the applicable SKB section and its security, data, API, Arabic, audit, event,
   and testing cross-references.
2. Inspect the module's production code, tests, migrations, documentation, and direct
   dependencies. Search for an existing implementation before adding another.
3. Inspect repository changes when available. Preserve unrelated user work; never
   reset or reformat it casually.
4. Classify the request as implementation, diagnosis, tests, or documentation. Do not
   broaden it into unrelated module completion.
5. Confirm the target is active MVP scope. A post-MVP placeholder does not authorize
   production entities, services, endpoints, migrations, or seed data.
6. List required invariants, access rules, data changes, audit/events, API effects,
   localization, and tests before choosing files.

When code and SKB conflict, make the smallest safe SKB-aligned correction in scope and
document compatibility decisions. Do not invent legal, financial, or provider rules.

## 2. Module placement and ownership

Production code uses `com.ikal.ops.<module>`. Active business modules normally contain:

```text
domain/
repository/
service/
api/
dto/
mapper/
event/
```

Add optional `command`, `query`, `policy`, `validation`, or module-local `integration`
packages only for a real responsibility. Each top-level module has `package-info.java`
describing purpose, ownership, SKB status, and boundaries.

Key ownership rules:

- `organization`, `legalentity`, `brand`, `outlet`, and `kitchen` remain distinct.
- Brands are database records, never Java enums or hard-coded routes/rules.
- Legal entity is not brand identity. A brand may exist without one, and one legal
  entity may own multiple brands.
- A module may reference another owner's UUID or narrow service/port, but must not
  mutate the owner's tables through its repository.
- Avoid cross-module cycles. Prefer domain events or explicit contracts.
- Shared envelopes, request context, localization, authorization, and audit
  infrastructure stay in their foundation modules—not copied into business modules.

Consult [Module Ownership](MODULE_OWNERSHIP.md) before placing a type. If ownership is
materially ambiguous, request direction instead of creating a new catch-all package.

## 3. Domain entities

Every applicable JPA entity has:

- UUID identifier;
- protected no-argument JPA constructor;
- public domain constructor for required business fields;
- optimistic version when mutable;
- created/updated actor and timestamp metadata;
- deleted actor/timestamp for soft deletion;
- enum state where lifecycle matters;
- explicit methods that preserve invariants.

Do not expose general setters for protected state. Reject invalid relationships,
quantities, money, transitions, and lifecycle actions. Use immutable snapshots for
historical truth such as order item names/prices. Use `Instant`/`timestamptz` and
`BigDecimal` plus explicit currency; never floating point for money.

Avoid generated equality/to-string behavior that traverses lazy relationships or
exposes sensitive data. Use cascading deliberately; durable business/audit truth must
not be deleted as an incidental relationship operation.

## 4. Services own business and security rules

Services use constructor injection and define transaction boundaries. A protected
operation normally:

1. resolves the trusted actor/context;
2. enforces an exact permission through `PermissionService`;
3. loads through an accessible query or immediately enforces required scope;
4. enforces ownership, sensitive-field, and object-state rules;
5. validates references through their owning module contract;
6. executes domain behavior and persists transactionally;
7. creates required audit/security records;
8. publishes a domain event or durable outbox event where needed;
9. maps an authorized response.

Controllers are never the final authorization boundary. Services remain safe when
called by controllers, workers, schedulers, consumers, or other services. Never trust
client actor/scope, totals, prices, payment state, status, or audit fields.

Customer self-access verifies ownership. System administrator status does not imply
HR, financial, or legal approval access. Broad executive access is still scoped and
audited.

## 5. Repositories and queries

Repositories are internal to services; controllers and external adapters never call
them directly. Scoped modules use patterns such as:

- `findAccessibleById(...)`;
- `searchAccessible(...)`;
- `existsByIdAndScope(...)`.

Queries include company and narrower scope, ownership/publication/activity conditions,
and soft-delete exclusion. Never load cross-scope data and filter it in memory. Avoid
plain `findById` for scoped access unless a mandatory check immediately follows and
cannot be bypassed.

Search, sorting, and filtering use explicit allowlists and bound parameters. Pagination
has bounded size and stable ordering. Add indexes for approved access/search paths and
exercise their semantics with PostgreSQL repository tests.

## 6. Controllers, DTOs, and mappers

Controllers validate request DTOs, obtain trusted current-user/locale context, call a
service, return `ApiResponse`, and document the correct OpenAPI group. They contain no
pricing, lifecycle, authorization, repository, audit, notification, or persistence
logic and never return entities.

Use records where practical and clear names such as `CreateRequest`, `UpdateRequest`,
`SearchQuery`, action request, `SummaryResponse`, and `Response`. Keep public,
customer, management, and sensitive response DTOs separate.

Use MapStruct for non-trivial mapping. Request mapping covers safe fields only;
relationships, totals, state, actors, and audit values come from services/domain
methods. Update mapping must not bypass invariants. Test mappings where omission or
sensitive exposure would matter.

## 7. Access decision record

Answer these for each use case:

| Decision | Required answer |
| --- | --- |
| Authentication | Anonymous, customer, employee-self, or internal user? |
| Permission | Exact stable permission code? |
| Scope | Company, legal entity, brand, outlet, kitchen, department, or channel? |
| Ownership | Which actor/object relationship? |
| State | Which states permit the action? |
| Sensitive fields | Separate permission and response DTO? |
| Evidence | Audit event, security event, or both? |

Public APIs expose deliberately anonymous, active/published, minimized data and are
rate limited. Customer APIs enforce self-access. Management APIs require authentication,
permission, and applicable scopes. Knowing a file or object UUID is not authorization.

## 8. Audit, events, notifications, and integrations

Services create audit events with sensitive actions; controllers do not. Use
`SecurityEvent` for suspicious denials or abuse. Never include secret values or
sensitive content in metadata.

Domain events are immutable completed facts. Notifications subscribe to domain events,
not controller orchestration. Use outbox records for reliable asynchronous integration
and inbox/idempotency records to prevent duplicate effects. Verify webhooks over the
required original bytes before trusting state. Restrict raw payloads and persist only
secret references.

## 9. Migrations and seed data

Flyway SQL is schema truth; Hibernate validates it.

- Add a new monotonically versioned migration; never edit one shared/applied.
- Preserve production data and UUIDs using expand–migrate–contract.
- Backfill and verify before tightening constraints.
- Do not truncate/drop durable data or rewrite append-only history casually.
- Align nullability, enum checks, precision, timestamps, keys, indexes, and soft delete.
- Define scoped uniqueness explicitly.
- Seed only stable SKB reference/bootstrap data. Brands are data, not code constants.
- Never seed secrets, credentials, personal data, transactions, or fake production
  truth.

Follow [Migration Policy](../database/MIGRATION_POLICY.md) and
[Seed Data Strategy](../database/SEED_DATA_STRATEGY.md).

## 10. Arabic and English

Translatable business fields use explicit Arabic/English columns. User-authored free
text remains one Unicode field where translation is not required. Management returns
both languages; public/customer display fields may resolve locale with fallback.

Use shared code-point length, Arabic-safe validation, whitespace, markup, and control
character utilities. Preserve display spelling and keep normalized search separate.
Responses report locale and `RTL` for Arabic / `LTR` otherwise. Keep message-bundle
key parity and safe English fallback. Follow
[Arabic Support](../i18n/ARABIC_SUPPORT.md).

## 11. Files, payments, and sensitive data

File flows use the File module: generated object keys, private storage, size/extension/
MIME/magic-byte/executable/scan checks, purpose, authorization, and sensitive-download
audit. Original Arabic filenames are display metadata only.

Payments use tokenization/hosted checkout. Never persist card number, CVV, or
client-declared paid status. Only PaymentService changes trusted payment state after
provider verification or a verified webhook. Refunds require permission and audit.

Omit or mask customer, applicant, employee, credential, payment, document, and raw
payload fields by DTO contract. Never leak them to logs, errors, events, snapshots, or
audit metadata.

## 12. Tests for a module change

Add the narrowest tests that prove the behavior and boundaries:

- domain tests for construction, invariants, calculation, and transitions;
- service tests for permission/scope/ownership/state, audit/events, server truth, and
  transactional failure;
- PostgreSQL/Testcontainers repository tests for accessible queries, soft deletion,
  constraints, and cross-scope isolation;
- controller integration tests for routing, validation, envelopes, auth, localization,
  serialization, and safe errors;
- access-policy tests for every scoped/owned operation;
- mapper tests for non-trivial or sensitive mappings;
- migration tests for clean and upgrade/invariant paths;
- Arabic-only, English-only, mixed, normalized-search, fallback, and direction tests;
- security/cross-module tests for auth, file, payment, integration, audit, and public
  boundaries.

Cover happy path, validation failure, permission failure, scope/ownership failure,
invalid state, not-found-without-leakage, audit/event creation, and no partial side
effect where applicable.

Respect an explicit request not to run tests and report that honestly. Otherwise begin
focused and finish with the required clean lifecycle. Existing `target` reports never
prove current correctness.

## 13. Vertical-slice sequence

1. Confirm ownership and write the behavior/access/data/test checklist.
2. Implement domain invariants.
3. Add a forward migration and aligned entity mapping.
4. Add accessible repository queries and constraints/indexes.
5. Implement service transaction, access checks, audit, and events.
6. Add safe DTOs and mapping.
7. Add controller/OpenAPI contract only when requested.
8. Add necessary domain, service, repository, controller, policy, mapper, migration,
   Arabic, and cross-module tests.
9. Update module/API/database/security documentation when contracts change.
10. Review for unrelated edits, duplication, secrets, missing migrations, unsafe
    repository access, and untested denials.
11. Run only authorized/requested verification and report exact results.

Do not create every layer for an actually narrower change. Conversely, do not call a
persistent feature complete without schema, access enforcement, and required tests.

## 14. Completion checklist

- [ ] Requested behavior exists once in the owning module.
- [ ] Domain invariants and server truth cannot be bypassed by request data.
- [ ] Controllers call services, not repositories; entities are not responses.
- [ ] Authentication, permission, scope, ownership, state, and field access are enforced.
- [ ] Audit/security and domain/outbox events originate from services.
- [ ] Migration/entity mappings agree and preserve production data.
- [ ] Public/customer/management DTOs expose only intended fields.
- [ ] Arabic/English behavior is correct where user-facing.
- [ ] File, payment, credential, and provider trust boundaries are intact.
- [ ] Necessary tests exist and execution status is reported truthfully.
- [ ] Documentation/OpenAPI match behavior.
- [ ] No unrelated changes, generated output, local volumes, or secrets were added.
- [ ] Post-MVP scope was not activated accidentally.

## Related documentation

- [SKB v3 Alignment](SKB_V3_ALIGNMENT.md)
- [Module Ownership](MODULE_OWNERSHIP.md)
- [Package Structure](PACKAGE_STRUCTURE.md)
- [Repository Rules](REPOSITORY_RULES.md)
- [Modular Monolith](MODULAR_MONOLITH.md)
- [Post-MVP Package Quarantine](POST_MVP_PACKAGE_QUARANTINE.md)
- [Post-MVP Module Boundaries](POST_MVP_MODULE_BOUNDARIES.md)
- [API Standards](../api/API_STANDARDS.md)
- [Security Model](../security/SECURITY_MODEL.md)
- [Audit Logging](../security/AUDIT_LOGGING.md)
- [Database Schema](../database/DATABASE_SCHEMA.md)
