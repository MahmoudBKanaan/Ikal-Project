import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const brandReadPermission = "brand.read";

export interface BrandListDto {
  readonly id: string;
  readonly ikalCompanyId: string;
  readonly legalEntityId: string | null;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly brandCode: string;
  readonly brandType: string;
  readonly positioning: string;
  readonly descriptionEn: string | null;
  readonly descriptionAr: string | null;
  readonly status: string;
}

export interface BrandOptionViewModel {
  readonly id: string;
  readonly companyId: string;
  readonly legalEntityId: string | null;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly code: string;
  readonly status: string;
  readonly outletCount: number | null;
  readonly effectiveScope: "COMPANY" | "BRAND" | null;
}

function requiredString(record: Record<string, unknown>, key: string): string {
  const value = record[key];
  if (typeof value !== "string" || value.length === 0) {
    throw new TypeError(
      `Brand contract field ${key} must be a non-empty string`,
    );
  }
  return value;
}

export function adaptBrandList(data: unknown): readonly BrandOptionViewModel[] {
  if (!Array.isArray(data)) throw new TypeError("Brand list must be an array");
  return Object.freeze(
    data.map((item) => {
      if (typeof item !== "object" || item === null) {
        throw new TypeError("Brand must be an object");
      }
      const record = item as Record<string, unknown>;
      const legalEntityId = record["legalEntityId"];
      if (legalEntityId !== null && typeof legalEntityId !== "string") {
        throw new TypeError("Brand legalEntityId must be a string or null");
      }
      return Object.freeze({
        id: requiredString(record, "id"),
        companyId: requiredString(record, "ikalCompanyId"),
        legalEntityId,
        name: Object.freeze({
          ar: requiredString(record, "nameAr"),
          en: requiredString(record, "nameEn"),
        }),
        code: requiredString(record, "brandCode"),
        status: requiredString(record, "status"),
        outletCount: null,
        effectiveScope: null,
      });
    }),
  );
}

export function brandListQueryKey(scope: CurrentScope) {
  return [
    "brands",
    "selector",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ] as const;
}

export type BrandSelectorState =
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
  | {
      readonly kind: "success";
      readonly brands: readonly BrandOptionViewModel[];
      readonly selectedBrandId: string | null;
      readonly allBrandsAllowed: boolean;
    };

export function selectionRemainsAuthorized(
  brands: readonly BrandOptionViewModel[],
  selectedBrandId: string | null,
): boolean {
  return (
    selectedBrandId === null ||
    brands.some(
      (brand) => brand.id === selectedBrandId && brand.status === "ACTIVE",
    )
  );
}
