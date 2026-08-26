import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import { parseMoney, type Money } from "@shared/api/adapters/money";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  parseServerAllowedActions,
  permittedServerActions,
} from "@shared/actions/server-actions";

export const ordersBoardPermissions = Object.freeze({
  read: Permission.OrdersOrderRead,
  manage: Permission.OrdersOrderManage,
  accept: Permission.OrdersOrderAccept,
  complete: Permission.OrdersOrderComplete,
  cancel: Permission.OrdersOrderCancel,
});

export const ordersBoardPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  orderPayloadsAllowedInUrlsLogsOrAnalytics: false,
  signedUrlsAllowed: false,
  clearOnLogoutOrScopeChange: true,
});

export const orderActionPermissions = Object.freeze({
  ACCEPT: ordersBoardPermissions.accept,
  SEND_TO_KITCHEN: ordersBoardPermissions.manage,
  MARK_PREPARING: ordersBoardPermissions.manage,
  MARK_READY: ordersBoardPermissions.manage,
  OUT_FOR_DELIVERY: ordersBoardPermissions.manage,
  COMPLETE: ordersBoardPermissions.complete,
  CANCEL: ordersBoardPermissions.cancel,
});
export type OrderBoardAction = keyof typeof orderActionPermissions;

export function assertCurrentOrderVersion(
  expectedVersion: number,
  currentVersion: number,
): void {
  if (expectedVersion !== currentVersion) {
    throw new Error("VERSION_CONFLICT");
  }
}

export function visibleOrderActions(
  serverValidActions: readonly OrderBoardAction[],
  effectivePermissions: ReadonlySet<string>,
): readonly OrderBoardAction[] {
  return permittedServerActions(
    serverValidActions,
    (action) =>
      effectivePermissions.has(orderActionPermissions[action]) &&
      (action !== "ACCEPT" ||
        effectivePermissions.has(ordersBoardPermissions.manage)),
  );
}

export class OrderActionSubmissionGuard {
  readonly #inFlight = new Set<string>();

