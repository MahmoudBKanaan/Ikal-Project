import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { adaptItemEditor } from "./model";

const jsonHeaders = { "Content-Type": "application/json" } as const;

export async function loadItemEditor(
  locale: ApiLocale,
  itemId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.items.detail",
      path: `/api/v1/menu/items/${encodeURIComponent(itemId)}`,
      locale,
      parseData: adaptItemEditor,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

async function itemMutation(
  locale: ApiLocale,
  itemId: string,
  operation: "update" | "activate" | "deactivate" | "availability",
  body?: unknown,
) {
  const suffix = operation === "update" ? "" : `/${operation}`;
  return (
    await apiRequest({
      operationKey: `menu.items.${operation}`,
      path: `/api/v1/menu/items/${encodeURIComponent(itemId)}${suffix}`,
      locale,
      method: operation === "update" ? "PATCH" : "POST",
      headers: jsonHeaders,
      ...(body === undefined ? {} : { body: JSON.stringify(body) }),
      parseData:
        operation === "availability" ? (data) => data : adaptItemEditor,
      retryMode: "none",
    })
  ).data;
}

export function updateItem(locale: ApiLocale, itemId: string, body: unknown) {
  return itemMutation(locale, itemId, "update", body);
}

export function activateItem(locale: ApiLocale, itemId: string) {
  return itemMutation(locale, itemId, "activate");
}

export function deactivateItem(
  locale: ApiLocale,
  itemId: string,
  reason: string,
) {
  return itemMutation(locale, itemId, "deactivate", { reason });
}

export function setItemAvailability(
  locale: ApiLocale,
  itemId: string,
  body: {
    readonly outletId: string;
    readonly available: boolean;
    readonly unavailableReasonEn: string | null;
    readonly unavailableReasonAr: string | null;
  },
) {
  return itemMutation(locale, itemId, "availability", body);
}
