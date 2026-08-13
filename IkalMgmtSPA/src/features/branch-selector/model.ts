import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const branchSelectorPermissions = [
  "outlet.read",
  "kitchen.read",
] as const;

export interface OutletOptionViewModel {
  readonly id: string;
  readonly companyId: string;
  readonly legalEntityId: string | null;
  readonly brandId: string;
  readonly brandName: Readonly<{ ar: string; en: string }> | null;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly type: string;
  readonly city: string;
  readonly status: string;
}
export interface KitchenOptionViewModel {
  readonly id: string;
  readonly companyId: string;
  readonly outletId: string;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly type: string;
  readonly status: string;
}

function text(record: Record<string, unknown>, key: string): string {
  const value = record[key];
  if (typeof value !== "string" || value.length === 0) {
    throw new TypeError(`Branch selector field ${key} must be a string`);
  }
  return value;
}
function records(data: unknown, label: string): Record<string, unknown>[] {
  if (!Array.isArray(data))
    throw new TypeError(`${label} list must be an array`);
  return data.map((item) => {
    if (typeof item !== "object" || item === null) {
      throw new TypeError(`${label} must be an object`);
    }
    return item as Record<string, unknown>;
  });
}

export function adaptOutletList(
  data: unknown,
): readonly OutletOptionViewModel[] {
  return Object.freeze(
    records(data, "Outlet").map((record) => {
      const legalEntityId = record["legalEntityId"];
      if (legalEntityId !== null && typeof legalEntityId !== "string") {
        throw new TypeError("Outlet legalEntityId must be string or null");
      }
      return Object.freeze({
        id: text(record, "id"),
        companyId: text(record, "ikalCompanyId"),
        legalEntityId,
        brandId: text(record, "brandId"),
        brandName: null,
        name: Object.freeze({
          ar: text(record, "nameAr"),
          en: text(record, "nameEn"),
        }),
        type: text(record, "outletType"),
        city: text(record, "city"),
        status: text(record, "status"),
      });
    }),
  );
}

export function adaptKitchenList(
  data: unknown,
): readonly KitchenOptionViewModel[] {
  return Object.freeze(
    records(data, "Kitchen").map((record) =>
      Object.freeze({
        id: text(record, "id"),
        companyId: text(record, "ikalCompanyId"),
        outletId: text(record, "outletId"),
        name: Object.freeze({
          ar: text(record, "nameAr"),
          en: text(record, "nameEn"),
        }),
        type: text(record, "kitchenType"),
        status: text(record, "status"),
      }),
    ),
  );
}

export function branchSelectorQueryKey(scope: CurrentScope) {
  return [
    "branches",
    "selector",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ] as const;
}

export type BranchSelectorState =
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
      readonly outlets: readonly OutletOptionViewModel[];
      readonly kitchens: readonly KitchenOptionViewModel[];
      readonly selectedOutletId: string | null;
      readonly selectedKitchenId: string | null;
    };
