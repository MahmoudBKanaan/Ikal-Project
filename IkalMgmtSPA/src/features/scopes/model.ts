import { Permission } from "@shared/permissions/permission-catalogue";
import {
  generatedScopeTypes,
  isScopeResourceId,
  isScopeType,
  Scope,
  type ScopeType,
} from "@shared/scope/scope-catalogue";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const scopesPermissions = Object.freeze({
  read: Permission.SecurityScopeRead,
  manage: Permission.SecurityScopeManage,
  userRead: Permission.SecurityUserRead,
});

export function scopesAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayRead: permissions.has(scopesPermissions.read),
    mayManage: permissions.has(scopesPermissions.manage),
    mayReadUsers: permissions.has(scopesPermissions.userRead),
  });
}

export interface AccessScopeListItem {
  readonly accessScopeId: string;
  readonly companyId: string;
  readonly scopeType: ScopeType;
  readonly targetId: string;
  readonly name: Readonly<{ en: string; ar: string | null }>;
}

export interface ScopeTypeDetails {
  readonly type: ScopeType;
  readonly label: string;
  readonly targetLabel: string;
  readonly description: string;
  readonly assignmentMode: "IDENTITY_DERIVED" | "EXPLICIT";
}

const scopeTypeCopy: Readonly<
  Record<
    ScopeType,
    Readonly<{
      en: readonly [string, string, string];
      ar: readonly [string, string, string];
      assignmentMode: ScopeTypeDetails["assignmentMode"];
    }>
  >
> = Object.freeze({
  IKAL_COMPANY: {
    en: [
      "Ikal company",
      "Company identifier",
      "The authenticated tenant boundary. It does not grant access to legal entities, brands, or locations.",
    ],
    ar: [
      "شركة إكال",
      "معرّف الشركة",
      "حد المستأجر المأخوذ من هوية المستخدم. لا يمنح الوصول إلى الكيانات القانونية أو العلامات أو المواقع.",
    ],
    assignmentMode: "IDENTITY_DERIVED",
  },
  LEGAL_ENTITY: {
    en: [
      "Legal entity",
      "Legal-entity identifier",
      "Exact legal, tax, payroll, and official-document ownership context.",
    ],
    ar: [
      "الكيان القانوني",
      "معرّف الكيان القانوني",
      "سياق مطابق للملكية القانونية والضريبية والرواتب والمستندات الرسمية.",
    ],
    assignmentMode: "EXPLICIT",
  },
  BRAND: {
    en: [
      "Brand",
      "Brand identifier",
      "Exact brand context. It does not grant access to the brand's outlets or kitchens.",
    ],
    ar: [
      "العلامة التجارية",
      "معرّف العلامة التجارية",
      "سياق مطابق للعلامة. لا يمنح الوصول إلى منافذها أو مطابخها.",
    ],
    assignmentMode: "EXPLICIT",
  },
  OUTLET: {
    en: [
      "Outlet",
      "Outlet identifier",
      "Exact physical branch, drive-through, pickup point, or cloud-kitchen location.",
    ],
    ar: [
      "المنفذ",
      "معرّف المنفذ",
      "موقع مطابق لفرع فعلي أو خدمة سيارات أو نقطة استلام أو مطبخ سحابي.",
    ],
    assignmentMode: "EXPLICIT",
  },
  KITCHEN: {
    en: [
      "Kitchen",
      "Kitchen identifier",
      "Exact preparation location and operational-routing context.",
    ],
    ar: ["المطبخ", "معرّف المطبخ", "موقع تحضير وسياق توجيه تشغيلي مطابق."],
    assignmentMode: "EXPLICIT",
  },
  DEPARTMENT: {
    en: [
      "Department",
      "Department identifier",
      "Exact organization and HR department context.",
    ],
    ar: ["القسم", "معرّف القسم", "سياق مطابق لقسم تنظيمي وموارد بشرية."],
    assignmentMode: "EXPLICIT",
  },
  SALES_CHANNEL: {
    en: [
      "Sales channel",
      "Sales-channel identifier",
      "Exact mobile, in-branch, drive-through, platform, phone, or WhatsApp channel.",
    ],
    ar: [
      "قناة المبيعات",
      "معرّف قناة المبيعات",
      "قناة مطابقة للتطبيق أو الفرع أو السيارات أو المنصة أو الهاتف أو واتساب.",
    ],
    assignmentMode: "EXPLICIT",
  },
  SELF: {
    en: [
      "Self",
      "User identifier",
      "The authenticated user's own identity only. It cannot be delegated to another user.",
    ],
    ar: [
      "الذات",
      "معرّف المستخدم",
      "هوية المستخدم المصادق عليه فقط. لا يمكن تفويضها إلى مستخدم آخر.",
    ],
    assignmentMode: "IDENTITY_DERIVED",
  },
});

