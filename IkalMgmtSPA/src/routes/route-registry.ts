import {
  Permission,
  type PermissionCode,
} from "@shared/permissions/permission-catalogue";
import {
  Scope,
  generatedScopeTypes,
  type ScopeType,
} from "@shared/scope/scope-catalogue";
import { operationalCatalogue } from "./ifm-route-catalogue";

export type AuthenticationRequirement = "anonymous" | "authenticated";
export type RouteSensitivity =
  "public" | "internal" | "sensitive" | "concealed";

export interface RouteMetadata {
  readonly id: AppRoute;
  readonly path: string;
  readonly screenId: `IFM-${string}` | null;
  readonly authentication: AuthenticationRequirement;
  readonly anyPermission: readonly PermissionCode[];
  readonly scopes: readonly ScopeType[];
  readonly capability: string | null;
  readonly sensitivity: RouteSensitivity;
  readonly title: Readonly<{ ar: string; en: string }>;
  readonly breadcrumbs: Readonly<{
    ar: readonly string[];
    en: readonly string[];
  }>;
}

const allScopes = Object.freeze([...generatedScopeTypes]);
const companyScope = Object.freeze([Scope.IkalCompany]);
const accountingScopes = Object.freeze([Scope.IkalCompany, Scope.LegalEntity]);
// Tax operations are legal-entity based, but a selected legal entity is always
// carried together with its company and may also have a brand/outlet context.
// Scope selection is request context, not authorization, so keep the workspace
// reachable for every valid selector state and let the runtime require the
// legal-entity id before it loads data.
const taxScopes = allScopes;
const inventoryOperationalScopes = Object.freeze([
  Scope.IkalCompany,
  Scope.Outlet,
  Scope.Kitchen,
]);
const presentation = (id: AppRoute) => {
  const purpose =
    operationalCatalogue.find((candidate) => candidate.id === id)?.purpose ??
    "IFM";
  return {
    title: Object.freeze({ ar: purpose, en: purpose }),
    breadcrumbs: Object.freeze({
      ar: Object.freeze(["الرئيسية", purpose]),
      en: Object.freeze(["Home", purpose]),
    }),
  };
};
const publicRoute = (
  id: AppRoute,
  path: string,
  screenId: `IFM-${string}`,
): RouteMetadata =>
  Object.freeze({
    id,
    path,
    screenId,
    authentication: "anonymous",
    anyPermission: [],
    scopes: [],
    capability: null,
    sensitivity: "public",
    ...presentation(id),
  });
const protectedRoute = (
  id: AppRoute,
  path: string,
  screenId: `IFM-${string}` | null,
  capability: string | null,
  anyPermission: readonly PermissionCode[] = [],
  sensitivity: RouteSensitivity = "internal",
  scopes: readonly ScopeType[] = allScopes,
): RouteMetadata =>
  Object.freeze({
    id,
    path,
    screenId,
    authentication: "authenticated",
    anyPermission,
    scopes,
    capability,
    sensitivity,
    ...presentation(id),
  });

