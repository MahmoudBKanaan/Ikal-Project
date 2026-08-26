import { Permission } from "@shared/permissions/permission-catalogue";
import type { GeneratedSchema } from "@shared/api/adapters/generated-operations";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const branchSelectorPermissions = [
  Permission.OutletRead,
  Permission.KitchenRead,
] as const;

export type OutletSummaryContract = GeneratedSchema<"OutletSummary">;
export type KitchenSummaryContract = GeneratedSchema<"KitchenSummary">;

export interface WeeklyHoursViewModel {
  readonly dayOfWeek: string;
  readonly closed: boolean;
  readonly openTime: string | null;
  readonly closeTime: string | null;
}

export interface OutletOptionViewModel {
  readonly id: string;
  readonly companyId: string;
  readonly legalEntityId: string;
  readonly legalEntityName: Readonly<{ ar: string; en: string }>;
  readonly brandId: string;
  readonly brandName: Readonly<{ ar: string; en: string }>;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly type: string;
  readonly city: string;
  readonly status: string;
  readonly weeklyHours: readonly WeeklyHoursViewModel[];
}
export interface KitchenOptionViewModel {
  readonly id: string;
  readonly companyId: string;
  readonly outletId: string;
  readonly brandId: string;
  readonly brandName: Readonly<{ ar: string; en: string }>;
  readonly city: string;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly type: string;
  readonly capacityLevel: number | null;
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
      const contract = record as OutletSummaryContract;
      const generated = contract as Record<string, unknown>;
      const legalEntityId = text(generated, "legalEntityId");
      const weeklyHours = generated["weeklyHours"];
      if (!Array.isArray(weeklyHours)) {
        throw new TypeError("Outlet weeklyHours must be an array");
      }
      return Object.freeze({
        id: text(generated, "id"),
        companyId: text(generated, "ikalCompanyId"),
        legalEntityId,
        legalEntityName: Object.freeze({
          ar: text(generated, "legalEntityNameAr"),
          en: text(generated, "legalEntityNameEn"),
        }),
        brandId: text(generated, "brandId"),
        brandName: Object.freeze({
          ar: text(generated, "brandNameAr"),
          en: text(generated, "brandNameEn"),
        }),
        name: Object.freeze({
          ar: text(generated, "nameAr"),
          en: text(generated, "nameEn"),
        }),
        type: text(generated, "outletType"),
        city: text(generated, "city"),
        status: text(generated, "status"),
        weeklyHours: Object.freeze(
          weeklyHours.map((item) => {
            if (typeof item !== "object" || item === null) {
              throw new TypeError("Outlet weekly hour must be an object");
            }
            const hour = item as Record<string, unknown>;
            const closed = hour["closed"];
            const openTime = hour["openTime"];
            const closeTime = hour["closeTime"];
            if (typeof closed !== "boolean") {
              throw new TypeError("Outlet weekly hour closed must be boolean");
            }
            if (openTime !== null && typeof openTime !== "string") {
              throw new TypeError("Outlet openTime must be string or null");
            }
            if (closeTime !== null && typeof closeTime !== "string") {
              throw new TypeError("Outlet closeTime must be string or null");
            }
            return Object.freeze({
              dayOfWeek: text(hour, "dayOfWeek"),
              closed,
              openTime,
              closeTime,
            });
          }),
        ),
      });
    }),
  );
}

export function adaptKitchenList(
  data: unknown,
): readonly KitchenOptionViewModel[] {
  return Object.freeze(
    records(data, "Kitchen").map((record) => {
      const contract = record as KitchenSummaryContract;
      const generated = contract as Record<string, unknown>;
      const capacityLevel = generated["capacityLevel"];
      if (capacityLevel !== null && typeof capacityLevel !== "number") {
        throw new TypeError("Kitchen capacityLevel must be number or null");
      }
      return Object.freeze({
        id: text(generated, "id"),
        companyId: text(generated, "ikalCompanyId"),
        outletId: text(generated, "outletId"),
        brandId: text(generated, "brandId"),
        brandName: Object.freeze({
          ar: text(generated, "brandNameAr"),
          en: text(generated, "brandNameEn"),
        }),
        city: text(generated, "city"),
        name: Object.freeze({
          ar: text(generated, "nameAr"),
          en: text(generated, "nameEn"),
        }),
        type: text(generated, "kitchenType"),
        capacityLevel,
        status: text(generated, "status"),
      });
    }),
  );
}

export function branchSelectionRemainsAuthorized(
  outlets: readonly OutletOptionViewModel[],
  selectedOutletId: string | null,
): boolean {
  if (selectedOutletId === null) return true;
  const outlet = outlets.find((candidate) => candidate.id === selectedOutletId);
  return outlet?.status === "ACTIVE";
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
    };
