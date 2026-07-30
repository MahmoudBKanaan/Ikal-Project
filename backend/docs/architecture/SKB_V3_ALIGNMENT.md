# SKB v3 Alignment

## Purpose

This document is the **backend documentation home for Server Knowledge Base (SKB) v3 alignment**.

It tells coding agents and engineers:

- Which document is the active backend authority
- How repository docs relate to SKB v3
- Which business-scope corrections override older architecture text
- How to resolve conflicts between `docs/`, ADRs, and SKB v3

Implement and review the Spring Boot backend against **SKB v3 first**. Use this file as the map into SKB v3 rules that affect architecture docs and delivery hygiene.

## Active backend authority

### Mandatory statement

**Server Knowledge Base v3 (SKB v3) is the active backend authority for this repository.**

That statement is non-negotiable for coding agents, reviewers, and engineers working on `Ikal-ops-backend`.

| Field | Value |
|-------|--------|
| **Active authority name** | Server Knowledge Base v3 |
| **Canonical file** | [`Server knowledge base V3.txt`](../../Server%20knowledge%20base%20V3.txt) |
| **Scope of authority** | Backend architecture, modular monolith layout, security model, API contracts, brand portfolio rules, legal-entity model, MVP vs post-MVP module scope, database rules, bilingual AR/EN requirements, coding-agent rules, and delivery hygiene expectations defined in SKB v3 |
| **Status** | **ACTIVE** — replaces older Server Knowledge Base versions for backend implementation |
| **This document's role** | Alignment map only; it does **not** outrank SKB v3. If this file and SKB v3 ever disagree, **SKB v3 wins**. |

### What must follow SKB v3

All of the following must be generated, extended, reviewed, and maintained according to SKB v3:

- Java packages under `com.ikal.ops`
- Flyway migrations and seed policy
- Security, permissions, scopes, and audit behavior
- Public and management REST API design under `/api/v1`
- Brand, legal entity, outlet, kitchen, menu, order, and other domain modeling
- Arabic/English field and locale handling
- Test expectations for permission, scope, audit, and localization

### What is not the active backend authority

Do **not** treat any of the following as the active backend authority when they conflict with SKB v3:

- Pre-v3 Server Knowledge Base documents (obsolete)
- Obsolete or partially obsolete architecture prose in `SYSTEM_OVERVIEW.md` / `DOMAIN_MAP.md` brand and legal-entity sections
- Frontend app code or OpenAPI clients
- Local notes, chat history, or informal task lists that contradict SKB v3

See [`OBSOLETE_KNOWLEDGE_BASES.md`](OBSOLETE_KNOWLEDGE_BASES.md) for the obsolete document registry.

### Authority artifact map

| Artifact | Path | Role |
|----------|------|------|
| **SKB v3 (active backend authority)** | [`Server knowledge base V3.txt`](../../Server%20knowledge%20base%20V3.txt) | Implementation authority for architecture, modules, security, APIs, brands, legal entities, MVP scope, and coding-agent rules |
| **This alignment doc** | `docs/architecture/SKB_V3_ALIGNMENT.md` | Human/agent map of SKB v3 corrections and doc status (subordinate to SKB v3) |
| **Obsolete registry** | [`OBSOLETE_KNOWLEDGE_BASES.md`](OBSOLETE_KNOWLEDGE_BASES.md) | Lists pre-v3 and conflicting docs that must not drive implementation |
| **Repository rules** | [`REPOSITORY_RULES.md`](REPOSITORY_RULES.md) | Git hygiene (build output, local Postgres data) |
| **Migration policy** | [`docs/database/MIGRATION_POLICY.md`](../database/MIGRATION_POLICY.md) | How future schema changes must preserve production data (Flyway, expand–contract) |

### Source priority (SKB §1.1)

When facts conflict:

1. **Company Knowledge Base (CKB)** overrides SKB for pure business facts (when CKB is provided).
2. **SKB v3** is the active backend authority and overrides older Server Knowledge Base versions and obsolete statements in `docs/`.
3. Legal, tax, payment, and privacy requirements require qualified professional validation before production use.

The Spring Boot backend remains the **system of record**. Frontends are clients only and must not own final business rules, permissions, prices, totals, or security decisions (SKB §1, §2).

## What “aligned with SKB v3” means

A change is SKB v3-aligned when it:

1. Uses package root `com.ikal.ops` and modular-monolith module layout.
2. **Keeps `common`, `config`, `security`, and `audit`** as permanent foundation packages (does not delete or absorb them).
3. **Splits organization responsibilities** into SKB-aligned modules (`organization`, `legalentity`, `brand`, `outlet`, `kitchen`) rather than nesting brand/LE/outlet/kitchen permanently under `organization`.
4. **Keeps `organization` focused on IkalCompany and company-level organization concepts only** (no brand/LE/outlet/kitchen domain types in that package).
5. **Keeps LegalEntity implementation under `legalentity`** (moved out of `organization`; never re-nested).
6. **Keeps Brand implementation under `brand`** (moved out of `organization`; never re-nested; never hard-coded).
7. **Implements Outlet under `outlet`** (branch/operating location domain; not nested under organization).
8. **Implements Kitchen and BrandKitchen under `kitchen`** (production unit + brand–kitchen routing).
9. **Creates standard subpackages for every active MVP module: `domain`, `repository`, `service`, `api`, `dto`, `mapper`, and `event`.**
10. **Adds optional `policy`, `validation`, `command`, `query`, and `integration` subpackages where needed** (not on every empty shell by default).
11. **Ensures each module has package-info documentation** (`package-info.java` at each top-level module).
12. **Updates architecture tests to enforce SKB v3 package layout** (root, modules, standard subpackages, split).
13. **Removes or quarantines package placeholders that are not used by MVP if they create confusion.**
14. **Keeps post-MVP package placeholders only if they contain no fake business implementation.**
15. **Adds module README files for each active MVP module** under `docs/modules/<module>/README.md`.
16. **Adds module ownership documentation for coding agents** (`docs/architecture/MODULE_OWNERSHIP.md`).
17. **Enforces that controllers must not call repositories directly** (controllers → services → repositories).
18. **Requires that services must enforce permissions and scope** (via `PermissionService` / `RequiredScope` on protected operations).
19. **Requires that repositories are internal only** (service layer access; not controllers or public API).
20. **Requires that entities must never be exposed directly in API responses** (DTO / `ApiResponse` only).
21. Does **not** hard-code brands in enums, controllers, services, routes, or permissions.
22. Treats current brands as seed/data only (see brand portfolio below).
23. Treats legal entities as distinct from brands (optional linkage; multi-brand ownership allowed).
24. Implements MVP modules before overbuilding post-MVP packages.
25. Enforces permissions, scopes, audit, bilingual AR/EN fields, and server-side validation for protected operations.
26. Uses Flyway for schema truth, follows the migration policy that **future schema changes must preserve production data**, and never commits generated build output or local PostgreSQL volume data.

## Brand portfolio (SKB-corrected)

### Mandatory statement

**The current brands are only SH’Hala, SHabab, CheesyPal, and Luqma.**

That closed set is the SKB v3-corrected business scope for this repository. Coding agents, reviewers, and engineers must treat these **four brands only** as the confirmed current portfolio. No other brand is a confirmed current brand under SKB v3.

| Field | Value |
|-------|--------|
| **Current brand count** | **Exactly four** |
| **Current brands (only)** | SH’Hala, SHabab, CheesyPal, Luqma |
| **Source** | SKB v3 §1.2, §4, §18.3, §36, §37 |
| **Representation** | **Seed / data only** — never hard-coded in Java enums, business rules, controllers, permissions, or frontend routes |
| **Status** | **ACTIVE** current portfolio for backend implementation |

### Current brands (closed list)

These are the **only** confirmed current brands:

1. **SH’Hala**
2. **SHabab**
3. **CheesyPal**
4. **Luqma**

There is no fifth current brand. Older six-brand lists that omit Luqma or add other names are obsolete for implementation.

### Not current brands

#### Mandatory seed prohibition

**LasTapas, Papel, and Tillit must not be seeded as current brands.**

That prohibition is non-negotiable for Flyway seeds, dev data, production setup scripts, and any bootstrap that pretends these names are part of the active portfolio. SKB v3 removed them from the corrected current brand set; seeding them as current reintroduces obsolete six-brand assumptions.

| Field | Value |
|-------|--------|
| **Prohibited as current seeds** | LasTapas, Papel, Tillit |
| **Rule** | Must **not** be seeded as current brands |
| **Applies to** | Flyway seed migrations, local/dev seed SQL, controlled production setup scripts, fixture data labeled “current brands” |
| **Source** | SKB v3 §1.2, §4, §18.3, §36 |
| **Status** | **PROHIBITED** as confirmed current brand seeds |

#### Names that are not current

The following are **not** confirmed current brands. Do **not** seed them as current. Do **not** hard-code them as part of the active portfolio:

- **LasTapas**
- **Papel**
- **Tillit**

#### What “must not be seeded as current” means

