import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import { adaptOrderDetail, type OrderDetailAction } from "./model";

export interface OrderTransitionViewModel {
  readonly orderId: string;
  readonly status: string;
  readonly changedAt: UtcInstant;
}

const transitionPaths: Readonly<Record<OrderDetailAction, string>> =
  Object.freeze({
    ACCEPT: "accept",
    SEND_TO_KITCHEN: "send-to-kitchen",
    READY: "ready",
    COMPLETE: "complete",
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
      path: `/api/v1/orders/${encodeURIComponent(orderId)}`,
      locale: this.locale(),
      parseData: adaptOrderDetail,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    });
  }

  async transition(orderId: string, action: OrderDetailAction) {
    return this.transport.request({
      operationKey: `orders.detail.${action.toLowerCase()}`,
      path: `/api/v1/orders/${encodeURIComponent(orderId)}/${transitionPaths[action]}`,
      locale: this.locale(),
      method: "POST",
      parseData: parseTransition,
      retryMode: "none",
    });
  }
}

export async function loadOrderDetail(
  locale: ApiLocale,
  orderId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "orders.detail.read",
      path: `/api/v1/orders/${encodeURIComponent(orderId)}`,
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
) {
  return (
    await apiRequest({
      operationKey: `orders.detail.${action.toLowerCase()}`,
      path: `/api/v1/orders/${encodeURIComponent(orderId)}/${transitionPaths[action]}`,
      locale,
      method: "POST",
      parseData: parseTransition,
      retryMode: "none",
    })
  ).data;
}
