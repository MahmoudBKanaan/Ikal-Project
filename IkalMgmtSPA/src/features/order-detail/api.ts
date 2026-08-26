import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import {
  generatedOperationPath,
  type GeneratedOperationId,
} from "@shared/api/adapters/generated-operations";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest, dangerousApiMutation } from "@shared/api/client/request";
import {
  adaptOrderAuditEvents,
  adaptOrderDelivery,
  adaptOrderDetail,
  adaptOrderPaymentAggregate,
  adaptOrderPaymentEvents,
  type OrderDetailAction,
} from "./model";

export interface OrderTransitionViewModel {
  readonly orderId: string;
  readonly status: string;
  readonly changedAt: UtcInstant;
}

const transitionOperation: Readonly<
  Record<OrderDetailAction, GeneratedOperationId>
> = Object.freeze({
  ACCEPT: "accept",
  SEND_TO_KITCHEN: "sendToKitchen",
  MARK_PREPARING: "markPreparing",
  MARK_READY: "markReady",
  OUT_FOR_DELIVERY: "markOutForDelivery",
  COMPLETE: "complete_1",
  CANCEL: "cancel",
});

function parseTransition(data: unknown): OrderTransitionViewModel {
  if (typeof data !== "object" || data === null) {
    throw new TypeError("Order transition must be an object");
  }
  const source = data as Record<string, unknown>;
  if (
    typeof source["orderId"] !== "string" ||
    typeof source["status"] !== "string"
  ) {
    throw new TypeError("Order transition fields are invalid");
  }
  return Object.freeze({
    orderId: source["orderId"],
    status: source["status"],
    changedAt: parseUtcInstant(source["changedAt"]),
  });
}

export class OrderDetailClient {
  constructor(
    private readonly transport: HttpTransport,
    private readonly locale: () => ApiLocale,
  ) {}

  async load(orderId: string, signal?: AbortSignal) {
    return this.transport.request({
      operationKey: "orders.detail.read",
      path: generatedOperationPath("getOrder", { path: { id: orderId } }),
      locale: this.locale(),
      parseData: adaptOrderDetail,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    });
  }

  async transition(
    orderId: string,
    action: OrderDetailAction,
    reason: string | null = null,
  ) {
    return this.transport.request({
      operationKey: `orders.detail.${action.toLowerCase()}`,
      path: generatedOperationPath(transitionOperation[action], {
        path: { id: orderId },
      }),
      locale: this.locale(),
      method: "POST",
      parseData: parseTransition,
      retryMode: "none",
      ...(action === "CANCEL" && reason !== null
        ? {
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ reason }),
          }
        : {}),
    });
  }
}

