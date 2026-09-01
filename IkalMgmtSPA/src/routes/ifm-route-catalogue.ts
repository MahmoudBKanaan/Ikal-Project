/**
 * v3.1 IFM screen catalogue (KB §37) plus intentional support routes.
 * Operational `routeDefinitions` may only contain these paths.
 */

export type CatalogueClass = "canonical" | "support";

export interface CataloguedRoute {
  readonly class: CatalogueClass;
  readonly id: string;
  readonly path: string;
  readonly screenId: string | null;
  readonly purpose: string;
}

/** Implemented IFM paths for IFM-01–IFM-48. kbPath is the §37 wording when it differs. */
export const canonicalScreenRoutes: readonly CataloguedRoute[] = Object.freeze([
  c("login", "/auth/login", "IFM-01", "Login"),
  c("password-reset", "/auth/password-reset", "IFM-02", "Password reset"),
  c(
    "auth-policy",
    "/settings/security/authentication",
    "IFM-03",
    "Authentication policy",
  ),
  c("dashboard", "/dashboard", "IFM-04", "Dashboard"),
  c("brand-selector", "/scope/brands", "IFM-05", "Brand selector"),
  c(
    "legal-entity-selector",
    "/scope/legal-entities",
    "IFM-06",
    "Legal entity selector",
  ),
  c("branch-selector", "/scope/outlets", "IFM-07", "Branch selector"),
  c("menu-list", "/menus", "IFM-08", "Menu list"),
  c("item-editor", "/menu/items/:itemId/edit", "IFM-09", "Item editor"),
  c("item-editor-create", "/menu/items/new", "IFM-09", "Create menu item"),
  c("price-editor", "/menu/items/:itemId/prices", "IFM-10", "Price editor"),
  c("modifier-editor", "/menu/modifiers", "IFM-11", "Modifier editor"),
  c("offers-editor", "/marketing/offers", "IFM-12", "Offers"),
  c("loyalty-settings", "/marketing/loyalty", "IFM-13", "Loyalty"),
  c("customer-list", "/customers", "IFM-14", "Customer list"),
  c("customer-detail", "/customers/:customerId", "IFM-15", "Customer detail"),
  c("blacklist", "/customers/blacklist", "IFM-16", "Blacklist cases"),
  c(
    "blacklist-create",
    "/customers/blacklist/new",
    "IFM-16",
    "Blacklist case editor",
  ),
  c(
    "blacklist-detail",
    "/customers/blacklist/:caseId",
    "IFM-16",
    "Blacklist case detail",
  ),
  c(
    "blacklist-editor",
    "/customers/blacklist/:caseId/edit",
    "IFM-16",
    "Blacklist case editor",
  ),
  c("orders-board", "/orders", "IFM-17", "Orders board"),
  c("order-detail", "/orders/:orderId", "IFM-18", "Order detail"),
  c("delivery-board", "/delivery", "IFM-19", "Delivery board"),
  c("delivery-zones", "/delivery/zones", "IFM-19", "Delivery zones"),
  c("carrier-management", "/delivery/carriers", "IFM-19", "Carrier management"),
  c("delivery-detail", "/delivery/:deliveryId", "IFM-19", "Delivery detail"),
  c("complaints", "/complaints", "IFM-20", "Complaints"),
  c(
    "complaint-detail",
    "/complaints/:complaintId",
    "IFM-20",
    "Complaint detail",
  ),
  c("ikal-content", "/content/ikal", "IFM-21", "Ikal content"),
  c(
    "content-page-create",
    "/content/ikal/pages/new",
    "IFM-21",
    "Content page editor",
  ),
  c(
    "content-page-detail",
    "/content/ikal/pages/:pageId",
    "IFM-21",
    "Content page detail",
  ),
  c(
    "content-page-editor",
    "/content/ikal/pages/:pageId/edit",
    "IFM-21",
    "Content page editor",
  ),
  c("content-banners", "/content/ikal/banners", "IFM-21", "Banner editor"),
  c("content-faqs", "/content/ikal/faqs", "IFM-21", "FAQ editor"),
  c("content-legal", "/content/ikal/legal", "IFM-21", "Legal document editor"),
  c(
    "content-contact-messages",
    "/content/ikal/contact-messages",
    "IFM-21",
    "Contact message queue",
  ),
  c(
    "content-contact-message-detail",
    "/content/ikal/contact-messages/:messageId",
    "IFM-21",
    "Contact message detail",
  ),
  c("luqma-content", "/content/luqma", "IFM-21", "Luqma content"),
  c("brands-management", "/brands", "IFM-22", "Brands and locations"),
  c("storage-locations", "/inventory", "IFM-23", "Inventory"),
  c("users", "/security/users", "IFM-24", "Users"),
  c("roles", "/security/roles", "IFM-25", "Roles"),
  c("roles-create", "/security/roles/new", "IFM-25", "Create role"),
  c("roles-detail", "/security/roles/:roleId", "IFM-25", "Role detail"),
  c("roles-editor", "/security/roles/:roleId/edit", "IFM-25", "Role editor"),
  c("scopes", "/security/scopes", "IFM-26", "Permission scopes"),
  c(
    "hiring-post-editor",
    "/recruitment/jobs/:jobId/edit",
    "IFM-27",
    "Job post editor",
  ),
  c("job-create", "/recruitment/jobs/new", "IFM-27", "Create job post"),
  c(
    "applications-list",
    "/recruitment/applications",
    "IFM-28",
    "Applications list",
  ),
  c(
    "application-detail",
    "/recruitment/applications/:applicationId",
    "IFM-29",
    "Application detail",
  ),
  c("employee-list", "/hr/employees", "IFM-30", "Employee list"),
  c(
    "employee-detail",
    "/hr/employees/:employeeId",
    "IFM-31",
    "Employee detail",
  ),
  c(
    "employee-form",
    "/hr/employees/:employeeId/edit",
    "IFM-32",
    "Employee form",
  ),
  c("payroll-hub", "/payroll", "IFM-33", "Payroll runs"),
  c(
    "payroll-run-detail",
    "/payroll/runs/:runId",
    "IFM-33",
    "Payroll run detail",
  ),
  c("payroll-advances", "/payroll/advances", "IFM-33", "Salary advances"),
  c("payroll-eos", "/payroll/eos", "IFM-33", "End-of-service simulation"),
  c(
    "salary-profile",
    "/hr/employees/:employeeId/salary",
    "IFM-33",
    "Salary profile",
  ),
  c("hire-workflow", "/hr/onboarding", "IFM-34", "Onboarding"),
  c("termination-workflow", "/hr/terminations", "IFM-35", "Termination queue"),
  c(
    "termination-create",
    "/hr/terminations/new",
    "IFM-35",
    "Create termination",
  ),
  c(
    "termination-detail",
    "/hr/terminations/:terminationId",
    "IFM-35",
    "Termination detail",
  ),
  c("hr-requests", "/hr/requests", "IFM-36", "HR requests"),
  c(
    "hr-request-detail",
    "/hr/requests/:requestId",
    "IFM-36",
    "HR request detail",
  ),
  c("audit-events", "/audit/events", "IFM-37", "Audit log"),
  c("security-events", "/audit/security-events", "IFM-38", "Security log"),
  c("reports", "/reports", "IFM-39", "Reports"),
  c("settings", "/settings", "IFM-40", "Settings"),
  c("purchasing", "/purchasing", "IFM-41", "Purchasing"),
  c("waste", "/inventory/waste", "IFM-42", "Waste"),
  c("waste-create", "/inventory/waste/new", "IFM-42", "Waste editor"),
  c("waste-detail", "/inventory/waste/:wasteEventId", "IFM-42", "Waste detail"),
  c(
    "waste-editor",
    "/inventory/waste/:wasteEventId/edit",
    "IFM-42",
    "Waste editor",
  ),
  c("attendance", "/hr/attendance", "IFM-43", "Attendance"),
  c(
    "attendance-records",
    "/hr/attendance/records",
    "IFM-43",
    "Attendance records",
  ),
  c(
    "attendance-record-detail",
    "/hr/attendance/records/:attendanceRecordId",
    "IFM-43",
    "Attendance record detail",
  ),
  c(
    "attendance-shifts",
    "/hr/attendance/shifts",
    "IFM-43",
    "Attendance shifts",
  ),
  c(
    "attendance-shift-create",
    "/hr/attendance/shifts/new",
    "IFM-43",
    "Attendance shift editor",
  ),
  c(
    "attendance-shift-editor",
    "/hr/attendance/shifts/:attendanceShiftId/edit",
    "IFM-43",
    "Attendance shift editor",
  ),
  c(
    "attendance-corrections",
    "/hr/attendance/corrections",
    "IFM-43",
    "Attendance corrections",
  ),
  c(
    "attendance-correction-detail",
    "/hr/attendance/corrections/:attendanceCorrectionId",
    "IFM-43",
    "Attendance correction detail",
  ),
  c("accounting", "/finance/accounting", "IFM-44", "Accounting"),
  c(
    "accounting-accounts",
    "/finance/accounting/accounts",
    "IFM-44",
    "Chart of accounts",
  ),
  c(
    "accounting-account-create",
    "/finance/accounting/accounts/new",
    "IFM-44",
    "Create chart account",
  ),
  c(
    "accounting-periods",
    "/finance/accounting/periods",
    "IFM-44",
    "Accounting periods",
  ),
  c(
    "accounting-period-create",
    "/finance/accounting/periods/new",
    "IFM-44",
    "Create accounting period",
  ),
  c(
    "accounting-journals",
    "/finance/accounting/journals",
    "IFM-44",
    "Journal entries",
  ),
  c(
    "accounting-journal-create",
    "/finance/accounting/journals/new",
    "IFM-44",
    "Create journal entry",
  ),
  c(
    "accounting-journal-detail",
    "/finance/accounting/journals/:journalId",
    "IFM-44",
    "Journal detail",
  ),
  c(
    "accounting-ledger",
    "/finance/accounting/ledger",
    "IFM-44",
    "General ledger",
  ),
  c(
    "accounting-reconciliation",
    "/finance/accounting/reconciliation",
    "IFM-44",
    "Source posting reconciliation",
  ),
  c("tax-simulator", "/finance/tax", "IFM-45", "VAT/ZATCA simulator"),
  c("tax-codes", "/finance/tax/codes", "IFM-45", "Tax codes"),
  c("tax-profiles", "/finance/tax/profiles", "IFM-45", "ZATCA profiles"),
  c("tax-reports", "/finance/tax/reports", "IFM-45", "VAT reports"),
  c("tax-invoices", "/finance/tax/invoices", "IFM-45", "Tax invoices"),
  c(
    "tax-submission-detail",
    "/finance/tax/submissions/:submissionId",
    "IFM-45",
    "ZATCA submission result",
  ),
  c("notifications", "/notifications", "IFM-46", "Notification center"),
  c("integrations", "/integrations", "IFM-47", "Integration operations"),
  c("platform-orders", "/platform-orders", "IFM-48", "Platform orders"),
  c(
    "platform-order-detail",
    "/platform-orders/:platformOrderId",
    "IFM-48",
    "Platform order detail",
  ),
  c(
    "platform-order-map",
    "/platform-orders/:platformOrderId/map",
    "IFM-48",
    "Platform order mapping validation",
  ),
  c(
    "platform-order-reprocess",
    "/platform-orders/:platformOrderId/reprocess",
    "IFM-48",
    "Platform order reprocessing",
  ),
]);

