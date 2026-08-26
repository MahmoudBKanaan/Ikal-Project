# Management document domain cutover

`management_documents` is an immutable historical import source. It is not an
active-module repository. Migration V204 performs the first lossless cutover.

## Mapping and ownership

| Historical family | Active source |
|---|---|
| PROMOTION / COUPON / COUPON_REDEMPTION | `promotions`, `coupons`, `coupon_redemptions` |
| LOYALTY_RULE / LOYALTY_TIER / LOYALTY_ADJUSTMENT | `loyalty_rules`, `loyalty_tiers`, `loyalty_transactions` |
| WALLET_ACCOUNT / WALLET_ADJUSTMENT | `wallet_accounts`, `wallet_transactions` |
| ATTENDANCE_SHIFT / ATTENDANCE_RECORD / ATTENDANCE_CORRECTION | `attendance_shifts`, `attendance_records`, `attendance_corrections` |
| APPLICATION_NOTE | `recruitment_application_notes` |
| DELIVERY_ZONE | `delivery_zones` |
| INVENTORY_ITEM / INVENTORY_LOCATION | `inventory_items`, `storage_locations` |
| PURCHASE_SUPPLIER | `purchasing_suppliers` |
| ACCOUNT / ACCOUNTING_PERIOD | `chart_of_accounts`, `accounting_periods` |
| SALARY_PROFILE | `salary_profiles` |

Other active KB modules already use their dedicated tables and must never add a
new family to `ManagementDocumentService`.

## Deployment plan

1. Apply V204 during a write-maintenance window. It creates missing family
   tables, copies all columns and identifiers, and backfills normalized domains.
2. Require every live historical row to appear in
   `management_document_domain_links`. The migration aborts if any active seeded
   scenario is unresolved.
3. Deploy the repository cutover in the same release. The compatibility API
   selects, inserts, and updates only the allow-listed dedicated table.
4. Monitor `management_document_migration_status`; `unresolved_rows` must remain
   zero for active families.
5. Keep the historical table and crosswalk for audit retention. Migrated rows
   are protected against update/delete, and target IDs remain equal to source IDs
   whenever target constraints permit.

## Verification and rollback

- Compare source/target counts, tenant, code, status, monetary values, timestamps,
  and the stored source checksum before enabling traffic.
- Resolve audit references through `(resource_type, resource_id)` first and
  `management_document_domain_links` for any target whose ID could not be reused.
- Rollback is application-only: route reads to the immutable historical rows.
  Never reverse-copy newer domain writes into `management_documents`; repair or
  roll forward the dedicated aggregate instead.
- A later normalization migration may split the lossless family tables into
  stricter aggregate/line tables, using the migration ledger as its sole source.
