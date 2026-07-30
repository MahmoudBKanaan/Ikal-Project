# Module Ownership Documentation (Coding Agents)

Apply this ownership map through the workflow in the
[Coding Agent Module Guide](CODING_AGENT_MODULE_GUIDE.md).

## Purpose

**Add module ownership documentation for coding agents.**

This document is the **ownership map** coding agents and engineers must use when generating, moving, or reviewing backend code under `com.ikal.ops`.

It answers:

- Which **Java package** owns which **domain concepts**, tables, and APIs
- What each module **must not** own
- How modules may **depend** on each other
- Where to put new types so the modular monolith stays SKB v3-aligned

**Authority:** Server Knowledge Base v3 (SKB v3). This file does not outrank SKB v3. If they disagree, **SKB v3 wins**.

**Related:**

| Artifact | Role |
|----------|------|
| [`Server knowledge base V3.txt`](../../Server%20knowledge%20base%20V3.txt) | Implementation authority (packages §6, domains §16–§28, agents §36) |
| [`SKB_V3_ALIGNMENT.md`](SKB_V3_ALIGNMENT.md) | Alignment map and mandatory rules |
| [`PACKAGE_STRUCTURE.md`](PACKAGE_STRUCTURE.md) | Package layout and standard subpackages |
| [`POST_MVP_PACKAGE_QUARANTINE.md`](POST_MVP_PACKAGE_QUARANTINE.md) | Non-MVP package quarantine |
| [`docs/modules/README.md`](../modules/README.md) | Per-module README index |
| `package-info.java` under each module | In-code ownership summary |

## Mandatory statement

**Add module ownership documentation for coding agents.**

| Field | Value |
|-------|--------|
| **Rule** | Maintain **module ownership documentation** so coding agents know which package owns which domain |
| **Primary file** | `docs/architecture/MODULE_OWNERSHIP.md` (this document) |
| **Per-module detail** | `docs/modules/<module>/README.md` § Owns + `package-info.java` |
| **Source** | SKB v3 §6.2–§6.5, §13, §16–§28, §36 |
| **Status** | **ACTIVE** |

## Coding-agent ownership rules

When implementing or reviewing a change:

1. **Put domain types only in the owning module.** A JPA entity, repository, and primary service for concept *X* live in the package that owns *X*.
2. **Do not re-nest ownership.** Do not put `Brand`, `LegalEntity`, `Outlet`, or `Kitchen` under `organization` again.
3. **Reference by ID across modules.** Prefer UUID foreign keys and service APIs over merging two domains into one package.
4. **Controllers must not call repositories directly.** Controllers call only their module’s services (or thin orchestration that still respects ownership). Never inject or invoke repositories from a controller—own-module or cross-module. **Repositories are internal only** (SKB §13.5). **Entities must never be exposed directly in API responses**—return DTOs only.
5. **`common` has no business domain.** Shared base classes and API envelopes only; no brand/order/menu entities in `common`.
6. **`security` owns identity and authorization primitives.** Other modules call `PermissionService` / scope helpers; they do not reimplement RBAC. **Services must enforce permissions and scope.** Every protected operation uses that rule (SKB §13.2).
7. **`audit` owns audit and security-event persistence.** Other modules publish audit via `AuditService` (or equivalent), not ad-hoc tables in their package.
8. **Active MVP modules** may be implemented when instructed. **Quarantined post-MVP packages** must not receive fake business implementations (see quarantine doc).
9. **Brands are data, not code.** Never hard-code brand names in enums, permissions, routes, or services (SKB §1.5).
10. **Legal entity ≠ brand.** Do not assume every brand has a legal entity or that LE requires a brand (SKB §1.3).

### Placement decision tree

```text
Is this a shared API/entity base / i18n / exception envelope?
  → common (or config for pure infrastructure config)

Is this authn/authz, AppUser, Role, Permission, AccessScope, CurrentUser?
  → security

Is this AuditEvent or SecurityEvent persistence / query?
  → audit

Is this IkalCompany or company-level org structure only?
  → organization

Is this LegalEntity or certificates / legal-tax identity?
  → legalentity

Is this commercial Brand identity?
  → brand

Is this branch / operating location (Outlet)?
  → outlet

Is this Kitchen or BrandKitchen routing?
  → kitchen

Is this SKU/product identity (not brand menu display)?
  → product

Is this menu, price, modifier, availability for a brand?
  → menu

Is this Order lifecycle / line items / status history?
  → order

Is this Payment intent/status/refund workflow?
  → payment

Is this Customer profile, address, consent, rating, comment, blacklist?
  → customer

Is this Complaint case management?
  → complaint

Is this CMS page, block, banner, FAQ, legal document?
  → content

Is this JobPost or JobApplication?
  → recruitment

Is this Employee, employee document, HR request?
  → hr

Is this Notification or NotificationTemplate?
  → notification

Is this FileAsset / upload-download security?
  → file

Is this IntegrationProvider, account, outbox/inbox?
  → integration

Is this loyalty, wallet, inventory, accounting, ZATCA, payroll, …?
  → post-MVP: stay quarantined unless explicitly activated
```