- Do **not** insert LasTapas, Papel, or Tillit in seed migrations that establish the initial/current brand portfolio.
- Do **not** include them in company/bootstrap data that lists “current brands.”
- Do **not** treat old docs that list six brands (including these three) as seed authority.
- Do **not** hard-code these names in Java enums, switch cases, permission codes, or routes as if they were always-present brands.

#### Later addition (data only)

##### Mandatory later-addition rule

**LasTapas, Papel, and Tillit may only be added later as normal Brand records.**

If Ikal later chooses to operate under any of these names, the backend accepts them the same way it accepts any new brand: as ordinary `Brand` data (admin API, controlled setup, or deliberate data change)—not as restored “current brand” seeds, not as Java enums, and not as hard-coded portfolio members.

| Field | Value |
|-------|--------|
| **Names** | LasTapas, Papel, Tillit |
| **Allowed path** | **Only** as normal `Brand` records, added later if the business chooses |
| **Disallowed paths** | Current-brand seed migrations; hard-coded enums/constants; permission or route tables that assume they always exist; reclassifying them as default current portfolio without a deliberate data change |
| **Source** | SKB v3 §1.2, §4, §18.3, §36 |
| **Status** | **ALLOWED later as data only** — never as assumed current brands |

##### What “normal Brand records” means

- Create through the same brand lifecycle as any other brand: create/update/activate/deactivate via service and data, with `name_en` / `name_ar`, `brand_code`, type, status, and optional legal-entity link.
- No special-case Java type, enum constant, or package named for LasTapas, Papel, or Tillit.
- No permission codes, scopes, or API routes that hard-require these three names.
- No Flyway “current brands” seed that inserts them by default.

##### What later addition does not mean

- It does **not** restore the obsolete six-brand model as the default scope.
- It does **not** authorize seeding them as current brands today.
- It does **not** authorize hard-coding them “just in case.”
- It is a normal admin/data change, **not** a reason to re-seed them as the default current set.

### Brand hard-coding prohibition

#### Mandatory statement

**Brands must never be hard-coded in Java enums, controllers, services, routes, or permissions.**

That rule applies to **all** brand names—including the four current brands (SH’Hala, SHabab, CheesyPal, Luqma) and any future brand (including LasTapas, Papel, or Tillit if added later as data). Brand identity is **data**, not code. Hard-coding brands freezes the portfolio in source, breaks multi-brand flexibility, and violates SKB v3 §1.5 and §36.

| Field | Value |
|-------|--------|
| **Rule** | Brands must **never** be hard-coded in Java enums, controllers, services, routes, or permissions |
| **Applies to** | Current brands, future brands, and obsolete names that must not re-enter as constants |
| **Allowed representation** | `Brand` rows / seed data / admin APIs — referenced by UUID, `brand_code`, or scoped foreign keys at runtime |
| **Source** | SKB v3 §1.5, §4, §18.3, §36 |
| **Status** | **PROHIBITED** — non-negotiable for coding agents and reviewers |

#### Where hard-coding is forbidden

| Location | Forbidden examples |
|----------|-------------------|
| **Java enums** | `enum BrandCode { SH_HALA, SHABAB, ... }`, brand-name enum constants used as portfolio truth |
| **Controllers** | Paths or request handlers that special-case a brand by name (`/shhala/...` as the only SH’Hala API), `if ("LUQMA".equals(...))` portfolio logic in controllers |
| **Services** | Business rules that switch on fixed brand name/code lists; “only these brands exist” constants in service classes |
| **Routes** | URL templates, security matchers, or gateway routes that embed brand names as permanent path segments for domain truth |
| **Permissions** | Permission codes or role seeds that encode a specific brand identity (`brand.shhala.manage` as a permanent brand-specific code instead of scope on a brand id) |

#### What is allowed instead

- Store brands as `Brand` entities / table rows (`name_en`, `name_ar`, `brand_code`, type, status).
- Seed the four current brands as **data** only (Flyway dev/seed, admin UI, controlled setup)—never as enum members.
- Resolve brand access via **scopes** (`BRAND` scope + UUID) and generic permission codes (`brand.read`, `brand.manage`, …).
- Pass `brandId` / `brandCode` from requests or database joins; validate against stored brands, not against a Java brand enum.
- Use brand-type / status enums for **classification** (`BrandType`, `BrandStatus`)—those are not brand identities.

#### What hard-coding does not include

- Documenting current brand names in architecture docs and SKB (human-readable portfolio facts).
- Test fixture names used only in unit/integration tests (fixtures are not production portfolio authority).
- User-entered or seeded `brand_code` string values in the database.
- Generic enums for brand **type**, **status**, or **positioning** (not brand names).

### Implementation rules for brands

- Insert initial brands only through seed data, Flyway dev data, admin UI, or controlled production setup scripts — and only for the four current brands unless product later adds records deliberately.
- Brands must be editable and deactivatable.
- Same underlying product concepts may appear under different brands as separate menu/product data; brands remain separate commercial identities.
- Do not reintroduce LasTapas, Papel, or Tillit as confirmed current brands in docs, seeds, or code.
- **LasTapas, Papel, and Tillit must not be seeded as current brands.**
- **LasTapas, Papel, and Tillit may only be added later as normal Brand records.**
- **Brands must never be hard-coded in Java enums, controllers, services, routes, or permissions.**

## Legal entity vs brand (SKB-corrected)

### Mandatory statement

**Legal entities are not the same thing as brands.**

That distinction is non-negotiable for domain modeling, Flyway schema, APIs, permissions, and coding agents. A brand is a commercial identity (menu, outlets, positioning). A legal entity is a legal/tax/accounting identity (CR, VAT, ZATCA, payroll books). SKB v3 §1.3 and §18 correct older assumptions that treated every brand as its own legal entity.

| Field | Value |
|-------|--------|
| **Rule** | Legal entities are **not** the same thing as brands |
| **Brand** | Commercial / operational identity (`Brand` record) |
| **Legal entity** | Legal / tax / accounting identity (`LegalEntity` record) |
| **Relationship** | Optional association — not identity equality, not automatic 1:1 |
| **No mandatory brand on LE** | **Ensure `legal_entities` has no mandatory brand relationship** (`brand_id` nullable after V27) |
| **Source** | SKB v3 §1.3, §18, §36 |
| **Status** | **ACTIVE** corrected model — obsolete “every brand is its own legal entity” is void |

### What this distinction means

- Do **not** model `LegalEntity` as a synonym for `Brand`, or collapse them into one table/entity.
- Do **not** require every brand to have a legal entity for ordinary brand, menu, or order flows.
- Do **not** assume one brand always maps to exactly one legal entity (or the reverse).
- Do **not** put CR/VAT/ZATCA-only fields on `Brand` as if the brand *is* the legal entity.
- Do **not** implement from obsolete docs that state every brand is its own legal entity.

### Correct relationship (summary)

#### Mandatory multi-brand ownership rule

**A legal entity may own one brand or multiple brands.**

**Ensure one legal entity can own multiple brands.** Ownership cardinality is **one-to-many from legal entity to brands** (zero brands is also valid if a legal entity exists without linked brands yet). The schema and services must not force a legal entity to own exactly one brand, and must not invent a separate legal entity automatically for every brand.

| Field | Value |
|-------|--------|
| **Rule** | A legal entity may own **one brand or multiple brands** |
| **Capability** | **Ensure one legal entity can own multiple brands** |
| **Cardinality** | Legal entity **1 → 0..N** brands |
| **Schema** | Non-unique `brands.legal_entity_id` + **Add indexes for `brands.legal_entity_id`** (`ix_brands_legal_entity_id`, V27); no unique brand-per-LE |
| **Query** | List brands by `legalEntityId` (multi-row), never assume a single brand |
| **Does not require** | One legal entity per brand; unique brand per legal entity; automatic LE creation per brand |
| **Source** | SKB v3 §1.3, §18 |
| **Status** | **ACTIVE** ownership model |

#### What multi-brand ownership means

- One `LegalEntity` may be referenced by **many** `Brand` records (shared CR/VAT/accounting book across brands when business structure requires it).
- One `LegalEntity` may be referenced by **exactly one** `Brand` when that is the real business structure—**without** making 1:1 the only allowed shape.
- A `LegalEntity` may temporarily have **zero** linked brands (setup, restructuring).
- Domain APIs and queries must support listing brands by `legalEntityId` without assuming a single row.
- Uniqueness rules must not encode “one brand_id per legal entity” as the only portfolio shape.

#### What multi-brand ownership does not mean

- It does **not** mean brands are the same thing as legal entities.
- It does **not** mean every brand must have a legal entity.
- It does **not** mean multiple legal entities must be forced when multiple brands exist.
- It does **not** authorize hard-coding which brands belong to which legal entity in Java.

#### Mandatory optional brand→legal-entity link

**A brand may optionally link to one legal entity.**

**Ensure `Brand` can link to a legal entity when needed.** The brand→legal-entity association is **optional** (nullable). A brand links to **at most one** legal entity when legal, tax, or accounting data requires it. Brands that only need commercial/ops identity may have **no** legal entity. This is the SKB v3 direction of the relationship: brand optionally points to legal entity—not “legal entity requires a brand_id as identity.”

