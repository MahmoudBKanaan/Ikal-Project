import type {
  CurrentUserSession,
  SessionScope,
} from "@shared/auth/auth-contracts";

export interface NavigationItem {
  readonly id: string;
  readonly path: string;
  readonly label: Readonly<{ ar: string; en: string }>;
  readonly group: Readonly<{ ar: string; en: string }>;
  readonly featureFlag?: string;
  readonly anyPermission?: readonly string[];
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
  readonly anyPermission?: readonly string[];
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
    ["system.admin", "analytics.kpi.read", "orders.order.read"],
  ),
  item(
    "brand-selector",
    "/scope/brands",
    "Scope",
    "النطاق",
    "Brand selector",
    "اختيار العلامة",
    "brandSelector",
    ["brand.read"],
  ),
  item(
    "legal-entity-selector",
    "/scope/legal-entities",
    "Scope",
    "النطاق",
    "Legal entities",
    "الكيانات القانونية",
    "legalEntitySelector",
    ["legal_entity.read"],
  ),
  item(
    "branch-selector",
    "/scope/outlets",
    "Scope",
    "النطاق",
    "Outlets and kitchens",
    "الفروع والمطابخ",
    "branchSelector",
    ["outlet.read", "kitchen.read"],
  ),
  item(
    "menus",
    "/menus",
    "Operations",
    "العمليات",
    "Menus",
    "القوائم",
    "menuList",
    ["menu.read"],
  ),
  item(
    "modifiers",
    "/menu/modifiers",
    "Operations",
    "العمليات",
    "Modifiers",
    "الإضافات",
    "modifierEditor",
    ["menu.modifier.manage"],
  ),
  item(
    "offers",
    "/offers",
    "Operations",
    "العمليات",
    "Offers",
    "العروض",
    "offersEditor",
  ),
  item(
    "loyalty",
    "/loyalty",
    "Operations",
    "العمليات",
    "Loyalty",
    "الولاء",
    "loyalty",
    ["loyalty.account.read"],
  ),
  item(
    "orders",
    "/orders",
    "Operations",
    "العمليات",
    "Orders",
    "الطلبات",
    "ordersBoard",
    ["orders.order.read"],
  ),
  item(
    "delivery",
    "/delivery",
    "Operations",
    "العمليات",
    "Delivery",
    "التوصيل",
    "deliveryOrchestration",
    ["delivery.task.read"],
  ),
  item(
    "customers",
    "/customers",
    "People",
    "الأشخاص",
    "Customers",
    "العملاء",
    "customerList",
    ["customer.read", "crm.customer.read"],
  ),
  item(
    "blacklist",
    "/customers/blacklist",
    "People",
    "الأشخاص",
    "Blacklist",
    "القائمة السوداء",
    "blacklist",
  ),
  item(
    "complaints",
    "/complaints",
    "People",
    "الأشخاص",
    "Complaints",
    "الشكاوى",
    "complaints",
    ["complaint.read"],
  ),
  item(
    "applications",
    "/recruitment/applications",
    "People",
    "الأشخاص",
    "Applications",
    "طلبات التوظيف",
    "applicationsList",
    ["recruitment.application.read"],
  ),
  item(
    "employees",
    "/hr/employees",
    "People",
    "الأشخاص",
    "Employees",
    "الموظفون",
    "employeeList",
    ["hr.employee.read"],
  ),
  item(
    "hire",
    "/hr/hire",
    "People",
    "الأشخاص",
    "Hire workflow",
    "مسار التعيين",
    "hireWorkflow",
    ["hr.employee.manage"],
  ),
  item(
    "hr-requests",
    "/hr/requests",
    "People",
    "الأشخاص",
    "HR requests",
    "طلبات الموارد البشرية",
    "hrRequests",
    ["hr.request.read"],
  ),
  item(
    "content",
    "/content",
    "Management",
    "الإدارة",
    "Public content",
    "المحتوى العام",
    "publicContentEditor",
    ["content.manage"],
  ),
  item(
    "brands",
    "/brands",
    "Management",
    "الإدارة",
    "Brands",
    "العلامات التجارية",
    "brandsManagement",
    ["brand.read"],
  ),
  item(
    "storage",
    "/storage-locations",
    "Management",
    "الإدارة",
    "Storage locations",
    "مواقع التخزين",
    "inventory",
    ["inventory.location.read"],
  ),
  item(
    "users",
    "/security/users",
    "Security",
    "الأمان",
    "Users",
    "المستخدمون",
    "usersManagement",
    ["security.user.read"],
  ),
  item(
    "roles",
    "/security/roles",
    "Security",
    "الأمان",
    "Roles",
    "الأدوار",
    "rolesManagement",
    ["security.role.read"],
  ),
  item(
    "scopes",
    "/security/scopes",
    "Security",
    "الأمان",
    "Permission scopes",
    "نطاقات الصلاحيات",
    "scopesManagement",
    ["security.scope.read"],
  ),
  item(
    "audit",
    "/audit/events",
    "Security",
    "الأمان",
    "Audit events",
    "سجل التدقيق",
    "auditEvents",
    ["audit.read"],
  ),
  item(
    "security-events",
    "/audit/security-events",
    "Security",
    "الأمان",
    "Security events",
    "أحداث الأمان",
    "securityEvents",
    ["audit.security.read", "audit.security_event.read"],
  ),
  item(
    "reports",
    "/reports",
    "System",
    "النظام",
    "Reports",
    "التقارير",
    "reports",
    ["analytics.kpi.read", "analytics.executive.read"],
  ),
  item(
    "settings",
    "/settings",
    "System",
    "النظام",
    "Settings",
    "الإعدادات",
    "settings",
    ["config.read"],
  ),
]);

export function buildNavigationItems(
  flags: Readonly<Record<string, boolean>>,
  session: CurrentUserSession | null,
): readonly NavigationItem[] {
  if (session?.status !== "ACTIVE") return Object.freeze([]);
  const permissions = new Set(session.effectivePermissions);
  return Object.freeze(
    definitions
      .filter(({ flag }) => flag === undefined || flags[flag] === true)
      .filter(
        ({ anyPermission }) =>
          anyPermission === undefined ||
          anyPermission.some((permission) => permissions.has(permission)),
      )
      .map(({ id, path, label, group, flag, anyPermission }) => ({
        id,
        path,
        label,
        group,
        ...(flag === undefined ? {} : { featureFlag: flag }),
        ...(anyPermission === undefined ? {} : { anyPermission }),
        supportedScopes: supportedScopesFor(path),
        breadcrumbs: Object.freeze({
          en: Object.freeze(["Home", label.en]),
          ar: Object.freeze(["الرئيسية", label.ar]),
        }),
      })),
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

function supportedScopesFor(path: string): readonly SessionScope["type"][] {
  if (path.startsWith("/security/")) return Object.freeze(["IKAL_COMPANY"]);
  if (path.startsWith("/scope/"))
    return Object.freeze([
      "IKAL_COMPANY",
      "LEGAL_ENTITY",
      "BRAND",
      "OUTLET",
      "KITCHEN",
    ]);
  return Object.freeze([
    "IKAL_COMPANY",
    "LEGAL_ENTITY",
    "BRAND",
    "OUTLET",
    "KITCHEN",
    "DEPARTMENT",
    "SALES_CHANNEL",
    "SELF",
  ]);
}

function item(
  id: string,
  path: string,
  groupEn: string,
  groupAr: string,
  labelEn: string,
  labelAr: string,
  flag?: string,
  anyPermission?: readonly string[],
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
