# Database Table Groups

This is the long-term SKB planning map and includes post-MVP families that are not
currently deployed. For the authoritative catalogue of tables present in Flyway,
relationships, and schema conventions, see [Database Schema](DATABASE_SCHEMA.md).

This scaffold follows the knowledge base table groups:

- Corporate and legal: `ikal_companies`, `legal_entities`, `brands`, `outlets`, `kitchens`
- Security: `app_users`, `user_identities`, `password_credentials`, `otp_verifications`, `refresh_tokens`, `password_reset_tokens`, `roles`, `permissions`, `role_permissions`, `user_roles`, `access_scopes`, `user_access_scopes`
- Audit: `audit_events`, `security_events`
- Orders and platforms: `orders`, `order_items`, `sales_channels`, `platform_accounts`, `platform_order_payloads`
- Kitchen: `kitchen_stations`, `kitchen_tickets`, `kitchen_ticket_items`
- Accounting and tax: `chart_of_accounts`, `journal_entries`, `customer_invoices`, `zatca_profiles`, `vat_reports`
- Inventory and purchasing: `inventory_items`, `stock_movements`, `purchase_orders`, `goods_receipts`, `supplier_bills`
- HR and payroll: `employees`, `attendance_devices`, `attendance_logs`, `payroll_runs`, `advance_payment_requests`
- CRM and loyalty: `customers`, `loyalty_accounts`, `wallet_accounts`, `coupons`, `complaints`
- Marketing and social: `social_accounts`, `campaigns`, `social_posts`, `social_insights`
- Integrations: `integration_providers`, `integration_accounts`, `integration_webhook_events`, `outbox_events`, `inbox_events`
