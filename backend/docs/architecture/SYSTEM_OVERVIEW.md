# System Overview

> **OBSOLETE (business facts) — do not implement from this document’s brand/legal-entity statements.**
>
> **Status:** Partially obsolete relative to **Server Knowledge Base (SKB) v3**.  
> **Authority:** [`Server knowledge base V3.txt`](../../Server%20knowledge%20base%20V3.txt) is the active backend authority for business scope and legal-entity rules.  
> **Registry:** See [`OBSOLETE_KNOWLEDGE_BASES.md`](OBSOLETE_KNOWLEDGE_BASES.md).
>
> The following statements in this file **conflict with SKB v3** and are **void for implementation**:
>
> - Treating **LasTapas**, **Papel**, and **Tillit** as confirmed current brands  
> - Stating that Ikal operates **six** brands including those three  
> - Assuming **every brand is its own legal entity**
>
> **SKB v3 corrections (authoritative):**
>
> - Current brands (seed only, never hard-code): **SH’Hala**, **SHabab**, **CheesyPal**, **Luqma**  
> - LasTapas, Papel, and Tillit must **not** be seeded as current brands; they may be added later only as normal Brand records  
> - A legal entity may own one or many brands; brand→legal entity is optional  
>
> Non-conflicting technical content below (modular monolith, stack, boundaries) may still be useful until rewritten under SKB v3 alignment.

## Purpose

Ikal Operations Management is the backend system of record for Ikal's restaurant and cloud-brand operations.

The backend owns business logic, validation, authorization, audit logging, financial truth, payroll truth, inventory movement truth, VAT/ZATCA state, integration reliability, and analytics. Frontend SPAs are clients only and must use the REST API.

## Business Scope

> **OBSOLETE SECTION** — superseded by SKB v3 §1.2, §1.3, §4, §18. Do not implement the brand list or legal-entity assumptions below.

~~Ikal operates six brands:~~

- ~~SH'Hala~~ *(name retained as current under SKB v3)*  
- ~~SHabab~~ *(current under SKB v3)*  
- ~~CheesyPal~~ *(current under SKB v3)*  
- ~~LasTapas~~ *(not a confirmed current brand under SKB v3)*  
- ~~Papel~~ *(not a confirmed current brand under SKB v3)*  
- ~~Tillit~~ *(not a confirmed current brand under SKB v3)*

~~Each brand is treated as its own legal entity for accounting, VAT, ZATCA, payroll, invoicing, supplier records, reporting, and operational data.~~

Physical and cloud structure:

- SH'Hala, SHabab, and CheesyPal each have one physical branch. *(operational detail; verify against Company Knowledge Base / SKB v3 before coding)*  
- ~~LasTapas, Papel, and Tillit are cloud brands.~~  
- ~~The cloud brands share one physical kitchen while preserving separate brand and legal-entity ownership.~~

**Authoritative current brand portfolio (SKB v3):** SH’Hala, SHabab, CheesyPal, Luqma only.

Supported channels:

- HungerStation
- Jahez
- Future Ikal SPAs
- Platform delivery
- Company delivery
- Customer pickup

## Architecture

The backend is a Spring Boot modular monolith.

Core architecture:

- Java 21
- Spring Boot
- REST API under `/api/v1`
- PostgreSQL as the authoritative database
- Flyway for database migrations
- Spring Security OAuth2 resource server for JWT/OIDC authentication
- Redis for optional cache/coordination use
- OpenAPI through Springdoc
- Maven with Maven Wrapper
- JUnit 5, Mockito, and Testcontainers for testing

The package root is:

```text
com.ikal.ops
```

Every business module follows this structure:

```text
domain/
repository/
service/
api/
dto/
mapper/
event/
```

Controllers must not contain business logic. Services enforce business rules, permissions, scopes, state transitions, and audit events. Repositories are internal and must provide scope-safe query methods.

## System Boundaries

The backend must:

- Own all authoritative data.
- Enforce permissions and object-level authorization.
- Validate request DTOs.
- Calculate money, VAT, payroll, stock movement, wallet balances, and loyalty balances.
- Store raw integration payloads before processing.
- Produce audit events for sensitive actions.
- Publish internal events or outbox records for cross-module compatibility.
- Expose a stable OpenAPI contract.

Frontend clients must not:

- Access the database directly.
- Store secrets.
- Enforce final permission decisions.
- Calculate financial, VAT, payroll, wallet, loyalty, or inventory truth.
- Modify inventory quantities directly.
- Bypass backend validation.

## Data Ownership Model

Every business record must carry ownership fields appropriate to its scope.

Minimum ownership fields:

- `ikal_company_id` for all Ikal-owned data.
- `legal_entity_id` for legal, financial, payroll, tax, supplier, invoice, employee, customer, and reportable data.
- `brand_id` for brand-specific operations.
- `outlet_id` for physical outlet operations.
- `kitchen_id` for kitchen-specific operations.

Scope base classes:

- `BaseEntity`
- `IkalScopedEntity`
- `LegalEntityScopedEntity`
- `BrandScopedEntity`
- `OutletScopedEntity`
- `KitchenScopedEntity`

