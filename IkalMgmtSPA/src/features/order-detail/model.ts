import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import { parseMoney, type Money } from "@shared/api/adapters/money";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { parseServerAllowedActions } from "@shared/actions/server-actions";

export const orderDetailPermissions = Object.freeze({
  read: Permission.OrdersOrderRead,
  manage: Permission.OrdersOrderManage,
  accept: Permission.OrdersOrderAccept,
  complete: Permission.OrdersOrderComplete,
  cancel: Permission.OrdersOrderCancel,
  refundRequest: Permission.OrdersOrderRefund,
  refundApprove: Permission.OrdersRefundApprove,
  paymentRead: Permission.PaymentRead,
  paymentManage: Permission.PaymentManage,
  paymentRefund: Permission.PaymentRefund,
  deliveryRead: Permission.DeliveryRead,
  deliveryManage: Permission.DeliveryManage,
  auditRead: Permission.AuditRead,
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
  readonly mayRequestRefund: boolean;
  readonly mayApproveRefund: boolean;
  readonly mayVerifyPayment: boolean;
  readonly mayAssignDelivery: boolean;
  readonly mayReadAudit: boolean;
}

export const orderDetailActions = Object.freeze([
  "ACCEPT",
  "SEND_TO_KITCHEN",
  "MARK_PREPARING",
  "MARK_READY",
  "OUT_FOR_DELIVERY",
  "COMPLETE",
  "CANCEL",
] as const);
export type OrderDetailAction = (typeof orderDetailActions)[number];

export const orderDetailActionPermissions: Readonly<
  Record<OrderDetailAction, string>
> = Object.freeze({
  ACCEPT: orderDetailPermissions.accept,
  SEND_TO_KITCHEN: orderDetailPermissions.manage,
  MARK_PREPARING: orderDetailPermissions.manage,
  MARK_READY: orderDetailPermissions.manage,
  OUT_FOR_DELIVERY: orderDetailPermissions.manage,
  COMPLETE: orderDetailPermissions.complete,
  CANCEL: orderDetailPermissions.cancel,
});

export const orderDetailActionPolicy = Object.freeze({
  confirmationRequired: true,
  cancelReasonRequiredByProduct: true,
  cancelReasonSupportedByBackend: true,
  retryMutationsAutomatically: false,
  financialActionsUseIdempotencyKey: true,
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
    mayRequestRefund: effectivePermissions.has(
      orderDetailPermissions.refundRequest,
    ),
    mayApproveRefund:
      effectivePermissions.has(orderDetailPermissions.refundApprove) ||
      effectivePermissions.has(orderDetailPermissions.paymentRefund) ||
      effectivePermissions.has(orderDetailPermissions.paymentManage),
    mayVerifyPayment: effectivePermissions.has(
      orderDetailPermissions.paymentManage,
    ),
    mayAssignDelivery: effectivePermissions.has(
      orderDetailPermissions.deliveryManage,
    ),
    mayReadAudit: effectivePermissions.has(orderDetailPermissions.auditRead),
  });
}

export interface OrderModifierViewModel {
  readonly id: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly priceDelta: Money;
}

export interface OrderSpecificationViewModel {
  readonly id: string;
  readonly specificationNameEn: string;
  readonly specificationNameAr: string;
  readonly optionNameEn: string;
  readonly optionNameAr: string;
  readonly priceDelta: Money;
}

export interface OrderItemViewModel {
  readonly id: string;
  readonly kitchenId: string | null;
  readonly kitchenName: Readonly<{ en: string; ar: string }> | null;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly quantity: number;
  readonly unitPrice: Money;
  readonly totalPrice: Money;
  readonly taxSnapshot: Money;
  readonly discountSnapshot: Money;
  readonly status: string;
  readonly modifiers: readonly OrderModifierViewModel[];
  readonly specifications: readonly OrderSpecificationViewModel[];
}

export interface OrderOfferSnapshotViewModel {
  readonly offerId: string;
  readonly code: string;
  readonly titleEn: string;
  readonly titleAr: string;
  readonly discountAmount: Money;
  readonly explanationEn: string;
  readonly explanationAr: string;
}

export interface OrderQuoteContextViewModel {
  readonly currency: string;
  readonly subtotal: Money;
  readonly discountTotal: Money;
  readonly deliveryFee: Money;
  readonly taxTotal: Money;
  readonly grandTotal: Money;
  readonly appliedOffers: readonly OrderOfferSnapshotViewModel[];
}

export interface OrderPaymentEventViewModel {
  readonly id: string;
  readonly status: string;
  readonly amount: Money;
  readonly provider: string | null;
  readonly createdAt: UtcInstant;
  readonly validActions: readonly string[];
}

