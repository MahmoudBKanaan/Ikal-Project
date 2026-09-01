import { render, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import type { CurrentScope } from "@shared/scope/current-scope";
import { CashierOrderRuntimePage } from "./CashierOrderRuntimePage";

const mocks = vi.hoisted(() => ({
  loadBranchChoices: vi.fn(),
  loadCashierMenu: vi.fn(),
  createCashierOrder: vi.fn(),
}));

vi.mock("@features/branch-selector/api", () => ({
  loadBranchChoices: mocks.loadBranchChoices,
}));
vi.mock("./api", () => ({
  loadCashierMenu: mocks.loadCashierMenu,
  createCashierOrder: mocks.createCashierOrder,
}));
vi.mock("@shared/api/use-backend-refresh", () => ({
  useBackendRefresh: () => 0,
}));

const outletId = "00000000-0000-4000-8000-000000000020";
const scope: CurrentScope = {
  company: {
    id: "00000000-0000-4000-8000-000000000001",
    label: "Ikal",
  },
  legalEntity: null,
  brand: null,
  outlet: { id: outletId, label: "Lokma branch" },
  kitchen: null,
};

describe("CashierOrderRuntimePage outlet scope", () => {
  beforeEach(() => {
    mocks.loadBranchChoices.mockReset();
    mocks.loadCashierMenu.mockReset();
    mocks.createCashierOrder.mockReset();
    mocks.loadCashierMenu.mockResolvedValue({
      brandId: "00000000-0000-4000-8000-000000000010",
      outletId,
      salesChannelId: "00000000-0000-4000-8000-000000000030",
      categories: [],
      items: [],
    });
  });

  it("loads the cashier menu directly for an exact outlet grant", async () => {
    render(
      <CashierOrderRuntimePage locale="en" scope={scope} session={null} />,
    );

    await waitFor(() => {
      expect(mocks.loadCashierMenu).toHaveBeenCalledWith(
        "en",
        outletId,
        expect.any(AbortSignal),
      );
    });
    expect(mocks.loadBranchChoices).not.toHaveBeenCalled();
  });
});
