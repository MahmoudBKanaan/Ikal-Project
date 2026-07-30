import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import type { CurrentScope } from "@shared/scope/current-scope";
import { BranchSelectorPage } from "./BranchSelectorPage";
import {
  adaptKitchenList,
  adaptOutletList,
  branchSelectorQueryKey,
} from "./model";

const scope: CurrentScope = {
  company: { id: "c", label: "Company" },
  legalEntity: { id: "l", label: "Legal" },
  brand: { id: "b", label: "Brand" },
  outlet: { id: "o", label: "Outlet" },
  kitchen: { id: "k", label: "Kitchen" },
};
const outlet = {
  id: "o",
  ikalCompanyId: "c",
  legalEntityId: null,
  brandId: "b",
  nameEn: "Outlet",
  nameAr: "فرع",
  outletType: "PHYSICAL",
  city: "Riyadh",
  addressEn: "PRIVATE",
  addressAr: "خاص",
  latitude: "1.0",
  longitude: "2.0",
  status: "ACTIVE",
};
const kitchen = {
  id: "k",
  ikalCompanyId: "c",
  outletId: "o",
  nameEn: "Kitchen",
  nameAr: "مطبخ",
  kitchenType: "CENTRAL",
  capacityLevel: 2,
  status: "ACTIVE",
};

describe("Branch Selector", () => {
  it("adapts selector-safe outlet and kitchen fields", () => {
    const result = {
      outlets: adaptOutletList([outlet]),
      kitchens: adaptKitchenList([kitchen]),
    };
    expect(result.outlets[0]).toMatchObject({
      name: { ar: "فرع", en: "Outlet" },
      city: "Riyadh",
      brandName: null,
    });
    expect(result.kitchens[0]).toMatchObject({
      outletId: "o",
      name: { ar: "مطبخ", en: "Kitchen" },
    });
    expect(JSON.stringify(result)).not.toContain("PRIVATE");
    expect(JSON.stringify(result)).not.toContain("latitude");
  });

  it("keys reads by all five scope dimensions", () => {
    expect(branchSelectorQueryKey(scope)).toEqual([
      "branches",
      "selector",
      "c",
      "l",
      "b",
      "o",
      "k",
    ]);
  });

  it("renders bilingual outlet and kitchen cards with bidi-safe types", () => {
    render(
      <BranchSelectorPage
        locale="ar"
        scope={scope}
        state={{
          kind: "success",
          outlets: adaptOutletList([outlet]),
          kitchens: adaptKitchenList([kitchen]),
          selectedOutletId: "o",
          selectedKitchenId: "k",
        }}
      />,
    );
    expect(screen.getByText("فرع")).toBeInTheDocument();
    expect(screen.getByText("مطبخ")).toBeInTheDocument();
    expect(screen.getByText("CENTRAL")).toHaveAttribute("dir", "auto");
    expect(screen.getAllByRole("button")).toHaveLength(2);
  });

  it.each([
    "loading",
    "empty",
    "filtered-empty",
    "permission-limited",
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "disabled",
    "submitting",
  ] as const)("renders the %s state", (kind) => {
    render(<BranchSelectorPage locale="en" scope={scope} state={{ kind }} />);
    expect(screen.getByRole("status")).toBeInTheDocument();
  });

  it("searches only the authorized in-memory outlet projection", async () => {
    const user = userEvent.setup();
    render(
      <BranchSelectorPage
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          outlets: adaptOutletList([outlet]),
          kitchens: adaptKitchenList([kitchen]),
          selectedOutletId: null,
          selectedKitchenId: null,
        }}
      />,
    );
    await user.type(screen.getByLabelText("Search outlets"), "missing");
    expect(screen.getByRole("status")).toHaveTextContent(
      "No outlets match the search",
    );
    expect(screen.queryByText("Outlet")).not.toBeInTheDocument();
  });

  it("distinguishes permission-limited from a true empty result", () => {
    const { rerender } = render(
      <BranchSelectorPage
        locale="en"
        scope={scope}
        state={{ kind: "permission-limited" }}
      />,
    );
    expect(screen.getByRole("status")).toHaveTextContent(
      "Branch access is limited",
    );
    rerender(
      <BranchSelectorPage
        locale="en"
        scope={scope}
        state={{ kind: "empty" }}
      />,
    );
    expect(screen.getByRole("status")).toHaveTextContent(
      "No outlets are available",
    );
  });
});
