import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import { parseMoney, type Money } from "@shared/api/adapters/money";

export const ordersBoardPermissions = Object.freeze({
  read: "orders.order.read",
  accept: "orders.order.accept",
  manage: "orders.order.manage",
  complete: "orders.order.complete",
  cancel: "orders.order.cancel",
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
  MARK_READY: ordersBoardPermissions.manage,
  COMPLETE: ordersBoardPermissions.complete,
  CANCEL: ordersBoardPermissions.cancel,
});
export type OrderBoardAction = keyof typeof orderActionPermissions;

export function visibleOrderActions(
  serverValidActions: readonly OrderBoardAction[],
  effectivePermissions: ReadonlySet<string>,
): readonly OrderBoardAction[] {
  return Object.freeze(
    serverValidActions.filter((action) =>
      effectivePermissions.has(orderActionPermissions[action]),
    ),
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
export type OrderStatusFilter = (typeof orderStatuses)[number];

export const orderTypes = Object.freeze([
  "PICKUP",
  "DELIVERY",
  "DINE_IN",
  "DRIVE_THROUGH",
  "PLATFORM_DELIVERY",
] as const);
export type OrderTypeFilter = (typeof orderTypes)[number];

export interface OrdersBoardFilters {
  readonly status: OrderStatusFilter | null;
  readonly orderType: OrderTypeFilter | null;
  readonly placedFrom: UtcInstant | null;
  readonly placedTo: UtcInstant | null;
  readonly page: number;
  readonly size: number;
}

export const defaultOrdersBoardFilters: OrdersBoardFilters = Object.freeze({
  status: null,
  orderType: null,
  placedFrom: null,
  placedTo: null,
  page: 0,
  size: 20,
});

export const ORDERS_BOARD_MAX_PAGE_SIZE = 100;

export interface OrderBoardItemViewModel {
  readonly id: string;
  readonly legalEntityId: string;
  readonly brandId: string;
  readonly outletId: string;
  readonly kitchenId: string | null;
  readonly orderType: string;
  readonly status: string;
  readonly grandTotal: Money;
  readonly placedAt: UtcInstant | null;
  readonly createdAt: UtcInstant;
  readonly displayOrderNumber: null;
  readonly paymentStatus: null;
  readonly urgentException: null;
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
      const rawActions = record["validActions"];
      return Object.freeze({
        id: requiredString(record, "id"),
        legalEntityId: requiredString(record, "legalEntityId"),
        brandId: requiredString(record, "brandId"),
        outletId: requiredString(record, "outletId"),
        kitchenId:
          kitchenId === null ? null : requiredString(record, "kitchenId"),
        orderType: requiredString(record, "orderType"),
        status: requiredString(record, "status"),
        grandTotal: parseMoney({
          amount: record["grandTotal"],
          currency: record["currency"],
        }),
        placedAt: placedAt === null ? null : parseUtcInstant(placedAt),
        createdAt: parseUtcInstant(record["createdAt"]),
        displayOrderNumber: null,
        paymentStatus: null,
        urgentException: null,
        serverValidActions: parseServerActions(rawActions),
      });
    }),
  );
}

function parseServerActions(value: unknown): readonly OrderBoardAction[] {
  if (value === undefined) return Object.freeze([]);
  if (!Array.isArray(value)) {
    throw new TypeError("Order validActions must be an array");
  }
  return Object.freeze(
    value.map((action) => {
      if (typeof action !== "string" || !(action in orderActionPermissions)) {
        throw new TypeError("Order validActions contains an unknown action");
      }
      return action as OrderBoardAction;
    }),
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
    mayAccept: effectivePermissions.has(ordersBoardPermissions.accept),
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
    outletId: scope.outlet?.id,
    kitchenId: scope.kitchen?.id,
    status: filters.status ?? undefined,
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