## Active MVP module ownership matrix

Package names match SKB §6.3–§6.4. “Owns” means primary domain home for types, repositories, services, and module APIs.

| Module package | Owns (primary concepts) | Does **not** own | Typical tables / resources |
|----------------|-------------------------|------------------|----------------------------|
| **`common`** | `BaseEntity`, scoped base entities, `ApiResponse` / `ApiError` / `ApiMeta`, `RequestContext`, `GlobalExceptionHandler`, `MessageService`, shared non-business helpers | Business entities (Brand, Order, …) | — (no business tables) |
| **`config`** | Application / infrastructure configuration package for the modular monolith | Business domain logic | — |
| **`security`** | `AppUser`, roles, permissions, access scopes, user-role/scope links, `PermissionService`, JWT/resource-server integration, security admin APIs | Audit event storage; brand/menu domain | `app_users`, `roles`, `permissions`, `access_scopes`, … |
| **`audit`** | `AuditEvent`, `SecurityEvent`, audit write/query services, audit APIs | Permission evaluation (lives in security) | `audit_events`, `security_events` |
| **`organization`** | **`IkalCompany` and company-level organization only** (e.g. company admin, company-level departments / cost centers) | Brand, LegalEntity, Outlet, Kitchen | `ikal_companies`, company org helpers |
| **`legalentity`** | `LegalEntity`, legal entity certificates, legal/tax identity fields | Brand commercial identity; requiring brand for every LE | `legal_entities`, certificate tables |
| **`brand`** | `Brand`, brand type/status/positioning, brand services | Legal entity as synonym for brand; hard-coded brand enums | `brands` |
| **`outlet`** | `Outlet` (branch / operating location) | Company-wide org admin; kitchen production domain | `outlets` |
| **`kitchen`** | `Kitchen`, `BrandKitchen` (multi-brand kitchen routing) | Outlet location domain; company org admin | `kitchens`, `brand_kitchens` |
| **`product`** | `ProductCategory`, `Product`, `ProductVariant` (internal SKU identity) | Brand menu display, prices, modifiers | product tables (MVP 2) |
| **`menu`** | `Menu`, `MenuCategory`, `MenuItem`, `MenuItemPrice`, modifiers, specifications, branch availability | Authoritative order totals; product SKU master as menu-only | menu tables (MVP 2) |
| **`order`** | `Order`, `OrderItem`, `OrderItemModifier`, `OrderStatusHistory`, order totals engine | Payment provider capture; menu master data | order tables (MVP 3) |
| **`payment`** | `Payment`, payment intent/verify/webhook/refund flows | Order status board as payment module | payment tables (MVP 3) |
| **`customer`** | `Customer`, addresses, consent, ratings, comments, blacklist | Complaint case workflow (see `complaint`) | customer tables (MVP 3) |
| **`complaint`** | `Complaint` lifecycle and management | Full CRM advanced features (post-MVP) | complaint tables |
| **`content`** | `Page`, `ContentBlock`, `Banner`, `FAQ`, `LegalDocument` | File storage implementation (use `file`) | content tables (MVP 2) |
| **`recruitment`** | `JobPost`, `JobApplication` | Employee HR records (see `hr`); file binary storage (use `file`) | job tables (MVP 5) |
| **`hr`** | `Employee`, `EmployeeDocument`, `HRRequest` (basic) | Full payroll (post-MVP `payroll`) | employee / HR request tables (MVP 5) |
| **`notification`** | `Notification`, `NotificationTemplate` (basic channels) | Marketing campaigns (post-MVP) | notification tables |
| **`file`** | `FileAsset`, upload/scan/download security rules | CMS page body content (see `content`) | file asset tables |
| **`integration`** | `IntegrationProvider`, `IntegrationAccount`, `OutboxEvent`, `InboxEvent` | Domain business rules of other modules | integration / outbox / inbox tables |

## Organization family ownership (split reminder)

**Split current organization responsibilities into SKB-aligned modules.**

