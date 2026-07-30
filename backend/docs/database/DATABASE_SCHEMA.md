# Database Schema

This is the human-readable map of the Ikal Operations PostgreSQL schema under SKB v3.
The executable authority is the ordered Flyway history in
`src/main/resources/db/migration`. If this guide and an applied migration differ, the
migration is authoritative and this guide must be corrected.

Hibernate/JPA validates and uses the schema; it does not replace Flyway or create
production tables. Never use ORM auto-DDL or direct production edits to bypass reviewed
migrations.

## Platform and ownership

- PostgreSQL with UTF-8 text and UUID primary keys.
- Lowercase `snake_case`, plural tables, and `<resource>_id` foreign keys.
- `ikal_company_id` is the company boundary on scoped roots.
- Legal entity, brand, outlet, kitchen, department, channel, and self ownership are
  explicit relationships, not inferred authorization.
- Repository queries include applicable scope predicates. A foreign key proves
  referential integrity, not cross-record tenant/scope consistency unless an explicit
  constraint or service rule enforces it.

## High-level relationship map

```mermaid
flowchart TD
    Company["ikal_companies"] --> Legal["legal_entities"]
    Company --> Brand["brands"]
    Legal --> Outlet["outlets"]
    Brand --> Outlet
    Outlet --> Kitchen["kitchens"]
    Brand --> BrandKitchen["brand_kitchens"]
    Kitchen --> BrandKitchen

    Company --> User["app_users"]
    User --> Identity["identities / credentials / tokens"]
    User --> UserRole["user_roles"]
    Role["roles"] --> UserRole
    Role --> RolePermission["role_permissions"]
    Permission["permissions"] --> RolePermission
    User --> UserScope["user_access_scopes"]
    Scope["access_scopes"] --> UserScope

    Brand --> Menu["menus"]
    Menu --> Category["menu_categories"]
    Category --> Item["menu_items"]
    Item --> Price["menu_item_prices"]
    Item --> Availability["branch_availabilities"]

    Customer["customers"] --> Order["orders"]
    Brand --> Order
    Outlet --> Order
    Kitchen --> Order
    Order --> OrderItem["order_items"]
    OrderItem --> OrderModifier["order_item_modifiers"]
    Order --> History["order_status_history"]
    Order --> Payment["payments"]

    Provider["integration_providers"] --> Account["integration_accounts"]
    Channel["sales_channels"] --> Payload["platform_order_payloads"]
    Account --> Payload
    Payload --> Order

    File["file_assets"] --> Application["job_applications"]
    File --> EmployeeDocument["employee_documents"]
```

This shows principal relationships only. Exact nullability, uniqueness, checks, and
secondary relations are defined by Flyway.

## Deployed table catalogue

### Company, legal, brand, outlet, and kitchen

| Table | Purpose and principal relationships |
| --- | --- |
| `ikal_companies` | Root Ikal company/tenant record |
| `legal_entities` | Saudi legal entity owned by company; brand relationship is optional after alignment |
| `legal_entity_certificates` | Certificate metadata/reference owned by legal entity |
| `brands` | Company-owned bilingual brand and lifecycle |
| `outlets` | Outlet linked to company, legal entity, and brand |
| `kitchens` | Kitchen linked to company and outlet |
| `brand_kitchens` | Explicit brand-to-kitchen routing assignment |
| `departments` | Company/legal-entity/brand organizational unit |
| `cost_centers` | Legal-entity/brand cost-center catalogue |
| `sales_channels` | First-party and optional platform channel catalogue |

Brand and legal entity are distinct. Do not assume one brand equals one legal entity.
`brand_kitchens` is the shared-kitchen routing authority.

### Security and identity

| Table | Purpose |
| --- | --- |
| `app_users` | Company-scoped user root and account state |
| `user_identities` | Login/provider identities linked to a user |
| `password_credentials` | Encoded password credential; never plaintext |
| `otp_verifications` | Hashed OTP challenge, expiry, attempts, and lifecycle |
| `refresh_tokens` | Hashed rotated refresh-token lineage |
| `password_reset_tokens` | Hashed single-use reset-token state |
| `mfa_enrollments` | Privileged-user MFA enrollment metadata |
| `roles` | Company-scoped bilingual role catalogue |
| `permissions` | Stable permission-code catalogue |
| `role_permissions` | Role-to-permission join |
| `user_roles` | User-to-role assignment |
| `access_scopes` | Exact typed scope identity (`scope_type`, `scope_id`) |
| `user_access_scopes` | User-to-scope assignment |