export function scopeTypeDetails(
  type: ScopeType,
  locale: "ar" | "en",
): ScopeTypeDetails {
  const copy = scopeTypeCopy[type];
  const [label, targetLabel, description] = copy[locale];
  return Object.freeze({
    type,
    label,
    targetLabel,
    description,
    assignmentMode: copy.assignmentMode,
  });
}

export function supportedScopeTypeDetails(locale: "ar" | "en") {
  return Object.freeze(
    generatedScopeTypes.map((type) => scopeTypeDetails(type, locale)),
  );
}

export interface EffectiveScopeProjection {
  readonly userId: string;
  readonly resolvedScopes: readonly {
    readonly type: ScopeType;
    readonly resourceId: string;
  }[];
}

export function hasExactEffectiveScope(
  access: EffectiveScopeProjection | null,
  userId: string | null,
  item: AccessScopeListItem,
): boolean {
  if (access === null || userId === null || access.userId !== userId)
    return false;
  return access.resolvedScopes.some(
    (scope) =>
      scope.type === item.scopeType && scope.resourceId === item.targetId,
  );
}

export function isExplicitlyAssignableScope(type: ScopeType): boolean {
  return type !== Scope.IkalCompany && type !== Scope.Self;
}

export function adaptAccessScopeListItem(value: unknown): AccessScopeListItem {
  if (!record(value)) throw new Error("Invalid access scope");
  return Object.freeze({
    accessScopeId: uuid(value["id"], "id"),
    companyId: uuid(value["ikalCompanyId"], "ikalCompanyId"),
    scopeType: parseScopeType(value["scopeType"]),
    targetId: uuid(value["scopeId"], "scopeId"),
    name: Object.freeze({
      en: text(value["nameEn"], "nameEn"),
      ar: optionalText(value["nameAr"], "nameAr"),
    }),
  });
}

export function scopesQueryKey(scope: CurrentScope, query = "") {
  return [
    "security",
    "scopes",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    query.trim(),
  ] as const;
}

export const scopesContract = Object.freeze({
  catalogue: true,
  bilingualLabels: true,
  allEightScopeTypes: true,
  typeSpecificDetails: true,
  serverSearch: true,
  exactScopeSemantics: true,
  implicitParentInheritance: false,
  assignedUsers: false,
  roleSelector: false,
  removeAssignment: true,
  effectiveAccessPreview: true,
  auditedSaveProjection: false,
});

export const scopesPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  payloadsAllowedInUrlsLogsOrAnalytics: false,
  screenshotsMayContainRealAssignments: false,
  realAssignmentsInFixtures: false,
  clearOnLogoutOrScopeChange: true,
});

export const scopesDisplayPolicy = Object.freeze({
  directionSource: "locale-and-backend-meta",
  bidiIsolation: true,
  timeZone: "Asia/Riyadh",
  instantSource: "backend-only",
  currency: "not-applicable-no-money-field",
});

export type ScopesState =
  | { readonly kind: "loading" }
  | { readonly kind: "empty" }
  | { readonly kind: "filtered-empty" }
  | { readonly kind: "disabled" }
  | { readonly kind: "permission-limited" }
  | { readonly kind: "validation" }
  | { readonly kind: "conflict" }
  | { readonly kind: "rate-limited" }
  | { readonly kind: "integration-error" }
  | { readonly kind: "offline" }
  | { readonly kind: "submitting" }
  | { readonly kind: "not-found" }
  | {
      readonly kind: "success";
      readonly scopes: readonly AccessScopeListItem[];
    };

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function text(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new Error(`Invalid ${field}`);
  return value;
}

function optionalText(value: unknown, field: string): string | null {
  return value == null ? null : text(value, field);
}

function uuid(value: unknown, field: string): string {
  const result = text(value, field);
  if (!isScopeResourceId(result)) throw new Error(`Invalid ${field}`);
  return result;
}

function parseScopeType(value: unknown): ScopeType {
  if (typeof value !== "string" || !isScopeType(value))
    throw new Error("Invalid scopeType");
  return value;
}