| Field | Value |
|-------|--------|
| **Rule** | A brand may **optionally** link to **one** legal entity |
| **Capability** | **Ensure `Brand` can link to a legal entity when needed** |
| **Without LE** | **Ensure a brand can exist without legal entity data** |
| **Cardinality** | Brand **0..1 →** legal entity (nullable FK / optional `legalEntityId`) |
| **When linked** | Legal, tax, accounting, payroll, ZATCA, or official document handling requires it |
| **When unlinked** | Ordinary brand, menu, outlet, and order flows that do not need LE data |
| **Schema** | V27 `brands.legal_entity_id` + `fk_brands_legal_entity` |
| **Source** | SKB v3 §1.3, §18 |
| **Status** | **ACTIVE** optional link model |

#### What optional brand→legal-entity link means

- **Ensure a brand can exist without legal entity data** — full commercial lifecycle with `legalEntityId = null`.
- `Brand.legalEntityId` (or equivalent) is **nullable**—not `NOT NULL` by default.
- A brand links to **zero or one** legal entity, not many legal entities at once for the same brand row.
- Linking is a **data choice** when CR/VAT/accounting books apply—not automatic brand creation of a legal entity.
- Unlinking or re-linking later must be possible **without code changes** (update data / optional FK).
- Services must not require a legal entity for brand create/read/menu operations unless the operation is legal/tax scoped.

#### What optional link does not mean

- It does **not** mean every brand must have a legal entity.
- It does **not** mean legal entity and brand are the same record.
- It does **not** mean a brand may belong to multiple legal entities simultaneously on one brand row (one optional link, not many).
- It does **not** authorize required `brand_id` on `LegalEntity` as the only way to express ownership (prefer brand → optional LE).

#### Mandatory optional legal-entity data rule

**Legal entity data is optional unless accounting, VAT, ZATCA, payroll, official documents, or legal/tax workflows require it.**

Modules and APIs that only need commercial or operational brand context must **not** require a legal entity, CR, VAT number, ZATCA profile, or payroll book. Legal entity fields and links become required **only** when the active workflow is legal, tax, accounting, payroll, ZATCA, or official document handling.

| Field | Value |
|-------|--------|
| **Rule** | Legal entity data is **optional** unless accounting, VAT, ZATCA, payroll, official documents, or legal/tax workflows require it |
| **Default** | Optional — do not collect or require LE data for ordinary brand/menu/order ops |
| **Required when** | Accounting, VAT, ZATCA, payroll, official documents, or other legal/tax workflows need it |
| **Source** | SKB v3 §1.3, §18, §30.5, §30.6 |
| **Status** | **ACTIVE** optionality model |

#### Where legal entity data stays optional

- Brand create/update, menu management, outlet/kitchen ops, customer orders (commercial path).
- Public brand/menu APIs and ordinary management screens that do not file tax or legal documents.
- Modules that never touch CR, VAT registration, ZATCA submission, payroll, or official certificates.
- Storing `Brand` without `legalEntityId` is valid.

#### Where legal entity data is required

| Workflow / concern | Why LE data is required |
|--------------------|-------------------------|
| **Accounting** | Books, journal entries, and legal-entity-scoped financials |
| **VAT** | VAT registration and reporting tied to a legal entity |
| **ZATCA** | E-invoicing / compliance profiles belong to a legal entity |
| **Payroll** | Employer legal entity / labor compliance |
| **Official documents** | Certificates, CR, licensed filings |
| **Legal/tax workflows** | Any process that depends on legal identity, not brand marketing identity |

#### What this optionality means for implementation

- Do **not** make `legalEntityId` mandatory on brand, order, or menu entities by default.
- Do **not** block brand or menu features because legal entity fields are empty.
- Do **require** legal entity (or reject the operation) when starting accounting, VAT, ZATCA, payroll, or official-document workflows that need it.
- Validate presence of LE data at the **workflow boundary**, not as a global brand invariant.
- Keep certificates, CR, and VAT registration on the legal-entity side of the model.

#### What optional legal-entity data does not mean

- It does **not** mean legal entity can be ignored when a legal/tax workflow is active.
- It does **not** mean ZATCA/VAT/payroll may run without a resolved legal entity.
- It does **not** collapse brand and legal entity into one record.
- It does **not** authorize skipping PDPL or professional legal/tax validation for production compliance features.

#### Other correct relationship points

- The system must support a brand becoming a separate legal entity later **without code changes** (data model flexibility).

### Obsolete model (do not implement)

| Obsolete assumption | SKB v3 correction |
|---------------------|-------------------|
| Every brand is its own legal entity | Legal entity ≠ brand; linkage is optional |
| Brand and legal entity are interchangeable | Separate records, separate concerns |
| Menu/ops features require a legal entity | Legal entity only when legal/tax/accounting needs it |
| A legal entity can own only one brand | A legal entity may own one brand or multiple brands |
| Every brand must link to a legal entity | A brand may optionally link to one legal entity |
| Legal entity data is always required | Legal entity data is optional unless accounting, VAT, ZATCA, payroll, official documents, or legal/tax workflows require it |

### Implementation reminder

- **Legal entities are not the same thing as brands.**
- **A legal entity may own one brand or multiple brands.**
- **A brand may optionally link to one legal entity.**
- **Legal entity data is optional unless accounting, VAT, ZATCA, payroll, official documents, or legal/tax workflows require it.**
- Prefer optional `legalEntityId` (or equivalent) on brand when linkage is needed—not required `brand_id` on legal entity that forces 1:1 ownership the wrong way.
- Keep legal-entity certificates, CR, and VAT on the legal-entity side of the model.
- Do not add a unique constraint or invariant that allows only one brand per legal entity unless product later defines a special case (default is multi-brand capable).
- Do not require `legalEntityId` on brand create unless the use case is legal/tax setup.

## Foundation packages (must keep)

### Mandatory statement

**Keep `common`, `config`, `security`, and `audit`.**

These four packages are permanent foundation of the modular monolith under SKB v3. Coding agents must not delete them, merge them away into a single catch-all package, or treat them as optional post-MVP shells. They remain for every MVP phase and for production.

| Field | Value |
|-------|--------|
| **Rule** | Keep **`common`**, **`config`**, **`security`**, and **`audit`** |
| **Package root** | `com.ikal.ops` (SKB §6.2) |
| **SKB status** | **Active MVP modules** (SKB §6.3, §6.4) |
| **Lifecycle** | **Permanent foundation** — not post-MVP placeholders |
| **Source** | SKB v3 §6.3, §6.4, §14–§17, §36 |
| **Status** | **ACTIVE** keep-rule for module/package structure |

### What each package is for

| Package | Role (SKB-aligned) | Typical contents |
|---------|--------------------|------------------|
| **`common`** | Shared infrastructure used by all modules | Base entities, scoped entity bases, API envelope (`ApiResponse` / `ApiError` / `ApiMeta`), request context, i18n, global exception handling, shared validation |
| **`config`** | Application and infrastructure configuration | Spring `@Configuration` beans, environment-driven settings, health/OpenAPI wiring that is not domain logic |
| **`security`** | Authentication and authorization | App users, roles, permissions, access scopes, JWT/OAuth2 resource-server setup, `PermissionService`, security admin APIs |
| **`audit`** | Audit and security event logging | `AuditEvent`, `SecurityEvent`, append-oriented write path, query APIs for authorized readers |

### What “keep” means

- **Do not remove** the top-level packages `com.ikal.ops.common`, `com.ikal.ops.config`, `com.ikal.ops.security`, or `com.ikal.ops.audit`.
- **Do not empty them** of their foundation responsibilities and re-home those responsibilities under random business modules without an explicit architecture decision.
- **Do not mark them post-MVP** or defer them: they are required for MVP 0–1 and every later phase (SKB §6.4, §32).
- **Do not hard-delete** security or audit tables/APIs as cleanup for unfinished feature work.
- Shared helpers may still live under **`common.*` subpackages** (for example `common.config`, `common.domain`) **in addition to** keeping a top-level **`config`** package for SKB package-map alignment.

### What “keep” does not mean

- It does **not** freeze incomplete implementations forever—foundation packages may grow and be refactored **in place**.
- It does **not** forbid optional subpackages (`policy`, `validation`, …) under these packages when needed.
- It does **not** require full business-module sublayout (`domain`/`repository`/…) for pure infrastructure packages when SKB already treats them as foundation rather than domain products.
- It does **not** authorize overbuilding post-MVP domains under these four names (e.g. inventing “audit analytics product” as a substitute for the real analytics module).

### Implementation reminder

- **Keep `common`, `config`, `security`, and `audit`.**
- Package root remains `com.ikal.ops`.
- Later structure work (splitting organization into `legalentity` / `brand` / `outlet` / `kitchen`, etc.) must **not** remove or absorb these four foundation packages.
- See also [`PACKAGE_STRUCTURE.md`](PACKAGE_STRUCTURE.md) for the full top-level package map.

## Organization module split (SKB-aligned)

### Mandatory statement

**Split current organization responsibilities into SKB-aligned modules.**