export const routeRegistry: readonly RouteMetadata[] = Object.freeze([
  publicRoute("login", "/auth/login", "IFM-01"),
  publicRoute("auth-callback", "/auth/callback", "IFM-01"),
  publicRoute("auth-in-progress", "/auth/in-progress", "IFM-01"),
  publicRoute("auth-mfa-required", "/auth/mfa-required", "IFM-01"),
  publicRoute("auth-disabled", "/auth/account-disabled", "IFM-01"),
  publicRoute("auth-revoked", "/auth/session-revoked", "IFM-01"),
  publicRoute("auth-error", "/auth/error", "IFM-01"),
  publicRoute("password-reset", "/auth/password-reset", "IFM-02"),
  protectedRoute("foundation", "/", null, null),
  protectedRoute("dashboard", "/dashboard", "IFM-04", "dashboardAggregate", [
    Permission.SystemAdmin,
    Permission.AnalyticsKpiRead,
    Permission.OrdersOrderRead,
  ]),
  protectedRoute("brand-selector", "/scope/brands", "IFM-05", "brandSelector", [
    Permission.BrandRead,
  ]),
  protectedRoute(
    "legal-entity-selector",
    "/scope/legal-entities",
    "IFM-06",
    "legalEntitySelector",
    [Permission.LegalEntityRead],
  ),
  protectedRoute(
    "branch-selector",
    "/scope/outlets",
    "IFM-07",
    "branchSelector",
    [Permission.OutletRead, Permission.KitchenRead],
  ),
  protectedRoute("menu-list", "/menus", "IFM-08", "menuList", [
    Permission.MenuRead,
  ]),
  protectedRoute(
    "menu-detail",
    "/menus/:menuId",
    "IFM-08",
    "menuList",
    [Permission.MenuRead],
    "concealed",
  ),
  protectedRoute(
    "item-editor-create",
    "/menu/items/new",
    "IFM-09",
    "itemEditor",
    [Permission.MenuItemManage],
    "concealed",
  ),
  protectedRoute(
    "item-editor",
    "/menu/items/:itemId/edit",
    "IFM-09",
    "itemEditor",
    [Permission.MenuItemManage],
    "concealed",
  ),
  protectedRoute(
    "price-editor",
    "/menu/items/:itemId/prices",
    "IFM-10",
    "priceEditor",
    [Permission.MenuPriceManage],
    "concealed",
  ),
  protectedRoute(
    "modifier-editor",
    "/menu/modifiers",
    "IFM-11",
    "modifierEditor",
    [Permission.MenuModifierManage],
  ),
  protectedRoute(
    "offers-editor",
    "/marketing/offers",
    "IFM-12",
    "offersEditor",
    [Permission.PromotionRead, Permission.PromotionManage],
  ),
  protectedRoute(
    "offer-campaign-create",
    "/marketing/offers/new",
    "IFM-12",
    "offersEditor",
    [Permission.PromotionManage],
  ),
  protectedRoute(
    "offer-campaign-detail",
    "/marketing/offers/:campaignId",
    "IFM-12",
    "offersEditor",
    [Permission.PromotionRead, Permission.PromotionManage],
    "concealed",
  ),
  protectedRoute(
    "loyalty-settings",
    "/marketing/loyalty",
    "IFM-13",
    "loyalty",
    [Permission.LoyaltyAccountRead, Permission.LoyaltyManage],
  ),
  protectedRoute(
    "customer-list",
    "/customers",
    "IFM-14",
    "customerList",
    [Permission.CustomerRead],
    "sensitive",
  ),
  protectedRoute(
    "customer-detail",
    "/customers/:customerId",
    "IFM-15",
    "customerDetail",
    [Permission.CustomerRead],
    "concealed",
  ),
  protectedRoute(
    "blacklist",
    "/customers/blacklist",
    "IFM-16",
    "blacklist",
    [Permission.BlacklistManage, Permission.CustomerManage],
    "sensitive",
  ),
  protectedRoute(
    "blacklist-create",
    "/customers/blacklist/new",
    "IFM-16",
    "blacklist",
    [Permission.BlacklistManage, Permission.CustomerManage],
    "sensitive",
  ),
  protectedRoute(
    "blacklist-editor",
    "/customers/blacklist/:caseId/edit",
    "IFM-16",
    "blacklist",
    [Permission.BlacklistManage, Permission.CustomerManage],
    "concealed",
  ),
  protectedRoute(
    "blacklist-detail",
    "/customers/blacklist/:caseId",
    "IFM-16",
    "blacklist",
    [Permission.BlacklistManage, Permission.CustomerManage],
    "concealed",
  ),
  protectedRoute(
    "orders-board",
    "/orders",
    "IFM-17",
    "ordersBoard",
    [Permission.OrdersOrderRead],
    "sensitive",
  ),
  protectedRoute(
    "cashier-order-create",
    "/orders/new",
    "IFM-17",
    "ordersBoard",
    [Permission.OrdersOrderManage],
    "sensitive",
  ),
  protectedRoute(
    "order-detail",
    "/orders/:orderId",
    "IFM-18",
    "orderDetail",
    [Permission.OrdersOrderRead],
    "concealed",
  ),
  protectedRoute(
    "delivery-board",
    "/delivery",
    "IFM-19",
    "deliveryOrchestration",
    [Permission.DeliveryRead, Permission.DeliveryManage],
    "sensitive",
  ),
  protectedRoute(
    "delivery-zones",
    "/delivery/zones",
    "IFM-19",
    "deliveryOrchestration",
    [Permission.DeliveryRead, Permission.DeliveryManage],
    "sensitive",
  ),
  protectedRoute(
    "carrier-management",
    "/delivery/carriers",
    "IFM-19",
    "deliveryOrchestration",
    [Permission.DeliveryRead, Permission.DeliveryManage],
    "sensitive",
  ),
  protectedRoute(
    "delivery-detail",
    "/delivery/:deliveryId",
    "IFM-19",
    "deliveryOrchestration",
    [Permission.DeliveryRead, Permission.DeliveryManage],
    "concealed",
  ),
  protectedRoute(
    "complaint-detail",
    "/complaints/:complaintId",
    "IFM-20",
    "complaints",
    [Permission.ComplaintRead],
    "sensitive",
  ),
  protectedRoute(
    "complaints",
    "/complaints",
    "IFM-20",
    "complaints",
    [Permission.ComplaintRead],
    "sensitive",
  ),
  protectedRoute(
    "ikal-content",
    "/content/ikal",
    "IFM-21",
    "publicContentEditor",
    [
      Permission.ContentManage,
      Permission.ContentPreview,
      Permission.ContentPublish,
      Permission.ContentRead,
      Permission.ContentContactMessageRead,
      Permission.LegalPublish,
    ],
  ),
  protectedRoute(
    "content-page-create",
    "/content/ikal/pages/new",
    "IFM-21",
    "publicContentEditor",
    [Permission.ContentManage],
  ),
  protectedRoute(
    "content-page-editor",
    "/content/ikal/pages/:pageId/edit",
    "IFM-21",
    "publicContentEditor",
    [Permission.ContentManage],
    "sensitive",
  ),
  protectedRoute(
    "content-page-detail",
    "/content/ikal/pages/:pageId",
    "IFM-21",
    "publicContentEditor",
    [
      Permission.ContentManage,
      Permission.ContentPreview,
      Permission.ContentPublish,
      Permission.ContentRead,
    ],
    "concealed",
  ),
  protectedRoute(
    "content-banners",
    "/content/ikal/banners",
    "IFM-21",
    "publicContentEditor",
    [Permission.ContentManage, Permission.ContentPublish],
  ),
  protectedRoute(
    "content-faqs",
    "/content/ikal/faqs",
    "IFM-21",
    "publicContentEditor",
    [Permission.ContentManage, Permission.ContentPublish],
  ),
  protectedRoute(
    "content-legal",
    "/content/ikal/legal",
    "IFM-21",
    "publicContentEditor",
    [Permission.ContentManage, Permission.LegalPublish],
  ),
  protectedRoute(
    "content-contact-messages",
    "/content/ikal/contact-messages",
    "IFM-21",
    "publicContentEditor",
    [Permission.ContentContactMessageRead, Permission.ContentManage],
    "sensitive",
  ),
  protectedRoute(
    "content-contact-message-detail",
    "/content/ikal/contact-messages/:messageId",
    "IFM-21",
    "publicContentEditor",
    [Permission.ContentContactMessageRead, Permission.ContentManage],
    "concealed",
  ),
  protectedRoute(
    "luqma-content",
    "/content/luqma",
    "IFM-21",
    "publicContentEditor",
    [Permission.ContentManage],
  ),
  protectedRoute("brands-management", "/brands", "IFM-22", "brandsManagement", [
    Permission.BrandRead,
  ]),
  protectedRoute(
    "legal-entities-management",
    "/brands/legal-entities",
    "IFM-22",
    "legalEntitiesManagement",
    [Permission.LegalEntityRead],
  ),
  protectedRoute(
    "outlets-management",
    "/brands/outlets",
    "IFM-22",
    "outletsManagement",
    [Permission.OutletRead],
  ),
  protectedRoute(
    "kitchens-management",
    "/brands/kitchens",
    "IFM-22",
    "kitchensManagement",
    [Permission.KitchenRead],
  ),
  protectedRoute(
    "kitchen-editor",
    "/brands/kitchens/:kitchenId/edit",
    "IFM-22",
    "kitchensManagement",
    [Permission.KitchenManage],
    "concealed",
  ),
  protectedRoute(
    "storage-locations",
    "/inventory",
    "IFM-23",
    "inventory",
    [Permission.InventoryRead],
    "sensitive",
  ),
  protectedRoute(
    "users",
    "/security/users",
    "IFM-24",
    "usersManagement",
    [Permission.SecurityUserRead],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "roles",
    "/security/roles",
    "IFM-25",
    "rolesManagement",
    [Permission.SecurityRoleRead],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "roles-create",
    "/security/roles/new",
    "IFM-25",
    "rolesManagement",
    [Permission.SecurityRoleManage],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "roles-editor",
    "/security/roles/:roleId/edit",
    "IFM-25",
    "rolesManagement",
    [Permission.SecurityRoleManage],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "roles-detail",
    "/security/roles/:roleId",
    "IFM-25",
    "rolesManagement",
    [Permission.SecurityRoleRead],
    "concealed",
    companyScope,
  ),
  protectedRoute(
    "scopes",
    "/security/scopes",
    "IFM-26",
    "scopesManagement",
    [Permission.SecurityScopeRead],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "job-list",
    "/recruitment/jobs",
    "IFM-27",
    "hiringPostEditor",
    [Permission.RecruitmentJobManage],
  ),
  protectedRoute(
    "job-create",
    "/recruitment/jobs/new",
    "IFM-27",
    "hiringPostEditor",
    [Permission.RecruitmentJobManage],
  ),
  protectedRoute(
    "hiring-post-editor",
    "/recruitment/jobs/:jobId/edit",
    "IFM-27",
    "hiringPostEditor",
    [Permission.RecruitmentJobManage],
    "concealed",
  ),
  protectedRoute(
    "applications-list",
    "/recruitment/applications",
    "IFM-28",
    "applicationsList",
    [Permission.RecruitmentApplicationRead],
    "sensitive",
  ),
  protectedRoute(
    "application-detail",
    "/recruitment/applications/:applicationId",
    "IFM-29",
    "applicationDetail",
    [Permission.RecruitmentApplicationRead],
    "concealed",
  ),
  protectedRoute(
    "employee-list",
    "/hr/employees",
    "IFM-30",
    "employeeList",
    [Permission.HrEmployeeRead],
    "sensitive",
  ),
  protectedRoute(
    "employee-detail",
    "/hr/employees/:employeeId",
    "IFM-31",
    "employeeDetail",
    [Permission.HrEmployeeRead],
    "concealed",
  ),
  protectedRoute(
    "employee-form",
    "/hr/employees/:employeeId/edit",
    "IFM-32",
    "employeeForm",
    [Permission.HrEmployeeManage],
    "concealed",
  ),
  protectedRoute(
    "salary-profile",
    "/hr/employees/:employeeId/salary",
    "IFM-33",
    "payroll",
    [
      Permission.PayrollRead,
      Permission.PayrollSalaryProfileRead,
      Permission.PayrollManage,
      Permission.PayrollApprove,
    ],
    "concealed",
  ),
  protectedRoute(
    "payroll-hub",
    "/payroll",
    "IFM-33",
    "payroll",
    [
      Permission.PayrollRead,
      Permission.PayrollRunRead,
      Permission.PayrollManage,
      Permission.PayrollApprove,
    ],
    "sensitive",
  ),
  protectedRoute(
    "payroll-run-detail",
    "/payroll/runs/:runId",
    "IFM-33",
    "payroll",
    [
      Permission.PayrollRead,
      Permission.PayrollRunRead,
      Permission.PayrollManage,
      Permission.PayrollApprove,
    ],
    "concealed",
  ),
  protectedRoute(
    "payroll-advances",
    "/payroll/advances",
    "IFM-33",
    "payroll",
    [
      Permission.PayrollRead,
      Permission.PayrollAdvanceRead,
      Permission.PayrollManage,
      Permission.PayrollApprove,
    ],
    "sensitive",
  ),
  protectedRoute(
    "payroll-eos",
    "/payroll/eos",
    "IFM-33",
    "payroll",
    [
      Permission.PayrollRead,
      Permission.PayrollEndOfServiceCalculate,
      Permission.PayrollManage,
      Permission.PayrollApprove,
    ],
    "sensitive",
  ),
  protectedRoute(
    "hire-workflow",
    "/hr/onboarding",
    "IFM-34",
    "hireWorkflow",
    [Permission.HrEmployeeManage],
    "sensitive",
  ),
  protectedRoute(
    "onboarding-create",
    "/hr/onboarding/new",
    "IFM-34",
    "hireWorkflow",
    [Permission.HrEmployeeManage],
    "sensitive",
  ),
  protectedRoute(
    "onboarding-detail",
    "/hr/onboarding/:onboardingId",
    "IFM-34",
    "hireWorkflow",
    [Permission.HrEmployeeManage],
    "concealed",
  ),
  protectedRoute(
    "termination-workflow",
    "/hr/terminations",
    "IFM-35",
    "terminationWorkflow",
    [Permission.HrEmployeeManage],
    "sensitive",
  ),
  protectedRoute(
    "termination-create",
    "/hr/terminations/new",
    "IFM-35",
    "terminationWorkflow",
    [Permission.HrEmployeeManage],
    "sensitive",
  ),
  protectedRoute(
    "termination-detail",
    "/hr/terminations/:terminationId",
    "IFM-35",
    "terminationWorkflow",
    [Permission.HrEmployeeManage],
    "concealed",
  ),
  protectedRoute(
    "hr-requests",
    "/hr/requests",
    "IFM-36",
    "hrRequests",
    [Permission.HrRequestRead],
    "sensitive",
  ),
  protectedRoute(
    "hr-request-detail",
    "/hr/requests/:requestId",
    "IFM-36",
    "hrRequests",
    [Permission.HrRequestRead],
    "concealed",
  ),
  protectedRoute(
    "audit-events",
    "/audit/events",
    "IFM-37",
    "auditEvents",
    [Permission.AuditRead],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "security-events",
    "/audit/security-events",
    "IFM-38",
    "securityEvents",
    [Permission.AuditSecurityRead],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "reports",
    "/reports",
    "IFM-39",
    "reports",
    [Permission.AnalyticsKpiRead, Permission.AnalyticsExecutiveRead],
    "sensitive",
  ),
  protectedRoute(
    "tax-simulator",
    "/finance/tax",
    "IFM-45",
    "taxSimulator",
    [Permission.VatRead, Permission.VatManage, Permission.ZatcaManage],
    "sensitive",
    taxScopes,
  ),
  protectedRoute(
    "tax-codes",
    "/finance/tax/codes",
    "IFM-45",
    "taxSimulator",
    [Permission.VatRead, Permission.VatManage],
    "sensitive",
    taxScopes,
  ),
  protectedRoute(
    "tax-profiles",
    "/finance/tax/profiles",
    "IFM-45",
    "taxSimulator",
    [Permission.ZatcaManage],
    "sensitive",
    taxScopes,
  ),
  protectedRoute(
    "tax-reports",
    "/finance/tax/reports",
    "IFM-45",
    "taxSimulator",
    [Permission.VatRead, Permission.VatManage],
    "sensitive",
    taxScopes,
  ),
  protectedRoute(
    "tax-invoices",
    "/finance/tax/invoices",
    "IFM-45",
    "taxSimulator",
    [Permission.VatRead, Permission.ZatcaManage],
    "sensitive",
    taxScopes,
  ),
  protectedRoute(
    "tax-submission-detail",
    "/finance/tax/submissions/:submissionId",
    "IFM-45",
    "taxSimulator",
    [Permission.ZatcaManage],
    "concealed",
    taxScopes,
  ),
  protectedRoute(
    "purchase-order-create",
    "/purchasing/purchase-orders/new",
    "IFM-41",
    "purchasing",
    [Permission.PurchasingManage],
    "sensitive",
  ),
  protectedRoute(
    "purchase-order-editor",
    "/purchasing/purchase-orders/:purchaseOrderId/edit",
    "IFM-41",
    "purchasing",
    [Permission.PurchasingManage],
    "sensitive",
  ),
  protectedRoute(
    "goods-receipt-create",
    "/purchasing/purchase-orders/:purchaseOrderId/receipts/new",
    "IFM-41",
    "purchasing",
    [Permission.PurchasingManage],
    "sensitive",
  ),
  protectedRoute(
    "purchase-order-detail",
    "/purchasing/purchase-orders/:purchaseOrderId",
    "IFM-41",
    "purchasing",
    [Permission.PurchasingManage],
    "sensitive",
  ),
  protectedRoute(
    "purchase-orders",
    "/purchasing/purchase-orders",
    "IFM-41",
    "purchasing",
    [Permission.PurchasingManage],
    "sensitive",
  ),
  protectedRoute(
    "purchasing-suppliers",
    "/purchasing/suppliers",
    "IFM-41",
    "purchasing",
    [Permission.PurchasingManage],
    "sensitive",
  ),
  protectedRoute(
    "goods-receipt-detail",
    "/purchasing/goods-receipts/:receiptId",
    "IFM-41",
    "purchasing",
    [Permission.PurchasingManage],
    "sensitive",
  ),
  protectedRoute(
    "goods-receipts",
    "/purchasing/goods-receipts",
    "IFM-41",
    "purchasing",
    [Permission.PurchasingManage],
    "sensitive",
  ),
  protectedRoute(
    "purchasing",
    "/purchasing",
    "IFM-41",
    "purchasing",
    [Permission.PurchasingManage],
    "sensitive",
  ),
  protectedRoute(
    "waste",
    "/inventory/waste",
    "IFM-42",
    "waste",
    [Permission.WasteManage],
    "sensitive",
    inventoryOperationalScopes,
  ),
  protectedRoute(
    "waste-create",
    "/inventory/waste/new",
    "IFM-42",
    "waste",
    [Permission.WasteManage],
    "sensitive",
    inventoryOperationalScopes,
  ),
  protectedRoute(
    "waste-detail",
    "/inventory/waste/:wasteEventId",
    "IFM-42",
    "waste",
    [Permission.WasteManage],
    "concealed",
    inventoryOperationalScopes,
  ),
  protectedRoute(
    "waste-editor",
    "/inventory/waste/:wasteEventId/edit",
    "IFM-42",
    "waste",
    [Permission.WasteManage],
    "concealed",
    inventoryOperationalScopes,
  ),
  protectedRoute(
    "attendance",
    "/hr/attendance",
    "IFM-43",
    "attendance",
    [Permission.HrAttendanceManage],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "attendance-records",
    "/hr/attendance/records",
    "IFM-43",
    "attendance",
    [Permission.HrAttendanceManage],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "attendance-record-detail",
    "/hr/attendance/records/:attendanceRecordId",
    "IFM-43",
    "attendance",
    [Permission.HrAttendanceManage],
    "concealed",
    companyScope,
  ),
  protectedRoute(
    "attendance-shifts",
    "/hr/attendance/shifts",
    "IFM-43",
    "attendance",
    [Permission.HrAttendanceManage],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "attendance-shift-create",
    "/hr/attendance/shifts/new",
    "IFM-43",
    "attendance",
    [Permission.HrAttendanceManage],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "attendance-shift-editor",
    "/hr/attendance/shifts/:attendanceShiftId/edit",
    "IFM-43",
    "attendance",
    [Permission.HrAttendanceManage],
    "concealed",
    companyScope,
  ),
  protectedRoute(
    "attendance-corrections",
    "/hr/attendance/corrections",
    "IFM-43",
    "attendance",
    [Permission.HrAttendanceManage],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "attendance-correction-detail",
    "/hr/attendance/corrections/:attendanceCorrectionId",
    "IFM-43",
    "attendance",
    [Permission.HrAttendanceManage],
    "concealed",
    companyScope,
  ),
  protectedRoute(
    "accounting",
    "/finance/accounting",
    "IFM-44",
    "accounting",
    [Permission.AccountingManage],
    "sensitive",
    accountingScopes,
  ),
  protectedRoute(
    "accounting-accounts",
    "/finance/accounting/accounts",
    "IFM-44",
    "accounting",
    [Permission.AccountingManage],
    "sensitive",
    accountingScopes,
  ),
  protectedRoute(
    "accounting-account-create",
    "/finance/accounting/accounts/new",
    "IFM-44",
    "accounting",
    [Permission.AccountingManage],
    "sensitive",
    accountingScopes,
  ),
  protectedRoute(
    "accounting-periods",
    "/finance/accounting/periods",
    "IFM-44",
    "accounting",
    [Permission.AccountingManage],
    "sensitive",
    accountingScopes,
  ),
  protectedRoute(
    "accounting-period-create",
    "/finance/accounting/periods/new",
    "IFM-44",
    "accounting",
    [Permission.AccountingManage],
    "sensitive",
    accountingScopes,
  ),
  protectedRoute(
    "accounting-journals",
    "/finance/accounting/journals",
    "IFM-44",
    "accounting",
    [Permission.AccountingManage],
    "sensitive",
    accountingScopes,
  ),
  protectedRoute(
    "accounting-journal-create",
    "/finance/accounting/journals/new",
    "IFM-44",
    "accounting",
    [Permission.AccountingManage],
    "sensitive",
    accountingScopes,
  ),
  protectedRoute(
    "accounting-journal-detail",
    "/finance/accounting/journals/:journalId",
    "IFM-44",
    "accounting",
    [Permission.AccountingManage],
    "concealed",
    accountingScopes,
  ),
  protectedRoute(
    "accounting-ledger",
    "/finance/accounting/ledger",
    "IFM-44",
    "accounting",
    [Permission.AccountingManage],
    "sensitive",
    accountingScopes,
  ),
  protectedRoute(
    "accounting-reconciliation",
    "/finance/accounting/reconciliation",
    "IFM-44",
    "accounting",
    [Permission.AccountingManage],
    "sensitive",
    accountingScopes,
  ),
  protectedRoute(
    "notifications",
    "/notifications",
    "IFM-46",
    "notifications",
    [Permission.NotificationTemplateManage, Permission.NotificationSend],
    "sensitive",
  ),
  protectedRoute(
    "notification-templates",
    "/notifications/templates",
    "IFM-46",
    "notifications",
    [Permission.NotificationTemplateManage],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "notification-template-create",
    "/notifications/templates/new",
    "IFM-46",
    "notifications",
    [Permission.NotificationTemplateManage],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "notification-template-detail",
    "/notifications/templates/:templateId",
    "IFM-46",
    "notifications",
    [Permission.NotificationTemplateManage],
    "concealed",
    companyScope,
  ),
  protectedRoute(
    "notification-template-editor",
    "/notifications/templates/:templateId/edit",
    "IFM-46",
    "notifications",
    [Permission.NotificationTemplateManage],
    "concealed",
    companyScope,
  ),
  protectedRoute(
    "notification-template-preview",
    "/notifications/templates/:templateId/preview",
    "IFM-46",
    "notifications",
    [Permission.NotificationTemplateManage],
    "concealed",
    companyScope,
  ),
  protectedRoute(
    "notification-send",
    "/notifications/send",
    "IFM-46",
    "notifications",
    [Permission.NotificationSend],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "notification-history",
    "/notifications/history",
    "IFM-46",
    "notifications",
    [Permission.NotificationSend, Permission.NotificationTemplateManage],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "integrations",
    "/integrations",
    "IFM-47",
    "integrations",
    [
      Permission.IntegrationRead,
      Permission.IntegrationManage,
      Permission.PlatformOrderManage,
    ],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "integration-accounts",
    "/integrations/accounts",
    "IFM-47",
    "integrations",
    [Permission.IntegrationRead, Permission.IntegrationManage],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "integration-providers",
    "/integrations/providers",
    "IFM-47",
    "integrations",
    [
      Permission.IntegrationRead,
      Permission.IntegrationManage,
      Permission.PlatformOrderManage,
    ],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "integration-account-create",
    "/integrations/accounts/new",
    "IFM-47",
    "integrations",
    [Permission.IntegrationManage],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "integration-account-editor",
    "/integrations/accounts/:accountId/edit",
    "IFM-47",
    "integrations",
    [Permission.IntegrationManage],
    "concealed",
    companyScope,
  ),
  protectedRoute(
    "integration-health",
    "/integrations/health",
    "IFM-47",
    "integrations",
    [
      Permission.IntegrationRead,
      Permission.IntegrationManage,
      Permission.PlatformOrderManage,
    ],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "integration-outbox",
    "/integrations/outbox",
    "IFM-47",
    "integrations",
    [
      Permission.IntegrationRead,
      Permission.IntegrationManage,
      Permission.PlatformOrderManage,
    ],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "integration-outbox-detail",
    "/integrations/outbox/:outboxId",
    "IFM-47",
    "integrations",
    [
      Permission.IntegrationRead,
      Permission.IntegrationManage,
      Permission.PlatformOrderManage,
    ],
    "concealed",
    companyScope,
  ),
  protectedRoute(
    "integration-inbox",
    "/integrations/inbox",
    "IFM-47",
    "integrations",
    [
      Permission.IntegrationRead,
      Permission.IntegrationManage,
      Permission.PlatformOrderManage,
    ],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "integration-inbox-detail",
    "/integrations/inbox/:inboxId",
    "IFM-47",
    "integrations",
    [
      Permission.IntegrationRead,
      Permission.IntegrationManage,
      Permission.PlatformOrderManage,
    ],
    "concealed",
    companyScope,
  ),
  protectedRoute(
    "integration-faults",
    "/integrations/faults",
    "IFM-47",
    "integrations",
    [Permission.SystemDevSimulate],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "platform-orders",
    "/platform-orders",
    "IFM-48",
    "platformOrders",
    [Permission.PlatformOrderManage],
    "sensitive",
  ),
  protectedRoute(
    "platform-order-detail",
    "/platform-orders/:platformOrderId",
    "IFM-48",
    "platformOrders",
    [Permission.PlatformOrderManage],
    "sensitive",
  ),
  protectedRoute(
    "platform-order-map",
    "/platform-orders/:platformOrderId/map",
    "IFM-48",
    "platformOrders",
    [Permission.PlatformOrderManage],
    "sensitive",
  ),
  protectedRoute(
    "platform-order-reprocess",
    "/platform-orders/:platformOrderId/reprocess",
    "IFM-48",
    "platformOrders",
    [Permission.PlatformOrderManage],
    "sensitive",
  ),
  protectedRoute(
    "settings",
    "/settings",
    "IFM-40",
    "settings",
    [Permission.ConfigRead],
    "sensitive",
    companyScope,
  ),
  protectedRoute(
    "auth-policy",
    "/settings/security/authentication",
    "IFM-03",
    "authPolicy",
    [Permission.SecurityRead, Permission.SecurityRoleRead],
    "sensitive",
    companyScope,
  ),
]);

