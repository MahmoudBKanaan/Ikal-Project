/* eslint-disable no-restricted-syntax -- Expected literals pin the KB route contract. */
import { describe, expect, it } from "vitest";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";

describe("canonical menu API contract", () => {
  it("uses the plural menu aggregate and nested category paths", () => {
    const menuId = "menu/id";
    const categoryId = "category/id";

    expect(generatedOperationPath("searchMenus")).toBe("/api/v1/menus");
    expect(generatedOperationPath("createMenu")).toBe("/api/v1/menus");
    expect(generatedOperationPath("getMenu", { path: { id: menuId } })).toBe(
      "/api/v1/menus/menu%2Fid",
    );
    expect(generatedOperationPath("updateMenu", { path: { id: menuId } })).toBe(
      "/api/v1/menus/menu%2Fid",
    );
    expect(
      generatedOperationPath("activateMenu", { path: { id: menuId } }),
    ).toBe("/api/v1/menus/menu%2Fid/activate");
    expect(
      generatedOperationPath("deactivateMenu", { path: { id: menuId } }),
    ).toBe("/api/v1/menus/menu%2Fid/deactivate");
    expect(
      generatedOperationPath("searchMenuCategories", {
        path: { id: menuId },
      }),
    ).toBe("/api/v1/menus/menu%2Fid/categories");
    expect(
      generatedOperationPath("getMenuCategory", {
        path: { id: menuId, categoryId },
      }),
    ).toBe("/api/v1/menus/menu%2Fid/categories/category%2Fid");
    expect(
      generatedOperationPath("createMenuCategory", { path: { id: menuId } }),
    ).toBe("/api/v1/menus/menu%2Fid/categories");
    expect(
      generatedOperationPath("updateMenuCategory", {
        path: { id: menuId, categoryId },
      }),
    ).toBe("/api/v1/menus/menu%2Fid/categories/category%2Fid");
    expect(
      generatedOperationPath("reorderMenuCategories", {
        path: { id: menuId },
      }),
    ).toBe("/api/v1/menus/menu%2Fid/categories/reorder");
    expect(
      generatedOperationPath("activateMenuCategory", {
        path: { id: menuId, categoryId },
      }),
    ).toBe("/api/v1/menus/menu%2Fid/categories/category%2Fid/activate");
    expect(
      generatedOperationPath("deactivateMenuCategory", {
        path: { id: menuId, categoryId },
      }),
    ).toBe("/api/v1/menus/menu%2Fid/categories/category%2Fid/deactivate");
  });

  it("keeps item operations in the distinct KB singular namespace", () => {
    expect(
      generatedOperationPath("searchItems", {
        query: { brandId: "brand", menuId: "menu", size: 100 },
      }),
    ).toBe("/api/v1/menu/items?brandId=brand&menuId=menu&size=100");
  });
});
