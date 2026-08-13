import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const brandsManagementPermissions = Object.freeze({
  read: "brand.read",
  manage: "brand.manage",
  outletRead: "outlet.read",
  kitchenRead: "kitchen.read",
});

export const brandsManagementPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  payloadsAllowedInUrlsLogsOrAnalytics: false,
  fixturesMayContainRealData: false,
  clearOnLogoutOrScopeChange: true,
});

export const brandsManagementDisplayPolicy = Object.freeze({
  timeZone: "not-applicable-no-instant-field",
  currency: "not-applicable-no-money-field",
  bidiIsolation: true,
});

export function brandsManagementAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayRead: permissions.has(brandsManagementPermissions.read),
    mayManage: permissions.has(brandsManagementPermissions.manage),
    mayReadOutlets: permissions.has(brandsManagementPermissions.outletRead),
    mayReadKitchens: permissions.has(brandsManagementPermissions.kitchenRead),
  });
}

const types = [
  "DRIVE_THROUGH_CAFE",
  "TRADITIONAL_KITCHEN",
  "CASUAL_FAST_FOOD",
  "ONLINE_ORDERING_RESTAURANT",
  "GENERAL_RESTAURANT",
  "RESTAURANT",
  "CLOUD",
] as const;
const positions = ["CORE", "VALUE", "PREMIUM"] as const;
const statuses = ["ACTIVE", "INACTIVE"] as const;

export interface ManagedBrand {
  readonly id: string;
  readonly companyId: string;
  readonly legalEntityId: string | null;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly code: string;
  readonly type: (typeof types)[number];
  readonly positioning: (typeof positions)[number] | null;
  readonly description: Readonly<{ ar: string | null; en: string | null }>;
  readonly status: (typeof statuses)[number];
}

export type BrandsManagementState =
  | { readonly kind: "loading" }
  | { readonly kind: "empty" }
  | { readonly kind: "filtered-empty" }
  | { readonly kind: "permission-limited" }
  | { readonly kind: "validation" }
  | { readonly kind: "conflict" }
  | { readonly kind: "rate-limited" }
  | { readonly kind: "integration-error" }
  | { readonly kind: "offline" }
  | { readonly kind: "disabled" }
  | { readonly kind: "submitting" }
  | { readonly kind: "not-found" }
  | { readonly kind: "success"; readonly brands: readonly ManagedBrand[] };

export function adaptManagedBrand(value: unknown): ManagedBrand {
  if (!record(value)) throw new Error("Invalid brand");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    companyId: uuid(value["ikalCompanyId"], "ikalCompanyId"),
    legalEntityId:
      value["legalEntityId"] == null
        ? null
        : uuid(value["legalEntityId"], "legalEntityId"),
    name: Object.freeze({
      ar: text(value["nameAr"], "nameAr"),
      en: text(value["nameEn"], "nameEn"),
    }),
    code: text(value["brandCode"], "brandCode"),
    type: enumValue(value["brandType"], types, "brandType"),
    positioning:
      value["positioning"] == null
        ? null
        : enumValue(value["positioning"], positions, "positioning"),
    description: Object.freeze({
      ar:
        value["descriptionAr"] == null
          ? null
          : text(value["descriptionAr"], "descriptionAr"),
      en:
        value["descriptionEn"] == null
          ? null
          : text(value["descriptionEn"], "descriptionEn"),
    }),
    status: enumValue(value["status"], statuses, "status"),
  });
}

export function brandsManagementQueryKey(scope: CurrentScope) {
  return [
    "brands",
    "management",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ] as const;
}
function record(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}
function text(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new Error(`Invalid ${field}`);
  return value;
}
function uuid(value: unknown, field: string): string {
  const result = text(value, field);
  if (
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
      result,
    )
  )
    throw new Error(`Invalid ${field}`);
  return result;
}
function enumValue<T extends string>(
  value: unknown,
  allowed: readonly T[],
  field: string,
): T {
  if (typeof value !== "string" || !allowed.includes(value as T))
    throw new Error(`Invalid ${field}`);
  return value as T;
}