SKB v3 §6.3 lists **`organization`**, **`legalentity`**, **`brand`**, **`outlet`**, and **`kitchen`** as separate top-level packages. Brand and legal-entity implementations must not remain permanently nested under `organization`. Company-level concepts stay in `organization`; commercial brand identity moves to `brand`; legal/tax identity moves to `legalentity`; operating locations and kitchens own `outlet` and `kitchen`.

| Field | Value |
|-------|--------|
| **Rule** | Split organization responsibilities into **SKB-aligned modules** |
| **Target packages** | `organization`, `legalentity`, `brand`, `outlet`, `kitchen` |
| **Source** | SKB v3 §6.3, §6.4, §18 |
| **Status** | **ACTIVE** module split |

### Ownership after split

| Package | Responsibility |
|---------|----------------|
| **`organization`** | `IkalCompany` and company-level organization concepts (departments, cost centers, company admin APIs) |
| **`legalentity`** | `LegalEntity`, certificates, CR/VAT and legal/tax identity |
| **`brand`** | `Brand` commercial identity, brand services/repositories (data-only brands; never hard-coded) |
| **`outlet`** | `Outlet` physical branch / operating location |
| **`kitchen`** | `Kitchen` and `BrandKitchen` routing |

### What the split forbids

- Do **not** keep `Brand` or `LegalEntity` JPA entities under `com.ikal.ops.organization.domain`.
- Do **not** keep brand/legal-entity services, repositories, or mappers under `organization` once split.
- Do **not** implement outlet or kitchen domain types inside `organization` — use `outlet` and `kitchen`.
- Do **not** re-merge brand and legal entity into a single “org” package for convenience.

### What the split allows

- Cross-module **imports** (e.g. legal-entity service loading a brand by id via `brand.repository`) when required.
- Shared foundations in `common` / `security` / `audit`.
- Gradual completion of outlet/kitchen domain code **inside** those packages (empty or partial is OK while structure is correct).

### Implementation reminder

- **Split current organization responsibilities into SKB-aligned modules.**
- See [`docs/modules/organization.md`](../modules/organization.md) for the module ownership table.
- Package map: [`PACKAGE_STRUCTURE.md`](PACKAGE_STRUCTURE.md).

## LegalEntity module placement

### Mandatory statement

**Move LegalEntity implementation from `organization` to `legalentity`.**

All legal-entity domain types, DTOs, mappers, repositories, and services must live under `com.ikal.ops.legalentity`—not under `com.ikal.ops.organization`. The former nesting of legal entity inside the organization package is obsolete under SKB v3 §6.3 and §18.2.

| Field | Value |
|-------|--------|
| **Rule** | Move **LegalEntity** implementation from **`organization`** to **`legalentity`** |
| **Target package root** | `com.ikal.ops.legalentity` |
| **Forbidden host** | `com.ikal.ops.organization` (must not host LE domain/services/repos/mappers/DTOs) |
| **Source** | SKB v3 §6.3, §6.4, §18.2 |
| **Status** | **ACTIVE** — implementation must remain in `legalentity` |

### What must live under `legalentity`

| Layer | Types / artifacts |
|-------|-------------------|
| **domain** | `LegalEntity`, `LegalEntityStatus`, `LegalEntityCertificate`, `LegalEntityCertificateStatus`, `CertificateType` |
| **dto** | Create/update/search/response/certificate commands and requests |
| **mapper** | `LegalEntityMapper` (and related MapStruct mappers) |
| **repository** | `LegalEntityRepository`, `LegalEntityCertificateRepository` |
| **service** | `LegalEntityService`, `DefaultLegalEntityService` (and future LE application services) |
| **api** | Future legal-entity REST controllers (when exposed) |

### What must not remain under `organization`

- No `LegalEntity` (or certificate) JPA entity under `organization.domain`
- No legal-entity services, repositories, or mappers under `organization`
- No legal-entity request/response DTOs under `organization.dto`
- Organization may only **depend on** legal-entity types via imports when a company-level use case truly needs them (prefer not to)

### Cross-module dependencies

- `legalentity` may load brand data via `brand` repositories when an **optional** legacy reverse-link is supplied on create — never required.
- **Ensure `legal_entities` has no mandatory brand relationship** (SKB §1.3 / §18.2; V27 `brand_id` DROP NOT NULL).
- Brand commercial identity remains in `brand`; legal/tax identity remains in `legalentity`.
- Legal entity ≠ brand (see Legal entity vs brand section).

### Implementation reminder

- **Move LegalEntity implementation from `organization` to `legalentity`.**
- Keep it there: do not move LE code back under `organization`.
- Module guide: [`docs/modules/organization.md`](../modules/organization.md).

## Brand module placement

### Mandatory statement

**Move Brand implementation from `organization` to `brand`.**

All brand domain types, DTOs, mappers, repositories, and services must live under `com.ikal.ops.brand`—not under `com.ikal.ops.organization`. The former nesting of brand inside the organization package is obsolete under SKB v3 §6.3 and §18.3. Brands are commercial data only and must never be hard-coded.

| Field | Value |
|-------|--------|
| **Rule** | Move **Brand** implementation from **`organization`** to **`brand`** |
| **Target package root** | `com.ikal.ops.brand` |
| **Forbidden host** | `com.ikal.ops.organization` (must not host brand domain/services/repos/mappers/DTOs) |
| **Source** | SKB v3 §1.5, §6.3, §6.4, §18.3, §36 |
| **Status** | **ACTIVE** — implementation must remain in `brand` |

### What must live under `brand`

| Layer | Types / artifacts |
|-------|-------------------|
| **domain** | `Brand`, `BrandType`, `BrandStatus`, `BrandPositioning` |
| **dto** | Create/update/search/response brand commands and requests |
| **mapper** | `BrandMapper` (and related MapStruct mappers) |
| **repository** | `BrandRepository` |
| **service** | `BrandService`, `DefaultBrandService` (and future brand application services) |
| **api** | Future brand REST controllers (when exposed; no brand-name hard-coded routes) |

### What must not remain under `organization`

- No `Brand` JPA entity under `organization.domain`
- No brand services, repositories, or mappers under `organization`
- No brand request/response DTOs under `organization.dto`
- Organization may only **depend on** brand types via imports when a company-level use case truly needs them (prefer not to)

### Cross-module dependencies and rules

- Other modules reference brands by UUID / `brand_code` / scope—not by hard-coded brand name enums.
- Optional legal-entity linkage belongs on the brand side when required (SKB §1.3); do not force every brand to own a legal entity.
- Legal/tax identity remains in `legalentity`; commercial identity remains in `brand`.

### Implementation reminder

- **Move Brand implementation from `organization` to `brand`.**
- Keep it there: do not move brand code back under `organization`.
- Never hard-code brand names in Java enums, controllers, services, routes, or permissions.
- Module guide: [`docs/modules/organization.md`](../modules/organization.md).

## Outlet module implementation

### Mandatory statement

**Implement Outlet under `outlet`.**

The physical branch / operating location domain (`Outlet`) is implemented under `com.ikal.ops.outlet`—not under `organization`, `brand`, or `legalentity`. SKB v3 §6.3 and §18.4 define outlet as its own module with brand scope, optional legal-entity linkage, bilingual names, outlet type, location, and status.

| Field | Value |
|-------|--------|
| **Rule** | Implement **Outlet** under **`outlet`** |
| **Package root** | `com.ikal.ops.outlet` |
| **Entity table** | `outlets` |
| **Source** | SKB v3 §6.3, §6.4, §18.4, §31.4 |
| **Status** | **ACTIVE** implementation home |

### What the outlet module owns

| Layer | Artifacts |
|-------|-----------|
| **domain** | `Outlet`, `OutletType`, `OutletStatus` |
| **dto** | Create/update/search/response commands and requests |
| **mapper** | `OutletMapper` |
| **repository** | `OutletRepository` (`findAccessibleById`, `searchAccessible`) |
| **service** | `OutletService`, `DefaultOutletService` (permission + audit) |
| **api** | Future REST (`GET/POST/PATCH /api/v1/outlets…`) when wired |

### SKB field expectations

- Required: `ikalCompanyId`, `brandId`, `nameEn`, `nameAr`, `outletType`, `status`
- Optional: `legalEntityId` (**Ensure an outlet can exist without legal entity data** — SKB §18.4; V27 `DROP NOT NULL`; domain `@Column(nullable = true)`)
- Index: **Add indexes for `outlets.legal_entity_id`** — `ix_outlets_legal_entity_id` (V23 / V27)
- Location: `city`, bilingual address columns, `latitude` / `longitude` (nullable, range-checked)
- `OutletType`: `PHYSICAL_BRANCH`, `DRIVE_THROUGH`, `CLOUD_KITCHEN_LOCATION`, `PICKUP_POINT`

### What must not happen

- Do **not** implement `Outlet` under `organization.domain`
- Do **not** hard-code outlet identities per brand name
- Do **not** treat outlet as a synonym for legal entity or brand

### Implementation reminder

- **Implement Outlet under `outlet`.**
- Kitchen / BrandKitchen remain under `kitchen` (separate item).
- Module guide: [`docs/modules/organization.md`](../modules/organization.md).

## Kitchen module implementation

### Mandatory statement

**Implement Kitchen and BrandKitchen under `kitchen`.**