export interface OrderDeliveryViewModel {
  readonly id: string;
  readonly status: string;
  readonly courierId: string | null;
  readonly zoneId: string | null;
  readonly estimatedDeliveryAt: UtcInstant | null;
  readonly validActions: readonly string[];
}

export interface OrderAuditEventViewModel {
  readonly id: string;
  readonly action: string;
  readonly createdAt: UtcInstant;
}

export interface OrderDetailViewModel {
  readonly id: string;
  readonly displayOrderNumber: string;
  readonly legalEntityId: string;
  readonly legalEntityName: Readonly<{ en: string; ar: string }>;
  readonly brandId: string;
  readonly brandName: Readonly<{ en: string; ar: string }>;
  readonly outletId: string;
  readonly outletName: Readonly<{ en: string; ar: string }>;
  readonly kitchenId: string | null;
  readonly kitchenName: Readonly<{ en: string; ar: string }> | null;
  readonly customerId: string | null;
  readonly salesChannelId: string;
  readonly salesChannelName: Readonly<{ en: string; ar: string }>;
  readonly orderType: string;
  readonly status: string;
  readonly paymentMethod: string | null;
  readonly paymentStatus: string | null;
  readonly subtotal: Money;
  readonly discountTotal: Money;
  readonly deliveryFee: Money;
  readonly taxTotal: Money;
  readonly grandTotal: Money;
  readonly customerNote: string | null;
  readonly deliveryAddressLabel: string | null;
  readonly deliveryCity: string | null;
  readonly deliveryDistrict: string | null;
  readonly deliveryAddressLine: string | null;
  readonly placedAt: UtcInstant | null;
  readonly createdAt: UtcInstant;
  readonly items: readonly OrderItemViewModel[];
  readonly quote: OrderQuoteContextViewModel;
  readonly serverValidActions: readonly OrderDetailAction[];
}

export interface OrderPaymentAggregateViewModel {
  readonly attemptCount: number;
  readonly statusCounts: Readonly<Record<string, number>>;
  readonly totalAttemptedAmount: Money;
  readonly capturedAmount: Money;
  readonly fullyRefundedAmount: Money;
  readonly latestPaymentId: string | null;
  readonly latestStatus: string | null;
  readonly reconciliationRequired: boolean;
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
  return value === null || value === undefined ? null : string(value, label);
}

function positiveInteger(value: unknown, label: string): number {
  if (!Number.isSafeInteger(value) || (value as number) < 1) {
    throw new TypeError(`${label} must be a positive integer`);
  }
  return value as number;
}

