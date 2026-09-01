import {
  Permission,
  type PermissionCode,
} from "@shared/permissions/permission-catalogue";
import {
  generatedOperationPath,
  type GeneratedOperationId,
} from "@shared/api/adapters/generated-operations";

export interface OpsModuleDefinition {
  readonly id: string;
  readonly family: string;
  readonly listPath: `/${string}`;
  readonly createPath: `/${string}`;
  readonly permission: PermissionCode;
  readonly titleEn: string;
  readonly titleAr: string;
  readonly createEn: string;
  readonly createAr: string;
  readonly actions: readonly string[];
  readonly extraLists?: readonly {
    readonly key: string;
    readonly path: `/${string}`;
    readonly titleEn: string;
    readonly titleAr: string;
  }[];
}

export const opsModules = Object.freeze({
  offers: module(
    "offers",
    "PROMOTION",
    "searchPromotionCampaigns",
    Permission.PromotionManage,
    "Offers and coupons",
    "العروض والكوبونات",
    ["simulate", "publish", "deactivate"],
    [extra("coupons", "searchPromotionCoupons", "Coupons", "الكوبونات")],
  ),
  loyalty: module(
    "loyalty",
    "LOYALTY_RULE",
    "searchLoyaltyRules",
    Permission.LoyaltyManage,
    "Loyalty and wallet",
    "الولاء والمحفظة",
    ["activate", "deactivate"],
    [extra("tiers", "listLoyaltyTiers", "Tiers", "المستويات")],
  ),
  blacklist: module(
    "blacklist",
    "BLACKLIST",
    "blacklistCases",
    Permission.BlacklistManage,
    "Customer blacklist",
    "القائمة السوداء",
    ["restore"],
  ),
  inventory: module(
    "inventory",
    "INVENTORY_ITEM",
    "searchInventoryItems",
    Permission.InventoryManage,
    "Inventory",
    "المخزون",
    [],
    [
      extra("locations", "searchStorageLocations", "Locations", "المواقع"),
      extra("balances", "getInventoryBalances", "Balances", "الأرصدة"),
      extra("movements", "searchStockMovements", "Movements", "الحركات"),
      extra("counts", "searchStockCounts", "Counts", "الجرد"),
    ],
  ),
  purchasing: module(
    "purchasing",
    "PURCHASE_ORDER",
    "searchPurchaseOrders",
    Permission.PurchasingManage,
    "Purchasing",
    "المشتريات",
    ["submit", "approve", "cancel"],
    [
      extra("suppliers", "searchSuppliers", "Suppliers", "الموردون"),
      extra("receipts", "searchGoodsReceipts", "Receipts", "الاستلام"),
    ],
  ),
  waste: module(
    "waste",
    "WASTE_EVENT",
    "searchWasteEvents",
    Permission.WasteManage,
    "Waste",
    "الهدر",
    ["approve", "reject"],
  ),
  accounting: module(
    "accounting",
    "JOURNAL_ENTRY",
    "searchJournalEntries",
    Permission.AccountingManage,
    "Accounting",
    "المحاسبة",
    ["post", "reverse"],
    [
      extra("accounts", "searchChartOfAccounts", "Accounts", "الحسابات"),
      extra("periods", "searchAccountingPeriods", "Periods", "الفترات"),
      extra("ledger", "getGeneralLedger", "Ledger", "دفتر الأستاذ"),
    ],
  ),
  payroll: module(
    "payroll",
    "PAYROLL_RUN",
    "searchPayrollRuns",
    Permission.PayrollManage,
    "Payroll",
    "الرواتب",
    ["calculate", "submit", "approve", "post"],
    [
      extra(
        "profiles",
        "searchSalaryProfiles",
        "Salary profiles",
        "ملفات الرواتب",
      ),
    ],
  ),
  attendance: module(
    "attendance",
    "ATTENDANCE_SHIFT",
    "searchAttendanceShifts",
    Permission.HrAttendanceManage,
    "Attendance",
    "الحضور",
    [],
    [
      extra("records", "searchAttendanceRecords", "Records", "السجلات"),
      extra(
        "corrections",
        "searchAttendanceCorrections",
        "Corrections",
        "التصحيحات",
      ),
    ],
  ),
  hire: module(
    "hire",
    "ONBOARDING",
    "listOnboardingCases",
    Permission.HrEmployeeManage,
    "Hire workflow",
    "مسار التعيين",
    ["activate"],
  ),
  termination: module(
    "termination",
    "TERMINATION",
    "listTerminationCases",
    Permission.HrEmployeeManage,
    "Termination",
    "إنهاء الخدمة",
    ["approve", "execute"],
  ),
  notifications: module(
    "notifications",
    "NOTIFICATION",
    "searchNotifications",
    Permission.NotificationSend,
    "Notifications",
    "الإشعارات",
    ["retry"],
    [extra("templates", "searchNotificationTemplates", "Templates", "القوالب")],
  ),
  integrations: module(
    "integrations",
    "INTEGRATION",
    "searchIntegrationAccounts",
    Permission.IntegrationManage,
    "Integrations",
    "التكاملات",
    [],
    [
      extra("providers", "searchIntegrationProviders", "Providers", "المزودون"),
      extra(
        "health",
        "getIntegrationProviderHealth",
        "Provider health",
        "صحة المزودين",
      ),
      extra("outbox", "searchIntegrationOutbox", "Outbox", "صندوق الصادر"),
      extra("inbox", "searchIntegrationInbox", "Inbox", "صندوق الوارد"),
    ],
  ),
  platformOrders: module(
    "platformOrders",
    "PLATFORM",
    "searchPlatformOrders",
    Permission.PlatformOrderManage,
    "Platform orders",
    "طلبات المنصات",
    ["map", "reprocess"],
  ),
  reports: module(
    "reports",
    "REPORT",
    "reportDefinitions",
    Permission.AnalyticsRead,
    "Reports",
    "التقارير",
    [],
  ),
  products: module(
    "products",
    "PRODUCT",
    "listProducts",
    Permission.ProductManage,
    "Products",
    "المنتجات",
    [],
  ),
  authPolicy: module(
    "authPolicy",
    "AUTH",
    "authPolicy",
    Permission.SecurityRead,
    "Authentication policy",
    "سياسة المصادقة",
    [],
  ),
} as const);

export type OpsModuleId = keyof typeof opsModules;

function extra(
  key: string,
  operationId: GeneratedOperationId,
  titleEn: string,
  titleAr: string,
) {
  return Object.freeze({
    key,
    path: generatedOperationPath(operationId),
    titleEn,
    titleAr,
  });
}

function module(
  id: string,
  family: string,
  listOperationId: GeneratedOperationId,
  permission: PermissionCode,
  titleEn: string,
  titleAr: string,
  actions: readonly string[],
  extraLists: OpsModuleDefinition["extraLists"] = [],
): OpsModuleDefinition {
  const listPath = generatedOperationPath(listOperationId);
  return Object.freeze({
    id,
    family,
    listPath,
    createPath: listPath,
    permission,
    titleEn,
    titleAr,
    createEn: `Create ${titleEn.toLowerCase()}`,
    createAr: `إنشاء ${titleAr}`,
    actions,
    extraLists,
  });
}
