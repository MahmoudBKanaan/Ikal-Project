# Organization Modules (SKB-aligned split)

## Purpose

Define the ownership hierarchy for Ikal operations using **separate top-level modules** under `com.ikal.ops`, per SKB v3 §6.3 and §18.

## Organization package focus

### Mandatory statement

**Keep `organization` focused on IkalCompany and company-level organization concepts only.**

| Field | Value |
|-------|--------|
| **Package** | `com.ikal.ops.organization` |
| **In scope** | `IkalCompany`, company status, company admin APIs, company-level departments and cost centers |
| **Out of scope** | Brand, legal entity, outlet, kitchen domain types and use cases |
| **Source** | SKB v3 §6.3, §18.1 |

Company-level only means the parent **Ikal** company record and org structure that belongs to the company—not commercial brands, legal/tax entities, branches, or kitchens.

## LegalEntity placement

### Mandatory statement

**Move LegalEntity implementation from `organization` to `legalentity`.**

| Layer | Package |
|-------|---------|
| Domain, DTO, mapper, repository, service | `com.ikal.ops.legalentity.*` |
| Must not host LE implementation | `com.ikal.ops.organization.*` |

Legal entity is a legal/tax identity module, separate from company (`organization`) and brand (`brand`).

## Brand placement

### Mandatory statement

**Move Brand implementation from `organization` to `brand`.**

| Layer | Package |
|-------|---------|
| Domain, DTO, mapper, repository, service | `com.ikal.ops.brand.*` |
| Must not host brand implementation | `com.ikal.ops.organization.*` |

Brand is commercial identity (data only; never hard-coded), separate from company (`organization`) and legal entity (`legalentity`).

## Outlet implementation

### Mandatory statement

**Implement Outlet under `outlet`.**

| Layer | Package |
|-------|---------|
| Domain, DTO, mapper, repository, service | `com.ikal.ops.outlet.*` |
| Must not host outlet implementation | `com.ikal.ops.organization.*` |

Outlet is a physical branch / operating location (SKB §18.4). `legalEntityId` is optional at the domain level; `brandId` is required.

## Kitchen implementation

### Mandatory statement

**Implement Kitchen and BrandKitchen under `kitchen`.**

| Layer | Package |
|-------|---------|
| Domain, DTO, mapper, repository, service | `com.ikal.ops.kitchen.*` |
| Must not host kitchen implementation | `com.ikal.ops.organization.*` |

Kitchen is a production unit at an outlet (SKB §18.5). BrandKitchen routes brands to kitchens, including shared kitchens (SKB §18.6).

## Mandatory split

**Split current organization responsibilities into SKB-aligned modules.**

Former monolithic placement of brand and legal-entity code under `organization` is **obsolete**. Responsibilities are separated as follows:

| Module package | Owns | Does not own |
|----------------|------|--------------|
| **`organization`** | **IkalCompany and company-level organization concepts only** (departments/cost centers, company admin APIs) | Brand domain, legal entity domain, outlet domain, kitchen domain |
| **`legalentity`** | `LegalEntity`, certificates, legal/tax identity | Brand commercial identity as a synonym for LE |
| **`brand`** | `Brand`, brand type/status/positioning, brand services | Legal entity as required identity for every brand |
| **`outlet`** | `Outlet` (branch / operating location) | Company-wide org admin |
| **`kitchen`** | `Kitchen`, `BrandKitchen` | Company-wide org admin |

## Modules

- `organization`
- `legalentity`
- `brand`
- `outlet`
- `kitchen`

## Main entities (by module)

| Entity | Module |
|--------|--------|
| IkalCompany | `organization` |
| Department / CostCenter (company-level ops) | `organization` |
| LegalEntity, LegalEntityCertificate | `legalentity` |
| Brand | `brand` |
| Outlet | `outlet` |
| Kitchen, BrandKitchen | `kitchen` |

## Access policy

Organization records require company, legal entity, brand, outlet, or kitchen scope depending on the resource (SKB §9.3).

## Notes

- These modules must be completed before product/menu/order modules because they establish the scope model used by protected operations.
- Keep foundation packages `common`, `config`, `security`, and `audit` (see [`SKB_V3_ALIGNMENT.md`](../architecture/SKB_V3_ALIGNMENT.md)).
- Brand hard-coding is forbidden; legal entity is optional unless legal/tax workflows require it.