| Concept | Owning package |
|---------|----------------|
| IkalCompany | `organization` |
| LegalEntity / certificates | `legalentity` |
| Brand | `brand` |
| Outlet | `outlet` |
| Kitchen / BrandKitchen | `kitchen` |

Do **not** place brand/LE/outlet/kitchen domain types under `organization`.

## Entity → module quick map (MVP domains)

Use this when choosing a package for a new class named after an SKB entity.

| Entity (SKB) | Owning module |
|--------------|---------------|
| IkalCompany | `organization` |
| LegalEntity, LegalEntityCertificate | `legalentity` |
| Brand | `brand` |
| Outlet | `outlet` |
| Kitchen, BrandKitchen | `kitchen` |
| AppUser, Role, Permission, AccessScope, UserRole, UserAccessScope, UserIdentity, PasswordCredential, OtpVerification | `security` |
| AuditEvent, SecurityEvent | `audit` |
| ProductCategory, Product, ProductVariant | `product` |
| Menu, MenuCategory, MenuItem, MenuItemPrice, ModifierGroup, Modifier, MenuItemModifierGroup, ItemSpecification, ItemSpecificationOption, BranchAvailability | `menu` |
| Order, OrderItem, OrderItemModifier, OrderStatusHistory | `order` |
| Payment | `payment` |
| Customer, CustomerAddress, CustomerConsent, CustomerRating, CustomerComment, BlacklistRecord | `customer` |
| Complaint | `complaint` |
| Page, ContentBlock, Banner, FAQ, LegalDocument | `content` |
| JobPost, JobApplication | `recruitment` |
| Employee, EmployeeDocument, HRRequest | `hr` |
| Notification, NotificationTemplate | `notification` |
| FileAsset | `file` |
| IntegrationProvider, IntegrationAccount, OutboxEvent, InboxEvent | `integration` |
| SalesChannel, PlatformOrderPayload | `platformorder` (map package; not active MVP — quarantine until started) |

## Allowed dependency direction (guidance)

Dependencies should flow **toward foundation**, not reverse:

```text
business modules  →  security / audit / organization / brand / … (as needed by ID)
                  →  common
config            →  (minimal; infrastructure only)

common            ↛  business modules
quarantined post-MVP ↛  fake implementations; no new production deps into MVP fakes
```

Examples:

- `menu` may depend on `brand` (and later `product`) by ID and services.
- `order` may depend on `brand`, `outlet`, `kitchen`, `menu`, `customer`, `payment` abstractions.
- `brand` must **not** depend on `order` or `menu` for its core identity.
- `organization` must **not** depend on `brand` / `legalentity` domain packages to “own” those entities again.

Exact Java import rules may be tightened later with ArchUnit; until then, follow this document and SKB §13.

## Post-MVP / quarantined packages

Packages not in the active MVP list remain **owned by their package name** for future work but are **quarantined** today:

- Do not implement domain/services/APIs there without explicit instruction.
- Ownership still applies when activated (e.g. `loyalty` will own loyalty accounts; `accounting` will own journals).
- Registry: [`POST_MVP_PACKAGE_QUARANTINE.md`](POST_MVP_PACKAGE_QUARANTINE.md).

## How this relates to per-module README and package-info

| Layer | What it documents |
|-------|-------------------|
| **This file** | Cross-module ownership for coding agents (where to put code) |
| **`docs/modules/<module>/README.md`** | Module purpose, owns, API, DB, access, tests |
| **`package-info.java`** | In-source Javadoc ownership summary for that package |

When adding a new entity or API:

1. Find the owner in this file.  
2. Implement under `com.ikal.ops.<owner>/…`.  
3. Update that module’s README **Owns** section if ownership surface changed.  
4. Keep `package-info.java` accurate.  

## Anti-patterns (do not do)

- Putting `Brand` or `LegalEntity` back under `organization` “for convenience”
- Creating a second `Order` entity outside `order`
- Implementing permission checks only in controllers and skipping `security` services
- Writing audit rows with raw JDBC inside random modules instead of `audit` APIs
- Seeding or hard-coding LasTapas / Papel / Tillit as current brands
- Building full inventory/accounting/payroll inside MVP modules “just in case”
- Using `common` as a dumping ground for business services

## Implementation reminder

- **Add module ownership documentation for coding agents.**
- Keep this file in sync when modules are split, renamed, or when MVP scope changes.
- Tests: `ModuleOwnershipDocumentationTest`.
- Alignment: [`SKB_V3_ALIGNMENT.md`](SKB_V3_ALIGNMENT.md) § Module ownership documentation for coding agents.