All scoped reads and writes must verify that the current user has permission and scope access to the target object.

## Security Model

Every protected operation must enforce:

1. Authentication
2. Permission code
3. Legal entity scope where applicable
4. Brand scope where applicable
5. Outlet scope where applicable
6. Kitchen scope where applicable
7. Field-level access where applicable
8. Object state rules
9. Audit event where applicable

Access policy format:

```text
permission_code @ scope_type
```

Examples:

```text
orders.order.read @ LEGAL_ENTITY/BRAND/OUTLET/KITCHEN
payroll.run.approve @ LEGAL_ENTITY/BRAND
accounting.journal.post @ LEGAL_ENTITY
security.user.manage @ IKAL_COMPANY
```

CEO access:

- CEO users may read consolidated business data across Ikal.
- CEO access is still audited.

System admin access:

- System admins manage technical and security configuration.
- System admin access must not automatically grant financial approval permissions unless explicitly assigned.

## API Model

All APIs use:

- REST
- `/api/v1` base path
- JSON request and response bodies
- DTOs only
- Standard `ApiResponse<T>` envelope
- Standard `ApiError`
- Standard `ApiMeta`
- Server-side localization
- OpenAPI documentation

Controllers must:

- Use constructor injection.
- Validate request DTOs.
- Delegate business behavior to services.
- Never call repositories directly for business operations.
- Never expose JPA entities.

## Error and Request Context Model

Every response should include request metadata through the standard API envelope.

Request context includes:

- Request ID
- Locale
- IP address
- User agent

Global exception handling must map:

- Validation errors
- Access denied errors
- Not found errors
- Business rule errors
- Integration errors
- Unexpected errors

Production error responses must not expose stack traces, secrets, SQL details, or internal implementation details.

## Database Model

PostgreSQL is the source of truth.

Database rules:

- Use Flyway migrations only.
- Do not rely on Hibernate to create or mutate production schema.
- Use UUID public identifiers.
- Store timestamps in UTC.
- Use `BigDecimal`/numeric database types for money and precise quantities.
- Use immutable ledgers for inventory, wallet, loyalty, and accounting-sensitive balances.
- Preserve raw external integration payloads before processing.

Table groups:

- Corporate/legal
- Security
- Audit
- Product/menu/recipe
- Orders/platform orders
- Kitchen
- Inventory/purchasing/waste
- Accounting/VAT/ZATCA
- HR/attendance/payroll
- CRM/loyalty/wallet/coupons
- Complaints/compensations
- Marketing/social
- Analytics/bottlenecks
- Integration/outbox/inbox
- Files/notifications/dev project

## Module Overview

### Foundation

Foundation provides:

- Base entities
- API response/error/meta structures
- Request context
- Global exception handling
- Logging
- Localization
- OpenAPI configuration
- Flyway configuration
- Local CI scripts

### Security

Security provides:

- Users
- Roles
- Permissions
- Role permissions
- User roles
- Access scopes
- Current user context
- Permission service
- JWT/OIDC resource-server integration

### Audit

Audit provides:

- Audit event persistence
- Actor/user linkage
- Resource metadata
- Request ID linkage
- Sensitive read/export/action logging

Audit is mandatory for:

- Role changes
- Scope changes
- Sensitive reads
- Exports
- Payroll approval
- Journal posting
- Invoice/ZATCA submission
- Refund approval
- Stock adjustment
- Waste approval
- Wallet adjustment
- Loyalty adjustment
- Social token changes
- Biometric device registration

### Organization, Legal Entity, Brand, Outlet, Kitchen

These modules define the operational ownership tree:

```text
Ikal company
  legal entities
    brands
      outlets
      kitchens
```

They are required before business modules because every protected business record depends on scope ownership.

### Product, Menu, Recipe

This area manages:

- Products
- Product categories
- Menu items
- Menu translations
- Prices
- Modifiers
- Recipes
- Recipe items
- Packaging
- Allergens

### Orders and Kitchen

This area manages:

- Orders
- Order items
- Order status history
- Platform order payloads
- Kitchen tickets
- Kitchen ticket items
- Kitchen stations
- Shared cloud kitchen routing

Order completion must be compatible with inventory, accounting, CRM, loyalty, analytics, and audit events.

### Inventory, Purchasing, Waste

This area manages:

- Inventory items
- Storage locations
- Stock movements
- Stock balances
- Purchase orders
- Goods receipts
- Supplier bills
- Waste events

Inventory quantity changes must happen through stock movements only.

### Accounting, VAT, ZATCA

This area manages:

- Chart of accounts
- Accounting periods
- Journal entries
- Invoices
- Credit notes
- Debit notes
- VAT codes
- VAT reports
- ZATCA profiles
- ZATCA submission logs

Posted financial records are immutable. Corrections must use controlled adjustment or reversal flows.

### HR, Attendance, Payroll

This area manages:

- Employees
- Contracts
- Attendance devices
- Raw attendance events
- Attendance logs
- Salary profiles
- Payroll runs
- Commissions
- Advance payments
- End-of-service calculations
- Payslips

