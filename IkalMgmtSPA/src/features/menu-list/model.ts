import { Permission } from "@shared/permissions/permission-catalogue";
import type { GeneratedSchema } from "@shared/api/adapters/generated-operations";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const menuPermissions = {
  read: Permission.MenuRead,
  manage: Permission.MenuManage,
} as const;

export type MenuContract = GeneratedSchema<"MenuResponse">;

export interface MenuListItemViewModel {
  readonly id: string;
  readonly brandId: string;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly status: string;
  readonly categoryCount: number | null;
  readonly itemCount: number | null;
  readonly version: number;
  readonly deactivationImpactWarning: string | null;
}

function requiredString(record: Record<string, unknown>, key: string): string {
  const value = record[key];
  if (typeof value !== "string" || value.length === 0) {
    throw new TypeError(`Menu field ${key} must be a non-empty string`);
  }
  return value;
}

export function adaptMenuList(data: unknown): readonly MenuListItemViewModel[] {
  if (!Array.isArray(data)) throw new TypeError("Menu list must be an array");
  return Object.freeze(
    data.map((item) => {
      if (typeof item !== "object" || item === null) {
        throw new TypeError("Menu must be an object");
      }
      const contract = item as MenuContract;
      const record = contract as Record<string, unknown>;
      const version = record["version"];
      if (typeof version !== "number") {
        throw new TypeError("Menu field version must be a number");
      }
      return Object.freeze({
        id: requiredString(record, "id"),
        brandId: requiredString(record, "brandId"),
        name: Object.freeze({
          ar: requiredString(record, "nameAr"),
          en: requiredString(record, "nameEn"),
        }),
        status: requiredString(record, "status"),
        categoryCount: null,
        itemCount: null,
        version,
        deactivationImpactWarning: null,
      });
    }),
  );
}

export function menuListQueryKey(scope: CurrentScope) {
  return [
    "menu",
    "list",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ] as const;
}

export type MenuListState =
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
      readonly menus: readonly MenuListItemViewModel[];
      readonly canManage: boolean;
    };

export type MenuDetailState =
  | {
      readonly kind:
        | "loading"
        | "conflict"
        | "permission-limited"
        | "rate-limited"
        | "integration-error"
        | "offline"
        | "not-found";
    }
  | { readonly kind: "success"; readonly menu: MenuListItemViewModel };

export function stableSortMenus(
  menus: readonly MenuListItemViewModel[],
): readonly MenuListItemViewModel[] {
  return Object.freeze(
    menus
      .map((menu, index) => ({ menu, index }))
      .sort(
        (left, right) =>
          left.menu.name.en.localeCompare(right.menu.name.en, "en") ||
          left.index - right.index,
      )
      .map(({ menu }) => menu),
  );
}

export function isStaleMenuVersion(
  submittedVersion: number | null,
  latestVersion: number | null,
): boolean {
  return (
    submittedVersion !== null &&
    latestVersion !== null &&
    submittedVersion !== latestVersion
  );
}
