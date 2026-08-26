import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import type { CurrentScope } from "@shared/scope/current-scope";
import { BranchSelectorRuntimePage } from "./BranchSelectorRuntimePage";

const mocks = vi.hoisted(() => ({
  loadBranchChoices: vi.fn(),
}));

vi.mock("./api", () => ({
  loadBranchChoices: mocks.loadBranchChoices,
}));
vi.mock("@shared/api/use-backend-refresh", () => ({
  useBackendRefresh: () => 0,
}));

const scope: CurrentScope = {
  company: { id: "company-1", label: "Company" },
  legalEntity: null,
  brand: { id: "brand-1", label: "Brand" },
  outlet: { id: "revoked-outlet", label: "Revoked outlet" },
  kitchen: { id: "revoked-kitchen", label: "Revoked kitchen" },
};

describe("BranchSelectorRuntimePage", () => {
  beforeEach(() => {
    mocks.loadBranchChoices.mockReset();
  });

  it("cancels the active selector read when the route exits", () => {
    let requestSignal: AbortSignal | undefined;
    mocks.loadBranchChoices.mockImplementation(
      (_locale, _companyId, _brandId, signal: AbortSignal) => {
        requestSignal = signal;
        return new Promise(() => undefined);
      },
    );
    const view = render(
      <BranchSelectorRuntimePage
        locale="en"
        onChangeScope={vi.fn()}
        scope={scope}
      />,
    );

    expect(requestSignal?.aborted).toBe(false);
    view.unmount();
    expect(requestSignal?.aborted).toBe(true);
  });

  it("clears a revoked or guessed outlet/kitchen before rendering choices", async () => {
    const onChangeScope = vi.fn().mockResolvedValue(undefined);
    mocks.loadBranchChoices.mockResolvedValue({
      outlets: [],
      kitchens: [],
    });

    render(
      <BranchSelectorRuntimePage
        locale="en"
        onChangeScope={onChangeScope}
        scope={scope}
      />,
    );

    await waitFor(() => {
      expect(onChangeScope).toHaveBeenCalledWith({
        ...scope,
        outlet: null,
        kitchen: null,
        department: null,
        salesChannel: null,
      });
    });
  });

  it("selects only the branch and renders its kitchen as reference data", async () => {
    const user = userEvent.setup();
    const onChangeScope = vi.fn().mockResolvedValue(undefined);
    mocks.loadBranchChoices.mockResolvedValue({
      outlets: [
        {
          id: "outlet-1",
          companyId: "company-1",
          legalEntityId: "legal-1",
          legalEntityName: { ar: "كيان", en: "Legal entity" },
          brandId: "brand-1",
          brandName: { ar: "علامة", en: "Brand" },
          name: { ar: "فرع", en: "Outlet" },
          type: "PHYSICAL",
          city: "Abha",
          status: "ACTIVE",
          weeklyHours: [],
        },
      ],
      kitchens: [
        {
          id: "kitchen-1",
          companyId: "company-1",
          outletId: "outlet-1",
          brandId: "brand-1",
          brandName: { ar: "علامة", en: "Brand" },
          city: "Abha",
          name: { ar: "المطبخ", en: "Kitchen one" },
          type: "GENERAL",
          capacityLevel: 2,
          status: "ACTIVE",
        },
      ],
    });

    render(
      <BranchSelectorRuntimePage
        locale="en"
        onChangeScope={onChangeScope}
        scope={{ ...scope, outlet: null, kitchen: null }}
      />,
    );

    expect(await screen.findByText("Kitchen one")).toBeVisible();
    expect(screen.getByText("kitchen-1")).toBeVisible();
    expect(
      screen.queryByRole("button", { name: /Kitchen one/ }),
    ).not.toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Select branch" }));

    expect(onChangeScope).toHaveBeenLastCalledWith({
      company: scope.company,
      legalEntity: {
        id: "legal-1",
        label: "Legal entity",
        labels: { ar: "كيان", en: "Legal entity" },
      },
      brand: {
        id: "brand-1",
        label: "Brand",
        labels: { ar: "علامة", en: "Brand" },
      },
      outlet: {
        id: "outlet-1",
        label: "Outlet",
        labels: { ar: "فرع", en: "Outlet" },
      },
      kitchen: null,
      department: null,
      salesChannel: null,
      self: null,
    });
  });
});
