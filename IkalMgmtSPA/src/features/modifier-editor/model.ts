import { Permission } from "@shared/permissions/permission-catalogue";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const modifierEditorPermissions = Object.freeze({
  read: Permission.MenuRead,
  manage: Permission.MenuModifierManage,
});

export type SignedDecimalString = string & {
  readonly __signedDecimalString: unique symbol;
};

export interface ModifierGroupViewModel {
  readonly id: string;
  readonly brandId: string;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly required: boolean;
  readonly minimumSelections: number | null;
  readonly maximumSelections: number | null;
  readonly status: string;
  readonly version: number;
}

export interface ModifierViewModel {
  readonly id: string;
  readonly groupId: string;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly priceDelta: SignedDecimalString;
  readonly status: string;
  readonly version: number;
}

export interface SpecificationViewModel {
  readonly id: string;
  readonly itemId: string;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly type: string;
  readonly required: boolean;
}

export interface SpecificationGroupViewModel {
  readonly id: string;
  readonly brandId: string;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly required: boolean;
  readonly minimumSelections: number;
  readonly maximumSelections: number;
  readonly status: string;
  readonly version: number;
}

export interface SpecificationGroupOptionViewModel {
  readonly id: string;
  readonly groupId: string;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly priceDelta: SignedDecimalString;
  readonly sortOrder: number;
  readonly defaultOption: boolean;
  readonly status: string;
  readonly version: number;
}

export interface SpecificationOptionViewModel {
  readonly id: string;
  readonly specificationId: string;
  readonly name: Readonly<{ ar: string; en: string }>;
  readonly priceDelta: SignedDecimalString;
  readonly sortOrder: number | null;
  readonly defaultOption: boolean;
}

export interface ItemModifierAssignmentViewModel {
  readonly id: string;
  readonly itemId: string;
  readonly groupId: string;
  readonly sortOrder: number | null;
}

export interface ItemSpecificationAssignmentViewModel {
  readonly id: string;
  readonly itemId: string;
  readonly groupId: string;
  readonly sortOrder: number | null;
}

export interface MenuItemChoiceViewModel {
  readonly id: string;
  readonly name: Readonly<{ ar: string; en: string }>;
}

export type ModifierEditorState =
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
      readonly groups: readonly ModifierGroupViewModel[];
      readonly modifiers: readonly ModifierViewModel[];
      readonly specifications: readonly SpecificationViewModel[];
      readonly specificationOptions: readonly SpecificationOptionViewModel[];
      readonly assignments: readonly ItemModifierAssignmentViewModel[];
      readonly specificationAssignments: readonly ItemSpecificationAssignmentViewModel[];
      readonly specificationGroups?: readonly SpecificationGroupViewModel[];
      readonly specificationGroupOptions?: readonly SpecificationGroupOptionViewModel[];
      readonly itemChoices?: readonly MenuItemChoiceViewModel[];
      readonly canManage: boolean;
    };

export interface ModifierDraftPreview {
  readonly groupName: Readonly<{ ar: string; en: string }>;
  readonly required: boolean;
  readonly minimumSelections: number;
  readonly maximumSelections: number;
  readonly options: readonly Readonly<{
    name: Readonly<{ ar: string; en: string }>;
    exactPriceDelta: SignedDecimalString;
  }>[];
}

export interface ModifierSelectionValidation {
  readonly valid: boolean;
  readonly errors: readonly (
    | "minimum-negative"
    | "maximum-negative"
    | "minimum-exceeds-maximum"
    | "minimum-exceeds-option-count"
    | "maximum-exceeds-option-count"
    | "required-group-needs-selection"
  )[];
}

function recordOf(value: unknown, label: string): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new TypeError(`${label} must be an object`);
  }
  return value as Record<string, unknown>;
}

function requiredString(record: Record<string, unknown>, key: string): string {
  const value = record[key];
  if (typeof value !== "string" || value.length === 0) {
    throw new TypeError(`Modifier field ${key} must be a non-empty string`);
  }
  return value;
}