export async function loadOrderHistory(
  locale: ApiLocale,
  orderId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "orders.history",
      path: generatedOperationPath("history", { path: { id: orderId } }),
      locale,
      parseData: (value: unknown): readonly Record<string, unknown>[] =>
        Array.isArray(value)
          ? value.filter(
              (entry): entry is Record<string, unknown> =>
                typeof entry === "object" &&
                entry !== null &&
                !Array.isArray(entry),
            )
          : [],
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadOrderPaymentAggregate(
  locale: ApiLocale,
  orderId: string,
  signal?: AbortSignal,
) {
  const search = await apiRequest({
    operationKey: "payments.order.search",
    path: generatedOperationPath("searchManagementPayments", {
      query: { orderId, page: 0, size: 20 },
    }),
    locale,
    parseData: (value: unknown): Record<string, unknown> => {
      if (typeof value !== "object" || value === null || Array.isArray(value)) {
        throw new TypeError("Payment search must be an object");
      }
      return value as Record<string, unknown>;
    },
    retryMode: "safe-read",
    ...(signal === undefined ? {} : { signal }),
  });
  const content: unknown = search.data["content"];
  if (!Array.isArray(content)) {
    throw new TypeError("Payment search content must be an array");
  }
  const latest: unknown = (content as unknown[])[0];
  if (latest === undefined) return null;
  if (
    typeof latest !== "object" ||
    latest === null ||
    typeof (latest as Record<string, unknown>)["id"] !== "string"
  ) {
    throw new TypeError("Payment summary id is invalid");
  }
  return (
    await apiRequest({
      operationKey: "payments.order.aggregate",
      path: generatedOperationPath("getManagementPayment", {
        path: { id: (latest as Record<string, unknown>)["id"] as string },
      }),
      locale,
      parseData: adaptOrderPaymentAggregate,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadOrderPaymentEvents(
  locale: ApiLocale,
  orderId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "payments.order.events",
      path: generatedOperationPath("searchManagementPayments", {
        query: { orderId, page: 0, size: 50 },
      }),
      locale,
      parseData: adaptOrderPaymentEvents,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadOrderDelivery(
  locale: ApiLocale,
  orderId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "deliveries.order",
      path: generatedOperationPath("searchDeliveries", {
        query: { orderId },
      }),
      locale,
      parseData: adaptOrderDelivery,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadOrderAuditEvents(
  locale: ApiLocale,
  orderId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "audit.order.events",
      path: generatedOperationPath("searchAuditEvents"),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        resourceType: "ORDER",
        resourceId: orderId,
        limit: 50,
        offset: 0,
      }),
      parseData: adaptOrderAuditEvents,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function requestOrderRefund(
  locale: ApiLocale,
  orderId: string,
  idempotencyKey = crypto.randomUUID(),
) {
  return dangerousApiMutation({
    operationKey: "orders.refund-request",
    path: generatedOperationPath("refund", { path: { id: orderId } }),
    locale,
    method: "POST",
    parseData: (value) => value,
    replayProtection: { kind: "idempotency-key", value: idempotencyKey },
  });
}

export async function rejectOrderRefund(
  locale: ApiLocale,
  orderId: string,
  reason: string,
  idempotencyKey = crypto.randomUUID(),
) {
  return dangerousApiMutation({
    operationKey: "orders.refund-reject",
    path: generatedOperationPath("rejectRefund", {
      path: { id: orderId },
    }),
    locale,
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ reason }),
    parseData: (value) => value,
    replayProtection: { kind: "idempotency-key", value: idempotencyKey },
  });
}

export async function approveOrderRefund(
  locale: ApiLocale,
  paymentId: string,
  amount: string,
  reason: string,
  idempotencyKey = crypto.randomUUID(),
) {
  return dangerousApiMutation({
    operationKey: "payments.refund.approve",
    path: generatedOperationPath("refundManagementPayment", {
      path: { id: paymentId },
    }),
    locale,
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ amount, reason }),
    parseData: (value) => value,
    replayProtection: { kind: "idempotency-key", value: idempotencyKey },
  });
}

export async function verifyOrderPayment(
  locale: ApiLocale,
  paymentId: string,
  idempotencyKey = crypto.randomUUID(),
) {
  return dangerousApiMutation({
    operationKey: "payments.verify",
    path: generatedOperationPath("verifyManagementPayment", {
      path: { id: paymentId },
    }),
    locale,
    method: "POST",
    parseData: (value) => value,
    replayProtection: { kind: "idempotency-key", value: idempotencyKey },
  });
}

export async function retryOrderPayment(
  locale: ApiLocale,
  paymentId: string,
  idempotencyKey = crypto.randomUUID(),
) {
  return dangerousApiMutation({
    operationKey: "payments.retry",
    path: generatedOperationPath("retryManagementPayment", {
      path: { id: paymentId },
    }),
    locale,
    method: "POST",
    parseData: (value) => value,
    replayProtection: { kind: "idempotency-key", value: idempotencyKey },
  });
}

export async function assignOrderDelivery(
  locale: ApiLocale,
  deliveryId: string,
  courierId: string,
  idempotencyKey = crypto.randomUUID(),
) {
  return dangerousApiMutation({
    operationKey: "deliveries.assign",
    path: generatedOperationPath("assignDeliveryCourier", {
      path: { id: deliveryId },
    }),
    locale,
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ courierId }),
    parseData: (value) => value,
    replayProtection: { kind: "idempotency-key", value: idempotencyKey },
  });
}

export async function loadOrderDetail(
  locale: ApiLocale,
  orderId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "orders.detail.read",
      path: generatedOperationPath("getOrder", { path: { id: orderId } }),
      locale,
      parseData: adaptOrderDetail,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function transitionOrderDetail(
  locale: ApiLocale,
  orderId: string,
  action: OrderDetailAction,
  reason: string | null = null,
) {
  return (
    await apiRequest({
      operationKey: `orders.detail.${action.toLowerCase()}`,
      path: generatedOperationPath(transitionOperation[action], {
        path: { id: orderId },
      }),
      locale,
      method: "POST",
      parseData: parseTransition,
      retryMode: "none",
      ...(action === "CANCEL" && reason !== null
        ? {
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ reason }),
          }
        : {}),
    })
  ).data;
}
