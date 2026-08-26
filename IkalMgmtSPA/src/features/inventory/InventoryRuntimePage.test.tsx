import { act, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { Permission } from "@shared/permissions/permission-catalogue";
import type { CurrentScope } from "@shared/scope/current-scope";
import { InventoryRuntimePage } from "./InventoryRuntimePage";
import { loadInventory } from "./api";
import type { InventoryViewModel } from "./model";

vi.mock("./api", () => ({
  loadInventory: vi.fn(),
  createAdjustment: vi.fn(),
  createTransfer: vi.fn(),
  startStockCount: vi.fn(),
  recordStockCountLine: vi.fn(),
  completeStockCount: vi.fn(),
}));

const session: CurrentUserSession = {
  userId: "user",
  ikalCompanyId: "company",
  userType: "INTERNAL",
  status: "ACTIVE",
  mfaEnabled: false,
  effectivePermissions: [Permission.InventoryRead],
  resolvedScopes: [],
};

const scope = (kitchenId: string): CurrentScope => ({
  company: { id: "company", label: "Ikal" },
  legalEntity: null,
  brand: null,
  outlet: null,
  kitchen: { id: kitchenId, label: kitchenId },
});

const workspace = (name: string): InventoryViewModel => ({
  items: [
    {
      id: name,
      productVariantId: "variant",
      code: name,
      nameEn: name,
      nameAr: name,
      baseUnit: "KG",
      reorderLevel: "1.0000",
      status: "ACTIVE",
    },
  ],
  locations: [],
  lots: [],
  balances: [],
  movements: [],
  counts: [],
});

describe("InventoryRuntimePage scope isolation", () => {
  it("aborts the previous scope read and ignores its stale result", async () => {
    let first!: (value: InventoryViewModel) => void;
    let second!: (value: InventoryViewModel) => void;
    vi.mocked(loadInventory)
      .mockReturnValueOnce(
        new Promise((resolve) => {
          first = resolve;
        }),
      )
      .mockReturnValueOnce(
        new Promise((resolve) => {
          second = resolve;
        }),
      );
    const { rerender } = render(
      <InventoryRuntimePage
        locale="en"
        scope={scope("kitchen-1")}
        session={session}
      />,
    );
    const firstSignal = vi.mocked(loadInventory).mock.calls[0]?.[1];
    rerender(
      <InventoryRuntimePage
        locale="en"
        scope={scope("kitchen-2")}
        session={session}
      />,
    );
    expect(firstSignal?.aborted).toBe(true);
    await act(async () => {
      second(workspace("CURRENT"));
      await Promise.resolve();
    });
    expect(screen.getByRole("heading", { name: "Inventory" })).toBeVisible();
    await act(async () => {
      first(workspace("STALE"));
      await Promise.resolve();
    });
    expect(screen.queryByText("STALE")).toBeNull();
  });
});