/** Child or entry paths required to operate a catalogue screen. Not extra products. */
export const supportRoutes: readonly CataloguedRoute[] = Object.freeze([
  s("auth-callback", "/auth/callback", "IFM-01", "OIDC authorization callback"),
  s(
    "auth-in-progress",
    "/auth/in-progress",
    "IFM-01",
    "OIDC authorization in progress",
  ),
  s(
    "auth-mfa-required",
    "/auth/mfa-required",
    "IFM-01",
    "MFA-required authentication state",
  ),
  s(
    "auth-disabled",
    "/auth/account-disabled",
    "IFM-01",
    "Disabled-account authentication state",
  ),
  s(
    "auth-revoked",
    "/auth/session-revoked",
    "IFM-01",
    "Revoked-session authentication state",
  ),
  s("auth-error", "/auth/error", "IFM-01", "Authentication error state"),
  s(
    "foundation",
    "/",
    null,
    "Authenticated application entry; redirects to the first permitted screen",
  ),
  s("menu-detail", "/menus/:menuId", "IFM-08", "Menu detail under IFM-08"),
  s(
    "cashier-order-create",
    "/orders/new",
    "IFM-17",
    "Cashier order creation under IFM-17",
  ),
  s(
    "offer-campaign-create",
    "/marketing/offers/new",
    "IFM-12",
    "Offer campaign create under IFM-12",
  ),
  s(
    "offer-campaign-detail",
    "/marketing/offers/:campaignId",
    "IFM-12",
    "Offer campaign detail under IFM-12",
  ),
  s(
    "legal-entities-management",
    "/brands/legal-entities",
    "IFM-22",
    "Legal entity management under IFM-22",
  ),
  s(
    "outlets-management",
    "/brands/outlets",
    "IFM-22",
    "Outlet management under IFM-22",
  ),
  s(
    "kitchens-management",
    "/brands/kitchens",
    "IFM-22",
    "Kitchen management under IFM-22",
  ),
  s(
    "kitchen-editor",
    "/brands/kitchens/:kitchenId/edit",
    "IFM-22",
    "Kitchen editor under IFM-22",
  ),
  s("job-list", "/recruitment/jobs", "IFM-27", "Job list under IFM-27"),
  s(
    "onboarding-create",
    "/hr/onboarding/new",
    "IFM-34",
    "Onboarding create under IFM-34",
  ),
  s(
    "onboarding-detail",
    "/hr/onboarding/:onboardingId",
    "IFM-34",
    "Onboarding detail under IFM-34",
  ),
  s(
    "purchase-orders",
    "/purchasing/purchase-orders",
    "IFM-41",
    "Purchase orders under IFM-41",
  ),
  s(
    "purchase-order-create",
    "/purchasing/purchase-orders/new",
    "IFM-41",
    "Purchase-order create under IFM-41",
  ),
  s(
    "purchase-order-detail",
    "/purchasing/purchase-orders/:purchaseOrderId",
    "IFM-41",
    "Purchase-order detail under IFM-41",
  ),
  s(
    "purchase-order-editor",
    "/purchasing/purchase-orders/:purchaseOrderId/edit",
    "IFM-41",
    "Purchase-order editor under IFM-41",
  ),
  s(
    "goods-receipt-create",
    "/purchasing/purchase-orders/:purchaseOrderId/receipts/new",
    "IFM-41",
    "Goods-receipt create under IFM-41",
  ),
  s(
    "purchasing-suppliers",
    "/purchasing/suppliers",
    "IFM-41",
    "Suppliers under IFM-41",
  ),
  s(
    "goods-receipts",
    "/purchasing/goods-receipts",
    "IFM-41",
    "Goods receipts under IFM-41",
  ),
  s(
    "goods-receipt-detail",
    "/purchasing/goods-receipts/:receiptId",
    "IFM-41",
    "Goods-receipt detail under IFM-41",
  ),
  s(
    "notification-templates",
    "/notifications/templates",
    "IFM-46",
    "Notification templates under IFM-46",
  ),
  s(
    "notification-template-create",
    "/notifications/templates/new",
    "IFM-46",
    "Notification-template create under IFM-46",
  ),
  s(
    "notification-template-detail",
    "/notifications/templates/:templateId",
    "IFM-46",
    "Notification-template detail under IFM-46",
  ),
  s(
    "notification-template-editor",
    "/notifications/templates/:templateId/edit",
    "IFM-46",
    "Notification-template editor under IFM-46",
  ),
  s(
    "notification-template-preview",
    "/notifications/templates/:templateId/preview",
    "IFM-46",
    "Notification-template preview under IFM-46",
  ),
  s(
    "notification-send",
    "/notifications/send",
    "IFM-46",
    "Notification send under IFM-46",
  ),
  s(
    "notification-history",
    "/notifications/history",
    "IFM-46",
    "Notification history under IFM-46",
  ),
  s(
    "integration-accounts",
    "/integrations/accounts",
    "IFM-47",
    "Integration accounts under IFM-47",
  ),
  s(
    "integration-providers",
    "/integrations/providers",
    "IFM-47",
    "Integration providers under IFM-47",
  ),
  s(
    "integration-account-create",
    "/integrations/accounts/new",
    "IFM-47",
    "Integration-account create under IFM-47",
  ),
  s(
    "integration-account-editor",
    "/integrations/accounts/:accountId/edit",
    "IFM-47",
    "Integration-account editor under IFM-47",
  ),
  s(
    "integration-health",
    "/integrations/health",
    "IFM-47",
    "Integration health under IFM-47",
  ),
  s(
    "integration-outbox",
    "/integrations/outbox",
    "IFM-47",
    "Integration outbox under IFM-47",
  ),
  s(
    "integration-outbox-detail",
    "/integrations/outbox/:outboxId",
    "IFM-47",
    "Integration outbox detail under IFM-47",
  ),
  s(
    "integration-inbox",
    "/integrations/inbox",
    "IFM-47",
    "Integration inbox under IFM-47",
  ),
  s(
    "integration-inbox-detail",
    "/integrations/inbox/:inboxId",
    "IFM-47",
    "Integration inbox detail under IFM-47",
  ),
  s(
    "integration-faults",
    "/integrations/faults",
    "IFM-47",
    "Integration faults under IFM-47",
  ),
]);

