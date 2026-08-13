import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { collectionContent } from "@shared/api/adapters/collection";
import { adaptModifier, adaptModifierGroup } from "./model";

const headers = { "Content-Type": "application/json" } as const;
function arrayData(value: unknown): readonly unknown[] {
  const result = collectionContent(value);
  if (!Array.isArray(result))
    throw new TypeError("Collection response must be an array");
  return result;
}

export async function loadModifierGroups(
  locale: ApiLocale,
  brandId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.modifier-groups.list",
      path: `/api/v1/menu/modifier-groups?brandId=${encodeURIComponent(brandId)}`,
      locale,
      parseData: (data) =>
        Object.freeze(arrayData(data).map(adaptModifierGroup)),
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}

export async function loadModifierOptions(
  locale: ApiLocale,
  groupId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.modifier-options.list",
      path: `/api/v1/menu/modifier-groups/${encodeURIComponent(groupId)}/options`,
      locale,
      parseData: (data) => Object.freeze(arrayData(data).map(adaptModifier)),
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}

async function mutate(
  locale: ApiLocale,
  operation: string,
  path: `/${string}`,
  method: "POST" | "PATCH" | "DELETE",
  body?: unknown,
) {
  return (
    await apiRequest({
      operationKey: `menu.modifiers.${operation}`,
      path,
      locale,
      method,
      headers,
      ...(body === undefined ? {} : { body: JSON.stringify(body) }),
      parseData: (data) => data,
      retryMode: "none",
    })
  ).data;
}

export const modifierMutations = Object.freeze({
  createGroup: (locale: ApiLocale, body: unknown) =>
    mutate(
      locale,
      "group.create",
      "/api/v1/menu/modifier-groups",
      "POST",
      body,
    ),
  updateGroup: (locale: ApiLocale, id: string, body: unknown) =>
    mutate(
      locale,
      "group.update",
      `/api/v1/menu/modifier-groups/${encodeURIComponent(id)}`,
      "PATCH",
      body,
    ),
  groupStatus: (
    locale: ApiLocale,
    id: string,
    active: boolean,
    reason?: string,
  ) =>
    mutate(
      locale,
      `group.${active ? "activate" : "deactivate"}`,
      `/api/v1/menu/modifier-groups/${encodeURIComponent(id)}/${active ? "activate" : "deactivate"}`,
      "POST",
      active ? undefined : { reason },
    ),
  createOption: (locale: ApiLocale, groupId: string, body: unknown) =>
    mutate(
      locale,
      "option.create",
      `/api/v1/menu/modifier-groups/${encodeURIComponent(groupId)}/options`,
      "POST",
      body,
    ),
  updateOption: (locale: ApiLocale, id: string, body: unknown) =>
    mutate(
      locale,
      "option.update",
      `/api/v1/menu/modifier-options/${encodeURIComponent(id)}`,
      "PATCH",
      body,
    ),
  optionStatus: (
    locale: ApiLocale,
    id: string,
    active: boolean,
    reason?: string,
  ) =>
    mutate(
      locale,
      `option.${active ? "activate" : "deactivate"}`,
      `/api/v1/menu/modifier-options/${encodeURIComponent(id)}/${active ? "activate" : "deactivate"}`,
      "POST",
      active ? undefined : { reason },
    ),
});
