import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import type { GeneratedSchema } from "@shared/api/adapters/generated-operations";
import { adaptMenuList } from "./model";
import { collectionContent } from "@shared/api/adapters/collection";
import {
  directPrivateUpload,
  executeCompleteUploadLifecycle,
  type FileLifecycleReceipt,
  type UploadGrant,
} from "@shared/files/upload-flow";
import { validateCategoryIcon } from "./category-icon-upload";

const jsonHeaders = { "Content-Type": "application/json" } as const;

export interface MenuCategoryViewModel {
  readonly id: string;
  readonly menuId: string;
  readonly parentCategoryId: string | null;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly iconFileId: string | null;
  readonly sortOrder: number;
  readonly status: string;
  readonly version: number;
}

type MenuCategoryContract = GeneratedSchema<"MenuCategoryResponse">;
type CreateMenuContract = GeneratedSchema<"CreateMenuRequest">;
type UpdateMenuContract = GeneratedSchema<"UpdateMenuRequest">;
type ActivateMenuContract = GeneratedSchema<"ActivateMenuRequest">;
type DeactivateMenuContract = GeneratedSchema<"DeactivateMenuRequest">;

export interface MenuItemSummaryViewModel {
  readonly id: string;
  readonly menuCategoryId: string;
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
  const contract = value as MenuCategoryContract;
  const source = record(contract, "Menu category");
  if (typeof source["version"] !== "number") {
    throw new TypeError("Menu category version must be a number");
  }
  return Object.freeze({
    id: stringField(source, "id"),
    menuId: stringField(source, "menuId"),
    parentCategoryId:
      typeof source["parentCategoryId"] === "string"
        ? source["parentCategoryId"]
        : null,
    nameEn: stringField(source, "nameEn"),
    nameAr: stringField(source, "nameAr"),
    iconFileId:
      typeof source["iconFileId"] === "string" ? source["iconFileId"] : null,
    sortOrder:
      typeof source["sortOrder"] === "number" ? source["sortOrder"] : 0,
    status: stringField(source, "status"),
    version: source["version"],
  });
}

