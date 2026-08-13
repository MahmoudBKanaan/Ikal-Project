import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const legalEntityReadPermission = "legal_entity.read";

export interface LegalEntityOptionViewModel {
  readonly id: string;
  readonly companyId: string;
  readonly legacyBrandId: string | null;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly city: string;
  readonly status: string;
  readonly linkedBrands:
    | readonly {
        readonly id: string;
        readonly name: Readonly<{ ar: string; en: string }>;
      }[]
    | null;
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
      const record = item as Record<string, unknown>;
      const brandId = record["brandId"];
      if (brandId !== null && typeof brandId !== "string") {
        throw new TypeError("Legal entity brandId must be a string or null");
      }
      return Object.freeze({
        id: requiredString(record, "id"),
        companyId: requiredString(record, "ikalCompanyId"),
        legacyBrandId: brandId,
        name: Object.freeze({
          ar: requiredString(record, "legalNameAr"),
          en: requiredString(record, "legalNameEn"),
        }),
        city: requiredString(record, "city"),
        status: requiredString(record, "status"),
        linkedBrands: null,
      });
    }),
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
