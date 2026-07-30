# Post-MVP Module Boundaries

This document defines what IKAL's deferred modules may eventually own and, more
importantly, what active MVP modules must not implement prematurely. It implements SKB
v3 sections 6.4, 30, and 36.

Post-MVP names are architectural reservations, not delivered features. Their package
placeholders and planning documentation do not authorize entities, services, APIs,
migrations, seeds, permissions, jobs, or integrations.

## Governing rule

Build active MVP modules first. A post-MVP module begins only through an explicit
product/legal/operational scope decision. Until then:

- keep its package quarantined under
  [Post-MVP Package Quarantine](POST_MVP_PACKAGE_QUARANTINE.md);
- allow only `package-info.java`, empty structural packages, and planning documents;
- do not create fake/stub beans or APIs that appear usable;
- do not hide deferred behavior inside an active module;
- do not add production schema, seeds, permissions, scheduled jobs, or provider
  credentials for it;
- preserve extension points only where a current MVP requirement genuinely needs them.

Future-ready means stable IDs, explicit module ownership, events/ports, immutable
history, and optional relationships. It does not mean speculative implementation.

## Current classifications

### Active MVP modules

`common`, `config`, `security`, `audit`, `organization`, `legalentity`, `brand`,
`outlet`, `kitchen`, `product`, `menu`, `customer`, `order`, `payment`, `complaint`,
`content`, `recruitment`, basic `hr`, basic `notification`, `file`, and `integration`.

External order ingestion (`platformorder`) has been explicitly activated as part of
the integration foundation. It is not authority to activate advanced delivery,
marketplace settlement, accounting, or analytics.

### Deferred SKB modules

| Module | Future ownership boundary | Explicitly outside current MVP |
| --- | --- | --- |
| `loyalty` | Loyalty account, ledger entry, backend-calculated earning/redemption rules | Point balance, earning/redemption campaigns, tiers, expiry |
| `wallet` | Wallet account and append-only wallet transactions | Stored-value balance, credits/debits, wallet refunds, cash-equivalent behavior |
| `coupon` | Coupon/promotion definition, redemption, limits, eligibility, abuse prevention | Advanced coupon engine and client-controlled discounting |
| `crm` | Advanced lead/customer engagement workflows and segmentation | Customer identity/profile/order self-service already owned by `customer`; contact intake owned by `content` |
| `delivery` | Advanced dispatch, courier/driver assignment, tracking, proof of delivery | Order type/address/delivery fee/status and basic platform delivery remain in `order` |
| `marketing` | Campaign orchestration, audiences, consent-aware delivery, performance attribution | Basic public content and transactional notification triggers |
| `social` | Social account/provider connections, publishing, inbound social events | Generic integration credential references and inbox/outbox foundation |
| `analytics` | Advanced analytical models, aggregates, warehouse/reporting pipelines | Operational scoped searches/boards and minimum health/business metrics |
| `bottleneck` | Specialized throughput/bottleneck analytical models | Basic kitchen/order status timestamps and operational monitoring |
| `inventory` | Ingredients/items, stores, stock ledger, counts, recipe consumption | Menu availability and order item snapshots do not imply stock accounting |
| `purchasing` | Suppliers, purchase orders, receipts, procurement lifecycle | Legal entity/outlet metadata and file attachments alone |
| `waste` | Waste events, reasons, quantity/cost attribution, approvals | Kitchen/order cancellation reasons or operational notes |
| `accounting` | Chart of accounts, journals/lines, periods, posting/approval | Payment/order records are operational truth, not a general ledger |
| `vat` | VAT registrations, tax rules/reporting, controlled tax configuration | Existing order tax amount/currency fields and legal-entity metadata |
| `zatca` | ZATCA profile, invoice/submission state, compliant signing/integration | Generic receipts, certificates, provider refs, or invoice-looking DTOs |
| `payroll` | Salary profiles, payroll runs/items, approval and payment/audit workflow | Employee records, documents, and basic HR requests |

### Other non-active placeholders

`attendance`, `cashier`, and `devproject` are not active SKB MVP modules. They remain
non-active structural helpers only while registered in the quarantine document. They
must not receive business behavior without an explicit scope and ownership decision.

## Boundaries with active MVP modules

### Customer versus CRM, loyalty, and wallet

The `customer` module owns identity-linked customer profile, addresses, consent,
ratings/comments, blacklist state, and self-access. It may expose events such as order
completion or profile/consent change for future consumers.

