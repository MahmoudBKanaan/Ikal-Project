import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { CurrentScope } from "@shared/scope/current-scope";
import {
  adaptOrdersBoardPage,
  type OrderBoardAction,
  type OrdersBoardFilters,
} from "./model";

const transitionPath: Readonly<Record<OrderBoardAction, string>> =
  Object.freeze({
    ACCEPT: "accept",
    SEND_TO_KITCHEN: "send-to-kitchen",
    MARK_READY: "ready",
    COMPLETE: "complete",
    CANCEL: "cancel",
  });

export async function loadOrdersBoard(
  locale: ApiLocale,
  scope: CurrentScope,
  filters: OrdersBoardFilters,
  signal?: AbortSignal,
) {
  const query = new URLSearchParams({
    page: String(filters.page),
    size: String(filters.size),
  });
  if (scope.legalEntity) query.set("legalEntityId", scope.legalEntity.id);
  if (scope.brand) query.set("brandId", scope.brand.id);
  if (scope.outlet) query.set("outletId", scope.outlet.id);
  if (scope.kitchen) query.set("kitchenId", scope.kitchen.id);
  if (filters.status) query.set("status", filters.status);
  if (filters.orderType) query.set("orderType", filters.orderType);
  if (filters.placedFrom) query.set("placedFrom", filters.placedFrom);
  if (filters.placedTo) query.set("placedTo", filters.placedTo);
  return (
    await apiRequest({
      operationKey: "orders.search",
      path: `/api/v1/orders?${query.toString()}`,
      locale,
      parseData: adaptOrdersBoardPage,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function transitionOrder(
  locale: ApiLocale,
  orderId: string,
  action: OrderBoardAction,
) {
  return (
    await apiRequest({
      operationKey: `orders.${action.toLowerCase()}`,
      path: `/api/v1/orders/${encodeURIComponent(orderId)}/${transitionPath[action]}`,
      locale,
      method: "POST",
      parseData: (data) => data,
      retryMode: "none",
    })
  ).data;
}
