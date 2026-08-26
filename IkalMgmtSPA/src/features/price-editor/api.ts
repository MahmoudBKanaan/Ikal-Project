import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import type { GeneratedSchema } from "@shared/api/adapters/generated-operations";
import { collectionContent } from "@shared/api/adapters/collection";
import { adaptPrice, adaptPriceContext } from "./model";

const jsonHeaders = { "Content-Type": "application/json" } as const;
type CreatePriceContract = GeneratedSchema<"CreateMenuItemPriceRequest">;
type UpdatePriceContract = GeneratedSchema<"UpdateMenuItemPriceRequest">;

export function adaptPriceCollection(value: unknown) {
  const content = collectionContent(value);
  if (!Array.isArray(content)) throw new Error("Invalid price list");
  return Object.freeze(content.map(adaptPrice));
}

export async function loadPrices(
  locale: ApiLocale,
  itemId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.items.prices.list",
      path: generatedOperationPath("listPrices", { path: { id: itemId } }),
      locale,
      parseData: adaptPriceCollection,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadPriceHistory(
  locale: ApiLocale,
  itemId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.items.prices.history",
      path: generatedOperationPath("listPriceHistory", {
        path: { id: itemId },
      }),
      locale,
      parseData: adaptPriceCollection,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadPriceContext(
  locale: ApiLocale,
  itemId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.items.prices.context",
      path: generatedOperationPath("getPriceContext", {
        path: { id: itemId },
      }),
      locale,
      parseData: adaptPriceContext,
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

export function createPrice(
  locale: ApiLocale,
  itemId: string,
  body: CreatePriceContract,
) {
  return priceMutation(
    locale,
    "create",
    generatedOperationPath("createPrice", { path: { id: itemId } }),
    "POST",
    body,
  );
}

export function updatePrice(
  locale: ApiLocale,
  priceId: string,
  body: UpdatePriceContract,
) {
  return priceMutation(
    locale,
    "update",
    generatedOperationPath("updatePrice", { path: { priceId } }),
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
    generatedOperationPath("deactivatePrice", { path: { priceId } }),
    "POST",
    { version, reason },
  );
}

export async function loadPrice(locale: ApiLocale, priceId: string) {
  return (
    await apiRequest({
      operationKey: "menu.items.prices.detail",
      path: generatedOperationPath("getPrice", { path: { priceId } }),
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
  return (
    await apiRequest({
      operationKey: "menu.items.prices.effective",
      path: generatedOperationPath("effectivePrice", {
        path: { id: itemId },
        query: { effectiveDate, outletId, salesChannelId },
      }),
      locale,
      parseData: adaptPrice,
      retryMode: "safe-read",
    })
  ).data;
}