Only approved hashes, public metadata, or external secret references are stored—never
raw passwords, OTPs, bearer/refresh/reset tokens, or private keys.

### Audit and security events

| Table | Purpose |
| --- | --- |
| `audit_events` | Immutable sensitive-action ledger with actor, scope, resource, request, and redacted JSON details |
| `security_events` | Suspicious/risk event ledger; only resolution fields are mutable |

Triggers reject update/delete/truncate of audit events. Security-event core fields are
immutable. See [Audit Logging](../security/AUDIT_LOGGING.md).

### Product, menu, modifiers, and availability

| Table | Purpose |
| --- | --- |
| `product_categories` | Company-scoped product categories |
| `products` | Product master linked to optional category |
| `product_variants` | Variant child of product |
| `menus` | Brand-owned menu lifecycle |
| `menu_categories` | Hierarchical menu category |
| `menu_items` | Company/brand/menu/category item linked optionally to product |
| `menu_item_prices` | Item price by optional outlet and sales channel |
| `modifier_groups` | Brand-owned selection group |
| `modifiers` | Bilingual option and price delta |
| `menu_item_modifier_groups` | Item-to-group join and selection rules |
| `item_specifications` | Item-specific selectable specification |
| `item_specification_options` | Bilingual specification options and price deltas |
| `branch_availabilities` | Item availability at an outlet |
| `menu_item_clarifications` | Explicit item/variant clarification mapping |
| `combo_groups` | Combo selection group owned by item |
| `combo_choices` | Component item choice under combo group |

Translatable display data uses explicit `_en`/`_ar` columns. Normalized search columns
are separate and never replace display values. Prices use exact decimals and
server-controlled validity.

### Files and content

| Table | Purpose |
| --- | --- |
| `file_assets` | Private-object metadata, purpose, scan state, scope, and uploader |
| `file_upload_tickets` | Expiring single-use constrained-upload binding |
| `pages` | Public page metadata and bilingual lifecycle |
| `content_blocks` | Ordered bilingual blocks owned by page |
| `banners` | Optional brand-scoped bilingual banners |
| `faqs` | Bilingual FAQ content |
| `legal_documents` | Versioned bilingual legal document/publication state |
| `contact_messages` | Private public-form submissions and lifecycle |

Binary content stays in private object storage; business tables reference
`file_assets.id`. See [File Upload Security](../security/FILE_UPLOAD_SECURITY.md).

### Customers, consent, ratings, and complaints

| Table | Purpose |
| --- | --- |
| `customers` | Company-scoped profile, optionally linked to `app_users` |
| `customer_addresses` | Customer-owned address |
| `customer_consents` | Current consent state |
| `customer_consent_history` | Consent change history and actor |
| `customer_blacklist_records` | Restricted customer risk/blacklist history |
| `customer_ratings` | Rating linked to customer and eligible order/item context |
| `customer_comments` | Moderated customer comment linked to item |
| `complaints` | Customer/guest complaint linked to brand and optional accessible order |
| `complaint_replies` | Complaint reply and author |

PII uses restricted DTOs, field permissions, scope, masking, and sensitive-read audit.

### Integrations and platform ingestion

| Table | Purpose |
| --- | --- |
| `integration_providers` | Bilingual provider catalogue and state |
| `integration_accounts` | Scoped external account with `secret://` credential reference only |
| `platform_order_payloads` | Restricted raw order JSON, hash, external identity, processing state, and result order |
| `inbox_events` | Provider/event deduplication ledger and payload hash |
| `outbox_events` | Durable retryable async delivery state |

Platform payload identity is unique across channel, integration-account key, and
external order ID. Raw JSON is restricted and never belongs in general APIs/logs.
Inbox uniqueness prevents duplicate events; outbox indexes support due-event polling.

### Orders, payment, and notifications

| Table | Purpose |
| --- | --- |
| `orders` | Authoritative scoped order, routing references, totals, currency, status, placement |
| `order_items` | Immutable bilingual item/name/unit-price snapshot and quantity |
| `order_item_modifiers` | Immutable bilingual modifier/price-delta snapshot |
| `order_status_history` | Append-only transition history |
| `payments` | Provider-safe payment metadata and lifecycle |
| `notifications` | User-targeted rendered bilingual notification state |
| `notification_templates` | Bilingual reusable template catalogue |

Order totals are `NUMERIC(19,4)` with consistency checks. Payment stores no cardholder
data/CVV. Status history is mutation-protected. See
[Order Lifecycle](../modules/order/ORDER_LIFECYCLE.md) and
[Payment Integration](../modules/payment/PAYMENT_INTEGRATION.md).

### Recruitment and HR