Kitchen operations and brand–kitchen routing are implemented under `com.ikal.ops.kitchen`—not under `organization`, `outlet`, or `brand`. SKB v3 §6.3 and §18.5–§18.6 define `Kitchen` (outlet-scoped production unit) and `BrandKitchen` (many brands may route to one kitchen).

| Field | Value |
|-------|--------|
| **Rule** | Implement **Kitchen** and **BrandKitchen** under **`kitchen`** |
| **Package root** | `com.ikal.ops.kitchen` |
| **Entity tables** | `kitchens`, `brand_kitchens` |
| **Source** | SKB v3 §6.3, §6.4, §18.5, §18.6, §31.4 |
| **Status** | **ACTIVE** implementation home |

### What the kitchen module owns

| Layer | Artifacts |
|-------|-----------|
| **domain** | `Kitchen`, `KitchenType`, `KitchenStatus`, `BrandKitchen`, `BrandKitchenStatus` |
| **dto** | Kitchen and brand-kitchen create/update/search/response types |
| **mapper** | `KitchenMapper` |
| **repository** | `KitchenRepository`, `BrandKitchenRepository` |
| **service** | `KitchenService`, `DefaultKitchenService` (permission + audit) |
| **api** | Future REST (`GET/POST/PATCH /api/v1/kitchens…`) when wired |

### SKB field expectations

**Kitchen**

- Required: `ikalCompanyId`, `outletId`, `nameEn`, `nameAr`, `kitchenType`, `status`
- Optional: `capacityLevel` (non-negative when set)
- `KitchenType`: `BRAND_KITCHEN`, `SHARED_KITCHEN`, `CLOUD_KITCHEN`, `PREP_KITCHEN`

**BrandKitchen**

- Required: `brandId`, `kitchenId`, `status`
- Purpose: brand–kitchen routing (multiple brands may share one kitchen)

### What must not happen

- Do **not** implement `Kitchen` or `BrandKitchen` under `organization.domain`
- Do **not** hard-code kitchen identity per brand name
- Do **not** collapse kitchen into outlet (outlet is location; kitchen is production unit)

### Implementation reminder

- **Implement Kitchen and BrandKitchen under `kitchen`.**
- Module guide: [`docs/modules/organization.md`](../modules/organization.md).

## Active MVP standard subpackages

### Mandatory statement

**Create standard subpackages for every active MVP module: `domain`, `repository`, `service`, `api`, `dto`, `mapper`, and `event`.**

SKB v3 §6.5 requires each business module to use a uniform layout. That layout applies to **every active MVP module** listed in SKB §6.4 (package names under `com.ikal.ops`). Empty or reserved modules still keep the subpackage structure so implementation can land without reshaping the tree.

| Field | Value |
|-------|--------|
| **Rule** | Create standard subpackages for every active MVP module |
| **Subpackages** | `domain`, `repository`, `service`, `api`, `dto`, `mapper`, `event` |
| **Source** | SKB v3 §6.4, §6.5 |
| **Status** | **ACTIVE** structure rule |

### Active MVP modules (package names)

| Package | SKB name |
|---------|----------|
| `common` | common |
| `config` | config |
| `security` | security |
| `audit` | audit |
| `organization` | organization |
| `legalentity` | legalentity |
| `brand` | brand |
| `outlet` | outlet |
| `kitchen` | kitchen |
| `product` | product |
| `menu` | menu |
| `order` | order |
| `payment` | payment |
| `customer` | customer |
| `complaint` | complaint |
| `content` | content |
| `recruitment` | recruitment |
| `hr` | hr basic |
| `notification` | notification basic |
| `file` | file |
| `integration` | integration basic |

### Standard layout (every active MVP module)

```text
com.ikal.ops.<module>
  domain/
  repository/
  service/
  api/
  dto/
  mapper/
  event/
```

Optional later (SKB §6.5): `command`, `query`, `policy`, `validation`, `integration`.

### Notes

- Foundation modules (`common`, `config`) may also keep extra shared folders (e.g. `common.context`, `common.i18n`); they still must include the seven standard subpackages.
- Post-MVP packages may use the same layout as placeholders, but must not be overbuilt before MVP unless explicitly requested (SKB §6.4).
- Subpackages may be empty until domain work is scheduled; structure is required regardless.

### Implementation reminder

- **Create standard subpackages for every active MVP module: `domain`, `repository`, `service`, `api`, `dto`, `mapper`, and `event`.**
- Package map: [`PACKAGE_STRUCTURE.md`](PACKAGE_STRUCTURE.md).

## Optional module subpackages (where needed)

### Mandatory statement

**Add optional `policy`, `validation`, `command`, `query`, and `integration` subpackages where needed.**

SKB v3 §6.5 lists these as **optional** subpackages under a business module. They are **not** required on every empty MVP shell. Create them when a module has (or is about to have) real policy, validation, command/query, or outbound-integration code that benefits from a dedicated package.

| Field | Value |
|-------|--------|
| **Rule** | Add optional **`policy`**, **`validation`**, **`command`**, **`query`**, and **`integration`** subpackages **where needed** |
| **Source** | SKB v3 §6.5 |
| **Status** | **ACTIVE** — optional, need-driven |

### Optional subpackage roles

| Subpackage | Use when |
|------------|----------|
| **`policy`** | Module-specific authorization or business policy rules (beyond generic `PermissionService` calls) |
| **`validation`** | Module-specific validators (shared Arabic/string validators stay in `common.validation`) |
| **`command`** | Write-side command types/handlers when split out from `dto` / service |
| **`query`** | Read-side query types/handlers when split out from `dto` / service |
| **`integration`** | Module-local adapters to external systems or cross-module ports (distinct from top-level `integration` module) |

### Where needed now (current codebase)

| Module | Optional subpackages created | Why needed |
|--------|------------------------------|------------|
| `common` | policy, validation, command, query, integration | Shared cross-cutting helpers |
| `security` | policy, validation, command, query | Access policy, identity validation, admin commands/queries |
| `audit` | policy, command, query | Append/read policy and audit query shapes |
| `organization` | policy, validation, command, query | Company admin write/read paths |
| `legalentity` | policy, validation, command, query | Legal-entity lifecycle and search |
| `brand` | policy, validation, command, query | Brand lifecycle and search |
| `outlet` | policy, validation, command, query | Outlet lifecycle and search |
| `kitchen` | policy, validation, command, query | Kitchen / brand-kitchen lifecycle |
| `file` | policy, validation, integration | Upload validation and storage adapters |
| `notification` | policy, validation, command, integration | Channel adapters and send commands |
| `integration` | policy, validation, command, query | Provider account / outbox policies |
| `payment` | policy, validation, command, query, integration | Provider webhooks and payment intents |

Empty MVP shells (e.g. pure placeholders without domain work) may omit optional subpackages until needed.

### What this does not mean

- Do **not** create all five optional packages on every post-MVP or empty module by default.
- Do **not** put business rules in controllers because optional packages exist.
- Do **not** confuse module-local `*.integration` with the top-level `com.ikal.ops.integration` module.
- Command/query DTOs may remain under `dto` until a split is justified; optional packages reserve the structure when needed.

### Implementation reminder

- **Add optional `policy`, `validation`, `command`, `query`, and `integration` subpackages where needed.**
- Always keep the seven **standard** subpackages on active MVP modules (previous section).

## Module package-info documentation

### Mandatory statement

**Ensure each module has package-info documentation.**

Every top-level module package under `com.ikal.ops` must include a `package-info.java` file with Javadoc that states the module purpose, what it owns, and its SKB alignment. This applies to active MVP modules and post-MVP placeholders.

| Field | Value |
|-------|--------|
| **Rule** | Ensure **each module** has **`package-info` documentation** |
| **Location** | `src/main/java/com/ikal/ops/<module>/package-info.java` |
| **Source** | SKB v3 §6.3 package map; modular-monolith documentation hygiene |
| **Status** | **ACTIVE** |

### Required contents (minimum)

Each module `package-info.java` must:

1. Declare `package com.ikal.ops.<module>;`
2. Include a Javadoc block (`/** ... */`) describing the module
3. State module purpose / ownership in plain language
4. Be substantive (not an empty stub)

Recommended fields in the Javadoc:

- Module role (MVP vs post-MVP placeholder when relevant)
- What the module owns (entities / responsibilities)
- SKB section reference when known
- Note of standard/optional subpackages when helpful

The root package `com.ikal.ops` also keeps a `package-info.java` describing the modular monolith root.

### What this does not mean

- Subpackages (`domain`, `api`, …) may have their own `package-info` when useful, but the **module root** file is mandatory.
- `package-info` does not replace domain implementation or ADRs.
- Post-MVP modules still get documentation even when code is only a placeholder.

### Implementation reminder

- **Ensure each module has package-info documentation.**
- Package map: [`PACKAGE_STRUCTURE.md`](PACKAGE_STRUCTURE.md).

## Architecture tests enforce SKB v3 package layout

### Mandatory statement

**Update architecture tests to enforce SKB v3 package layout.**

Architecture unit tests under `src/test/java/com/ikal/ops/architecture/` must guard the modular package map from SKB v3 §6.2–§6.5 so layout regressions fail CI before domain work lands in the wrong place.

