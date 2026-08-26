import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import type { CurrentScope } from "@shared/scope/current-scope";
import { BrandSelectorPage } from "./BrandSelectorPage";
import {
  adaptBrandList,
  brandListQueryKey,
  selectionRemainsAuthorized,
  type BrandSelectorState,
} from "./model";

const scope: CurrentScope = {
  company: { id: "company-1", label: "Company" },
  legalEntity: { id: "legal-1", label: "Legal" },
  brand: { id: "brand-1", label: "Brand" },
  outlet: { id: "outlet-1", label: "Outlet" },
  kitchen: { id: "kitchen-1", label: "Kitchen" },
};
const backendBrand = {
  id: "brand-1",
  ikalCompanyId: "company-1",
  legalEntityId: "legal-1",
  legalEntityNameEn: "Ikal Foods LLC",
  legalEntityNameAr: "شركة إكال للأغذية",
  nameEn: "Test Brand",
  nameAr: "علامة اختبار",
  brandCode: "BRAND-01",
  brandType: "VIRTUAL",
  positioning: "VALUE",
  descriptionEn: null,
  descriptionAr: null,
  status: "ACTIVE",
};

describe("brand selector", () => {
  it("adapts the backend response into a page model", () => {
    expect(adaptBrandList([backendBrand])).toEqual([
      {
        id: "brand-1",
        companyId: "company-1",
        legalEntityId: "legal-1",
        legalEntityName: {
          ar: "شركة إكال للأغذية",
          en: "Ikal Foods LLC",
        },
        name: { ar: "علامة اختبار", en: "Test Brand" },
        code: "BRAND-01",
        imageUrl: null,
        status: "ACTIVE",
        outletCount: null,
        effectiveScope: null,
      },
    ]);
  });

  it("keys reads by every canonical scope dimension", () => {
    expect(brandListQueryKey(scope)).toEqual([
      "brands",
      "selector",
      "company-1",
      "legal-1",
      "brand-1",
      "outlet-1",
      "kitchen-1",
    ]);
  });

  it.each<Exclude<BrandSelectorState["kind"], "success">>([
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
  ])("renders the %s state", (kind) => {
    render(<BrandSelectorPage locale="en" scope={scope} state={{ kind }} />);
    expect(screen.getByRole("status")).toBeInTheDocument();
  });

  it("renders localized cards and bidi-safe codes", () => {
    render(
      <BrandSelectorPage
        locale="ar"
        scope={scope}
        state={{
          kind: "success",
          brands: adaptBrandList([backendBrand]),
          selectedBrandId: "brand-1",
          allBrandsAllowed: false,
        }}
      />,
    );
    expect(screen.getByText("علامة اختبار")).toBeInTheDocument();
    expect(screen.getByText("BRAND-01")).toHaveAttribute("dir", "auto");
    expect(screen.getByRole("button")).toHaveAttribute("aria-pressed", "true");
    expect(screen.queryByText("كل العلامات")).not.toBeInTheDocument();
  });

  it("shows All Brands only for a backend-authorized company-wide projection", () => {
    render(
      <BrandSelectorPage
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          brands: adaptBrandList([backendBrand]),
          selectedBrandId: null,
          allBrandsAllowed: true,
        }}
      />,
    );
    expect(
      screen.getByRole("button", { name: "All brands" }),
    ).toBeInTheDocument();
  });

  it("renders the canonical public image inside one selectable card", () => {
    render(
      <BrandSelectorPage
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          brands: adaptBrandList([{ ...backendBrand, brandCode: "SHHALA" }]),
          selectedBrandId: null,
          allBrandsAllowed: false,
        }}
      />,
    );

    expect(
      document.querySelector(".brand-card-image")?.getAttribute("src"),
    ).toMatch(/shhala\.webp$/u);
    expect(document.querySelector(".brand-card-grid > li > .brand-card")).toBe(
      screen.getByRole("button"),
    );
  });

  it("detects inactive or revoked current selection", () => {
    const active = adaptBrandList([backendBrand]);
    const inactive = active[0];
    if (inactive === undefined) throw new Error("Expected adapted brand");
    expect(selectionRemainsAuthorized(active, "brand-1")).toBe(true);
    expect(selectionRemainsAuthorized([], "brand-1")).toBe(false);
    expect(
      selectionRemainsAuthorized(
        [{ ...inactive, status: "INACTIVE" }],
        "brand-1",
      ),
    ).toBe(false);
  });
});
