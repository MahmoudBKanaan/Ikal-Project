import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { parseDateOnly } from "@shared/api/adapters/date-time";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  parseDecimalString,
  type DecimalString,
} from "@shared/api/adapters/money";

export const priceEditorPermissions = Object.freeze({
  read: Permission.MenuPriceManage,
  manage: Permission.MenuPriceManage,
});

export interface PriceEditorRowViewModel {
  readonly id: string;
  readonly itemId: string;
  readonly outletId: string | null;
  readonly salesChannelId: string | null;
  readonly amount: DecimalString;
  readonly currency: string;
  readonly taxIncluded: boolean;
  readonly validFrom: string;
  readonly validTo: string | null;
  readonly status: string;
  readonly version: number;
}

export interface PriceScopeChoice {
  readonly id: string;
  readonly label: string;
  readonly labelAr?: string;
}

export type PriceEditorState =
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
      readonly prices: readonly PriceEditorRowViewModel[];
      readonly canManage: boolean;
      readonly currency: string;
      readonly businessDate: string;
      readonly outlets: readonly PriceScopeChoice[];
      readonly salesChannels: readonly PriceScopeChoice[];
      readonly effectivePrice?: PriceEditorRowViewModel | null;
    };

function requiredString(record: Record<string, unknown>, key: string): string {
  const value = record[key];
  if (typeof value !== "string" || value.length === 0) {
    throw new TypeError(`Price field ${key} must be a non-empty string`);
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
    throw new TypeError(`Price field ${key} must be a string or null`);
  }
  return value;
}

export function isExactPrice(value: unknown): value is DecimalString {
  if (typeof value !== "string" || value.length === 0) return false;
  const parts = value.split(".");
  if (parts.length > 2) return false;
  const integer = parts[0];
  const fraction = parts[1];
  if (
    integer === undefined ||
    integer.length === 0 ||
    integer.length > 15 ||
    Array.from(integer).some(
      (character) => character < "0" || character > "9",
    ) ||
    (integer.length > 1 && integer.startsWith("0"))
  ) {
    return false;
  }
  return (
    fraction === undefined ||
    (fraction.length >= 1 &&
      fraction.length <= 4 &&
      Array.from(fraction).every(
        (character) => character >= "0" && character <= "9",
      ))
  );
}

export function priceMutationFailureState(
  status: number,
): "conflict" | "validation" | "integration-error" {
  if (status === 409) return "conflict";
  if (status === 422) return "validation";
  return "integration-error";
}

export function adaptPrice(data: unknown): PriceEditorRowViewModel {
  if (typeof data !== "object" || data === null || Array.isArray(data)) {
    throw new TypeError("Price must be an object");
  }
  const record = data as Record<string, unknown>;
  const amount = record["price"];
  if (!isExactPrice(amount)) {
    throw new TypeError("Price must be an exact non-negative decimal string");
  }
  const exactAmount = parseDecimalString(amount);
  const taxIncluded = record["taxIncluded"];
  if (typeof taxIncluded !== "boolean") {
    throw new TypeError("Price field taxIncluded must be boolean");
  }
  return Object.freeze({
    id: requiredString(record, "id"),
    itemId: requiredString(record, "menuItemId"),
    outletId: nullableString(record, "outletId"),
    salesChannelId: nullableString(record, "salesChannelId"),
    amount: exactAmount,
    currency: requiredString(record, "currency"),
    taxIncluded,
    validFrom: parseDateOnly(requiredString(record, "validFrom")),
    validTo:
      record["validTo"] === null || record["validTo"] === undefined
        ? null
        : parseDateOnly(requiredString(record, "validTo")),
    status: requiredString(record, "status"),
    version: requiredVersion(record),
  });
}

function requiredVersion(record: Record<string, unknown>): number {
  const value = record["version"];
  if (!Number.isSafeInteger(value) || (value as number) < 0) {
    throw new TypeError("Price field version must be a non-negative integer");
  }
  return value as number;
}

export function adaptPriceContext(data: unknown): {
  readonly currency: string;
  readonly businessDate: string;
  readonly outlets: readonly PriceScopeChoice[];
  readonly salesChannels: readonly PriceScopeChoice[];
} {
  if (typeof data !== "object" || data === null || Array.isArray(data)) {
    throw new TypeError("Price context must be an object");
  }
  const record = data as Record<string, unknown>;
  const options = (key: "outlets" | "salesChannels") => {
    const value = record[key];
    if (!Array.isArray(value)) throw new TypeError(`${key} must be an array`);
    return Object.freeze(
      value.map((entry) => {
        if (
          typeof entry !== "object" ||
          entry === null ||
          Array.isArray(entry)
        ) {
          throw new TypeError(`${key} entry must be an object`);
        }
        const option = entry as Record<string, unknown>;
        return Object.freeze({
          id: requiredString(option, "id"),
          label: requiredString(option, "nameEn"),
          labelAr: requiredString(option, "nameAr"),
        });
      }),
    );
  };
  return Object.freeze({
    currency: requiredString(record, "currency"),
    businessDate: parseDateOnly(requiredString(record, "businessDate")),
    outlets: options("outlets"),
    salesChannels: options("salesChannels"),
  });
}

export function priceEditorQueryKey(scope: CurrentScope, itemId: string) {
  return [
    "menu",
    "price-editor",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    itemId,
  ] as const;
}

export function priceEditorAccess(effectivePermissions: ReadonlySet<string>) {
  return Object.freeze({
    mayLoad: effectivePermissions.has(priceEditorPermissions.read),
    mayMutate: effectivePermissions.has(priceEditorPermissions.manage),
  });
}