| Field | Value |
|-------|--------|
| **Rule** | Update **architecture tests** to **enforce SKB v3 package layout** |
| **Primary test** | `SkbV3PackageLayoutArchitectureTest` |
| **Supporting tests** | `PackageRootTest`, `ModulePackageStructureTest`, `ActiveMvpModuleStandardSubpackagesTest`, `OptionalModuleSubpackagesTest`, `ModulePackageInfoDocumentationTest`, foundation/split/placement tests |
| **Source** | SKB v3 §6.2–§6.5 |
| **Status** | **ACTIVE** |

### What the architecture tests enforce

| Check | SKB reference |
|-------|----------------|
| Package root is only `com.ikal.ops` (never `com.Ikal.ops`) | §6.2 |
| Java package declarations match directory paths | §6.2 |
| All §6.3 top-level modules exist as packages | §6.3 |
| Foundation packages `common`, `config`, `security`, `audit` kept | §6.4 |
| Active MVP modules have standard subpackages | §6.4, §6.5 |
| Post-MVP placeholders keep standard subpackage shells | §6.4, §6.5 |
| Organization split: brand / legalentity / outlet / kitchen not nested under organization domain | §6.3, §18 |
| Each module has `package-info` documentation | documentation hygiene |
| Optional subpackages use only SKB names when present | §6.5 |

### Implementation reminder

- **Update architecture tests to enforce SKB v3 package layout.**
- Prefer adding assertions to `SkbV3PackageLayoutArchitectureTest` (or focused companions) over ad-hoc one-off layout checks.
- Package map: [`PACKAGE_STRUCTURE.md`](PACKAGE_STRUCTURE.md).

## Post-MVP package quarantine

### Mandatory statement

**Remove or quarantine package placeholders that are not used by MVP if they create confusion.**

Empty non-MVP packages can look like required unfinished work. SKB §6.4 allows post-MVP placeholders for planning, but coding agents must not overbuild them before MVP. Default action is **quarantine** (keep the package map shell, ban implementation, document clearly). **Remove** only when product explicitly drops a package from the map.

| Field | Value |
|-------|--------|
| **Rule** | Remove **or quarantine** non-MVP package placeholders that create confusion |
| **Default** | **Quarantine** via `package-info` + registry |
| **Registry** | [`POST_MVP_PACKAGE_QUARANTINE.md`](POST_MVP_PACKAGE_QUARANTINE.md) |
| **Source** | SKB v3 §6.3, §6.4, §36 |
| **Status** | **ACTIVE** |

### Quarantine vs active MVP

| Kind | Packages | Agent rule |
|------|----------|------------|
| **Active MVP** | common, config, security, audit, organization, legalentity, brand, outlet, kitchen, product, menu, order, payment, customer, complaint, content, recruitment, hr, notification, file, integration | Implement per MVP plan |
| **Quarantined** | loyalty, wallet, coupon, crm, delivery, marketing, social, analytics, bottleneck, inventory, purchasing, waste, accounting, vat, zatca, payroll, attendance, cashier, platformorder, devproject | Shell only until explicitly started |

### Rules inside quarantined packages

- **Allowed:** quarantine `package-info`, empty standard subpackage folders, docs references  
- **Forbidden without explicit instruction:** domain/services/APIs, module-specific production migrations/seeds, fake “complete” implementations  

### Implementation reminder

- **Remove or quarantine package placeholders that are not used by MVP if they create confusion.**
- Registry: [`POST_MVP_PACKAGE_QUARANTINE.md`](POST_MVP_PACKAGE_QUARANTINE.md).
- Test: `PostMvpPackageQuarantineTest`.

## Post-MVP placeholders: no fake implementation

### Mandatory statement

**Keep post-MVP package placeholders only if they contain no fake business implementation.**

SKB §6.4 allows post-MVP package placeholders for planning. Those placeholders may stay in the tree **only** when they are empty of business behavior—no fake entities, services, controllers, or “demo” domain code. Fake implementation confuses agents and reviewers into treating post-MVP modules as started.

| Field | Value |
|-------|--------|
| **Rule** | Keep post-MVP package placeholders **only if** they contain **no fake business implementation** |
| **Allowed content** | Quarantine `package-info.java`, empty standard subpackages, docs |
| **Disallowed content** | Any production-like Java type under the module (except package-info) |
| **Source** | SKB v3 §6.4, §36 |
| **Status** | **ACTIVE** |
| **Registry** | [`POST_MVP_PACKAGE_QUARANTINE.md`](POST_MVP_PACKAGE_QUARANTINE.md) |

### Relationship to quarantine

- **Quarantine** answers *which* non-MVP packages are shells.  
- **No fake implementation** answers *what may live inside* those shells.  
Both must hold: a quarantined package with a stub `@Service` is a violation.

### Implementation reminder

- **Keep post-MVP package placeholders only if they contain no fake business implementation.**
- If code is needed, lift quarantine and implement for real—do not leave stubs.
- Tests: `PostMvpPlaceholderNoFakeImplementationTest`, `PostMvpPackageQuarantineTest`.

## Active MVP module README files

### Mandatory statement

**Add module README files for each active MVP module.**

Every active MVP package (SKB §6.4) must have a module README under `docs/modules/<module>/README.md` describing purpose, package path, MVP status, ownership, API, data, access/audit expectations, layout, and tests.

| Field | Value |
|-------|--------|
| **Rule** | Add **module README files** for **each active MVP module** |
| **Location** | `docs/modules/<module>/README.md` |
| **Index** | [`docs/modules/README.md`](../modules/README.md) |
| **Source** | SKB v3 §6.4, §12.3 documentation structure |
| **Status** | **ACTIVE** |

### Active MVP modules requiring a README

`common`, `config`, `security`, `audit`, `organization`, `legalentity`, `brand`, `outlet`, `kitchen`, `product`, `menu`, `order`, `payment`, `customer`, `complaint`, `content`, `recruitment`, `hr`, `notification`, `file`, `integration`

### README minimum sections

- Purpose  
- Package / source tree / MVP status  
- Owns  
- API surface  
- Database  
- Access policy and audit  
- Standard layout  
- Tests / related docs  

### Implementation reminder

- **Add module README files for each active MVP module.**
- Keep READMEs updated when module behavior changes.
- Index: [`docs/modules/README.md`](../modules/README.md).
- Test: `ActiveMvpModuleReadmeTest`.

## Module ownership documentation for coding agents

### Mandatory statement

**Add module ownership documentation for coding agents.**

Coding agents and engineers need a single ownership map that states which package owns which domain concepts, what each module must not own, and where to place new types. Per-module READMEs and `package-info.java` files are not enough alone for cross-module placement decisions.

| Field | Value |
|-------|--------|
| **Rule** | Add **module ownership documentation for coding agents** |
| **Primary file** | [`MODULE_OWNERSHIP.md`](MODULE_OWNERSHIP.md) |
| **Complements** | `docs/modules/<module>/README.md` § Owns; each module `package-info.java` |
| **Source** | SKB v3 §6.2–§6.5, §13, §16–§28, §36 |
| **Status** | **ACTIVE** |

### What the ownership doc must include

- Mandatory rule statement for coding agents  
- Placement decision tree (where to put new types)  
- Active MVP ownership matrix (owns / does not own / tables)  
- Organization-family split reminder (company vs LE vs brand vs outlet vs kitchen)  
- Entity → module quick map for SKB MVP entities  
- Allowed dependency direction guidance  
- Post-MVP quarantine pointer  
- Anti-patterns  

### Implementation reminder

- **Add module ownership documentation for coding agents.**
- Keep [`MODULE_OWNERSHIP.md`](MODULE_OWNERSHIP.md) in sync when modules split or MVP scope changes.
- Test: `ModuleOwnershipDocumentationTest`.

## Controllers must not call repositories directly

### Mandatory statement

**Controllers must not call repositories directly.**

SKB v3 controller and service rules require a fixed call chain: REST controllers validate input, call **services**, and return `ApiResponse` DTOs. Repositories are **internal** to the service (and related application) layer. Controllers must never inject Spring Data repositories, import repository types, or invoke repository methods for business access.

| Field | Value |
|-------|--------|
| **Rule** | Controllers must **not** call repositories **directly** |
| **Allowed chain** | `api` (controller) → `service` → `repository` / domain |
| **Forbidden** | Controller constructor/field injection of `*Repository`; `import …repository…` in controllers; controller methods calling `repository.find…` / `save` / etc. |
| **Source** | SKB v3 §13.2, §13.3, §13.5; coding agents §36 |
| **Status** | **ACTIVE** |

### Why this rule exists

- Services own permissions, scopes, validation, transactions, audit, and business invariants (SKB §13.2).
- Repositories are internal and should expose scope-safe queries used only from services (SKB §13.5).
- Controllers must contain no business logic and must never expose entities (SKB §13.3).
- Direct controller → repository access bypasses access policy, audit, and totals/price truth rules.

### What controllers may do

- Inject and call **services** (and narrow application facades that are not repositories).
- Inject non-persistence helpers that are not data repositories (e.g. audit write API used as a service-side concern—prefer service-layer audit, but never `*Repository`).
- Validate request DTOs, map HTTP status, return `ApiResponse`.