function nonNegativeInteger(value: unknown, label: string): number {
  if (!Number.isSafeInteger(value) || (value as number) < 0) {
    throw new TypeError(`${label} must be a non-negative integer`);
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

function optionalMoney(
  source: Record<string, unknown>,
  key: string,
  currency: unknown,
): Money {
  if (source[key] === null || source[key] === undefined) {
    return parseMoney({ amount: "0.0000", currency });
  }
  return money(source, key, currency);
}

export function adaptOrderDetail(data: unknown): OrderDetailViewModel {
  const source = record(data, "Order detail");
  const currency = source["currency"];
  if (!Array.isArray(source["items"])) {
    throw new TypeError("Order items must be an array");
  }
  const subtotal = money(source, "subtotal", currency);
  const discountTotal = money(source, "discountTotal", currency);
  const deliveryFee = money(source, "deliveryFee", currency);
  const taxTotal = money(source, "taxTotal", currency);
  const grandTotal = money(source, "grandTotal", currency);
  const appliedOffers = adaptOffers(source["appliedOffers"], currency);
  return Object.freeze({
    id: string(source["id"], "Order id"),
    displayOrderNumber: string(source["orderNumber"], "Order number"),
    legalEntityId: string(source["legalEntityId"], "Legal entity id"),
    legalEntityName: localizedName(source, "legalEntity"),
    brandId: string(source["brandId"], "Brand id"),
    brandName: localizedName(source, "brand"),
    outletId: string(source["outletId"], "Outlet id"),
    outletName: localizedName(source, "outlet"),
    kitchenId: optionalString(source["kitchenId"], "Kitchen id"),
    kitchenName:
      source["kitchenId"] === null || source["kitchenId"] === undefined
        ? null
        : localizedName(source, "kitchen"),
    customerId: optionalString(source["customerId"], "Customer id"),
    salesChannelId: string(source["salesChannelId"], "Sales channel id"),
    salesChannelName: localizedName(source, "salesChannel"),
    orderType: string(source["orderType"], "Order type"),
    status: string(source["status"], "Order status"),
    paymentMethod: optionalString(source["paymentMethod"], "Payment method"),
    paymentStatus: optionalString(source["paymentStatus"], "Payment status"),
    subtotal,
    discountTotal,
    deliveryFee,
    taxTotal,
    grandTotal,
    customerNote: optionalString(source["customerNote"], "Customer note"),
    deliveryAddressLabel: optionalString(
      source["deliveryAddressLabel"],
      "Delivery address label",
    ),
    deliveryCity: optionalString(source["deliveryCity"], "Delivery city"),
    deliveryDistrict: optionalString(
      source["deliveryDistrict"],
      "Delivery district",
    ),
    deliveryAddressLine: optionalString(
      source["deliveryAddressLine"],
      "Delivery address line",
    ),
    placedAt:
      source["placedAt"] === null ? null : parseUtcInstant(source["placedAt"]),
    createdAt: parseUtcInstant(source["createdAt"]),
    items: Object.freeze(
      source["items"].map((item) => adaptItem(item, currency)),
    ),
    quote: Object.freeze({
      currency: string(currency, "Currency"),
      subtotal,
      discountTotal,
      deliveryFee,
      taxTotal,
      grandTotal,
      appliedOffers,
    }),
    serverValidActions: parseValidActions(source["validActions"]),
  });
}

function localizedName(
  source: Record<string, unknown>,
  prefix: "legalEntity" | "brand" | "outlet" | "kitchen" | "salesChannel",
): Readonly<{ en: string; ar: string }> {
  return Object.freeze({
    en: string(source[`${prefix}NameEn`], `${prefix} English name`),
    ar: string(source[`${prefix}NameAr`], `${prefix} Arabic name`),
  });
}

export function adaptOrderPaymentAggregate(
  data: unknown,
): OrderPaymentAggregateViewModel {
  const detail = record(data, "Payment detail");
  const source = record(detail["orderAggregate"], "Order payment aggregate");
  const currency = string(source["currency"], "Payment currency");
  const rawCounts = record(source["statusCounts"], "Payment status counts");
  const statusCounts: Record<string, number> = {};
  for (const [status, count] of Object.entries(rawCounts)) {
    statusCounts[status] = nonNegativeInteger(count, `Payment ${status} count`);
  }
  if (typeof source["reconciliationRequired"] !== "boolean") {
    throw new TypeError("Payment reconciliation flag must be boolean");
  }
  return Object.freeze({
    attemptCount: nonNegativeInteger(
      source["attemptCount"],
      "Payment attempt count",
    ),
    statusCounts: Object.freeze(statusCounts),
    totalAttemptedAmount: parseMoney({
      amount: source["totalAttemptedAmount"],
      currency,
    }),
    capturedAmount: parseMoney({ amount: source["capturedAmount"], currency }),
    fullyRefundedAmount: parseMoney({
      amount: source["fullyRefundedAmount"],
      currency,
    }),
    latestPaymentId: optionalString(
      source["latestPaymentId"],
      "Latest payment id",
    ),
    latestStatus: optionalString(
      source["latestStatus"],
      "Latest payment status",
    ),
    reconciliationRequired: source["reconciliationRequired"],
  });
}

export function adaptOrderPaymentEvents(
  data: unknown,
): readonly OrderPaymentEventViewModel[] {
  const page = record(data, "Payment search");
  const content = page["content"];
  if (!Array.isArray(content)) {
    throw new TypeError("Payment search content must be an array");
  }
  return Object.freeze(
    content.map((item) => {
      const source = record(item, "Payment event");
      const currency = string(source["currency"], "Payment currency");
      const actions = Array.isArray(source["validActions"])
        ? source["validActions"].filter(
            (action): action is string => typeof action === "string",
          )
        : [];
      return Object.freeze({
        id: string(source["id"], "Payment id"),
        status: string(source["status"], "Payment status"),
        amount: parseMoney({ amount: source["amount"], currency }),
        provider: optionalString(source["provider"], "Payment provider"),
        createdAt: parseUtcInstant(source["createdAt"]),
        validActions: Object.freeze(actions),
      });
    }),
  );
}

export function adaptOrderDelivery(
  data: unknown,
): OrderDeliveryViewModel | null {
  if (!Array.isArray(data) || data.length === 0) return null;
  const source = record(data[0], "Delivery");
  const actions = Array.isArray(source["validActions"])
    ? source["validActions"].filter(
        (action): action is string => typeof action === "string",
      )
    : [];
  return Object.freeze({
    id: string(source["id"], "Delivery id"),
    status: string(source["status"], "Delivery status"),
    courierId: optionalString(source["courierId"], "Courier id"),
    zoneId: optionalString(source["zoneId"], "Zone id"),
    estimatedDeliveryAt:
      source["estimatedDeliveryAt"] === null ||
      source["estimatedDeliveryAt"] === undefined
        ? null
        : parseUtcInstant(source["estimatedDeliveryAt"]),
    validActions: Object.freeze(actions),
  });
}

export function adaptOrderAuditEvents(
  data: unknown,
): readonly OrderAuditEventViewModel[] {
  if (!Array.isArray(data)) return [];
  return Object.freeze(
    data.flatMap((item) => {
      if (typeof item !== "object" || item === null) return [];
      const source = item as Record<string, unknown>;
      if (
        typeof source["id"] !== "string" ||
        typeof source["action"] !== "string"
      ) {
        return [];
      }
      return [
        Object.freeze({
          id: source["id"],
          action: source["action"],
          createdAt: parseUtcInstant(source["createdAt"]),
        }),
      ];
    }),
  );
}

export function snapshotsAreImmutable(
  first: OrderDetailViewModel,
  second: OrderDetailViewModel,
): boolean {
  return (
    first.grandTotal.amount === second.grandTotal.amount &&
    first.items[0]?.unitPrice.amount === second.items[0]?.unitPrice.amount &&
    first.items[0]?.taxSnapshot.amount ===
      second.items[0]?.taxSnapshot.amount &&
    first.quote.discountTotal.amount === second.quote.discountTotal.amount
  );
}

function parseValidActions(value: unknown): readonly OrderDetailAction[] {
  return parseServerAllowedActions(
    value,
    orderDetailActions,
    "Order validActions",
  );
}

export function maskOrderCustomerId(customerId: string): string {
  if (customerId.length < 8) return "••••";
  return `${customerId.slice(0, 4)}…${customerId.slice(-4)}`;
}

function adaptOffers(
  value: unknown,
  currency: unknown,
): readonly OrderOfferSnapshotViewModel[] {
  if (value === undefined || value === null) return Object.freeze([]);
  if (!Array.isArray(value)) {
    throw new TypeError("Applied offers must be an array");
  }
  return Object.freeze(
    value.map((item) => {
      const source = record(item, "Offer snapshot");
      return Object.freeze({
        offerId: string(source["offerId"], "Offer id"),
        code: string(source["code"], "Offer code"),
        titleEn: string(source["titleEn"], "English offer title"),
        titleAr: string(source["titleAr"], "Arabic offer title"),
        discountAmount: money(source, "discountAmount", currency),
        explanationEn: string(source["explanationEn"], "English explanation"),
        explanationAr: string(source["explanationAr"], "Arabic explanation"),
      });
    }),
  );
}

function adaptItem(item: unknown, currency: unknown): OrderItemViewModel {
  const source = record(item, "Order item");
  if (!Array.isArray(source["modifiers"])) {
    throw new TypeError("Order item modifiers must be an array");
  }
  const specifications = source["specifications"] ?? [];
  if (!Array.isArray(specifications)) {
    throw new TypeError("Order item specifications must be an array");
  }
  return Object.freeze({
    id: string(source["id"], "Order item id"),
    kitchenId: optionalString(source["kitchenId"], "Order item kitchen id"),
    kitchenName:
      source["kitchenId"] === null || source["kitchenId"] === undefined
        ? null
        : localizedName(source, "kitchen"),
    nameEn: string(source["nameEn"], "English item name"),
    nameAr: string(source["nameAr"], "Arabic item name"),
    quantity: positiveInteger(source["quantity"], "Order item quantity"),
    unitPrice: money(source, "unitPrice", currency),
    totalPrice: money(source, "totalPrice", currency),
    taxSnapshot: optionalMoney(source, "taxSnapshot", currency),
    discountSnapshot: optionalMoney(source, "discountSnapshot", currency),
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
    specifications: Object.freeze(
      specifications.map((specification) => {
        const detail = record(specification, "Order specification");
        return Object.freeze({
          id: string(detail["id"], "Specification snapshot id"),
          specificationNameEn: string(
            detail["specificationNameEn"],
            "English specification name",
          ),
          specificationNameAr: string(
            detail["specificationNameAr"],
            "Arabic specification name",
          ),
          optionNameEn: string(
            detail["optionNameEn"],
            "English specification option name",
          ),
          optionNameAr: string(
            detail["optionNameAr"],
            "Arabic specification option name",
          ),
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
