# Generic completeness risk register

- **Status:** Temporary (not final)
- **Approval:** [ADR-051](../../../IkalMgmtSPA/docs/decisions/ADR-051-generic-completeness-temporary.md)
- **Machine-readable list:** [contracts/reports/generic-completeness.json](../../../contracts/reports/generic-completeness.json)

Every HTTP operation on `IfmCompletenessController` or generic/JDBC/stub methods on
`IfmSupportController`, and every `management_documents` family, is a **local-dev
shim**. None is the owning KB aggregate. None may be treated as domain-complete.

Regenerate the JSON from controllers:

```powershell
node .\scripts\contracts\extract-generic-completeness.mjs
```

CI fails if any extracted path is unmapped to a module/aggregate.

## Dispositions

| Disposition | Meaning |
| --- | --- |
| `migrate-to-domain` | Build the KB aggregate in `com.ikal.ops.<module>` and delete the shim in the same change |
| `relocate-controller` | Domain service already exists; move the mapping off `IfmSupportController` |

All rows carry `temporaryStatus: temporary-local-dev`, `approvedBy: ADR-051`, `final: false`.

## Owning aggregates

| Module | Operations | Disposition | KB aggregate(s) | IFM |
| --- | ---: | --- | --- | --- |
| promotion | 13 | migrate-to-domain | Promotion, Coupon, CouponRedemption | IFM-12 |
| loyalty | 10 | migrate-to-domain | LoyaltyRule, LoyaltyTier, LoyaltyTransaction | IFM-13 |
| wallet | 2 | migrate-to-domain | WalletAccount, WalletTransaction | IFM-13 |
| delivery | 9 | migrate-to-domain | DeliveryZone, Courier, Delivery | IFM-19 |
| inventory | 15 | migrate-to-domain | InventoryItem, StorageLocation, StockMovement, StockCount | IFM-23 |
| purchasing | 12 | migrate-to-domain | Supplier, PurchaseOrder, GoodsReceipt | IFM-41 |
| waste | 6 | migrate-to-domain | WasteEvent | IFM-42 |
| accounting | 14 | migrated | ChartOfAccount, AccountingPeriod, JournalEntry/Line, CustomerInvoice, ledger projection | IFM-44 |
| payroll | 12 | migrate-to-domain | SalaryProfile, PayrollRun, AdvancePaymentRequest | IFM-33 |
| attendance | 10 | migrate-to-domain | Shift, AttendanceRecord, AttendanceCorrection | IFM-43 |
| hr | 14 | migrate-to-domain | OnboardingCase, TerminationCase, HRRequest | IFM-34–36 |
| notification | 0 | migrated | NotificationTemplate, Notification, NotificationDelivery, local inbox | IFM-46 |
| product | 0 | migrated | Product, ProductCategory, ProductVariant, Allergen, Recipe — domain API on KB §61.16 | IFM-09 |
| recruitment | 6 | migrate-to-domain | JobQuestion, ApplicationNote, Interview | IFM-27/29 |
| analytics | 3 | migrate-to-domain | ReportDefinition, ReportExport | IFM-39 |
| integration | 1 | migrate-to-domain | Identity provider health adapter; IFM-47 operations migrated | IFM-03 |
| platformorder | 0 | migrated | PlatformOrderPayload, external-event cursor, authoritative Order | IFM-48 |
| security | 1 | migrate-to-domain | Auth policy projection | IFM-03 |
| organization | 2 | relocate-controller | IkalCompany (`CompanyReadService` / `CompanyUpdateService`) | IFM-40 |
| customer | 5 relocate + 2 migrate | relocate / migrate | BlacklistCase (relocate); CustomerConsent, PrivacyRequest (migrate JDBC/empty stub) | IFM-16/15 |
| order | 1 | migrate-to-domain | Order (customer child list via JDBC) | IFM-15 |
| complaint | 1 | migrate-to-domain | Complaint (customer child list via JDBC) | IFM-15 |
| rating | 1 | migrate-to-domain | CustomerRating (customer child list via JDBC) | IFM-15 |

Exact method/path rows live only in the JSON so this document cannot drift into a
static comparison. Product §61.16 is no longer a completeness family.

## Migration steps (every `migrate-to-domain` family)

1. Implement or un-quarantine the owning module (entity, Flyway, repository, service, policy, DTOs).
2. Keep the KB method/path.
3. Stop writing that `management_documents` family.
4. Enforce permission, exact scope, audit, idempotency, localization (KB §§19–21, 63).
5. Remove the mapping from the generic controller in the same change.
6. Replace IFM `OpsModule` with a dedicated adapter (ADR-050).
7. Prove the family is unused and the aggregate enforces invariants.

## Relocate (already domain)

- `GET/PATCH /api/v1/organization/company` → `organization.api`
- Blacklist case list/create/get/restore → `customer.api` (activate must become a real transition; PATCH is still missing)

## Forbidden

- Calling a completeness URL “implemented” in OpenAPI or IFM status without this register.
- Adding a new `management_documents` family without a row here.
- Dual-writing domain tables and `management_documents` as if they were the same truth.
