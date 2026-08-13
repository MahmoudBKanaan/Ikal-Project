import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { adaptMenuList } from "./model";
import { collectionContent } from "@shared/api/adapters/collection";

const jsonHeaders = { "Content-Type": "application/json" } as const;

export interface MenuCategoryViewModel {
  readonly id: string;
  readonly menuId: string;
  readonly parentCategoryId: string | null;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly sortOrder: number;
  readonly status: string;
  readonly version: number;
}

export interface MenuItemSummaryViewModel {
  readonly id: string;
  readonly displayNameEn: string;
  readonly displayNameAr: string;
  readonly status: string;
}

function record(value: unknown, resource: string): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new TypeError(`${resource} must be an object`);
  }
  return value as Record<string, unknown>;
}

function stringField(source: Record<string, unknown>, key: string): string {
  const value = source[key];
  if (typeof value !== "string" || value.length === 0) {
    throw new TypeError(`${key} must be a non-empty string`);
  }
  return value;
}

function adaptCategory(value: unknown): MenuCategoryViewModel {
  const source = record(value, "Menu category");
  return Object.freeze({
    id: stringField(source, "id"),
    menuId: stringField(source, "menuId"),
    parentCategoryId:
      typeof source["parentCategoryId"] === "string"
        ? source["parentCategoryId"]
        : null,
    nameEn: stringField(source, "nameEn"),
    nameAr: stringField(source, "nameAr"),
    sortOrder:
      typeof source["sortOrder"] === "number" ? source["sortOrder"] : 0,
    status: stringField(source, "status"),
    version: typeof source["version"] === "number" ? source["version"] : 0,
  });
}

function adaptItemSummary(value: unknown): MenuItemSummaryViewModel {
  const source = record(value, "Menu item");
  return Object.freeze({
    id: stringField(source, "id"),
    displayNameEn: stringField(source, "displayNameEn"),
    displayNameAr: stringField(source, "displayNameAr"),
    status: stringField(source, "status"),
  });
}

function arrayData(value: unknown, label: string): readonly unknown[] {
  const result = collectionContent(value);
  if (!Array.isArray(result)) throw new TypeError(`${label} must be an array`);
  return result;
}

function menuMutation(
  locale: ApiLocale,
  operationKey: string,
  path: `/${string}`,
  method: "POST" | "PATCH",
  body?: unknown,
) {
  return apiRequest({
    operationKey,
    path,
    locale,
    method,
    headers: jsonHeaders,
    ...(body === undefined ? {} : { body: JSON.stringify(body) }),
    parseData: (data) => {
      const menu = adaptMenuList([data])[0];
      if (menu === undefined) throw new TypeError("Menu response is missing");
      return menu;
    },
    retryMode: "none",
  });
}

export async function loadMenus(
  locale: ApiLocale,
  brandId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.search",
      path: `/api/v1/menu?brandId=${encodeURIComponent(brandId)}`,
      locale,
      parseData: (data) => adaptMenuList(collectionContent(data)),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadMenu(
  locale: ApiLocale,
  menuId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.detail",
      path: `/api/v1/menu/${encodeURIComponent(menuId)}`,
      locale,
      parseData: (data) => {
        const menu = adaptMenuList([data])[0];
        if (menu === undefined) throw new TypeError("Menu detail is missing");
        return menu;
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function createMenu(
  locale: ApiLocale,
  input: {
    readonly brandId: string;
    readonly nameEn: string;
    readonly nameAr: string;
  },
) {
  return (
    await menuMutation(locale, "menu.create", "/api/v1/menu", "POST", input)
  ).data;
}

export async function updateMenu(
  locale: ApiLocale,
  menuId: string,
  input: { readonly nameEn: string; readonly nameAr: string },
) {
  return (
    await menuMutation(
      locale,
      "menu.update",
      `/api/v1/menu/${encodeURIComponent(menuId)}`,
      "PATCH",
      input,
    )
  ).data;
}

export async function changeMenuStatus(
  locale: ApiLocale,
  menuId: string,
  active: boolean,
  reason?: string,
) {
  return (
    await menuMutation(
      locale,
      active ? "menu.activate" : "menu.deactivate",
      `/api/v1/menu/${encodeURIComponent(menuId)}/${active ? "activate" : "deactivate"}`,
      "POST",
      active ? undefined : { reason },
    )
  ).data;
}

export async function loadMenuCategories(
  locale: ApiLocale,
  menuId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.categories.list",
      path: `/api/v1/menu/categories?menuId=${encodeURIComponent(menuId)}`,
      locale,
      parseData: (data) =>
        Object.freeze(arrayData(data, "Menu categories").map(adaptCategory)),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadMenuCategory(
  locale: ApiLocale,
  categoryId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.categories.detail",
      path: `/api/v1/menu/categories/${encodeURIComponent(categoryId)}`,
      locale,
      parseData: adaptCategory,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadMenuItems(
  locale: ApiLocale,
  brandId: string,
  menuId: string,
  signal?: AbortSignal,
) {
  const query = new URLSearchParams({ brandId, menuId });
  return (
    await apiRequest({
      operationKey: "menu.items.list",
      path: `/api/v1/menu/items?${query.toString()}`,
      locale,
      parseData: (data) =>
        Object.freeze(arrayData(data, "Menu items").map(adaptItemSummary)),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function categoryMutation(
  locale: ApiLocale,
  operation: "create" | "update" | "activate" | "deactivate" | "reorder",
  input: {
    readonly categoryId?: string;
    readonly menuId?: string;
    readonly body?: unknown;
  },
) {
  const path =
    operation === "create"
      ? "/api/v1/menu/categories"
      : operation === "reorder"
        ? (`/api/v1/menu/categories/reorder?menuId=${encodeURIComponent(input.menuId ?? "")}` as const)
        : (`/api/v1/menu/categories/${encodeURIComponent(input.categoryId ?? "")}/${operation === "update" ? "" : operation}`.replace(
            /\/$/u,
            "",
          ) as `/${string}`);
  const response = await apiRequest({
    operationKey: `menu.categories.${operation}`,
    path,
    locale,
    method: operation === "update" ? "PATCH" : "POST",
    headers: jsonHeaders,
    body: JSON.stringify(input.body ?? {}),
    parseData: (data) =>
      operation === "reorder"
        ? Object.freeze(arrayData(data, "Menu categories").map(adaptCategory))
        : adaptCategory(data),
    retryMode: "none",
  });
  return response.data;
}

export async function createMenuItem(
  locale: ApiLocale,
  body: Readonly<Record<string, unknown>>,
) {
  return (
    await apiRequest({
      operationKey: "menu.items.create",
      path: "/api/v1/menu/items",
      locale,
      method: "POST",
      headers: jsonHeaders,
      body: JSON.stringify(body),
      parseData: adaptItemSummary,
      retryMode: "none",
    })
  ).data;
}
