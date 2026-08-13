import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import { parseMoney, type Money } from "@shared/api/adapters/money";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const orderDetailPermissions = Object.freeze({
  read: "orders.order.read",
  accept: "orders.order.accept",
  manage: "orders.order.manage",
  complete: "orders.order.complete",
  cancel: "orders.order.cancel",
});

export const orderDetailPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  payloadsAllowedInUrlsLogsAnalyticsOrScreenshots: false,
  customerNoteAllowedInTelemetry: false,
  clearOnLogoutPermissionOrScopeChange: true,
});

export interface OrderDetailAccess {
  readonly mayLoad: boolean;
  readonly mayAccept: boolean;
  readonly mayManage: boolean;
  readonly mayComplete: boolean;
  readonly mayCancel: boolean;
}

export const orderDetailActions = Object.freeze([
  "ACCEPT",
  "SEND_TO_KITCHEN",
  "READY",
  "COMPLETE",
  "CANCEL",
] as const);
export type OrderDetailAction = (typeof orderDetailActions)[number];

export const orderDetailActionPermissions: Readonly<
  Record<OrderDetailAction, string>
> = Object.freeze({
  ACCEPT: orderDetailPermissions.accept,
  SEND_TO_KITCHEN: orderDetailPermissions.manage,
  READY: orderDetailPermissions.manage,
  COMPLETE: orderDetailPermissions.complete,
  CANCEL: orderDetailPermissions.cancel,
});

export const orderDetailActionPolicy = Object.freeze({
  confirmationRequired: true,
  cancelReasonRequiredByProduct: true,
  cancelReasonSupportedByBackend: false,
  retryMutationsAutomatically: false,
});

export function permittedOrderDetailActions(
  serverValidActions: readonly OrderDetailAction[],
  effectivePermissions: ReadonlySet<string>,
): readonly OrderDetailAction[] {
  return Object.freeze(
    serverValidActions.filter((action) =>
      effectivePermissions.has(orderDetailActionPermissions[action]),
    ),
  );
}

export function orderDetailAccess(
  effectivePermissions: ReadonlySet<string>,
): OrderDetailAccess {
  return Object.freeze({
    mayLoad: effectivePermissions.has(orderDetailPermissions.read),
    mayAccept: effectivePermissions.has(orderDetailPermissions.accept),
    mayManage: effectivePermissions.has(orderDetailPermissions.manage),
    mayComplete: effectivePermissions.has(orderDetailPermissions.complete),
    mayCancel: effectivePermissions.has(orderDetailPermissions.cancel),
  });
}

export interface OrderModifierViewModel {
  readonly id: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly priceDelta: Money;
}

export interface OrderItemViewModel {
  readonly id: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly quantity: number;
  readonly unitPrice: Money;
  readonly totalPrice: Money;
  readonly status: string;
  readonly modifiers: readonly OrderModifierViewModel[];
}

export interface OrderDetailViewModel {
  readonly id: string;
  readonly legalEntityId: string;
  readonly brandId: string;
  readonly outletId: string;
  readonly kitchenId: string | null;
  readonly customerId: string;
  readonly salesChannelId: string;
  readonly orderType: string;
  readonly status: string;
  readonly subtotal: Money;
  readonly discountTotal: Money;
  readonly deliveryFee: Money;
  readonly taxTotal: Money;
  readonly grandTotal: Money;
  readonly customerNote: string | null;
  readonly placedAt: UtcInstant | null;
  readonly createdAt: UtcInstant;
  readonly items: readonly OrderItemViewModel[];
  readonly serverValidActions: readonly OrderDetailAction[];
}

function record(value: unknown, label: string): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new TypeError(`${label} must be an object`);
  }
  return value as Record<string, unknown>;
}

function string(value: unknown, label: string): string {
  if (typeof value !== "string" || value.length === 0) {
    throw new TypeError(`${label} must be a non-empty string`);
  }
  return value;
}

function optionalString(value: unknown, label: string): string | null {
  return value === null ? null : string(value, label);
}