function adaptItemSummary(value: unknown): MenuItemSummaryViewModel {
  const source = record(value, "Menu item");
  return Object.freeze({
    id: stringField(source, "id"),
    menuCategoryId: stringField(source, "menuCategoryId"),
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
      path: generatedOperationPath("searchMenus", { query: { brandId } }),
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
      path: generatedOperationPath("getMenu", { path: { id: menuId } }),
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
  const body: CreateMenuContract = input;
  return (
    await menuMutation(
      locale,
      "menu.create",
      generatedOperationPath("createMenu"),
      "POST",
      body,
    )
  ).data;
}

export async function updateMenu(
  locale: ApiLocale,
  menuId: string,
  input: {
    readonly nameEn: string;
    readonly nameAr: string;
    readonly version: number;
  },
) {
  const body: UpdateMenuContract = input;
  return (
    await menuMutation(
      locale,
      "menu.update",
      generatedOperationPath("updateMenu", { path: { id: menuId } }),
      "PATCH",
      body,
    )
  ).data;
}

export async function changeMenuStatus(
  locale: ApiLocale,
  menuId: string,
  active: boolean,
  version: number,
  reason?: string,
) {
  const body: ActivateMenuContract | DeactivateMenuContract = active
    ? { version }
    : { reason: reason ?? "", version };
  return (
    await menuMutation(
      locale,
      active ? "menu.activate" : "menu.deactivate",
      generatedOperationPath(active ? "activateMenu" : "deactivateMenu", {
        path: { id: menuId },
      }),
      "POST",
      body,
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
      path: generatedOperationPath("searchMenuCategories", {
        path: { id: menuId },
      }),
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
  menuId: string,
  categoryId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.categories.detail",
      path: generatedOperationPath("getMenuCategory", {
        path: { id: menuId, categoryId },
      }),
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
  return (
    await apiRequest({
      operationKey: "menu.items.list",
      path: generatedOperationPath("searchItems", {
        query: { brandId, menuId, size: 100 },
      }),
      locale,
      parseData: (data) =>
        Object.freeze(arrayData(data, "Menu items").map(adaptItemSummary)),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function deactivateMenuItem(
  locale: ApiLocale,
  itemId: string,
  reason: string,
) {
  return (
    await apiRequest({
      operationKey: "menu.items.deactivate",
      path: generatedOperationPath("markInactive", { path: { id: itemId } }),
      locale,
      method: "POST",
      headers: jsonHeaders,
      body: JSON.stringify({ reason }),
      parseData: adaptItemSummary,
      retryMode: "none",
    })
  ).data;
}

export async function moveMenuItemToCategory(
  locale: ApiLocale,
  itemId: string,
  menuCategoryId: string,
) {
  const item = (
    await apiRequest({
      operationKey: "menu.items.category-move.detail",
      path: generatedOperationPath("getItem", { path: { id: itemId } }),
      locale,
      parseData: (data) => {
        const source = record(data, "Menu item detail");
        const version = source["version"];
        const estimatedPrepMinutes = source["estimatedPrepMinutes"];
        if (typeof version !== "number")
          throw new TypeError("Menu item version must be a number");
        if (typeof estimatedPrepMinutes !== "number")
          throw new TypeError("Preparation time must be a number");
        return Object.freeze({
          displayNameEn: stringField(source, "displayNameEn"),
          displayNameAr: stringField(source, "displayNameAr"),
          descriptionEn: stringField(source, "descriptionEn"),
          descriptionAr: stringField(source, "descriptionAr"),
          imageFileId:
            typeof source["imageFileId"] === "string"
              ? source["imageFileId"]
              : null,
          estimatedPrepMinutes,
          preparationStation:
            typeof source["preparationStation"] === "string"
              ? source["preparationStation"]
              : null,
          caloriesKcal:
            typeof source["caloriesKcal"] === "number"
              ? source["caloriesKcal"]
              : null,
          version,
        });
      },
      retryMode: "safe-read",
    })
  ).data;

  return (
    await apiRequest({
      operationKey: "menu.items.category-move.update",
      path: generatedOperationPath("updateItem", { path: { id: itemId } }),
      locale,
      method: "PATCH",
      headers: jsonHeaders,
      body: JSON.stringify({
        menuCategoryId,
        displayNameEn: item.displayNameEn,
        displayNameAr: item.displayNameAr,
        descriptionEn: item.descriptionEn,
        descriptionAr: item.descriptionAr,
        estimatedPrepMinutes: item.estimatedPrepMinutes,
        version: item.version,
        ...(item.imageFileId === null ? {} : { imageFileId: item.imageFileId }),
        ...(item.preparationStation === null
          ? {}
          : { preparationStation: item.preparationStation }),
        ...(item.caloriesKcal === null
          ? {}
          : { caloriesKcal: item.caloriesKcal }),
      }),
      parseData: adaptItemSummary,
      retryMode: "none",
    })
  ).data;
}

export async function categoryMutation(
  locale: ApiLocale,
  operation: "create" | "update" | "activate" | "deactivate" | "reorder",
  input: {
    readonly menuId: string;
    readonly categoryId?: string;
    readonly body?: unknown;
  },
) {
  const menuPath = { id: input.menuId };
  const categoryPath = {
    id: input.menuId,
    categoryId: input.categoryId ?? "",
  };
  const path =
    operation === "create"
      ? generatedOperationPath("createMenuCategory", { path: menuPath })
      : operation === "reorder"
        ? generatedOperationPath("reorderMenuCategories", { path: menuPath })
        : operation === "update"
          ? generatedOperationPath("updateMenuCategory", { path: categoryPath })
          : generatedOperationPath(
              operation === "activate"
                ? "activateMenuCategory"
                : "deactivateMenuCategory",
              { path: categoryPath },
            );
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

function adaptUploadGrant(value: unknown): UploadGrant {
  const source = record(value, "Upload grant");
  const upload = record(source["upload"], "Upload target");
  return Object.freeze({
    uploadRequestId: stringField(source, "uploadRequestId"),
    ...(typeof source["completionToken"] === "string"
      ? { completionToken: source["completionToken"] }
      : {}),
    safeDisplayFilename: stringField(source, "safeDisplayFilename"),
    upload: Object.freeze({
      uploadUrl: stringField(upload, "uploadUrl"),
      expiresAt: stringField(upload, "expiresAt"),
      requiredHeaders: record(
        upload["requiredHeaders"],
        "Upload headers",
      ) as Readonly<Record<string, string>>,
    }),
  });
}

function adaptFileReceipt(
  value: unknown,
  knownFileId?: string,
): FileLifecycleReceipt {
  const source = record(value, "File receipt");
  return Object.freeze({
    fileId:
      typeof source["id"] === "string"
        ? source["id"]
        : (knownFileId ?? stringField(source, "fileId")),
    scanStatus: stringField(
      source,
      "scanStatus",
    ) as FileLifecycleReceipt["scanStatus"],
    status: stringField(source, "status") as FileLifecycleReceipt["status"],
  });
}

export async function uploadCategoryIcon(
  locale: ApiLocale,
  file: File,
  onProgress?: (percentage: number) => void,
): Promise<string> {
  validateCategoryIcon(file);
  const receipt = await executeCompleteUploadLifecycle(
    {
      originalFilename: file.name,
      contentType: file.type,
      sizeBytes: file.size,
      purpose: "CATEGORY_ICON",
    },
    file,
    {
      requestUpload: async (body) =>
        (
          await apiRequest({
            operationKey: "files.category-icon.upload-request",
            path: generatedOperationPath("createFileUploadRequest"),
            locale,
            method: "POST",
            headers: jsonHeaders,
            body: JSON.stringify(body),
            idempotencyKey: crypto.randomUUID(),
            parseData: adaptUploadGrant,
            retryMode: "none",
          })
        ).data,
      uploadPrivate: (upload, blob, progress) =>
        directPrivateUpload(upload, blob, undefined, (percentage) => {
          progress(percentage);
          onProgress?.(percentage);
        }),
      completeUpload: async (requestId) =>
        (
          await apiRequest({
            operationKey: "files.category-icon.complete",
            path: generatedOperationPath("completeFileUploadRequest", {
              path: { id: requestId },
            }),
            locale,
            method: "POST",
            idempotencyKey: crypto.randomUUID(),
            parseData: adaptFileReceipt,
            retryMode: "none",
          })
        ).data,
      readFileStatus: async (fileId) =>
        (
          await apiRequest({
            operationKey: "files.category-icon.scan-status",
            path: generatedOperationPath("getFileScanStatus", {
              path: { id: fileId },
            }),
            locale,
            parseData: (value) => adaptFileReceipt(value, fileId),
            retryMode: "safe-read",
          })
        ).data,
    },
  );
  return receipt.fileId;
}

export async function createMenuItem(
  locale: ApiLocale,
  body: Readonly<Record<string, unknown>>,
) {
  return (
    await apiRequest({
      operationKey: "menu.items.create",
      path: generatedOperationPath("createItem"),
      locale,
      method: "POST",
      headers: jsonHeaders,
      body: JSON.stringify(body),
      parseData: adaptItemSummary,
      retryMode: "none",
    })
  ).data;
}