  begin(orderId: string, action: OrderBoardAction): boolean {
    void action;
    if (this.#inFlight.has(orderId)) return false;
    this.#inFlight.add(orderId);
    return true;
  }

  finish(orderId: string, action: OrderBoardAction): void {
    void action;
    this.#inFlight.delete(orderId);
  }

  isSubmitting(orderId: string, action: OrderBoardAction): boolean {
    void action;
    return this.#inFlight.has(orderId);
  }
}

export interface OrdersBoardPollingPolicy {
  readonly visibleIntervalMs: number;
  readonly hiddenIntervalMs: null;
}

export const ordersBoardPollingPolicy: OrdersBoardPollingPolicy = Object.freeze(
  {
    visibleIntervalMs: 15_000,
    hiddenIntervalMs: null,
  },
);

export function ordersBoardPollingInterval(
  enabled: boolean,
  visibility: DocumentVisibilityState,
): number | null {
  if (!enabled || visibility !== "visible") return null;
  return ordersBoardPollingPolicy.visibleIntervalMs;
}

export const newOrderCuePolicy = Object.freeze({
  accessibilityApproved: false,
  operationsApproved: false,
  audibleEnabled: false,
  visualEnabled: false,
});

export function approvedNewOrderCues(approvals: {
  readonly accessibilityApproved: boolean;
  readonly operationsApproved: boolean;
}) {
  const approved =
    approvals.accessibilityApproved && approvals.operationsApproved;
  return Object.freeze({
    audibleEnabled: approved,
    visualEnabled: approved,
  });
}

export const orderStatuses = Object.freeze([
  "DRAFT",
  "PLACED",
  "ACCEPTED",
  "SENT_TO_KITCHEN",
  "PREPARING",
  "READY",
  "OUT_FOR_DELIVERY",
  "COMPLETED",
  "CANCELLED",
  "REFUND_REQUESTED",
  "REFUNDED",
] as const);
export const orderStatusFilters = Object.freeze([
  "OPERATIONAL",
  ...orderStatuses,
] as const);
export type OrderStatusFilter = (typeof orderStatusFilters)[number];

export const orderTypes = Object.freeze([
  "PICKUP",
  "DELIVERY",
  "DINE_IN",
  "DRIVE_THROUGH",
  "PLATFORM_DELIVERY",
] as const);
export type OrderTypeFilter = (typeof orderTypes)[number];

export const paymentMethods = Object.freeze([
  "CASH",
  "CARD",
  "MADA",
  "APPLE_PAY",
  "STC_PAY",
  "BANK_TRANSFER",
  "PLATFORM",
] as const);
export type PaymentMethod = (typeof paymentMethods)[number];

export const paymentStatuses = Object.freeze([
  "INITIATED",
  "AUTHORIZED",
  "CAPTURED",
  "FAILED",
  "CANCELLED",
  "REFUNDED",
  "PARTIALLY_REFUNDED",
] as const);
export type PaymentStatus = (typeof paymentStatuses)[number];

export interface OrdersBoardFilters {
  readonly status: OrderStatusFilter | null;
  readonly outletId: string | null;
  readonly kitchenId: string | null;
  readonly salesChannelId: string | null;
  readonly orderType: OrderTypeFilter | null;
  readonly placedFrom: UtcInstant | null;
  readonly placedTo: UtcInstant | null;
  readonly page: number;
  readonly size: number;
}

export const defaultOrdersBoardFilters: OrdersBoardFilters = Object.freeze({
  status: "OPERATIONAL",
  outletId: null,
  kitchenId: null,
  salesChannelId: null,
  orderType: null,
  placedFrom: null,
  placedTo: null,
  page: 0,
  size: 20,
});

const RIYADH_UTC_OFFSET_MILLISECONDS = 3 * 60 * 60 * 1_000;

export function ordersBoardFiltersForRiyadhDay(
  now: Date = new Date(),
): OrdersBoardFilters {
  const riyadhNow = new Date(now.getTime() + RIYADH_UTC_OFFSET_MILLISECONDS);
  const startOfRiyadhDay =
    Date.UTC(
      riyadhNow.getUTCFullYear(),
      riyadhNow.getUTCMonth(),
      riyadhNow.getUTCDate(),
    ) - RIYADH_UTC_OFFSET_MILLISECONDS;
  return Object.freeze({
    ...defaultOrdersBoardFilters,
    placedFrom: parseUtcInstant(new Date(startOfRiyadhDay).toISOString()),
    placedTo: parseUtcInstant(
      new Date(startOfRiyadhDay + 24 * 60 * 60 * 1_000 - 1).toISOString(),
    ),
  });
}

export const ORDERS_BOARD_MAX_PAGE_SIZE = 100;

export interface OrderBoardItemViewModel {
  readonly id: string;
  readonly legalEntityId: string;
  readonly brandId: string;
  readonly brandName: Readonly<{ ar: string; en: string }>;
  readonly outletId: string;
  readonly outletName: Readonly<{ ar: string; en: string }>;
  readonly kitchenId: string | null;
  readonly kitchenName: Readonly<{ ar: string; en: string }> | null;
  readonly salesChannelId: string;
  readonly salesChannelName: Readonly<{ ar: string; en: string }>;
  readonly orderType: string;
  readonly status: string;
  readonly grandTotal: Money;
  readonly placedAt: UtcInstant | null;
  readonly createdAt: UtcInstant;
  readonly preparationStartedAt: UtcInstant | null;
  readonly preparationDueAt: UtcInstant | null;
  readonly preparationDurationMinutes: number | null;
  readonly displayOrderNumber: string;
  readonly paymentMethod: PaymentMethod | null;
  readonly paymentStatus: PaymentStatus | null;
  readonly urgentException: null;
  readonly optimisticVersion: number;
  readonly serverValidActions: readonly OrderBoardAction[];
}

function requiredString(record: Record<string, unknown>, key: string): string {
  const value = record[key];
  if (typeof value !== "string" || value.length === 0) {
    throw new TypeError(`Order field ${key} must be a non-empty string`);
  }
  return value;
}

export function adaptOrderBoardItems(
  data: unknown,
): readonly OrderBoardItemViewModel[] {
  if (!Array.isArray(data))
    throw new TypeError("Order content must be an array");
  return Object.freeze(
    data.map((item) => {
      if (typeof item !== "object" || item === null) {
        throw new TypeError("Order summary must be an object");
      }
      const record = item as Record<string, unknown>;
      const kitchenId = record["kitchenId"];
      const placedAt = record["placedAt"];
      const preparationStartedAt = record["preparationStartedAt"];
      const preparationDueAt = record["preparationDueAt"];
      const preparationDurationMinutes = record["preparationDurationMinutes"];
      const rawActions = record["validActions"];
      const brandId = requiredString(record, "brandId");
      const outletId = requiredString(record, "outletId");
      const salesChannelId = requiredString(record, "salesChannelId");
      const normalizedKitchenId =
        kitchenId === null ? null : requiredString(record, "kitchenId");
      return Object.freeze({
        id: requiredString(record, "id"),
        legalEntityId: requiredString(record, "legalEntityId"),
        brandId,
        brandName: localizedDirectoryName(record, "brand"),
        outletId,
        outletName: localizedDirectoryName(record, "outlet"),
        kitchenId: normalizedKitchenId,
        kitchenName:
          normalizedKitchenId === null
            ? null
            : localizedDirectoryName(record, "kitchen"),
        salesChannelId,
        salesChannelName: localizedDirectoryName(record, "salesChannel"),
        orderType: requiredString(record, "orderType"),
        status: requiredString(record, "status"),
        grandTotal: parseMoney({
          amount: normalizeApiMoneyAmount(record["grandTotal"]),
          currency: record["currency"],
        }),
        placedAt: placedAt === null ? null : parseUtcInstant(placedAt),
        createdAt: parseUtcInstant(record["createdAt"]),
        preparationStartedAt:
          preparationStartedAt == null
            ? null
            : parseUtcInstant(preparationStartedAt),
        preparationDueAt:
          preparationDueAt == null ? null : parseUtcInstant(preparationDueAt),
        preparationDurationMinutes:
          preparationDurationMinutes == null
            ? null
            : nonNegativeInteger(record, "preparationDurationMinutes"),
        displayOrderNumber: requiredString(record, "orderNumber"),
        paymentMethod: optionalCanonicalValue(
          record,
          "paymentMethod",
          paymentMethods,
        ),
        paymentStatus: optionalCanonicalValue(
          record,
          "paymentStatus",
          paymentStatuses,
        ),
        urgentException: null,
        optimisticVersion: nonNegativeInteger(record, "version"),
        serverValidActions: parseServerActions(rawActions),
      });
    }),
  );
}

function optionalCanonicalValue<T extends string>(
  record: Record<string, unknown>,
  key: string,
  allowed: readonly T[],
): T | null {
  const value = record[key];
  if (value == null) return null;
  if (typeof value !== "string" || !allowed.includes(value as T)) {
    throw new TypeError(`Order field ${key} is invalid`);
  }
  return value as T;
}

function localizedDirectoryName(
  record: Record<string, unknown>,
  prefix: "brand" | "outlet" | "kitchen" | "salesChannel",
): Readonly<{ ar: string; en: string }> {
  const en = record[`${prefix}NameEn`];
  const ar = record[`${prefix}NameAr`];
  return Object.freeze({
    en: typeof en === "string" && en.trim() ? en.trim() : "Unavailable",
    ar: typeof ar === "string" && ar.trim() ? ar.trim() : "غير متاح",
  });
}

function normalizeApiMoneyAmount(value: unknown): unknown {
  if (typeof value !== "number") return value;
  if (!Number.isFinite(value) || value < 0) {
    throw new TypeError("Money amount must be a non-negative decimal number");
  }
  const decimal = value.toString();
  if (decimal.includes("e") || decimal.includes("E")) {
    throw new TypeError("Money amount must not use exponent notation");
  }
  return decimal;
}

function parseServerActions(value: unknown): readonly OrderBoardAction[] {
  return parseServerAllowedActions(
    value,
    Object.keys(orderActionPermissions) as OrderBoardAction[],
    "Order validActions",
  );
}

export interface OrdersBoardPageViewModel {
  readonly orders: readonly OrderBoardItemViewModel[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
}

function nonNegativeInteger(
  record: Record<string, unknown>,
  key: string,
): number {
  const value = record[key];
  if (typeof value !== "number" || !Number.isSafeInteger(value) || value < 0) {
    throw new TypeError(`Order page ${key} must be a non-negative integer`);
  }
  return value;
}

export function adaptOrdersBoardPage(data: unknown): OrdersBoardPageViewModel {
  if (typeof data !== "object" || data === null) {
    throw new TypeError("Order page must be an object");
  }
  const record = data as Record<string, unknown>;
  const size = nonNegativeInteger(record, "size");
  if (size < 1 || size > ORDERS_BOARD_MAX_PAGE_SIZE) {
    throw new TypeError("Order page size must be between 1 and 100");
  }
  return Object.freeze({
    orders: adaptOrderBoardItems(record["content"]),
    page: nonNegativeInteger(record, "page"),
    size,
    totalElements: nonNegativeInteger(record, "totalElements"),
    totalPages: nonNegativeInteger(record, "totalPages"),
  });
}

export function ordersBoardAccess(effectivePermissions: ReadonlySet<string>) {
  return Object.freeze({
    mayLoad: effectivePermissions.has(ordersBoardPermissions.read),
    mayAccept:
      effectivePermissions.has(ordersBoardPermissions.accept) &&
      effectivePermissions.has(ordersBoardPermissions.manage),
    mayManageKitchen: effectivePermissions.has(ordersBoardPermissions.manage),
    mayComplete: effectivePermissions.has(ordersBoardPermissions.complete),
    mayCancel: effectivePermissions.has(ordersBoardPermissions.cancel),
  });
}

function validateFilters(filters: OrdersBoardFilters): void {
  if (!Number.isSafeInteger(filters.page) || filters.page < 0) {
    throw new TypeError("Order page must be a non-negative integer");
  }
  if (
    !Number.isSafeInteger(filters.size) ||
    filters.size < 1 ||
    filters.size > ORDERS_BOARD_MAX_PAGE_SIZE
  ) {
    throw new TypeError("Order page size must be between 1 and 100");
  }
  if (
    filters.placedFrom !== null &&
    filters.placedTo !== null &&
    filters.placedFrom > filters.placedTo
  ) {
    throw new TypeError("placedFrom must not be after placedTo");
  }
}

export function ordersBoardSearchParams(
  scope: CurrentScope,
  filters: OrdersBoardFilters,
): URLSearchParams {
  validateFilters(filters);
  const params = new URLSearchParams({
    page: String(filters.page),
    size: String(filters.size),
  });
  const values = {
    legalEntityId: scope.legalEntity?.id,
    brandId: scope.brand?.id,
    outletId: filters.outletId ?? scope.outlet?.id,
    kitchenId: filters.kitchenId ?? scope.kitchen?.id,
    salesChannelId: filters.salesChannelId ?? undefined,
    operational: filters.status === "OPERATIONAL" ? "true" : undefined,
    status:
      filters.status === "OPERATIONAL"
        ? undefined
        : (filters.status ?? undefined),
    orderType: filters.orderType ?? undefined,
    placedFrom: filters.placedFrom ?? undefined,
    placedTo: filters.placedTo ?? undefined,
  };
  Object.entries(values).forEach(([key, value]) => {
    if (value !== undefined) params.set(key, value);
  });
  return params;
}

export function ordersBoardQueryKey(
  scope: CurrentScope,
  filters: OrdersBoardFilters = defaultOrdersBoardFilters,
) {
  validateFilters(filters);
  return [
    "orders",
    "board",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    filters.status,
    filters.outletId,
    filters.kitchenId,
    filters.salesChannelId,
    filters.orderType,
    filters.placedFrom,
    filters.placedTo,
    filters.page,
    filters.size,
  ] as const;
}

export type OrdersBoardState =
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
      readonly page: OrdersBoardPageViewModel;
    };
