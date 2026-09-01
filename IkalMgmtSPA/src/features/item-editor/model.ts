import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import type { FileDisplayState } from "@shared/files/file-state";
import type { ConflictDifference } from "@shared/forms/conflict";
import { Permission } from "@shared/permissions/permission-catalogue";
import type { GeneratedSchema } from "@shared/api/adapters/generated-operations";

type MenuItemContract = GeneratedSchema<"MenuItemResponse">;

export const itemEditorPermissions = Object.freeze({
  read: Permission.MenuRead,
  manage: Permission.MenuManage,
  files: Permission.FileManage,
});

export interface ItemEditorViewModel {
  readonly id: string;
  readonly companyId: string;
  readonly brandId: string;
  readonly menuId: string;
  readonly menuCategoryId: string;
  readonly productId: string | null;
  readonly productVariantId: string | null;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly description: Readonly<{ ar: string; en: string }>;
  readonly imageFileId: string | null;
  readonly caloriesKcal: number | null;
  readonly estimatedPrepMinutes: number;
  readonly preparationStation: string | null;
  readonly kitchenRoutingKey: string;
  readonly status: string;
  readonly version: number;
}

export interface ItemEditorRelatedState {
  readonly imageState: FileDisplayState | null;
  readonly modifierCount: number | null;
  readonly specificationCount: number | null;
  readonly outletAvailabilityCount: number | null;
}

export interface SelectableProduct {
  readonly id: string;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly status: string;
}

export interface SelectableMenu {
  readonly id: string;
  readonly name: Readonly<{ ar: string; en: string }>;
}

export interface SelectableCategory extends SelectableMenu {
  readonly menuId: string;
  readonly parentCategoryId: string | null;
  readonly status: string;
}

export interface SelectableProductVariant extends SelectableProduct {
  readonly productId: string;
  readonly sku: string;
}

export interface SelectableAllergen {
  readonly id: string;
  readonly code: string;
  readonly name: Readonly<{ ar: string; en: string }>;
}

export interface ProductAllergenLink {
  readonly productId: string;
  readonly productVariantId: string | null;
  readonly allergenId: string;
  readonly presenceType: string;
}

export interface ItemOutletChoice {
  readonly id: string;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly status: string;
}

export interface ItemKitchenChoice {
  readonly id: string;
  readonly outletId: string;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly routingKey: string;
  readonly status: string;
}

export interface ItemOutletAvailability {
  readonly outletId: string;
  readonly kitchenId: string | null;
  readonly available: boolean;
  readonly unavailableReasonEn: string | null;
  readonly unavailableReasonAr: string | null;
}

export interface ItemPreviewViewModel {
  readonly name: string;
  readonly description: string;
  readonly imageUrl: string | null;
  readonly priceCount: number;
  readonly modifierGroupCount: number;
  readonly specificationCount: number;
  readonly availabilityCount: number;
}

export type ItemPreviewState =
  | { readonly kind: "idle" | "loading" | "error" }
  | { readonly kind: "success"; readonly preview: ItemPreviewViewModel };

export function adaptSelectableProduct(value: unknown): SelectableProduct {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new TypeError("Product must be an object");
  }
  const record = value as Record<string, unknown>;
  return Object.freeze({
    id: requiredString(record, "id"),
    name: Object.freeze({
      ar: requiredString(record, "nameAr"),
      en: requiredString(record, "nameEn"),
    }),
    status: requiredString(record, "status"),
  });
}

export const itemEditorContractAvailability = Object.freeze({
  categoryEditor: false,
  productEditor: true,
  modifierAssignmentEditor: false,
  specificationAssignmentEditor: false,
  fileScanStatusRead: false,
  itemLifecycle: true,
  outletAvailabilityMutation: true,
  clarificationMutation: true,
  protectedCustomerProjectionPreview: true,
});

export type ItemEditorState =
  | {
      readonly kind:
        | "loading"
        | "empty"
        | "filtered-empty"
        | "permission-limited"
        | "validation"
        | "rate-limited"
        | "integration-error"
        | "offline"
        | "disabled"
        | "submitting";
    }
  | {
      readonly kind: "conflict";
      readonly differences?: readonly ConflictDifference[];
    }
  | {
      readonly kind: "success";
      readonly item: ItemEditorViewModel;
      readonly canSave: boolean;
      readonly canManageFiles: boolean;
      readonly related?: ItemEditorRelatedState;
    };

function requiredString(record: Record<string, unknown>, key: string): string {
  const value = record[key];
  if (typeof value !== "string" || value.length === 0) {
    throw new TypeError(`Menu item field ${key} must be a non-empty string`);
  }
  return value;
}