Payroll locks after approval and must produce accounting postings.

### CRM, Loyalty, Wallet, Coupons

This area manages:

- Customers
- Customer addresses
- Customer consents
- Segments
- Loyalty accounts
- Wallet accounts
- Coupons
- Promo codes
- Referrals

Wallet and loyalty balances must be ledger-based.

### Complaints

This area manages:

- Complaint categories
- Complaints
- Complaint assignment
- Escalation
- Resolution
- Closure
- Compensation records

Compensation approval must be permissioned and audited.

### Marketing and Social

This area manages:

- Marketing campaigns
- Campaign metrics
- Social accounts
- Social posts
- Social comments
- Social insights

Social tokens must never be returned through APIs or logged. Store secret references only.

### Analytics and Bottlenecks

This area manages:

- Metric definitions
- KPI snapshots
- Daily brand metrics
- Daily kitchen metrics
- Bottleneck events
- Executive summaries

CEO can read consolidated analytics. Managers can read only within their scopes.

### Integration, File, Notification, Dev Project

This area manages:

- Integration providers
- Integration accounts
- Outbox events
- Inbox events
- File assets
- Notifications
- Internal dev projects/tasks if required

Integrations must support idempotency, retries, and raw event traceability.

## Cross-Module Compatibility

Accounting event producers:

- Orders
- Refunds
- Supplier bills
- Payroll
- Waste
- Inventory adjustments
- Wallet
- Coupons/discounts

Inventory movement producers:

- Goods receipts
- Order completion
- Waste approval
- Stock adjustment
- Inventory transfer
- Production batch
- Refund reversal where applicable

Analytics data producers:

- Orders
- Kitchen tickets
- Delivery events
- Inventory and waste
- Marketing campaigns
- Payroll and labor data
- Complaints

Integration reliability producers:

- Platform orders
- Social providers
- Attendance devices
- ZATCA submission
- File processing

## Testing Strategy

Every module should include:

- Domain unit tests
- Service tests
- Controller integration tests
- Repository tests
- Access policy tests
- Mapper tests
- Migration validation

Required test cases:

- Happy path
- Validation failure
- Permission failure
- Scope failure
- State transition failure
- Audit event creation
- Database migration validity

The local pipeline provides:

- Maven test
- Maven verify
- Maven package
- Flyway migrate
- Flyway validate
- Docker Compose for PostgreSQL and Redis
- Spring Boot `test` profile
- Testcontainers support

## Environment Model

Supported environments:

- `local`
- `dev`
- `staging`
- `production`

Local:

- Developer work only
- Docker Compose allowed
- Fake data only
- No real secrets
- No real customer or employee data

Dev:

- Shared unstable testing
- Can be reset
- Fake data only
- CI deployment allowed later

Staging:

- Production-like validation
- No unmasked production personal data
- Smoke tests required
- Security tests required
- Manual validation before production

Production:

- Real operations
- Manual approval required
- Backups required
- Audit logging required
- Monitoring required
- No direct DB edits except approved emergency procedure

## Release Strategy

Versioning:

```text
vMAJOR.MINOR.PATCH
```

Planned early releases:

- `v0.1.0` foundation, security, organization
- `v0.2.0` product/menu
- `v0.3.0` orders/kitchen
- `v0.4.0` inventory/purchasing/waste
- `v0.5.0` accounting/VAT/ZATCA
- `v0.6.0` HR/attendance/payroll
- `v0.7.0` CRM/loyalty/wallet/coupons
- `v0.8.0` marketing/social/complaints
- `v0.9.0` analytics/bottlenecks
- `v1.0.0` first production-ready release

Production deployment must not be automatic in early stages.

## Implementation Rules

Codex and developers must:

- Follow the package structure.
- Use constructor injection.
- Use DTOs for all APIs.
- Use MapStruct for mappers where applicable.
- Use scoped repositories.
- Enforce `PermissionService`.
- Enforce object-level authorization.
- Create audit events for sensitive actions.
- Use Flyway migrations.
- Use tests for business behavior, security, and migrations.
- Update documentation with implementation changes.

Codex and developers must not:

- Invent a different architecture.
- Expose JPA entities directly.
- Use unscoped `findById` for business objects.
- Bypass authorization services.
- Store secrets in code.
- Mix unrelated modules in one branch.
- Auto-deploy production.

## Current Implementation Status

The current codebase is in the foundation stage.

Implemented or started:

- Spring Boot Maven project
- Maven Wrapper
- Docker Compose for PostgreSQL and Redis
- Local CI scripts
- Base scoped entity classes
- Common API response records
- Security value objects
- Flyway foundation migrations
- Initial unit tests
- Test profile and Testcontainers support

Not yet implemented:

- Full request context
- Global exception handler
- Concrete Spring Security configuration
- Concrete `PermissionService`
- Audit module
- Organization/legal entity/brand/outlet/kitchen modules
- Business modules from product/menu onward

The next architectural milestone is `v0.1.0`: complete foundation, security, audit, and organization scope before implementing business modules.