It must not store loyalty balance, wallet balance, campaign segments, or redemption
truth. A response may omit those features entirely until enabled; do not add zero-value
fake fields that imply an account exists.

### Order versus coupons, delivery, inventory, and accounting

The `order` module owns order type/status, server pricing totals (including explicit
discount, delivery fee, and tax totals), immutable item/modifier snapshots, lifecycle,
and status history. These fields do not activate their possible future source modules.

- `discountTotal` does not authorize a coupon engine. MVP discounts must come only from
  an explicitly implemented server rule.
- `deliveryFee`, delivery address, `PLATFORM_DELIVERY`, or `OUT_FOR_DELIVERY` do not
  authorize courier dispatch/driver tracking.
- availability validation does not authorize stock ledgers or recipe consumption.
- order/payment history does not create accounting journals.

Future modules integrate through explicit commands/events and store their own records;
they do not rewrite immutable order snapshots or client-supply totals.

### Payment versus wallet, accounting, VAT, and ZATCA

The `payment` module owns provider abstraction, intent/verification, trusted webhook
state, capture/failure, refund requests/approval, and payment audit. It never becomes a
wallet or ledger merely because it records money.

Accounting posting, VAT reporting, compliant fiscal invoice generation, and ZATCA
submission remain deferred. Future consumers may use verified payment/order events but
must not change provider payment truth. No card number, CVV, plaintext provider secret,
or ZATCA private key may be stored.

### HR versus payroll and attendance

Basic `hr` owns employees, employee-document metadata, HR requests, strict sensitive
access, masking, and audit. It does not calculate salary, deductions, benefits,
attendance-derived pay, payroll runs, payslips, or bank files.

Future payroll requires separate data-entry and approval permissions, strict legal
entity scope, audit of every change, append-only financial history where appropriate,
and validated Saudi legal/operational rules. Attendance must be scoped separately
before biometric/device or timekeeping behavior is introduced.

### Menu/kitchen versus inventory, purchasing, and waste

`menu` owns sellable presentation, prices, modifiers/specifications, and availability.
`kitchen` owns basic routing/status required by the MVP operations board. They do not
own supplier purchasing, stock on hand, recipe depletion, counts, cost layers, or waste
valuation.

Keep future ingredient/product references optional and explicit. Do not decrement
invented stock or create fake movement rows when an order is placed.

### Content/notification versus marketing, social, and CRM

`content` owns public pages, legal documents, banners/FAQs, publication state, and
public contact intake. `notification` owns templates, localized rendering, in-app
notifications, and integration-ready channel placeholders for useful domain events.

They do not authorize campaign audiences, marketing automation, social publishing,
lead scoring, or provider delivery implementation. A channel enum value is an extension
point, not proof that SMS, WhatsApp, email, or push delivery is active.

### Integration/platform order versus advanced providers

`integration` owns provider/account metadata with secret references, restricted raw
payload storage, inbox deduplication, and outbox reliability. `platformorder` owns the
explicitly started external-order ingestion/processing foundation.

These foundations do not activate marketplace commercial settlement, courier dispatch,
social publishing, accounting exports, inventory synchronization, or analytics. Each
new provider capability needs explicit product scope, credentials/security review,
idempotency, signature verification, permission/scope, audit, and operations plan.

### Operational reporting versus analytics

Active modules may provide scoped searches, paginated management lists, an MVP orders
board, health metrics, audit search, and reports necessary to operate current workflows.
They must not create speculative warehouse schemas, ETL pipelines, cross-domain metric
stores, customer profiling, or advanced forecasting under the label “reporting.”

## Deferred-module rules from SKB

When explicitly activated, the following minimum invariants already apply:

### Loyalty

- The backend calculates points; clients never control the balance.
- Earning and redemption are ledgered/audited and idempotent.
- Order eligibility and reversal behavior must be defined before launch.

### Wallet

- The backend owns balance truth.
- Transactions are append-only.
- Refund/credit requires permission and audit.
- Monetary precision, concurrency, idempotency, and reconciliation are mandatory.

### Coupons

- Coupon applicability is brand-aware.
- Usage limits and dates are server-enforced.
- Abuse and duplicate redemption are prevented.
- The pricing engine, never the client, determines the discount.

### Inventory, purchasing, and waste

- Stock movements are append-only.
- Supplier, purchase order, receipt, stock item/movement/count, and waste ownership must
  be explicit.