function nullableInteger(
  record: Record<string, unknown>,
  key: string,
): number | null {
  const value = record[key];
  if (value === null || value === undefined) return null;
  if (!Number.isInteger(value) || (value as number) < 0) {
    throw new TypeError(`Modifier field ${key} must be a non-negative integer`);
  }
  return value as number;
}

function parseSignedDecimal(value: unknown): SignedDecimalString {
  const decimal =
    typeof value === "number" && Number.isFinite(value)
      ? value.toFixed(4)
      : value;
  if (typeof decimal !== "string" || decimal.length === 0) {
    throw new TypeError("Modifier price delta must be an exact decimal string");
  }
  const unsigned = decimal.startsWith("-") ? decimal.slice(1) : decimal;
  const parts = unsigned.split(".");
  const integer = parts[0];
  const fraction = parts[1];
  if (
    parts.length > 2 ||
    integer === undefined ||
    integer.length === 0 ||
    Array.from(integer).some(
      (character) => character < "0" || character > "9",
    ) ||
    (integer.length > 1 && integer.startsWith("0")) ||
    (fraction !== undefined &&
      (fraction.length === 0 ||
        fraction.length > 4 ||
        Array.from(fraction).some(
          (character) => character < "0" || character > "9",
        )))
  ) {
    throw new TypeError("Modifier price delta must be an exact decimal string");
  }
  return decimal as SignedDecimalString;
}

export function adaptModifierGroup(data: unknown): ModifierGroupViewModel {
  const record = recordOf(data, "Modifier group");
  if (typeof record["required"] !== "boolean") {
    throw new TypeError("Modifier field required must be boolean");
  }
  const minimumSelections = nullableInteger(record, "minSelections");
  const maximumSelections = nullableInteger(record, "maxSelections");
  if (
    minimumSelections !== null &&
    maximumSelections !== null &&
    minimumSelections > maximumSelections
  ) {
    throw new TypeError(
      "Modifier group minimum selections cannot exceed maximum selections",
    );
  }
  return Object.freeze({
    id: requiredString(record, "id"),
    brandId: requiredString(record, "brandId"),
    name: Object.freeze({
      ar: requiredString(record, "nameAr"),
      en: requiredString(record, "nameEn"),
    }),
    required: record["required"],
    minimumSelections,
    maximumSelections,
    status: requiredString(record, "status"),
    version: typeof record["version"] === "number" ? record["version"] : 0,
  });
}

export function adaptModifier(data: unknown): ModifierViewModel {
  const record = recordOf(data, "Modifier");
  return Object.freeze({
    id: requiredString(record, "id"),
    groupId: requiredString(record, "modifierGroupId"),
    name: Object.freeze({
      ar: requiredString(record, "nameAr"),
      en: requiredString(record, "nameEn"),
    }),
    priceDelta: parseSignedDecimal(record["priceDelta"]),
    status: requiredString(record, "status"),
    version: typeof record["version"] === "number" ? record["version"] : 0,
  });
}

export function adaptSpecification(data: unknown): SpecificationViewModel {
  const record = recordOf(data, "Specification");
  if (typeof record["required"] !== "boolean") {
    throw new TypeError("Specification field required must be boolean");
  }
  return Object.freeze({
    id: requiredString(record, "id"),
    itemId: requiredString(record, "menuItemId"),
    name: Object.freeze({
      ar: requiredString(record, "nameAr"),
      en: requiredString(record, "nameEn"),
    }),
    type: requiredString(record, "type"),
    required: record["required"],
  });
}

export function adaptSpecificationGroup(
  data: unknown,
): SpecificationGroupViewModel {
  const record = recordOf(data, "Specification group");
  if (typeof record["required"] !== "boolean") {
    throw new TypeError("Specification group required must be boolean");
  }
  const minimumSelections = nullableInteger(record, "minSelections");
  const maximumSelections = nullableInteger(record, "maxSelections");
  if (minimumSelections === null || maximumSelections === null) {
    throw new TypeError("Specification selection bounds are required");
  }
  if (minimumSelections > maximumSelections) {
    throw new TypeError("Specification minimum cannot exceed maximum");
  }
  return Object.freeze({
    id: requiredString(record, "id"),
    brandId: requiredString(record, "brandId"),
    name: Object.freeze({
      ar: requiredString(record, "nameAr"),
      en: requiredString(record, "nameEn"),
    }),
    required: record["required"],
    minimumSelections,
    maximumSelections,
    status: requiredString(record, "status"),
    version: typeof record["version"] === "number" ? record["version"] : 0,
  });
}

