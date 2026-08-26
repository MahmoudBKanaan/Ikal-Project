import { Permission } from "@shared/permissions/permission-catalogue";
import type { GeneratedSchema } from "@shared/api/adapters/generated-operations";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { ikalLogoUrl } from "@shared/assets/portfolio-images";

export const legalEntityReadPermission = Permission.LegalEntityRead;
export type LegalEntitySummaryContract = GeneratedSchema<"LegalEntitySummary">;

export interface LegalEntityOptionViewModel {
  readonly id: string;
  readonly companyId: string;
  readonly legacyBrandId: string | null;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly imageUrl: string;
  readonly city: string;
  readonly status: string;
  readonly linkedBrands:
    | readonly {
        readonly id: string;
        readonly name: Readonly<{ ar: string; en: string }>;
      }[]
    | null;
  readonly linkedOutletIds: readonly string[];
}

function requiredString(record: Record<string, unknown>, key: string): string {
  const value = record[key];
  if (typeof value !== "string" || value.length === 0) {
    throw new TypeError(`Legal entity field ${key} must be a non-empty string`);
  }
  return value;
}

export function adaptLegalEntityList(
  data: unknown,
): readonly LegalEntityOptionViewModel[] {
  if (!Array.isArray(data)) {
    throw new TypeError("Legal entity list must be an array");
  }
  return Object.freeze(
    data.map((item) => {
      if (typeof item !== "object" || item === null) {
        throw new TypeError("Legal entity must be an object");
      }
      const contract = item as LegalEntitySummaryContract;
      const record = contract as Record<string, unknown>;
      const relatedBrands = relatedOrganizations(
        record["relatedBrands"],
        "relatedBrands",
      );
      const relatedOutlets = relatedOrganizations(
        record["relatedOutlets"],
        "relatedOutlets",
      );
      return Object.freeze({
        id: requiredString(record, "id"),
        companyId: requiredString(record, "ikalCompanyId"),
        legacyBrandId: null,
        name: Object.freeze({
          ar: requiredString(record, "legalNameAr"),
          en: requiredString(record, "legalNameEn"),
        }),
        imageUrl: ikalLogoUrl,
        city: requiredString(record, "city"),
        status: requiredString(record, "status"),
        linkedBrands: relatedBrands.map((brand) => ({
          id: brand.id,
          name: brand.name,
        })),
        linkedOutletIds: Object.freeze(
          relatedOutlets.map((outlet) => outlet.id),
        ),
      });
    }),
  );
}

function relatedOrganizations(value: unknown, field: string) {
  if (!Array.isArray(value)) throw new TypeError(`${field} must be an array`);
  return Object.freeze(
    value.map((item) => {
      if (typeof item !== "object" || item === null) {
        throw new TypeError(`${field} item must be an object`);
      }
      const record = item as Record<string, unknown>;
      return Object.freeze({
        id: requiredString(record, "id"),
        name: Object.freeze({
          en: requiredString(record, "nameEn"),
          ar: requiredString(record, "nameAr"),
        }),
      });
    }),
  );
}

export function legalEntitySelectionRemainsAuthorized(
  entities: readonly LegalEntityOptionViewModel[],
  selectedId: string | null,
): boolean {
  return (
    selectedId === null ||
    entities.some(
      (entity) => entity.id === selectedId && entity.status === "ACTIVE",
    )
  );
}

export function legalEntityListQueryKey(scope: CurrentScope) {
  return [
    "legal-entities",
    "selector",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ] as const;
}

export type LegalEntitySelectorState =
  | {
      readonly kind:
        | "loading"
        | "empty"
        | "filtered-empty"
        | "permission-limited"
        | "validation"
        | "conflict"
        | "rate-limited"
        | "integration-error"
        | "offline"
        | "disabled"
        | "submitting";
    }
  | {
      readonly kind: "success";
      readonly entities: readonly LegalEntityOptionViewModel[];
      readonly selectedId: string | null;
      readonly companyWideAllowed: boolean;
    };