- Recipe consumption is optional later behavior, not assumed from menu structure.

### Accounting, VAT, and ZATCA

- Do not generate production ZATCA behavior without validated legal/tax requirements.
- Payment receipts and invoices follow approved Saudi requirements when enabled.
- ZATCA/private signing keys are never plaintext database fields.
- Legal entity scope and separation of preparation/posting/approval must be designed.

### Payroll

- Salary data has strict field-level permission and legal-entity/brand scope.
- Payroll approval is separated from HR data entry.
- Every salary/payroll change is audited.
- Do not infer payroll rules from employee or attendance fields.

## Activation gate

Quarantine is lifted only when all applicable decisions are recorded:

1. **Explicit authority:** product instruction, and legal/operational validation for
   regulated or financial modules.
2. **Owned scope:** goals, non-goals, entities, workflows, lifecycle, Arabic/English
   fields, public/customer/management APIs, and MVP slice.
3. **Module boundary:** dependencies/ports/events, source of truth, data ownership, and
   prohibition on direct mutation of other modules.
4. **Security:** permissions, scopes, ownership, sensitive fields, secrets, files,
   abuse controls, audit/security events, retention, and incident handling.
5. **Financial correctness:** server calculations, precision/currency, append-only
   ledgers, concurrency, idempotency, approval separation, and reconciliation.
6. **Persistence:** forward Flyway plan, production-data preservation, keys/indexes,
   seed policy, migration/rollback compatibility, and backup implications.
7. **Integration:** trusted provider verification, webhook signatures, inbox/outbox,
   retries, duplicate handling, raw payload restrictions, and credential references.
8. **Testing/operations:** domain/service/repository/controller/access/audit/Arabic/
   migration/security tests plus monitoring, staging, deployment, and recovery plan.
9. **Registry update:** move the package out of quarantine and update `package-info`,
   module ownership, architecture tests, documentation, and roadmap status.

An instruction to add one narrow post-MVP capability activates only that approved
slice, not the full module or adjacent deferred modules.

## Allowed preparation before activation

Allowed:

- documenting domain questions, boundaries, threats, and regulatory dependencies;
- retaining a clearly quarantined `package-info.java` and empty standard packages;
- publishing stable active-module domain events required by current consumers;
- using generic current abstractions such as money, file IDs, secret references,
  inbox/outbox, and permission/scope infrastructure;
- preserving optional UUID references only when an active requirement needs them.

Not allowed:

- placeholder entities, repositories, services, controllers, DTOs, mappers, or beans;
- “not implemented” endpoints or feature flags around fake production code;
- speculative migrations/tables/enums/permissions/seeds;
- fields in active DTOs that promise nonexistent balances, payroll, delivery tracking,
  tax invoices, or analytics;
- cross-module dependencies on quarantined types;
- fake integrations, credentials, jobs, or audit events;
- moving deferred behavior into `common`, `order`, `customer`, `payment`, `hr`, or
  another active module to avoid the quarantine.

## Boundary review checklist

- [ ] The requested capability is explicitly active MVP or explicitly authorized later
      work.
- [ ] Its owner is defined and no active module absorbs deferred truth.
- [ ] Existing MVP fields/events are not misread as authorization for a full module.
- [ ] No quarantined production type, schema, seed, endpoint, permission, or job is
      introduced prematurely.
- [ ] Future extension uses IDs, ports, or events without cross-module mutation/cycles.
- [ ] Legal entity remains optional except where validated financial/legal behavior
      requires it.
- [ ] Server truth, sensitive data, secrets, audit, idempotency, and Arabic/English
      requirements are identified.
- [ ] Activation updates quarantine, ownership, package documentation, architecture
      tests, module docs, migrations, tests, and operations together.

## Related documentation

- [Post-MVP Package Quarantine](POST_MVP_PACKAGE_QUARANTINE.md)
- [Coding Agent Module Guide](CODING_AGENT_MODULE_GUIDE.md)
- [Module Ownership](MODULE_OWNERSHIP.md)
- [SKB v3 Alignment](SKB_V3_ALIGNMENT.md)
- [Package Structure](PACKAGE_STRUCTURE.md)
- [Domain Map](DOMAIN_MAP.md)
- [Migration Policy](../database/MIGRATION_POLICY.md)
- [Security Model](../security/SECURITY_MODEL.md)