| Table | Purpose |
| --- | --- |
| `job_posts` | Company-scoped bilingual job/publication lifecycle |
| `job_applications` | Applicant PII, optional CV file, and workflow state |
| `employees` | Company employee linked optionally to legal entity/brand |
| `employee_documents` | Employee document metadata linked to private file |
| `hr_requests` | Employee-owned HR request and review state |

CV/document bytes use the File module. Sensitive reads, updates, and downloads require
permission/scope and audit. Full payroll, attendance, accounting, inventory, VAT, ZATCA,
and other post-MVP families are not deployed merely because they appear in the long-term
SKB domain map.

## Common column patterns

Mutable entity tables normally use:

```text
id UUID PRIMARY KEY
created_at TIMESTAMPTZ NOT NULL
created_by UUID NULL
updated_at TIMESTAMPTZ NOT NULL
updated_by UUID NULL
deleted_at TIMESTAMPTZ NULL
deleted_by UUID NULL
version BIGINT NOT NULL
```

Applicability is table-specific: immutable/history/credential/join tables may use a
narrower pattern.

- Timestamps are UTC instants (`TIMESTAMPTZ`); date-only fields use `DATE`.
- Mutable aggregates use non-negative optimistic `version`.
- Soft deletion pairs `deleted_at`/`deleted_by`; normal queries exclude deleted rows.
- Enums use uppercase `VARCHAR` values protected by checks.
- Money uses `NUMERIC(19,4)`; ISO currency uses uppercase `VARCHAR(3)`.
- Quantities/counts have checks according to meaning.
- JSONB is for structured integration/audit/event data, not stable relational business
  fields or translatable columns.

Detailed standards:

- [Database Naming Standards](DATABASE_NAMING_STANDARDS.md)
- [Timestamp Standards](TIMESTAMP_STANDARDS.md)
- [Money Column Standards](MONEY_COLUMN_STANDARDS.md)
- [Enum Storage Strategy](ENUM_STORAGE_STRATEGY.md)
- [Soft Delete Strategy](SOFT_DELETE_STRATEGY.md)
- [Optimistic Locking Strategy](OPTIMISTIC_LOCKING_STRATEGY.md)
- [Database Constraints Strategy](DATABASE_CONSTRAINTS_STRATEGY.md)
- [Database Indexes Strategy](DATABASE_INDEXES_STRATEGY.md)

## Constraints and referential integrity

Use database constraints as final race-safe guards where expressible: `NOT NULL`, real
foreign keys, unique business identities, lifecycle/format/money/time checks, paired
deletion fields, and append-only triggers. Application validation remains necessary for
cross-row, cross-scope, localized, and provider rules.

Avoid broad `ON DELETE CASCADE` on business/audit data. Deletion behavior must be
explicit and consistent with retention and audit requirements.

## Indexing and query design

Indexes follow real query/access-policy shapes: company/scope, active records, status,
public code/slug, normalized Arabic/English search, order-board dimensions, customer
history, due outbox events, and inbox/external identities.

Do not add an index for every foreign key mechanically or expose arbitrary client sort
columns. Validate material changes with representative PostgreSQL plans. Every unique
business invariant still requires a database unique constraint/index; service-side
“exists then insert” is not race-safe.

## Migration rules

- Flyway migrations are forward-only, ordered, and immutable after sharing/application.
- Never edit Flyway checksums/history or renumber a shared migration; add a repair migration.
- Migrations are deterministic, transactional where supported, safe for existing data,
  and sequence expand/backfill/validate/contract explicitly.
- Seeds use stable codes, are idempotent where required, and contain no secrets or PII.
- Destructive/high-lock changes require rollout planning, backups, and recovery steps.
- Production changes use approved deployment; direct edits are emergency-procedure only.

See [Migration Policy](MIGRATION_POLICY.md) and
[Seed Data Strategy](SEED_DATA_STRATEGY.md).

## Schema verification checklist

1. Flyway validates/migrates a clean PostgreSQL database in version order.
2. JPA validation matches final nullability, types, precision, enums, and relationships.
3. Scoped roots have correct company and narrower scope references.
4. Translatable fields have explicit Arabic and English columns.
5. Money/time/status/deletion/version constraints match domain rules.
6. Unique constraints protect codes, assignments, external identity, and deduplication.
7. Append-only audit/history tables reject forbidden mutation.
8. Sensitive fields store hashes/references/metadata only—no plaintext secrets/card data.
9. Indexes match approved public, sensitive, and scope-safe repository queries.
10. Migration tests use PostgreSQL/Testcontainers, not an incompatible substitute.
