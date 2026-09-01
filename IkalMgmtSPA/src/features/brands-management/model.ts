import { Permission } from "@shared/permissions/permission-catalogue";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const brandsManagementPermissions = Object.freeze({
  read: Permission.BrandRead,
  manage: Permission.BrandManage,
  outletRead: Permission.OutletRead,
  kitchenRead: Permission.KitchenRead,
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

export interface ManagedBrandSummary {
  readonly id: string;
  readonly companyId: string;
  readonly legalEntityId: string | null;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly code: string;
  readonly status: (typeof statuses)[number];
}

/**
 * Adapts the selector-safe projection returned by the brands search endpoint.
 * Full editable fields are deliberately loaded from GET /brands/{id}.
 */
export function adaptManagedBrandSummary(value: unknown): ManagedBrandSummary {
  if (!record(value)) throw new Error("Invalid brand summary");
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
    status: enumValue(value["status"], statuses, "status"),
  });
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

export interface ManagedBrandContact {
  readonly id: string | null;
  readonly brandId: string;
  readonly brandCode: string;
  readonly phone: string | null;
  readonly email: string | null;
  readonly googleMapsUrl: string | null;
  readonly instagramUrl: string | null;
  readonly tiktokUrl: string | null;
  readonly snapchatUrl: string | null;
  readonly imageUrl: string | null;
  readonly whatsappUrl: string | null;
  readonly version: number | null;
}

export interface ManagedBrandDestination {
  readonly id: string;
  readonly brandId: string;
  readonly destinationType:
    "WEBSITE" | "APP_DEEP_LINK" | "PUBLIC_SPA" | "SOCIAL" | "OTHER";
  readonly url: string;
  readonly labelEn: string;
  readonly labelAr: string;
  readonly sortOrder: number;
  readonly status: "ACTIVE" | "INACTIVE";
  readonly version: number;
}

export function adaptBrandDestination(value: unknown): ManagedBrandDestination {
  if (!record(value)) throw new Error("Invalid brand destination");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    brandId: uuid(value["brandId"], "brandId"),
    destinationType: enumValue(
      value["destinationType"],
      ["WEBSITE", "APP_DEEP_LINK", "PUBLIC_SPA", "SOCIAL", "OTHER"] as const,
      "destinationType",
    ),
    url: text(value["url"], "url"),
    labelEn: text(value["labelEn"], "labelEn"),
    labelAr: text(value["labelAr"], "labelAr"),
    sortOrder: requireNonNegativeInt(value["sortOrder"]),
    status: enumValue(value["status"], statuses, "status"),
    version: requireNonNegativeInt(value["version"]),
  });
}

export function isAllowedBrandDestinationUrl(
  type: ManagedBrandDestination["destinationType"],
  value: string,
) {
  try {
    const url = new URL(value.trim());
    return (
      !url.username &&
      !url.password &&
      (url.protocol === "https:" ||
        (type === "APP_DEEP_LINK" && url.protocol === "ikal:"))
    );
  } catch {
    return false;
  }
}

export function adaptBrandContact(value: unknown): ManagedBrandContact {
  if (!record(value)) throw new Error("Invalid brand contact");
  return Object.freeze({
    id: value["id"] == null ? null : uuid(value["id"], "id"),
    brandId: uuid(value["brandId"], "brandId"),
    brandCode: text(value["brandCode"], "brandCode"),
    phone: optionalText(value["phone"], "phone"),
    email: optionalText(value["email"], "email"),
    googleMapsUrl: optionalText(value["googleMapsUrl"], "googleMapsUrl"),
    instagramUrl: optionalText(value["instagramUrl"], "instagramUrl"),
    tiktokUrl: optionalText(value["tiktokUrl"], "tiktokUrl"),
    snapchatUrl: optionalText(value["snapchatUrl"], "snapchatUrl"),
    imageUrl: optionalText(value["imageUrl"], "imageUrl"),
    whatsappUrl: optionalText(value["whatsappUrl"], "whatsappUrl"),
    version:
      value["version"] == null ? null : requireNonNegativeInt(value["version"]),
  });
}

export interface BrandContactDraft {
  readonly phone: string;
  readonly email: string;
  readonly googleMapsUrl: string;
  readonly instagramUrl: string;
  readonly tiktokUrl: string;
  readonly snapchatUrl: string;
  readonly imageUrl?: string;
  readonly whatsappUrl?: string;
}

export function validateBrandContactDraft(draft: BrandContactDraft) {
  if (draft.phone.trim() && !/^\+966[1-9][0-9]{8}$/u.test(draft.phone.trim())) {
    return "phone";
  }
  if (
    draft.email.trim() &&
    !/^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,24}$/u.test(
      draft.email.trim(),
    )
  ) {
    return "email";
  }
  if (
    draft.googleMapsUrl.trim() &&
    !allowedHttpsUrl(
      draft.googleMapsUrl,
      ["www.google.com", "maps.google.com", "maps.app.goo.gl"],
      true,
    )
  ) {
    return "googleMapsUrl";
  }
  if (
    draft.instagramUrl.trim() &&
    !allowedHttpsUrl(draft.instagramUrl, ["instagram.com", "www.instagram.com"])
  ) {
    return "instagramUrl";
  }
  if (
    draft.tiktokUrl.trim() &&
    !allowedHttpsUrl(draft.tiktokUrl, [
      "tiktok.com",
      "www.tiktok.com",
      "vm.tiktok.com",
    ])
  ) {
    return "tiktokUrl";
  }
  if (
    draft.snapchatUrl.trim() &&
    !allowedHttpsUrl(draft.snapchatUrl, ["snapchat.com", "www.snapchat.com"])
  ) {
    return "snapchatUrl";
  }
  if (
    draft.imageUrl?.trim() &&
    !/^\/catalog\/v1\/brands\/[a-z0-9_-]+\.webp$/u.test(
      draft.imageUrl.trim(),
    ) &&
    !isGeneralHttpsUrl(draft.imageUrl)
  ) {
    return "imageUrl";
  }
  if (
    draft.whatsappUrl?.trim() &&
    !allowedHttpsUrl(draft.whatsappUrl, ["wa.me", "api.whatsapp.com"])
  ) {
    return "whatsappUrl";
  }
  return null;
}
function isGeneralHttpsUrl(value: string) {
  try {
    const url = new URL(value.trim());
    return url.protocol === "https:" && !url.username && !url.password;
  } catch {
    return false;
  }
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
function optionalText(value: unknown, field: string): string | null {
  if (value == null) return null;
  return text(value, field);
}
function requireNonNegativeInt(value: unknown): number {
  if (typeof value !== "number" || !Number.isInteger(value) || value < 0) {
    throw new Error("Invalid version");
  }
  return value;
}
function allowedHttpsUrl(
  value: string,
  hosts: readonly string[],
  mapsPath = false,
) {
  try {
    const url = new URL(value.trim());
    if (url.protocol !== "https:" || url.username || url.password) return false;
    if (!hosts.includes(url.hostname.toLowerCase())) return false;
    if (
      mapsPath &&
      url.hostname.endsWith("google.com") &&
      !url.pathname.startsWith("/maps")
    ) {
      return false;
    }
    return true;
  } catch {
    return false;
  }
}
function uuid(value: unknown, field: string): string {
  const result = text(value, field);
  if (
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/iu.test(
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