export const operationalCatalogue: readonly CataloguedRoute[] = Object.freeze([
  ...canonicalScreenRoutes,
  ...supportRoutes,
]);

export const quarantinedPaths = Object.freeze([
  {
    path: "/auth/forgot-password",
    reason: "Legacy alias of IFM-02 /auth/password-reset.",
  },
  {
    path: "/products",
    reason: "Not in the v3.1 IFM screen catalogue (IFM-01–IFM-48).",
  },
]);

/** Non-registry redirects. Not operational screens. */
export const supportRedirects = Object.freeze([
  { from: "/auth/forgot-password", to: "/auth/password-reset" },
]);

export function supportRedirectTarget(pathname: string): string | null {
  return (
    supportRedirects.find((redirect) => redirect.from === pathname)?.to ?? null
  );
}

export function canonicalizePath(pathname: string): string {
  return supportRedirectTarget(pathname) ?? pathname;
}

export function operationalCataloguePaths(): ReadonlySet<string> {
  return new Set(operationalCatalogue.map((route) => route.path));
}

function c(
  id: string,
  path: string,
  screenId: string,
  purpose: string,
): CataloguedRoute {
  return Object.freeze({ class: "canonical", id, path, screenId, purpose });
}

function s(
  id: string,
  path: string,
  screenId: string | null,
  purpose: string,
): CataloguedRoute {
  return Object.freeze({ class: "support", id, path, screenId, purpose });
}
