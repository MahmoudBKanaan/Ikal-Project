# Domain Map

## Ownership Hierarchy

```text
Edrak Company
  Legal Entity
    Brand
      Outlet
      Kitchen
```

Each protected business record belongs to the correct ownership scope. Legal, financial, payroll, VAT, ZATCA, supplier, customer, and reporting data must preserve legal-entity ownership.

## Brand Structure

Brands:

- SH'Hala
- SHabab
- CheesyPal
- LasTapas
- Papel
- Tillit

Physical branch brands:

- SH'Hala
- SHabab
- CheesyPal

Cloud brands:

- LasTapas
- Papel
- Tillit

The cloud brands share one physical kitchen while keeping separate legal entity, brand, accounting, VAT, payroll, and reporting ownership.

## Core Domains

| Domain | Purpose | Depends On |
| --- | --- | --- |
| Common | Shared API, entity, exception, context, validation, localization foundations | None |
| Security | Users, roles, permissions, scopes, current user, authorization | Common, audit |
| Audit | Sensitive action and event logging | Common, security |
| Organization | Edrak company, departments, cost centers | Common, security, audit |
| Legal entity | Legal records, certificates, VAT registration, ZATCA ownership | Organization |
| Brand | Brand identity and operational ownership | Legal entity |
| Outlet | Physical branch operations | Brand |
| Kitchen | Kitchen operations and cloud kitchen routing | Brand |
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
