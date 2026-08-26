import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  adaptItemEditor,
  adaptItemPreview,
  adaptSelectableProduct,
  type ProductAllergenLink,
  type ItemOutletAvailability,
  type ItemOutletChoice,
  type ItemKitchenChoice,
  type SelectableAllergen,
  type SelectableCategory,
  type SelectableMenu,
  type SelectableProductVariant,
  type ItemEditorViewModel,
} from "./model";
import type { GeneratedSchema } from "@shared/api/adapters/generated-operations";
import { collectionContent } from "@shared/api/adapters/collection";
import {
  directPrivateUpload,
  executeCompleteUploadLifecycle,
  type FileLifecycleReceipt,
  type UploadGrant,
} from "@shared/files/upload-flow";
import { validateMenuImage } from "./image-upload-error";

const jsonHeaders = { "Content-Type": "application/json" } as const;
type CreateItemContract = GeneratedSchema<"CreateMenuItemRequest">;
type UpdateItemContract = GeneratedSchema<"UpdateMenuItemRequest">;

export async function loadItemEditor(
  locale: ApiLocale,
  itemId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.items.detail",
      path: generatedOperationPath("getItem", { path: { id: itemId } }),
      locale,
      parseData: adaptItemEditor,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadItemPreview(
  locale: ApiLocale,
  itemId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.items.preview",
      path: generatedOperationPath("previewMenuItem", {
        path: { id: itemId },
      }),
      locale,
      parseData: adaptItemPreview,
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
  const operationIds = {
    update: "updateItem",
    activate: "activateItem",
    deactivate: "markInactive",
    availability: "setAvailability",
  } as const;
  const operationId = operationIds[operation];
  return (
    await apiRequest({
      operationKey: `menu.items.${operation}`,
      path: generatedOperationPath(operationId, { path: { id: itemId } }),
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

export function updateItem(
  locale: ApiLocale,
  itemId: string,
  body: UpdateItemContract,
) {
  return itemMutation(
    locale,
    itemId,
    "update",
    body,
  ) as Promise<ItemEditorViewModel>;
}

export async function createItem(
  locale: ApiLocale,
  body: CreateItemContract,
): Promise<ItemEditorViewModel> {
  return (
    await apiRequest({
      operationKey: "menu.items.create",
      path: generatedOperationPath("createItem"),
      locale,
      method: "POST",
      headers: jsonHeaders,
      body: JSON.stringify(body),
      parseData: adaptItemEditor,
      retryMode: "none",
    })
  ).data;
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

export async function loadSelectableProducts(
  locale: ApiLocale,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "products.list",
      path: generatedOperationPath("listProducts"),
      locale,
      parseData: adaptSelectableProductCollection,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export function adaptSelectableProductCollection(
  value: unknown,
): readonly ReturnType<typeof adaptSelectableProduct>[] {
  return Object.freeze(
    collectionEntries(value, "Products").map(adaptSelectableProduct),
  );
}

function objectRecord(value: unknown, label: string): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new TypeError(`${label} must be an object`);
  }
  return value as Record<string, unknown>;
}

function text(record: Record<string, unknown>, key: string): string {
  const value = record[key];
  if (typeof value !== "string" || value.length === 0) {
    throw new TypeError(`${key} must be a non-empty string`);
  }
  return value;
}

function collectionEntries(value: unknown, label: string): readonly unknown[] {
  const entries = collectionContent(value);
  if (!Array.isArray(entries)) throw new TypeError(`${label} must be an array`);
  return entries;
}

export async function loadSelectableMenus(
  locale: ApiLocale,
  brandId: string,
  signal?: AbortSignal,
): Promise<readonly SelectableMenu[]> {
  return (
    await apiRequest({
      operationKey: "menu.items.selectors.menus",
      path: generatedOperationPath("searchMenus", { query: { brandId } }),
      locale,
      parseData: (value) =>
        Object.freeze(
          collectionEntries(value, "Menus").map((entry) => {
            const record = objectRecord(entry, "Menu");
            return Object.freeze({
              id: text(record, "id"),
              name: Object.freeze({
                en: text(record, "nameEn"),
                ar: text(record, "nameAr"),
              }),
            });
          }),
        ),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadSelectableCategories(
  locale: ApiLocale,
  menuId: string,
  signal?: AbortSignal,
): Promise<readonly SelectableCategory[]> {
  return (
    await apiRequest({
      operationKey: "menu.items.selectors.categories",
      path: generatedOperationPath("searchMenuCategories", {
        path: { id: menuId },
      }),
      locale,
      parseData: (value) =>
        Object.freeze(
          collectionEntries(value, "Menu categories").map((entry) => {
            const record = objectRecord(entry, "Menu category");
            return Object.freeze({
              id: text(record, "id"),
              menuId: text(record, "menuId"),
              parentCategoryId:
                typeof record["parentCategoryId"] === "string"
                  ? record["parentCategoryId"]
                  : null,
              name: Object.freeze({
                en: text(record, "nameEn"),
                ar: text(record, "nameAr"),
              }),
              status: text(record, "status"),
            });
          }),
        ),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadProductVariants(
  locale: ApiLocale,
  productId: string,
  signal?: AbortSignal,
): Promise<readonly SelectableProductVariant[]> {
  return (
    await apiRequest({
      operationKey: "menu.items.selectors.variants",
      path: generatedOperationPath("listProductVariants", {
        path: { id: productId },
      }),
      locale,
      parseData: (value) =>
        Object.freeze(
          collectionEntries(value, "Product variants").map((entry) => {
            const record = objectRecord(entry, "Product variant");
            return Object.freeze({
              id: text(record, "id"),
              productId: text(record, "productId"),
              sku: text(record, "sku"),
              name: Object.freeze({
                en: text(record, "nameEn"),
                ar: text(record, "nameAr"),
              }),
              status: text(record, "status"),
            });
          }),
        ),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadAllergens(
  locale: ApiLocale,
  signal?: AbortSignal,
): Promise<readonly SelectableAllergen[]> {
  return (
    await apiRequest({
      operationKey: "menu.items.selectors.allergens",
      path: generatedOperationPath("listAllergens"),
      locale,
      parseData: (value) =>
        Object.freeze(
          collectionEntries(value, "Allergens").map((entry) => {
            const record = objectRecord(entry, "Allergen");
            return Object.freeze({
              id: text(record, "id"),
              code: text(record, "code"),
              name: Object.freeze({
                en: text(record, "nameEn"),
                ar: text(record, "nameAr"),
              }),
            });
          }),
        ),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadProductAllergens(
  locale: ApiLocale,
  productId: string,
  signal?: AbortSignal,
): Promise<readonly ProductAllergenLink[]> {
  return (
    await apiRequest({
      operationKey: "menu.items.selectors.product-allergens",
      path: generatedOperationPath("listProductAllergens", {
        path: { id: productId },
      }),
      locale,
      parseData: (value) =>
        Object.freeze(
          collectionEntries(value, "Product allergens").map((entry) => {
            const record = objectRecord(entry, "Product allergen");
            return Object.freeze({
              productId: text(record, "productId"),
              productVariantId:
                typeof record["productVariantId"] === "string"
                  ? record["productVariantId"]
                  : null,
              allergenId: text(record, "allergenId"),
              presenceType: text(record, "presenceType"),
            });
          }),
        ),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export function setItemAvailability(
  locale: ApiLocale,
  itemId: string,
  body: {
    readonly outletId: string;
    readonly kitchenId: string | null;
    readonly available: boolean;
    readonly unavailableReasonEn: string | null;
    readonly unavailableReasonAr: string | null;
  },
) {
  return itemMutation(locale, itemId, "availability", body);
}

export async function loadItemKitchens(
  locale: ApiLocale,
  companyId: string,
  signal?: AbortSignal,
): Promise<readonly ItemKitchenChoice[]> {
  return (
    await apiRequest({
      operationKey: "menu.items.selectors.kitchens",
      path: generatedOperationPath("searchKitchens", {
        query: { ikalCompanyId: companyId, status: "ACTIVE" },
      }),
      locale,
      parseData: (value) =>
        Object.freeze(
          collectionEntries(value, "Kitchens").map((entry) => {
            const record = objectRecord(entry, "Kitchen");
            return Object.freeze({
              id: text(record, "id"),
              outletId: text(record, "outletId"),
              name: Object.freeze({
                en: text(record, "nameEn"),
                ar: text(record, "nameAr"),
              }),
              routingKey: text(record, "routingKey"),
              status: text(record, "status"),
            });
          }),
        ),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadItemOutlets(
  locale: ApiLocale,
  companyId: string,
  brandId: string,
  signal?: AbortSignal,
): Promise<readonly ItemOutletChoice[]> {
  return (
    await apiRequest({
      operationKey: "menu.items.selectors.outlets",
      path: generatedOperationPath("searchOutlets", {
        query: { ikalCompanyId: companyId, brandId },
      }),
      locale,
      parseData: (value) =>
        Object.freeze(
          collectionEntries(value, "Outlets").map((entry) => {
            const record = objectRecord(entry, "Outlet");
            return Object.freeze({
              id: text(record, "id"),
              name: Object.freeze({
                en: text(record, "nameEn"),
                ar: text(record, "nameAr"),
              }),
              status: text(record, "status"),
            });
          }),
        ),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadItemOutletAvailability(
  locale: ApiLocale,
  itemId: string,
  signal?: AbortSignal,
): Promise<readonly ItemOutletAvailability[]> {
  return (
    await apiRequest({
      operationKey: "menu.items.availability.list",
      path: generatedOperationPath("listItemAvailability", {
        path: { id: itemId },
      }),
      locale,
      parseData: (value) =>
        Object.freeze(
          collectionEntries(value, "Item outlet availability").map((entry) => {
            const record = objectRecord(entry, "Item outlet availability");
            return Object.freeze({
              outletId: text(record, "outletId"),
              kitchenId:
                typeof record["kitchenId"] === "string"
                  ? record["kitchenId"]
                  : null,
              available: record["available"] === true,
              unavailableReasonEn:
                typeof record["unavailableReasonEn"] === "string"
                  ? record["unavailableReasonEn"]
                  : null,
              unavailableReasonAr:
                typeof record["unavailableReasonAr"] === "string"
                  ? record["unavailableReasonAr"]
                  : null,
            });
          }),
        ),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

function adaptUploadGrant(value: unknown): UploadGrant {
  const record = objectRecord(value, "Upload grant");
  const upload = objectRecord(record["upload"], "Upload target");
  return Object.freeze({
    uploadRequestId: text(record, "uploadRequestId"),
    safeDisplayFilename: text(record, "safeDisplayFilename"),
    upload: Object.freeze({
      uploadUrl: text(upload, "uploadUrl"),
      expiresAt: text(upload, "expiresAt"),
      requiredHeaders: objectRecord(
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
  const record = objectRecord(value, "File receipt");
  const scanStatus = text(
    record,
    "scanStatus",
  ) as FileLifecycleReceipt["scanStatus"];
  const status = text(record, "status") as FileLifecycleReceipt["status"];
  return Object.freeze({
    fileId:
      typeof record["id"] === "string"
        ? record["id"]
        : (knownFileId ?? text(record, "fileId")),
    scanStatus,
    status,
  });
}

export async function uploadMenuImage(
  locale: ApiLocale,
  file: File,
  onProgress?: (percentage: number) => void,
): Promise<string> {
  validateMenuImage(file);
  const receipt = await executeCompleteUploadLifecycle(
    {
      originalFilename: file.name,
      contentType: file.type,
      sizeBytes: file.size,
      purpose: "MENU_IMAGE",
    },
    file,
    {
      requestUpload: async (body) =>
        (
          await apiRequest({
            operationKey: "files.menu-image.upload-request",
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
            operationKey: "files.menu-image.complete",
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
            operationKey: "files.menu-image.scan-status",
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

export async function deactivateMenuImage(
  locale: ApiLocale,
  fileId: string,
): Promise<void> {
  await apiRequest({
    operationKey: "files.menu-image.deactivate",
    path: generatedOperationPath("deactivateFile", { path: { id: fileId } }),
    locale,
    method: "POST",
    idempotencyKey: crypto.randomUUID(),
    parseData: (value) => adaptFileReceipt(value, fileId),
    retryMode: "none",
  });
}
