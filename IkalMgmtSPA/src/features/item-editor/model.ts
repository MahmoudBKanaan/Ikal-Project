import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import type { FileDisplayState } from "@shared/files/file-state";
import type { ConflictDifference } from "@shared/forms/conflict";

export const itemEditorPermissions = Object.freeze({
  read: "menu.read",
  manage: "menu.manage",
  files: "file.manage",
});

export interface ItemEditorViewModel {
  readonly id: string;
  readonly companyId: string;
  readonly brandId: string;
  readonly menuId: string;
  readonly menuCategoryId: string;
  readonly productId: string | null;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly description: Readonly<{ ar: string; en: string }>;
  readonly imageFileId: string | null;
  readonly estimatedPrepMinutes: number;
  readonly preparationStation: string | null;
  readonly status: string;
}

export interface ItemEditorRelatedState {
  readonly imageState: FileDisplayState | null;
  readonly modifierCount: number | null;
  readonly specificationCount: number | null;
  readonly outletAvailabilityCount: number | null;
}

export const itemEditorContractAvailability = Object.freeze({
  categoryEditor: false,
  productEditor: false,
  modifierAssignmentEditor: false,
  specificationAssignmentEditor: false,
  fileScanStatusRead: false,
  itemLifecycle: true,
  outletAvailabilityMutation: true,
  clarificationMutation: true,
  protectedCustomerProjectionPreview: false,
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
  const record = data as Record<string, unknown>;
  const prep = record["estimatedPrepMinutes"];
  if (!Number.isInteger(prep) || (prep as number) < 0) {
    throw new TypeError(
      "Menu item field estimatedPrepMinutes must be a non-negative integer",
    );
  }
  return Object.freeze({
    id: requiredString(record, "id"),
    companyId: requiredString(record, "ikalCompanyId"),
    brandId: requiredString(record, "brandId"),
    menuId: requiredString(record, "menuId"),
    menuCategoryId: requiredString(record, "menuCategoryId"),
    productId: nullableString(record, "productId"),
    name: Object.freeze({
      ar: requiredString(record, "displayNameAr"),
      en: requiredString(record, "displayNameEn"),
    }),
    description: Object.freeze({
      ar: requiredString(record, "descriptionAr"),
      en: requiredString(record, "descriptionEn"),
    }),
    imageFileId: nullableString(record, "imageFileId"),
    estimatedPrepMinutes: prep as number,
    preparationStation: nullableString(record, "preparationStation"),
    status: requiredString(record, "status"),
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
