import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { adaptPrice } from "./model";

const jsonHeaders = { "Content-Type": "application/json" } as const;

export async function loadPrices(
  locale: ApiLocale,
  itemId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.items.prices.list",
      path: `/api/v1/menu/items/${encodeURIComponent(itemId)}/prices`,
      locale,
      parseData: (value) => {
        if (!Array.isArray(value)) throw new Error("Invalid price list");
        return Object.freeze(value.map(adaptPrice));
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

async function priceMutation(
  locale: ApiLocale,
  operation: string,
  path: `/${string}`,
  method: "POST" | "PATCH",
  body: unknown,
) {
  return (
    await apiRequest({
      operationKey: `menu.items.prices.${operation}`,
      path,
      locale,
      method,
      headers: jsonHeaders,
      body: JSON.stringify(body),
      parseData: adaptPrice,
      retryMode: "none",
    })
  ).data;
}

export function createPrice(locale: ApiLocale, itemId: string, body: unknown) {
  return priceMutation(
    locale,
    "create",
    `/api/v1/menu/items/${encodeURIComponent(itemId)}/prices`,
    "POST",
    body,
  );
}

export function updatePrice(locale: ApiLocale, priceId: string, body: unknown) {
  return priceMutation(
    locale,
    "update",
    `/api/v1/menu/items/prices/${encodeURIComponent(priceId)}`,
    "PATCH",
    body,
  );
}

export function deactivatePrice(
  locale: ApiLocale,
  priceId: string,
  version: number,
  reason: string,
) {
  return priceMutation(
    locale,
    "deactivate",
    `/api/v1/menu/items/prices/${encodeURIComponent(priceId)}/deactivate`,
    "POST",
    { version, reason },
  );
}

export async function loadPrice(locale: ApiLocale, priceId: string) {
  return (
    await apiRequest({
      operationKey: "menu.items.prices.detail",
      path: `/api/v1/menu/items/prices/${encodeURIComponent(priceId)}`,
      locale,
      parseData: adaptPrice,
      retryMode: "safe-read",
    })
  ).data;
}

export async function loadEffectivePrice(
  locale: ApiLocale,
  itemId: string,
  effectiveDate: string,
  outletId?: string,
  salesChannelId?: string,
) {
  const query = new URLSearchParams({ effectiveDate });
  if (outletId) query.set("outletId", outletId);
  if (salesChannelId) query.set("salesChannelId", salesChannelId);
  return (
    await apiRequest({
      operationKey: "menu.items.prices.effective",
      path: `/api/v1/menu/items/${encodeURIComponent(itemId)}/prices/effective?${query.toString()}`,
      locale,
      parseData: adaptPrice,
      retryMode: "safe-read",
    })
  ).data;
}
