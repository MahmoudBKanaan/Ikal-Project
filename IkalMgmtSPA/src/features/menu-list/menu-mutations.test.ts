/* eslint-disable no-restricted-syntax -- Expected literals pin emitted mutation requests. */
import { beforeEach, describe, expect, it, vi } from "vitest";
import { apiRequest } from "@shared/api/client/request";
import {
  categoryMutation,
  changeMenuStatus,
  deactivateMenuItem,
  moveMenuItemToCategory,
  updateMenu,
} from "./api";

vi.mock("@shared/api/client/request", () => ({ apiRequest: vi.fn() }));

describe("menu mutation contracts", () => {
  beforeEach(() => {
    vi.mocked(apiRequest).mockReset();
    vi.mocked(apiRequest).mockResolvedValue({ data: {} } as never);
  });

  it("sends the current optimistic version on menu update and lifecycle", async () => {
    await updateMenu("en", "menu/id", {
      nameEn: "Menu",
      nameAr: "القائمة",
      version: 7,
    });
    await changeMenuStatus("en", "menu/id", true, 8);
    await changeMenuStatus("en", "menu/id", false, 9, "Season ended");

    expect(vi.mocked(apiRequest).mock.calls).toEqual([
      [
        expect.objectContaining({
          path: "/api/v1/menus/menu%2Fid",
          method: "PATCH",
          body: JSON.stringify({
            nameEn: "Menu",
            nameAr: "القائمة",
            version: 7,
          }),
          retryMode: "none",
        }),
      ],
      [
        expect.objectContaining({
          path: "/api/v1/menus/menu%2Fid/activate",
          body: JSON.stringify({ version: 8 }),
          retryMode: "none",
        }),
      ],
      [
        expect.objectContaining({
          path: "/api/v1/menus/menu%2Fid/deactivate",
          body: JSON.stringify({ reason: "Season ended", version: 9 }),
          retryMode: "none",
        }),
      ],
    ]);
  });

  it("uses generated nested category paths and versioned lifecycle bodies", async () => {
    await categoryMutation("en", "activate", {
      menuId: "menu/id",
      categoryId: "category/id",
      body: { version: 3 },
    });
    await categoryMutation("en", "deactivate", {
      menuId: "menu/id",
      categoryId: "category/id",
      body: { reason: "Unavailable", version: 4 },
    });

    expect(vi.mocked(apiRequest)).toHaveBeenNthCalledWith(
      1,
      expect.objectContaining({
        path: "/api/v1/menus/menu%2Fid/categories/category%2Fid/activate",
        body: JSON.stringify({ version: 3 }),
        retryMode: "none",
      }),
    );
    expect(vi.mocked(apiRequest)).toHaveBeenNthCalledWith(
      2,
      expect.objectContaining({
        path: "/api/v1/menus/menu%2Fid/categories/category%2Fid/deactivate",
        body: JSON.stringify({ reason: "Unavailable", version: 4 }),
        retryMode: "none",
      }),
    );
  });

  it("persists category item removal through the audited item lifecycle", async () => {
    await deactivateMenuItem(
      "en",
      "item/id",
      "Removed from category category/id",
    );

    expect(vi.mocked(apiRequest)).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "menu.items.deactivate",
        path: "/api/v1/menu/items/item%2Fid/deactivate",
        method: "POST",
        body: JSON.stringify({ reason: "Removed from category category/id" }),
        retryMode: "none",
      }),
    );
  });

  it("moves an existing item while preserving its editable fields", async () => {
    vi.mocked(apiRequest)
      .mockResolvedValueOnce({
        data: {
          displayNameEn: "Burger",
          displayNameAr: "برجر",
          descriptionEn: "Fresh",
          descriptionAr: "طازج",
          imageFileId: "image-id",
          estimatedPrepMinutes: 12,
          preparationStation: "GRILL",
          caloriesKcal: 430,
          version: 6,
        },
      } as never)
      .mockResolvedValueOnce({ data: {} } as never);

    await moveMenuItemToCategory("en", "item/id", "category/id");

    expect(vi.mocked(apiRequest)).toHaveBeenNthCalledWith(
      1,
      expect.objectContaining({
        operationKey: "menu.items.category-move.detail",
        path: "/api/v1/menu/items/item%2Fid",
        retryMode: "safe-read",
      }),
    );
    expect(vi.mocked(apiRequest)).toHaveBeenNthCalledWith(
      2,
      expect.objectContaining({
        operationKey: "menu.items.category-move.update",
        path: "/api/v1/menu/items/item%2Fid",
        method: "PATCH",
        body: JSON.stringify({
          menuCategoryId: "category/id",
          displayNameEn: "Burger",
          displayNameAr: "برجر",
          descriptionEn: "Fresh",
          descriptionAr: "طازج",
          estimatedPrepMinutes: 12,
          version: 6,
          imageFileId: "image-id",
          preparationStation: "GRILL",
          caloriesKcal: 430,
        }),
        retryMode: "none",
      }),
    );
  });
});
