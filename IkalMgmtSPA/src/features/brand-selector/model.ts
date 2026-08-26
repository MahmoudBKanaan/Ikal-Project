import { Permission } from "@shared/permissions/permission-catalogue";
import type { GeneratedSchema } from "@shared/api/adapters/generated-operations";
import type { ScopeType } from "@shared/scope/scope-catalogue";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { portfolioBrandImageUrl } from "@shared/assets/portfolio-images";

export const brandReadPermission = Permission.BrandRead;

export type BrandSummaryContract = GeneratedSchema<"BrandSummary">;

export interface BrandOptionViewModel {
  readonly id: string;
  readonly companyId: string;
  readonly legalEntityId: string;
  readonly legalEntityName: Readonly<{ ar: string; en: string }>;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly code: string;
  readonly imageUrl: string | null;
  readonly status: string;
  readonly outletCount: number | null;
  readonly effectiveScope: ScopeType | null;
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
      const contract = item as BrandSummaryContract;
      const record = contract as Record<string, unknown>;
      const legalEntityId = requiredString(record, "legalEntityId");
      const code = requiredString(record, "brandCode");
      return Object.freeze({
        id: requiredString(record, "id"),
        companyId: requiredString(record, "ikalCompanyId"),
        legalEntityId,
        legalEntityName: Object.freeze({
          ar: requiredString(record, "legalEntityNameAr"),
          en: requiredString(record, "legalEntityNameEn"),
        }),
        name: Object.freeze({
          ar: requiredString(record, "nameAr"),
          en: requiredString(record, "nameEn"),
        }),
        code,
        imageUrl: portfolioBrandImageUrl(code),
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