function nullableString(
  record: Record<string, unknown>,
  key: string,
): string | null {
  const value = record[key];
  if (value === null || value === undefined) return null;
  if (typeof value !== "string") {
    throw new TypeError(`Menu item field ${key} must be a string or null`);
  }
  return value;
}

export function adaptItemEditor(data: unknown): ItemEditorViewModel {
  if (typeof data !== "object" || data === null || Array.isArray(data)) {
    throw new TypeError("Menu item must be an object");
  }
  const record = data as MenuItemContract & Record<string, unknown>;
  const prep = record.estimatedPrepMinutes;
  if (typeof prep !== "number" || !Number.isInteger(prep) || prep < 0) {
    throw new TypeError(
      "Menu item field estimatedPrepMinutes must be a non-negative integer",
    );
  }
  const version = record.version;
  if (typeof version !== "number") {
    throw new TypeError("Menu item field version must be a number");
  }
  const calories = (record as Record<string, unknown>)["caloriesKcal"];
  if (
    calories !== null &&
    calories !== undefined &&
    (typeof calories !== "number" ||
      !Number.isInteger(calories) ||
      calories < 0)
  ) {
    throw new TypeError(
      "Menu item field caloriesKcal must be a non-negative integer or null",
    );
  }
  return Object.freeze({
    id: requiredString(record, "id"),
    companyId: requiredString(record, "ikalCompanyId"),
    brandId: requiredString(record, "brandId"),
    menuId: requiredString(record, "menuId"),
    menuCategoryId: requiredString(record, "menuCategoryId"),
    productId: nullableString(record, "productId"),
    productVariantId: nullableString(record, "productVariantId"),
    name: Object.freeze({
      ar: requiredString(record, "displayNameAr"),
      en: requiredString(record, "displayNameEn"),
    }),
    description: Object.freeze({
      ar: requiredString(record, "descriptionAr"),
      en: requiredString(record, "descriptionEn"),
    }),
    imageFileId: nullableString(record, "imageFileId"),
    caloriesKcal: calories ?? null,
    estimatedPrepMinutes: prep,
    preparationStation: nullableString(record, "preparationStation"),
    kitchenRoutingKey: nullableString(record, "kitchenRoutingKey") ?? "GENERAL",
    status: requiredString(record, "status"),
    version,
  });
}

export function createItemDraft(
  companyId: string,
  brandId: string,
): ItemEditorViewModel {
  return Object.freeze({
    id: "new",
    companyId,
    brandId,
    menuId: "",
    menuCategoryId: "",
    productId: null,
    productVariantId: null,
    name: Object.freeze({ ar: "", en: "" }),
    description: Object.freeze({ ar: "", en: "" }),
    imageFileId: null,
    caloriesKcal: null,
    estimatedPrepMinutes: 0,
    preparationStation: null,
    kitchenRoutingKey: "GENERAL",
    status: "DRAFT",
    version: 0,
  });
}

export function adaptItemPreview(data: unknown): ItemPreviewViewModel {
  if (typeof data !== "object" || data === null || Array.isArray(data)) {
    throw new TypeError("Menu item preview must be an object");
  }
  const detail = data as Record<string, unknown>;
  if (
    typeof detail["item"] !== "object" ||
    detail["item"] === null ||
    Array.isArray(detail["item"])
  ) {
    throw new TypeError("Menu item preview projection is missing");
  }
  const item = detail["item"] as Record<string, unknown>;
  const count = (key: string) => {
    const value = detail[key];
    if (!Array.isArray(value)) {
      throw new TypeError(`Menu item preview ${key} must be an array`);
    }
    return value.length;
  };
  return Object.freeze({
    name: requiredString(item, "displayName"),
    description: requiredString(item, "displayDescription"),
    imageUrl: nullableString(item, "imageFileId"),
    priceCount: count("prices"),
    modifierGroupCount: count("modifierGroups"),
    specificationCount: count("specifications"),
    availabilityCount: count("availability"),
  });
}

export function itemEditorQueryKey(scope: CurrentScope, itemId: string) {
  return [
    "menu",
    "item-editor",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    itemId,
  ] as const;
}

export function itemEditorAccess(effectivePermissions: ReadonlySet<string>) {
  return Object.freeze({
    mayLoad: effectivePermissions.has(itemEditorPermissions.read),
    maySave: effectivePermissions.has(itemEditorPermissions.manage),
    mayManageFiles: effectivePermissions.has(itemEditorPermissions.files),
  });
}