export type AppRoute =
  | "login"
  | "auth-callback"
  | "auth-in-progress"
  | "auth-mfa-required"
  | "auth-disabled"
  | "auth-revoked"
  | "auth-error"
  | "password-reset"
  | "dashboard"
  | "brand-selector"
  | "legal-entity-selector"
  | "branch-selector"
  | "menu-list"
  | "menu-detail"
  | "item-editor-create"
  | "item-editor"
  | "price-editor"
  | "modifier-editor"
  | "offers-editor"
  | "offer-campaign-create"
  | "offer-campaign-detail"
  | "loyalty-settings"
  | "customer-list"
  | "customer-detail"
  | "blacklist"
  | "blacklist-create"
  | "blacklist-detail"
  | "blacklist-editor"
  | "orders-board"
  | "cashier-order-create"
  | "order-detail"
  | "delivery-board"
  | "delivery-zones"
  | "carrier-management"
  | "delivery-detail"
  | "complaint-detail"
  | "complaints"
  | "ikal-content"
  | "content-page-create"
  | "content-page-detail"
  | "content-page-editor"
  | "content-banners"
  | "content-faqs"
  | "content-legal"
  | "content-contact-messages"
  | "content-contact-message-detail"
  | "luqma-content"
  | "brands-management"
  | "legal-entities-management"
  | "outlets-management"
  | "kitchens-management"
  | "kitchen-editor"
  | "storage-locations"
  | "users"
  | "roles"
  | "roles-create"
  | "roles-detail"
  | "roles-editor"
  | "scopes"
  | "hiring-post-editor"
  | "applications-list"
  | "application-detail"
  | "employee-list"
  | "employee-detail"
  | "employee-form"
  | "salary-profile"
  | "payroll-hub"
  | "payroll-run-detail"
  | "payroll-advances"
  | "payroll-eos"
  | "hire-workflow"
  | "onboarding-create"
  | "onboarding-detail"
  | "termination-workflow"
  | "termination-create"
  | "termination-detail"
  | "hr-requests"
  | "hr-request-detail"
  | "audit-events"
  | "security-events"
  | "reports"
  | "tax-simulator"
  | "tax-codes"
  | "tax-profiles"
  | "tax-reports"
  | "tax-invoices"
  | "tax-submission-detail"
  | "settings"
  | "auth-policy"
  | "purchasing"
  | "purchasing-suppliers"
  | "purchase-orders"
  | "purchase-order-create"
  | "purchase-order-detail"
  | "purchase-order-editor"
  | "goods-receipt-create"
  | "goods-receipts"
  | "goods-receipt-detail"
  | "waste"
  | "waste-create"
  | "waste-detail"
  | "waste-editor"
  | "attendance"
  | "attendance-records"
  | "attendance-record-detail"
  | "attendance-shifts"
  | "attendance-shift-create"
  | "attendance-shift-editor"
  | "attendance-corrections"
  | "attendance-correction-detail"
  | "accounting"
  | "accounting-accounts"
  | "accounting-account-create"
  | "accounting-periods"
  | "accounting-period-create"
  | "accounting-journals"
  | "accounting-journal-create"
  | "accounting-journal-detail"
  | "accounting-ledger"
  | "accounting-reconciliation"
  | "notifications"
  | "notification-templates"
  | "notification-template-create"
  | "notification-template-detail"
  | "notification-template-editor"
  | "notification-template-preview"
  | "notification-send"
  | "notification-history"
  | "integrations"
  | "integration-accounts"
  | "integration-providers"
  | "integration-account-create"
  | "integration-account-editor"
  | "integration-health"
  | "integration-outbox"
  | "integration-outbox-detail"
  | "integration-inbox"
  | "integration-inbox-detail"
  | "integration-faults"
  | "platform-orders"
  | "platform-order-detail"
  | "platform-order-map"
  | "platform-order-reprocess"
  | "job-list"
  | "job-create"
  | "foundation"
  | "not-found";

export const routeById = new Map(
  routeRegistry.map((route) => [route.id, route]),
);
