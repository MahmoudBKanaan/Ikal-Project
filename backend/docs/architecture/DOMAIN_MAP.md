# Domain Map

> **OBSOLETE (business facts) — do not implement from this document’s brand/legal-entity statements.**
>
> **Status:** Partially obsolete relative to **Server Knowledge Base (SKB) v3**.  
> **Authority:** [`Server knowledge base V3.txt`](../../Server%20knowledge%20base%20V3.txt) is the active backend authority.  
> **Registry:** See [`OBSOLETE_KNOWLEDGE_BASES.md`](OBSOLETE_KNOWLEDGE_BASES.md).
>
> Conflicts with SKB v3 voided below:
>
> - **LasTapas**, **Papel**, **Tillit** listed as current brands  
> - Hierarchy implying **Legal Entity → Brand** as a fixed 1:1 (or required) ownership chain  
> - Cloud brands sharing a kitchen while each remains a separate legal entity by default
>
> **SKB v3 corrections:** current brands are SH’Hala, SHabab, CheesyPal, Luqma only; legal entity is not equal to brand; brand may optionally link to a legal entity; a legal entity may own multiple brands.

## Ownership Hierarchy

> **Partially obsolete diagram** — SKB v3 does **not** require every brand to sit under a legal entity. Prefer:
>
> ```text
> Ikal Company
>   ├── Legal Entity (optional for many modules; required for accounting/VAT/ZATCA/payroll/official docs)
>   │     └── Brand(s)  (0..n brands per legal entity)
>   └── Brand (may exist without legalEntityId)
>         ├── Outlet (legalEntityId optional where SKB allows)
>         └── Kitchen
> ```

```text
Ikal Company
  Legal Entity
    Brand
      Outlet
      Kitchen
```

Each protected business record belongs to the correct ownership scope. Legal, financial, payroll, VAT, ZATCA, supplier, customer, and reporting data must preserve legal-entity ownership **when a legal entity is in scope** (SKB v3: legal entity data is optional unless those workflows require it).

## Brand Structure

> **OBSOLETE SECTION** — superseded by SKB v3 §1.2 and §4.

Brands (obsolete list — do not seed LasTapas/Papel/Tillit as current):

- SH'Hala *(current under SKB v3)*  
- SHabab *(current under SKB v3)*  
- CheesyPal *(current under SKB v3)*  
- ~~LasTapas~~  
- ~~Papel~~  
- ~~Tillit~~  
- **Luqma** *(current under SKB v3; missing from the obsolete list above)*

Physical branch brands:

- SH'Hala
- SHabab
- CheesyPal

Cloud brands:

- ~~LasTapas~~  
- ~~Papel~~  
- ~~Tillit~~  

~~The cloud brands share one physical kitchen while keeping separate legal entity, brand, accounting, VAT, payroll, and reporting ownership.~~

## Core Domains

| Domain | Purpose | Depends On |
| --- | --- | --- |
| Common | Shared API, entity, exception, context, validation, localization foundations | None |
| Security | Users, roles, permissions, scopes, current user, authorization | Common, audit |
| Audit | Sensitive action and event logging | Common, security |
| Organization | Ikal company, departments, cost centers (**not** brand/LE/outlet/kitchen domain) | Common, security, audit |
| Legal entity | Legal records, certificates, VAT registration, ZATCA ownership (own package `legalentity`) | Organization |
| Brand | Brand identity and operational ownership (own package `brand`; LE link optional per SKB v3) | Organization (company scope); legal entity optional |
| Outlet | Physical branch operations (own package `outlet`) | Brand |
| Kitchen | Kitchen operations and cloud kitchen routing (own package `kitchen`) | Brand |
| Product/menu | Products, menu, recipe, modifiers, allergens | Brand, inventory |
| Orders/kitchen | Orders, platform payloads, tickets, station flow | Brand, outlet, kitchen, product/menu |
| Inventory/purchasing/waste | Stock ledger, purchasing, receiving, waste approval | Brand, outlet, kitchen, accounting |
| Accounting/VAT/ZATCA | Books, journals, invoices, VAT reports, e-invoicing | Legal entity, orders, purchasing, payroll |
| HR/attendance/payroll | Employees, biometric attendance, payroll, advances, EOS | Legal entity, brand, accounting |
| CRM/loyalty/wallet/coupons | Customers, consents, points, wallet, promotions | Brand, orders, accounting |
| Complaints | Customer issues, compensation, resolution | CRM, orders, wallet/accounting |
| Marketing/social | Campaigns, accounts, posts, insights | Brand, CRM, complaints |
| Analytics/bottlenecks | KPIs, summaries, bottleneck detection | All operational domains |
| Integration/file/notification | External providers, reliable messages, files, notifications | Common, security, audit |

## Event Producers

Accounting event producers:

- Orders
- Refunds
- Supplier bills
- Payroll
- Waste
- Inventory adjustments
- Wallet
- Coupons and discounts

Inventory movement producers:

- Goods receipts
- Order completion
- Waste approval
- Stock adjustment
- Inventory transfer
- Production batch
- Refund reversal where applicable

Audit event producers:

- Security changes
- Scope changes
- Sensitive reads
- Exports
- Approval workflows
- Token changes
- Biometric device registration
