import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { collectionContent } from "@shared/api/adapters/collection";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  adaptModifier,
  adaptModifierGroup,
  adaptMenuItemChoice,
  adaptSpecificationGroup,
  adaptSpecificationGroupOption,
  type ItemModifierAssignmentViewModel,
} from "./model";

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
      path: generatedOperationPath("searchModifierGroups", {
        query: { brandId },
      }),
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
      path: generatedOperationPath("listModifierOptions", {
        path: { groupId },
      }),
      locale,
      parseData: (data) => Object.freeze(arrayData(data).map(adaptModifier)),
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}

export async function loadSpecificationGroups(
  locale: ApiLocale,
  brandId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.specification-groups.list",
      path: generatedOperationPath("searchSpecificationGroups", {
        query: { brandId },
      }),
      locale,
      parseData: (data) =>
        Object.freeze(arrayData(data).map(adaptSpecificationGroup)),
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}

export async function loadSpecificationGroupOptions(
  locale: ApiLocale,
  groupId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.specification-group-options.list",
      path: generatedOperationPath("listSpecificationGroupOptions", {
        path: { id: groupId },
      }),
      locale,
      parseData: (data) =>
        Object.freeze(arrayData(data).map(adaptSpecificationGroupOption)),
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}

export async function loadModifierEditorItemChoices(
  locale: ApiLocale,
  brandId: string,
  signal?: AbortSignal,
) {
  const menus = (
    await apiRequest({
      operationKey: "menu.modifier-editor.menus",
      path: generatedOperationPath("searchMenus", {
        query: { brandId, status: "ACTIVE", size: 100 },
      }),
      locale,
      parseData: arrayData,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
  const menuIds = menus.map((menu) => {
    if (
      typeof menu !== "object" ||
      menu === null ||
      !("id" in menu) ||
      typeof menu.id !== "string"
    ) {
      throw new TypeError("Menu choice id is required");
    }
    return menu.id;
  });
  const nested = await Promise.all(
    menuIds.map(
      async (menuId) =>
        (
          await apiRequest({
            operationKey: "menu.modifier-editor.items",
            path: generatedOperationPath("searchItems", {
              query: { brandId, menuId, size: 100 },
            }),
            locale,
            parseData: (data) => arrayData(data).map(adaptMenuItemChoice),
            retryMode: "safe-read",
            ...(signal ? { signal } : {}),
          })
        ).data,
    ),
  );
  return Object.freeze(nested.flat());
}

function adaptAssignment(
  data: unknown,
  groupKey: "modifierGroupId" | "specificationGroupId",
): ItemModifierAssignmentViewModel {
  if (typeof data !== "object" || data === null || Array.isArray(data)) {
    throw new TypeError("Item assignment must be an object");
  }
  const record = data as Record<string, unknown>;
  const required = (key: string) => {
    const value = record[key];
    if (typeof value !== "string" || value.length === 0) {
      throw new TypeError(`Item assignment ${key} is required`);
    }
    return value;
  };
  const sortOrder = record["sortOrder"];
  return Object.freeze({
    id: required("id"),
    itemId: required("menuItemId"),
    groupId: required(groupKey),
    sortOrder: Number.isInteger(sortOrder) ? (sortOrder as number) : null,
  });
}

export async function loadItemModifierAssignments(
  locale: ApiLocale,
  itemId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.item-modifier-groups.list",
      path: generatedOperationPath("listItemModifierGroupAssignments", {
        path: { itemId },
      }),
      locale,
      parseData: (data) =>
        Object.freeze(
          arrayData(data).map((entry) =>
            adaptAssignment(entry, "modifierGroupId"),
          ),
        ),
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}

export async function loadItemSpecificationAssignments(
  locale: ApiLocale,
  itemId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "menu.item-specification-groups.list",
      path: generatedOperationPath("listItemSpecificationGroupAssignments", {
        path: { itemId },
      }),
      locale,
      parseData: (data) =>
        Object.freeze(
          arrayData(data).map((entry) =>
            adaptAssignment(entry, "specificationGroupId"),
          ),
        ),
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
      generatedOperationPath("createModifierGroup"),
      "POST",
      body,
    ),
  updateGroup: (locale: ApiLocale, id: string, body: unknown) =>
    mutate(
      locale,
      "group.update",
      generatedOperationPath("updateModifierGroup", { path: { id } }),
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
      generatedOperationPath("transitionModifierGroup", {
        path: { id, action: active ? "activate" : "deactivate" },
      }),
      "POST",
      active ? undefined : { reason },
    ),
  createOption: (locale: ApiLocale, groupId: string, body: unknown) =>
    mutate(
      locale,
      "option.create",
      generatedOperationPath("createModifierOption", { path: { groupId } }),
      "POST",
      body,
    ),
  updateOption: (locale: ApiLocale, id: string, body: unknown) =>
    mutate(
      locale,
      "option.update",
      generatedOperationPath("updateModifierOption", { path: { id } }),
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
      generatedOperationPath("transitionModifierOption", {
        path: { id, action: active ? "activate" : "deactivate" },
      }),
      "POST",
      active ? undefined : { reason },
    ),
  assignToItem: (
    locale: ApiLocale,
    itemId: string,
    groupId: string,
    sortOrder: number,
  ) =>
    mutate(
      locale,
      "modifier-group.assign",
      generatedOperationPath("assignModifierGroupToItem", {
        path: { itemId },
      }),
      "POST",
      { modifierGroupId: groupId, sortOrder },
    ),
  unassignFromItem: (locale: ApiLocale, itemId: string, groupId: string) =>
    mutate(
      locale,
      "modifier-group.unassign",
      generatedOperationPath("unassignModifierGroupFromItem", {
        path: { itemId, groupId },
      }),
      "DELETE",
    ),
});

export const specificationMutations = Object.freeze({
  createGroup: (locale: ApiLocale, body: unknown) =>
    mutate(
      locale,
      "specification-group.create",
      generatedOperationPath("createSpecificationGroup"),
      "POST",
      body,
    ),
  updateGroup: (locale: ApiLocale, id: string, body: unknown) =>
    mutate(
      locale,
      "specification-group.update",
      generatedOperationPath("updateSpecificationGroup", { path: { id } }),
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
      `specification-group.${active ? "activate" : "deactivate"}`,
      generatedOperationPath("transitionSpecificationGroup", {
        path: { id, action: active ? "activate" : "deactivate" },
      }),
      "POST",
      active ? undefined : { reason },
    ),
  createOption: (locale: ApiLocale, groupId: string, body: unknown) =>
    mutate(
      locale,
      "specification-option.create",
      generatedOperationPath("createSpecificationGroupOption", {
        path: { id: groupId },
      }),
      "POST",
      body,
    ),
  updateOption: (locale: ApiLocale, id: string, body: unknown) =>
    mutate(
      locale,
      "specification-option.update",
      generatedOperationPath("updateSpecificationGroupOption", {
        path: { id },
      }),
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
      `specification-option.${active ? "activate" : "deactivate"}`,
      generatedOperationPath("transitionSpecificationGroupOption", {
        path: { id, action: active ? "activate" : "deactivate" },
      }),
      "POST",
      active ? undefined : { reason },
    ),
  assignToItem: (
    locale: ApiLocale,
    itemId: string,
    groupId: string,
    sortOrder: number,
  ) =>
    mutate(
      locale,
      "specification-group.assign",
      generatedOperationPath("assignSpecificationGroupToItem", {
        path: { itemId, groupId },
      }),
      "POST",
      { sortOrder },
    ),
  unassignFromItem: (locale: ApiLocale, itemId: string, groupId: string) =>
    mutate(
      locale,
      "specification-group.unassign",
      generatedOperationPath("unassignSpecificationGroupFromItem", {
        path: { itemId, groupId },
      }),
      "DELETE",
    ),
});