### What controllers must not do

- Call repositories directly.
- Inject `JpaRepository`, Spring Data repository interfaces, or module `*Repository` types.
- Use `EntityManager` / raw JDBC from controllers for business reads/writes.
- Put business rules, pricing, or permission decisions only in the controller.

### Documentation homes

| Document | Role |
|----------|------|
| [`docs/api/API_STANDARDS.md`](../api/API_STANDARDS.md) | API controller rules |
| [`MODULAR_MONOLITH.md`](MODULAR_MONOLITH.md) | Module boundary call chain |
| [`PACKAGE_STRUCTURE.md`](PACKAGE_STRUCTURE.md) | `api -> service -> repository/domain` |
| This section | SKB alignment mandatory rule |

### Implementation reminder

- **Controllers must not call repositories directly.**
- Controllers call services; services call repositories.
- Test: `ControllersMustNotCallRepositoriesTest`.

## Services must enforce permissions and scope

### Mandatory statement

**Services must enforce permissions and scope.**

SKB v3 service rules require every protected use case to enforce **permission** (through `PermissionService`) and **scope** (through access policy / `RequiredScope` and related helpers). Controllers must not be the final authorization decision point. Frontend-supplied roles or scopes must never be trusted as authority.

| Field | Value |
|-------|--------|
| **Rule** | Services must **enforce permissions and scope** |
| **Permission enforcement** | `PermissionService.require(...)` / `hasPermission(...)` / `requireAny(...)` with a permission code |
| **Scope enforcement** | `RequiredScope` (and scope-safe repository methods) so access is limited to IKAL_COMPANY / LEGAL_ENTITY / BRAND / OUTLET / KITCHEN / SELF as applicable |
| **Where** | Business **services** (not controllers as the sole check) |
| **Source** | SKB v3 §9.1–§9.3, §13.2, §16.8; coding agents §36 |
| **Status** | **ACTIVE** |

### Required checks on protected operations

For each protected service operation (SKB §9.3, access policy):

1. Caller is authenticated (`CurrentUser` present where required).  
2. Caller has the required **permission code**.  
3. Caller has the required **scope**.  
4. Target object belongs to an allowed scope (object ownership).  
5. Object state allows the operation.  
6. Field-level rules apply where needed.  
7. Audit / security events for sensitive denials and actions where required.  

### What services must do

- Use constructor injection of `PermissionService` (or module policy helpers that call it).  
- Call `permissionService.require(user, permissionCode, requiredScope)` (or `requireAny` / equivalent) **before** mutating or returning protected data.  
- Pass a `RequiredScope` that matches the resource (company, legal entity, brand, outlet, kitchen, self).  
- Prefer scope-safe repository methods (`findAccessibleById`, `searchAccessible`, …) after authorization.  
- Deny by default; throw access-denied on failure; audit sensitive permission denials.  

### What services must not do

- Skip permission checks because “the controller is authenticated.”  
- Trust client-sent permission codes, role names, or scope IDs as final truth.  
- Use unscoped `findById` for protected business objects without an immediate access check (SKB §13.5).  
- Put the only authorization decision in the controller layer.  

### Documentation homes

| Document | Role |
|----------|------|
| [`docs/security/ACCESS_POLICY.md`](../security/ACCESS_POLICY.md) | Permission @ scope format and enforcement points |
| [`docs/security/SECURITY_MODEL.md`](../security/SECURITY_MODEL.md) | AuthN/AuthZ model |
| [`docs/security/NON_NEGOTIABLE_RULES.md`](../security/NON_NEGOTIABLE_RULES.md) | Non-negotiable security rules |
| [`MODULAR_MONOLITH.md`](MODULAR_MONOLITH.md) | Services enforce permissions and scopes |
| This section | SKB alignment mandatory rule |

### Implementation reminder

- **Services must enforce permissions and scope.**
- Use `PermissionService` + `RequiredScope` on every protected service method that accepts `CurrentUser`.
- Test: `ServicesMustEnforcePermissionsAndScopeTest`.

## Repositories are internal only

### Mandatory statement

**Repositories are internal only.**

SKB v3 §13.5 states repositories are internal. They are the persistence boundary for a module’s services—not a public API surface. Controllers, public DTOs, and external clients must never depend on repository types. Call chain remains `api` → `service` → `repository`.

| Field | Value |
|-------|--------|
| **Rule** | Repositories are **internal only** |
| **Consumers** | Module **services** (and tightly related application components inside the module) |
| **Not consumers** | Controllers (`api`), public REST clients, frontend apps, OpenAPI as repository contracts |
| **Package home** | `com.ikal.ops.<module>.repository` |
| **Source** | SKB v3 §13.2, §13.3, §13.5 |
| **Status** | **ACTIVE** |

### What “internal only” means

- Repository interfaces live under the module `repository` subpackage.  
- Services inject repositories; controllers inject **services** only (see controllers must not call repositories directly).  
- Repositories are not REST controllers and must not map HTTP endpoints.  
- Repositories must not be returned from controller methods or exposed as response DTOs.  
- Prefer scope-safe query methods (`findAccessibleById`, `searchAccessible`, `existsByIdAndScope`) for protected business data.  
- Soft-deleted rows must not be returned by default on accessible queries.  

### What is forbidden

- Injecting `*Repository` into controllers or other `api` types.  
- Importing module repository types from controller sources.  
- Placing repository interfaces under `api`, `dto`, or public-facing packages.  
- Publishing repository method signatures as the external API contract.  
- Cross-module repository access that bypasses the owning module’s service boundary when a service API is required.  

### Relationship to other rules

| Related rule | Relationship |
|--------------|--------------|
| Controllers must not call repositories directly | Controllers never use internal repositories |
| Services must enforce permissions and scope | Services use repositories **after** authorization |
| Module ownership | Repository for entity *X* lives in the module that owns *X* |

### Documentation homes

| Document | Role |
|----------|------|
| [`docs/security/ACCESS_POLICY.md`](../security/ACCESS_POLICY.md) | Scope-safe repository methods |
| [`docs/api/API_STANDARDS.md`](../api/API_STANDARDS.md) | Controllers never use repositories |
| [`PACKAGE_STRUCTURE.md`](PACKAGE_STRUCTURE.md) | `repository` subpackage responsibility |
| [`MODULAR_MONOLITH.md`](MODULAR_MONOLITH.md) | Module boundary rules |
| This section | SKB alignment mandatory rule |

### Implementation reminder

- **Repositories are internal only.**
- Place repositories under `…repository`; call them only from services.
- Test: `RepositoriesAreInternalOnlyTest`.

## Entities must never be exposed directly in API responses

### Mandatory statement

**Entities must never be exposed directly in API responses.**

SKB v3 controller and DTO rules require REST endpoints to return **DTOs** inside the standard `ApiResponse` envelope. JPA domain entities (`@Entity` types under `…domain`) must never appear as controller return types, response body types, or serialized API payloads. Map entities to response DTOs in services or mappers (MapStruct).

| Field | Value |
|-------|--------|
| **Rule** | Entities must **never** be exposed **directly** in API responses |
| **Allowed** | `ApiResponse<SomeResponse>`, `ApiResponse<List<SomeResponse>>`, summary/public DTOs |
| **Forbidden** | Returning `Brand`, `AppUser`, `Order`, or any `@Entity` type from controllers; serializing entities as JSON without a DTO |
| **Mapping** | Entity → response DTO via service/mapper (MapStruct) |
| **Source** | SKB v3 §13.3, §13.4, §15.1, §36 |
| **Status** | **ACTIVE** |

### Why this rule exists

- Entities carry persistence fields (`version`, soft-delete, internal FKs) and lazy associations unsafe for JSON.  
- Public/management APIs need different field sets (sensitive vs public; AR/EN display rules).  
- Controllers must not expose domain models as the external contract (SKB §13.3).  
- Coding agents must use DTOs and mappers (SKB §36).  

### What controllers and services must do

- Declare controller methods as `ApiResponse<…Response>` (or lists of response DTOs).  
- Map domain entities to DTOs before returning from services (or in mappers called by services).  
- Keep `@Entity` types in `domain` packages; keep response types in `dto` packages.  
- Use separate public vs management DTOs when sensitivity differs.  

### What is forbidden

- `public Brand getBrand(...)` or `ApiResponse<Brand>` on a controller.  
- Returning JPA entities from `@RestController` methods (including inside `ResponseEntity`).  
- Putting entity classes in OpenAPI as the response schema instead of DTOs.  
- Serializing Hibernate proxies / collections of entities as the API body.  

### Relationship to other rules

| Related rule | Relationship |
|--------------|--------------|
| Controllers must not call repositories directly | Controllers call services that return DTOs |
| Repositories are internal only | Persistence types stay off the HTTP surface |
| DTO rules | Create/Update/Response records for API I/O |

### Documentation homes