function positiveInteger(value: unknown, label: string): number {
  if (!Number.isSafeInteger(value) || (value as number) < 1) {
    throw new TypeError(`${label} must be a positive integer`);
  }
  return value as number;
}

function money(
  source: Record<string, unknown>,
  key: string,
  currency: unknown,
): Money {
  return parseMoney({ amount: source[key], currency });
}

export function adaptOrderDetail(data: unknown): OrderDetailViewModel {
  const source = record(data, "Order detail");
  const currency = source["currency"];
  if (!Array.isArray(source["items"])) {
    throw new TypeError("Order items must be an array");
  }
  return Object.freeze({
    id: string(source["id"], "Order id"),
    legalEntityId: string(source["legalEntityId"], "Legal entity id"),
    brandId: string(source["brandId"], "Brand id"),
    outletId: string(source["outletId"], "Outlet id"),
    kitchenId: optionalString(source["kitchenId"], "Kitchen id"),
    customerId: string(source["customerId"], "Customer id"),
    salesChannelId: string(source["salesChannelId"], "Sales channel id"),
    orderType: string(source["orderType"], "Order type"),
    status: string(source["status"], "Order status"),
    subtotal: money(source, "subtotal", currency),
    discountTotal: money(source, "discountTotal", currency),
    deliveryFee: money(source, "deliveryFee", currency),
    taxTotal: money(source, "taxTotal", currency),
    grandTotal: money(source, "grandTotal", currency),
    customerNote: optionalString(source["customerNote"], "Customer note"),
    placedAt:
      source["placedAt"] === null ? null : parseUtcInstant(source["placedAt"]),
    createdAt: parseUtcInstant(source["createdAt"]),
    items: Object.freeze(
      source["items"].map((item) => adaptItem(item, currency)),
    ),
    serverValidActions: parseValidActions(source["validActions"]),
  });
}

function parseValidActions(value: unknown): readonly OrderDetailAction[] {
  if (value === undefined) return Object.freeze([]);
  if (!Array.isArray(value)) {
    throw new TypeError("Order validActions must be an array");
  }
  return Object.freeze(
    value.map((action) => {
      if (
        typeof action !== "string" ||
        !orderDetailActions.includes(action as OrderDetailAction)
      ) {
        throw new TypeError("Order validActions contains an unknown action");
      }
      return action as OrderDetailAction;
    }),
  );
}

export function maskOrderCustomerId(customerId: string): string {
  if (customerId.length < 8) return "••••";
  return `${customerId.slice(0, 4)}…${customerId.slice(-4)}`;
}

function adaptItem(item: unknown, currency: unknown): OrderItemViewModel {
  const source = record(item, "Order item");
  if (!Array.isArray(source["modifiers"])) {
    throw new TypeError("Order item modifiers must be an array");
  }
  return Object.freeze({
    id: string(source["id"], "Order item id"),
    nameEn: string(source["nameEn"], "English item name"),
    nameAr: string(source["nameAr"], "Arabic item name"),
    quantity: positiveInteger(source["quantity"], "Order item quantity"),
    unitPrice: money(source, "unitPrice", currency),
    totalPrice: money(source, "totalPrice", currency),
    status: string(source["status"], "Order item status"),
    modifiers: Object.freeze(
      source["modifiers"].map((modifier) => {
        const detail = record(modifier, "Order modifier");
        return Object.freeze({
          id: string(detail["id"], "Modifier id"),
          nameEn: string(detail["nameEn"], "English modifier name"),
          nameAr: string(detail["nameAr"], "Arabic modifier name"),
          priceDelta: money(detail, "priceDelta", currency),
        });
      }),
    ),
  });
}

export function orderDetailQueryKey(scope: CurrentScope, orderId: string) {
  if (orderId.length === 0) throw new TypeError("Order id is required");
  return [
    "orders",
    "detail",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    orderId,
  ] as const;
}

export type OrderDetailState =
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
        | "submitting"
        | "not-found";
    }
  | { readonly kind: "success"; readonly order: OrderDetailViewModel };
