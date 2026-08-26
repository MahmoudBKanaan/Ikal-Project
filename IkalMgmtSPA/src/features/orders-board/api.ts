import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  generatedOperationPath,
  type GeneratedOperationId,
} from "@shared/api/adapters/generated-operations";
import type { CurrentScope } from "@shared/scope/current-scope";
import {
  adaptOrdersBoardPage,
  ordersBoardSearchParams,
  type OrderBoardAction,
  type OrdersBoardFilters,
} from "./model";

const transitionOperation: Readonly<
  Record<OrderBoardAction, GeneratedOperationId>
> = Object.freeze({
  ACCEPT: "accept",
  SEND_TO_KITCHEN: "sendToKitchen",
  MARK_PREPARING: "markPreparing",
  MARK_READY: "markReady",
  OUT_FOR_DELIVERY: "markOutForDelivery",
  COMPLETE: "complete_1",
  CANCEL: "cancel",
});

export async function loadOrdersBoard(
  locale: ApiLocale,
  scope: CurrentScope,
  filters: OrdersBoardFilters,
  signal?: AbortSignal,
) {
  const query = ordersBoardSearchParams(scope, filters);
  return (
    await apiRequest({
      operationKey: "orders.search",
      path: generatedOperationPath("searchOrders", { query }),
      locale,
      parseData: adaptOrdersBoardPage,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadAllowedOrderActions(
  locale: ApiLocale,
  orderId: string,
  signal?: AbortSignal,
): Promise<{
  readonly version: number;
  readonly validActions: readonly OrderBoardAction[];
}> {
  return (
    await apiRequest({
      operationKey: "orders.allowed-actions",
      path: generatedOperationPath("getAllowedActions", {
        path: { id: orderId },
      }),
      locale,
      parseData: (data) => {
        if (typeof data !== "object" || data === null) {
          throw new TypeError("Order allowed actions must be an object");
        }
        const record = data as Record<string, unknown>;
        const version = record["version"];
        const actions = record["validActions"];
        if (!Number.isSafeInteger(version) || (version as number) < 0) {
          throw new TypeError(
            "Order allowed actions version must be non-negative",
          );
        }
        if (!Array.isArray(actions)) {
          throw new TypeError("Order allowed actions must be an array");
        }
        const allowed = new Set<OrderBoardAction>([
          "ACCEPT",
          "SEND_TO_KITCHEN",
          "MARK_PREPARING",
          "MARK_READY",
          "OUT_FOR_DELIVERY",
          "COMPLETE",
          "CANCEL",
        ]);
        return Object.freeze({
          version: version as number,
          validActions: Object.freeze(
            actions.map((action) => {
              if (
                typeof action !== "string" ||
                !allowed.has(action as OrderBoardAction)
              ) {
                throw new TypeError(
                  "Order allowed actions contains an unknown action",
                );
              }
              return action as OrderBoardAction;
            }),
          ),
        });
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function transitionOrder(
  locale: ApiLocale,
  orderId: string,
  action: OrderBoardAction,
  reason?: string,
) {
  if (action === "CANCEL" && !reason?.trim()) {
    throw new TypeError("Cancellation reason is required");
  }
  return (
    await apiRequest({
      operationKey: `orders.${action.toLowerCase()}`,
      path: generatedOperationPath(transitionOperation[action], {
        path: { id: orderId },
      }),
      locale,
      method: "POST",
      ...(action === "CANCEL"
        ? {
            body: JSON.stringify({ reason: reason?.trim() ?? "" }),
            headers: { "Content-Type": "application/json" },
          }
        : {}),
      parseData: (data) => data,
      retryMode: "none",
    })
  ).data;
}