| Document | Role |
|----------|------|
| [`docs/api/API_STANDARDS.md`](../api/API_STANDARDS.md) | DTO and controller response rules |
| [`MODULAR_MONOLITH.md`](MODULAR_MONOLITH.md) | Entities never exposed through APIs |
| [`PACKAGE_STRUCTURE.md`](PACKAGE_STRUCTURE.md) | `dto` vs `domain` responsibilities |
| This section | SKB alignment mandatory rule |

### Implementation reminder

- **Entities must never be exposed directly in API responses.**
- Controllers return DTOs in `ApiResponse`; map entities in services/mappers.
- Test: `EntitiesMustNotBeExposedInApiResponsesTest`.

## Organization module focus

### Mandatory statement

**Keep `organization` focused on IkalCompany and company-level organization concepts only.**

The `com.ikal.ops.organization` package is the **company** module—not a catch-all for multi-brand hierarchy. After the SKB-aligned split, it must stay narrow: parent company identity and company-scoped organizational admin. Brand, legal entity, outlet, and kitchen domains belong in their own packages.

| Field | Value |
|-------|--------|
| **Rule** | Keep **`organization`** focused on **IkalCompany** and **company-level organization concepts only** |
| **Package** | `com.ikal.ops.organization` |
| **In scope** | `IkalCompany`, company status, company admin APIs, company-level departments and cost centers |
| **Out of scope** | `Brand`, `LegalEntity`, certificates, `Outlet`, `Kitchen`, `BrandKitchen`, brand/LE business services |
| **Source** | SKB v3 §6.3, §6.4, §18.1 |
| **Status** | **ACTIVE** focus rule |

### In scope (company-level only)

| Concept | Notes |
|---------|--------|
| **`IkalCompany`** | Parent company record (name AR/EN, code, country, timezone, currency, status) — SKB §18.1 |
| **Company status / lifecycle** | Activate, suspend, and related company-only enums |
| **Company admin API** | e.g. `GET/PATCH /api/v1/ikal/company` and related DTOs |
| **Company-level departments** | Org structure under the company (not brand-specific domain modules) |
| **Company-level cost centers** | Company accounting structure helpers exposed at org level until a dedicated accounting module owns them |

### Out of scope (must not live in `organization`)

| Concept | Correct package |
|---------|-----------------|
| **Brand** commercial identity | `brand` |
| **LegalEntity** / certificates / CR–VAT books | `legalentity` |
| **Outlet** branch locations | `outlet` |
| **Kitchen** / **BrandKitchen** | `kitchen` |
| Menu, order, HR, recruitment, etc. | Their SKB module packages |

### What “focused only” means

- Domain types under `organization.domain` must be **company-level** (`IkalCompany`, `CompanyStatus`, and future pure company-org types)—not brand/LE/outlet/kitchen entities.
- Services and controllers in `organization` must not re-implement brand or legal-entity use cases.
- Do **not** reintroduce `Brand` or `LegalEntity` into `organization` “for convenience.”
- Departments and cost centers remain allowed **only** as company-level organization concepts, not as a back door for brand or legal-entity domain logic.

### Implementation reminder

- **Keep `organization` focused on IkalCompany and company-level organization concepts only.**
- Related split rule: split responsibilities into `legalentity` / `brand` / `outlet` / `kitchen` (see section above).
- Module guide: [`docs/modules/organization.md`](../modules/organization.md).

## Document alignment status

| Document | Alignment status |
|----------|------------------|
| `Server knowledge base V3.txt` | **Authoritative** |
| `docs/architecture/SKB_V3_ALIGNMENT.md` | **Active** alignment map (this file) |
| `docs/architecture/OBSOLETE_KNOWLEDGE_BASES.md` | **Active** obsolete registry |
| `docs/architecture/REPOSITORY_RULES.md` | **Active** (R-001, R-002) |
| `docs/database/MIGRATION_POLICY.md` | **Active** — future schema changes must preserve production data |
| `docs/architecture/PACKAGE_STRUCTURE.md` | **Active** — includes foundation packages that must be kept |
| `docs/architecture/MODULE_OWNERSHIP.md` | **Active** — module ownership documentation for coding agents |
| `docs/architecture/SYSTEM_OVERVIEW.md` | **Partially obsolete** (brand/legal-entity business facts) |
| `docs/architecture/DOMAIN_MAP.md` | **Partially obsolete** (brand/legal-entity business facts) |
| Other technical `docs/` standards | Active unless they reintroduce obsolete brand or legal-entity rules |

## Coding-agent quick rules

- Follow SKB v3 as the implementation authority for backend work.
- Prefer this file + SKB v3 over older architecture business-scope text.
- **Keep `common`, `config`, `security`, and `audit`.**
- **Split current organization responsibilities into SKB-aligned modules** (`organization`, `legalentity`, `brand`, `outlet`, `kitchen`).
- **Keep `organization` focused on IkalCompany and company-level organization concepts only.**
- **Move LegalEntity implementation from `organization` to `legalentity`** (and keep it there).
- **Move Brand implementation from `organization` to `brand`** (and keep it there).
- **Implement Outlet under `outlet`.**
- **Implement Kitchen and BrandKitchen under `kitchen`.**
- **Create standard subpackages for every active MVP module: `domain`, `repository`, `service`, `api`, `dto`, `mapper`, and `event`.**
- **Add optional `policy`, `validation`, `command`, `query`, and `integration` subpackages where needed.**
- **Ensure each module has package-info documentation.**
- **Update architecture tests to enforce SKB v3 package layout.**
- **Remove or quarantine package placeholders that are not used by MVP if they create confusion.**
- **Keep post-MVP package placeholders only if they contain no fake business implementation.**
- **Add module README files for each active MVP module.**
- **Add module ownership documentation for coding agents.**
- **Controllers must not call repositories directly.**
- **Services must enforce permissions and scope.**
- **Repositories are internal only.**
- **Entities must never be exposed directly in API responses.**
- Do not reintroduce LasTapas, Papel, or Tillit as confirmed current brands.
- Do not assume every brand is a separate legal entity.
- Do not hard-code brands.
- Do not put business rules in controllers or frontend clients.
- Add Arabic and English fields for translatable data.
- Add permission, scope, and audit behavior for protected operations.
- Use DTOs, services, repositories, MapStruct mappers, constructor injection, Flyway, and `ApiResponse`.

## Related references

- SKB v3 purpose and override rules: SKB §1  
- Brand portfolio: SKB §4  
- Legal entity and brand model: SKB §1.3, §18  
- Package structure and MVP modules: SKB §6  
- Foundation packages (must keep): SKB §6.3, §6.4; this file § Foundation packages  
- Organization focus (IkalCompany / company-level only): this file § Organization module focus  
- LegalEntity placement (`legalentity` package): this file § LegalEntity module placement  
- Brand placement (`brand` package): this file § Brand module placement  
- Outlet implementation (`outlet` package): this file § Outlet module implementation  
- Kitchen implementation (`kitchen` package): this file § Kitchen module implementation  
- Active MVP standard subpackages: this file § Active MVP standard subpackages; SKB §6.5  
- Optional module subpackages (where needed): this file § Optional module subpackages; SKB §6.5  
- Module package-info documentation: this file § Module package-info documentation  
- Architecture package-layout tests: this file § Architecture tests enforce SKB v3 package layout; `SkbV3PackageLayoutArchitectureTest`  
- Post-MVP package quarantine: [`POST_MVP_PACKAGE_QUARANTINE.md`](POST_MVP_PACKAGE_QUARANTINE.md); this file § Post-MVP package quarantine  
- Post-MVP no fake implementation: this file § Post-MVP placeholders: no fake implementation  
- Active MVP module READMEs: [`docs/modules/README.md`](../modules/README.md); this file § Active MVP module README files  
- Module ownership documentation for coding agents: [`MODULE_OWNERSHIP.md`](MODULE_OWNERSHIP.md); this file § Module ownership documentation for coding agents  
- Controllers must not call repositories directly: this file § Controllers must not call repositories directly; [`API_STANDARDS.md`](../api/API_STANDARDS.md); SKB §13.2–§13.5  
- Services must enforce permissions and scope: this file § Services must enforce permissions and scope; [`ACCESS_POLICY.md`](../security/ACCESS_POLICY.md); SKB §9, §13.2, §16.8  
- Repositories are internal only: this file § Repositories are internal only; SKB §13.5  
- Entities must never be exposed directly in API responses: this file § Entities must never be exposed directly in API responses; [`API_STANDARDS.md`](../api/API_STANDARDS.md); SKB §13.3–§13.4  
- Coding agent rules: SKB §36  
- Obsolete docs registry: [`OBSOLETE_KNOWLEDGE_BASES.md`](OBSOLETE_KNOWLEDGE_BASES.md)  
- Repository hygiene: [`REPOSITORY_RULES.md`](REPOSITORY_RULES.md)  
- Migration policy (preserve production data): [`docs/database/MIGRATION_POLICY.md`](../database/MIGRATION_POLICY.md)  
- Package map: [`PACKAGE_STRUCTURE.md`](PACKAGE_STRUCTURE.md)  

---

*This file is intentionally the single architecture entry point for SKB v3 alignment. Brand and legal-entity placement, migration-policy, foundation-package keep rules, organization module-split, and organization company-focus rules are documented here and in linked policy docs; do not fork competing authority documents.*