export function adaptSpecificationGroupOption(
  data: unknown,
): SpecificationGroupOptionViewModel {
  const record = recordOf(data, "Specification group option");
  if (typeof record["defaultOption"] !== "boolean") {
    throw new TypeError("Specification option defaultOption must be boolean");
  }
  const sortOrder = nullableInteger(record, "sortOrder");
  if (sortOrder === null)
    throw new TypeError("Specification option order is required");
  return Object.freeze({
    id: requiredString(record, "id"),
    groupId: requiredString(record, "specificationGroupId"),
    name: Object.freeze({
      ar: requiredString(record, "nameAr"),
      en: requiredString(record, "nameEn"),
    }),
    priceDelta: parseSignedDecimal(record["priceDelta"]),
    sortOrder,
    defaultOption: record["defaultOption"],
    status: requiredString(record, "status"),
    version: typeof record["version"] === "number" ? record["version"] : 0,
  });
}

export function adaptSpecificationOption(
  data: unknown,
): SpecificationOptionViewModel {
  const record = recordOf(data, "Specification option");
  if (typeof record["defaultOption"] !== "boolean") {
    throw new TypeError("Specification option defaultOption must be boolean");
  }
  return Object.freeze({
    id: requiredString(record, "id"),
    specificationId: requiredString(record, "specificationId"),
    name: Object.freeze({
      ar: requiredString(record, "nameAr"),
      en: requiredString(record, "nameEn"),
    }),
    priceDelta: parseSignedDecimal(record["priceDelta"]),
    sortOrder: nullableInteger(record, "sortOrder"),
    defaultOption: record["defaultOption"],
  });
}

export function adaptItemModifierAssignment(
  data: unknown,
): ItemModifierAssignmentViewModel {
  const record = recordOf(data, "Item modifier assignment");
  return Object.freeze({
    id: requiredString(record, "id"),
    itemId: requiredString(record, "menuItemId"),
    groupId: requiredString(record, "modifierGroupId"),
    sortOrder: nullableInteger(record, "sortOrder"),
  });
}

export function adaptMenuItemChoice(data: unknown): MenuItemChoiceViewModel {
  const record = recordOf(data, "Menu item choice");
  return Object.freeze({
    id: requiredString(record, "id"),
    name: Object.freeze({
      ar: requiredString(record, "displayNameAr"),
      en: requiredString(record, "displayNameEn"),
    }),
  });
}

export function modifierEditorQueryKey(scope: CurrentScope) {
  return [
    "menu",
    "modifier-editor",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ] as const;
}

export function modifierEditorAccess(
  effectivePermissions: ReadonlySet<string>,
) {
  return Object.freeze({
    mayLoad: effectivePermissions.has(modifierEditorPermissions.read),
    mayMutate: effectivePermissions.has(modifierEditorPermissions.manage),
  });
}

export function validateModifierSelectionRules(input: {
  readonly required: boolean;
  readonly minimumSelections: number;
  readonly maximumSelections: number;
  readonly optionCount: number;
}): ModifierSelectionValidation {
  const errors: ModifierSelectionValidation["errors"][number][] = [];
  if (input.minimumSelections < 0) errors.push("minimum-negative");
  if (input.maximumSelections < 0) errors.push("maximum-negative");
  if (input.minimumSelections > input.maximumSelections) {
    errors.push("minimum-exceeds-maximum");
  }
  if (input.minimumSelections > input.optionCount) {
    errors.push("minimum-exceeds-option-count");
  }
  if (input.maximumSelections > input.optionCount) {
    errors.push("maximum-exceeds-option-count");
  }
  if (input.required && input.minimumSelections < 1) {
    errors.push("required-group-needs-selection");
  }
  return Object.freeze({
    valid: errors.length === 0,
    errors: Object.freeze(errors),
  });
}
