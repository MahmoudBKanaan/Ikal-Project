import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { adaptPlatformOrderDetail, adaptPlatformOrderQueue } from "./model";

export const loadPlatformOrders = (locale: ApiLocale, signal?: AbortSignal) =>
  apiRequest({
    operationKey: "platform-orders.queue",
    path: generatedOperationPath("searchPlatformOrders", {
      query: { size: 100 },
    }),
    locale,
    parseData: adaptPlatformOrderQueue,
    retryMode: "safe-read",
    ...(signal === undefined ? {} : { signal }),
  }).then((response) => response.data);

export const loadPlatformOrder = (
  locale: ApiLocale,
  id: string,
  signal?: AbortSignal,
) =>
  apiRequest({
    operationKey: "platform-orders.detail",
    path: generatedOperationPath("getPlatformOrderPayload", { path: { id } }),
    locale,
    parseData: adaptPlatformOrderDetail,
    retryMode: "safe-read",
    ...(signal === undefined ? {} : { signal }),
  }).then((response) => response.data);

export const runPlatformOrderAction = (
  locale: ApiLocale,
  id: string,
  action: "map" | "reprocess",
) =>
  apiRequest({
    operationKey: `platform-orders.${action}`,
    path: generatedOperationPath(
      action === "map"
        ? "mapPlatformOrderPayload"
        : "reprocessPlatformOrderPayload",
      { path: { id } },
    ),
    locale,
    method: "POST",
    idempotencyKey: crypto.randomUUID(),
    parseData: adaptPlatformOrderDetail,
    retryMode: "none",
  }).then((response) => response.data);
