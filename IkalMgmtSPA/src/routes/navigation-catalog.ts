import {
  Permission,
  type PermissionCode,
} from "@shared/permissions/permission-catalogue";
import type {
  CurrentUserSession,
  SessionScope,
} from "@shared/auth/auth-contracts";
import { matchRoute } from "./route-config";
import { routeIsPermitted } from "./route-access";

export interface NavigationItem {
  readonly id: string;
  readonly path: string;
  readonly label: Readonly<{ ar: string; en: string }>;
  readonly group: Readonly<{ ar: string; en: string }>;
  readonly featureFlag?: string;
  readonly anyPermission?: readonly PermissionCode[];
  readonly supportedScopes: readonly SessionScope["type"][];
  readonly breadcrumbs: Readonly<{
    ar: readonly string[];
    en: readonly string[];
  }>;
}

interface NavigationDefinition extends Pick<
  NavigationItem,
  "id" | "path" | "label" | "group"
> {
  readonly flag?: string;
  readonly anyPermission?: readonly PermissionCode[];
}

const definitions: readonly NavigationDefinition[] = Object.freeze([
  item(
    "dashboard",
    "/dashboard",
    "Overview",
    "نظرة عامة",
    "Dashboard",
    "لوحة التحكم",
    "dashboardAggregate",
    [
      Permission.SystemAdmin,
      Permission.AnalyticsKpiRead,
      Permission.OrdersOrderRead,
    ],
  ),
  item(
    "legal-entity-selector",
    "/scope/legal-entities",
    "Scope",
    "النطاق",
    "Legal entities",
    "الكيانات القانونية",
    "legalEntitySelector",
    [Permission.LegalEntityRead],
  ),
  item(
    "brand-selector",
    "/scope/brands",
    "Scope",
    "النطاق",
    "Brand selector",
    "اختيار العلامة",
    "brandSelector",
    [Permission.BrandRead],
  ),
  item(
    "branch-selector",
    "/scope/outlets",
    "Scope",
    "النطاق",
    "Branches",
    "الفروع",
    "branchSelector",
    [Permission.OutletRead, Permission.KitchenRead],
  ),
  item(
    "menus",
    "/menus",
    "Operations",
    "العمليات",
    "Menus",
    "القوائم",
    "menuList",
    [Permission.MenuRead],
  ),
  item(
    "modifiers",
    "/menu/modifiers",
    "Operations",
    "العمليات",
    "Modifiers",
    "الإضافات",
    "modifierEditor",
    [Permission.MenuModifierManage],
  ),
  item(
    "orders",
    "/orders",
    "Operations",
    "العمليات",
    "Orders",
    "الطلبات",
    "ordersBoard",
    [Permission.OrdersOrderRead],
  ),
  item(
    "offers",
    "/marketing/offers",
    "Operations",
    "العمليات",
    "Offers",
    "العروض",
    "offersEditor",
    [Permission.PromotionManage, Permission.PromotionRead],
  ),
  item(
    "loyalty",
    "/marketing/loyalty",
    "Operations",
    "العمليات",
    "Loyalty",
    "الولاء",
    "loyalty",
    [Permission.LoyaltyAccountRead, Permission.LoyaltyManage],
  ),
  item(
    "delivery",
    "/delivery",
    "Operations",
    "العمليات",
    "Delivery",
    "التوصيل",
    "deliveryOrchestration",
    [Permission.DeliveryRead, Permission.DeliveryManage],
  ),
  item(
    "platform-orders",
    "/platform-orders",
    "Operations",
    "العمليات",
    "Platform orders",
    "طلبات المنصات",
    "platformOrders",
    [Permission.PlatformOrderManage],
  ),
  item(
    "customers",
    "/customers",
    "People",
    "الأشخاص",
    "Customers",
    "العملاء",
    "customerList",
    [Permission.CustomerRead],
  ),
  item(
    "blacklist",
    "/customers/blacklist",
    "People",
    "الأشخاص",
    "Blacklist",
    "القائمة السوداء",
    "blacklist",
    [Permission.BlacklistManage, Permission.CustomerManage],
  ),
  item(
    "complaints",
    "/complaints",
    "People",
    "الأشخاص",
    "Complaints",
    "الشكاوى",
    "complaints",
    [Permission.ComplaintRead],
  ),
  item(
    "applications",
    "/recruitment/applications",
    "People",
    "الأشخاص",
    "Applications",
    "طلبات التوظيف",
    "applicationsList",
    [Permission.RecruitmentApplicationRead],
  ),
  item(
    "employees",
    "/hr/employees",
    "People",
    "الأشخاص",
    "Employees",
    "الموظفون",
    "employeeList",
    [Permission.HrEmployeeRead],
  ),
  item(
    "hire",
    "/hr/onboarding",
    "People",
    "الأشخاص",
    "Hire workflow",
    "مسار التعيين",
    "hireWorkflow",
    [Permission.HrEmployeeManage],
  ),
  item(
    "hr-requests",
    "/hr/requests",
    "People",
    "الأشخاص",
    "HR requests",
    "طلبات الموارد البشرية",
    "hrRequests",
    [Permission.HrRequestRead],
  ),
  item(
    "ikal-content",
    "/content/ikal",
    "Management",
    "الإدارة",
    "Ikal Content",
    "محتوى إيكال",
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
  item(
    "luqma-content",
    "/content/luqma",
    "Management",
    "الإدارة",
    "Luqma Content",
    "محتوى لقمة",
    "publicContentEditor",
    [Permission.ContentManage],
  ),
  item(
    "brands",
    "/brands",
    "Management",
    "الإدارة",
    "Brands",
    "العلامات التجارية",
    "brandsManagement",
    [Permission.BrandRead],
  ),
  item(
    "legal-entities-management",
    "/brands/legal-entities",
    "Management",
    "الإدارة",
    "Legal entities",
    "الكيانات القانونية",
    "legalEntitiesManagement",
    [Permission.LegalEntityRead],
  ),
  item(
    "outlets-management",
    "/brands/outlets",
    "Management",
    "الإدارة",
    "Outlets",
    "الفروع",
    "outletsManagement",
    [Permission.OutletRead],
  ),
  item(
    "kitchens-management",
    "/brands/kitchens",
    "Management",
    "الإدارة",
    "Kitchens",
    "المطابخ",
    "kitchensManagement",
    [Permission.KitchenRead],
  ),
  item(
    "storage",
    "/inventory",
    "Management",
    "الإدارة",
    "Inventory",
    "المخزون",
    "inventory",
    [Permission.InventoryRead],
  ),
  item(
    "purchasing",
    "/purchasing",
    "Management",
    "الإدارة",
    "Purchasing",
    "المشتريات",
    "purchasing",
    [Permission.PurchasingManage],
  ),
  item(
    "waste",
    "/inventory/waste",
    "Management",
    "الإدارة",
    "Waste",
    "الهدر",
    "waste",
    [Permission.WasteManage],
  ),
  item(
    "jobs",
    "/recruitment/jobs",
    "People",
    "الأشخاص",
    "Job posts",
    "الوظائف",
    "hiringPostEditor",
    [Permission.RecruitmentJobManage],
  ),
  item(
    "attendance",
    "/hr/attendance",
    "People",
    "الأشخاص",
    "Attendance",
    "الحضور",
    "attendance",
    [Permission.HrAttendanceManage],
  ),
  item(
    "payroll",
    "/payroll",
    "People",
    "الأشخاص",
    "Payroll",
    "الرواتب",
    "payroll",
    [Permission.PayrollManage, Permission.PayrollApprove],
  ),
  item(
    "accounting",
    "/finance/accounting",
    "Management",
    "الإدارة",
    "Accounting",
    "المحاسبة",
    "accounting",
    [Permission.AccountingManage],
  ),
  item(
    "notifications",
    "/notifications",
    "System",
    "النظام",
    "Notifications",
    "الإشعارات",
    "notifications",
    [
      Permission.NotificationSend,
      Permission.NotificationManage,
      Permission.NotificationRead,
    ],
  ),
  item(
    "integrations",
    "/integrations",
    "System",
    "النظام",
    "Integrations",
    "التكاملات",
    "integrations",
    [Permission.IntegrationManage],
  ),
  item(
    "scopes",
    "/security/scopes",
    "Security",
    "الأمان",
    "Permission scopes",
    "نطاقات الصلاحيات",
    "scopesManagement",
    [Permission.SecurityScopeRead],
  ),
  item(
    "roles",
    "/security/roles",
    "Security",
    "الأمان",
    "Roles",
    "الأدوار",
    "rolesManagement",
    [Permission.SecurityRoleRead],
  ),
  item(
    "users",
    "/security/users",
    "Security",
    "الأمان",
    "Users",
    "المستخدمون",
    "usersManagement",
    [Permission.SecurityUserRead],
  ),
  item(
    "auth-policy",
    "/settings/security/authentication",
    "Security",
    "الأمان",
    "Authentication policy",
    "سياسة المصادقة",
    "authPolicy",
    [Permission.SecurityRead, Permission.SecurityRoleRead],
  ),
  item(
    "audit",
    "/audit/events",
    "Security",
    "الأمان",
    "Audit events",
    "سجل التدقيق",
    "auditEvents",
    [Permission.AuditRead],
  ),
  item(
    "security-events",
    "/audit/security-events",
    "Security",
    "الأمان",
    "Security events",
    "أحداث الأمان",
    "securityEvents",
    [Permission.AuditSecurityRead],
  ),
  item(
    "tax-simulator",
    "/finance/tax",
    "Management",
    "الإدارة",
    "Tax / ZATCA simulator",
    "محاكاة الزكاة والضريبة",
    "taxSimulator",
    [Permission.VatRead, Permission.ZatcaManage],
  ),
  item(
    "reports",
    "/reports",
    "System",
    "النظام",
    "Reports",
    "التقارير",
    "reports",
    [Permission.AnalyticsKpiRead, Permission.AnalyticsExecutiveRead],
  ),
  item(
    "settings",
    "/settings",
    "System",
    "النظام",
    "Settings",
    "الإعدادات",
    "settings",
    [Permission.ConfigRead],
  ),
]);

export function buildNavigationItems(
  flags: Readonly<Record<string, boolean>>,
  session: CurrentUserSession | null,
): readonly NavigationItem[] {
  if (session?.status !== "ACTIVE") return Object.freeze([]);
  return Object.freeze(
    definitions.flatMap(({ id, path, label, group }) => {
      const route = matchRoute(path);
      if (route === null || !routeIsPermitted(route, session, flags)) return [];
      const navigationItem: NavigationItem = {
        id,
        path: route.path,
        label,
        group,
        ...(route.capability === null ? {} : { featureFlag: route.capability }),
        ...(route.anyPermission.length === 0
          ? {}
          : { anyPermission: route.anyPermission }),
        supportedScopes: route.scopes,
        breadcrumbs: route.breadcrumbs,
      };
      return [navigationItem];
    }),
  );
}

export function activeNavigationItem(
  items: readonly NavigationItem[],
  pathname: string,
): NavigationItem | null {
  return (
    [...items]
      .sort((left, right) => right.path.length - left.path.length)
      .find(
        (item) =>
          pathname === item.path ||
          (item.path !== "/" && pathname.startsWith(`${item.path}/`)),
      ) ?? null
  );
}

function item(
  id: string,
  path: string,
  groupEn: string,
  groupAr: string,
  labelEn: string,
  labelAr: string,
  flag?: string,
  anyPermission?: readonly PermissionCode[],
): NavigationDefinition {
  return Object.freeze({
    id,
    path,
    group: Object.freeze({ en: groupEn, ar: groupAr }),
    label: Object.freeze({ en: labelEn, ar: labelAr }),
    ...(flag === undefined ? {} : { flag }),
    ...(anyPermission === undefined ? {} : { anyPermission }),
  });
}
