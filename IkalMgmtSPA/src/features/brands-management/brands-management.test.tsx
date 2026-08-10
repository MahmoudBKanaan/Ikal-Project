import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { BrandsManagementPage } from "./BrandsManagementPage";
import {
  adaptManagedBrand,
  brandsManagementAccess,
  brandsManagementDisplayPolicy,
  brandsManagementPrivacyPolicy,
  brandsManagementQueryKey,
} from "./model";
const id = "00000000-0000-4000-8000-000000000001";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;
describe("Brands Management foundation", () => {
  it("adapts dynamic backend records", () => {
    expect(
      adaptManagedBrand({
        id,
        ikalCompanyId: id,
        legalEntityId: null,
        nameEn: "Brand",
        nameAr: "علامة",
        brandCode: "BRAND-X",
        brandType: "GENERAL_RESTAURANT",
        positioning: "CORE",
        descriptionEn: null,
        descriptionAr: null,
        status: "ACTIVE",
      }),
    ).toMatchObject({ id, code: "BRAND-X" });
  });
  it("separates permissions and keys every scope", () => {
    expect(
      brandsManagementAccess(new Set(["brand.read", "outlet.read"])),
    ).toEqual({
      mayRead: true,
      mayManage: false,
      mayReadOutlets: true,
      mayReadKitchens: false,
    });
    expect(brandsManagementQueryKey(scope)).toEqual([
      "brands",
      "management",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
  });
  it("renders bilingual shell", () => {
    const { rerender } = render(
      <BrandsManagementPage locale="en" scope={scope} />,
    );
    expect(
      screen.getByRole("heading", { name: "Brands Management" }),
    ).toBeVisible();
    rerender(<BrandsManagementPage locale="ar" scope={scope} />);
    expect(
      screen.getByRole("heading", { name: "إدارة العلامات التجارية" }),
    ).toBeVisible();
  });

  it("defines privacy and display policies without invented fields", () => {
    expect(brandsManagementPrivacyPolicy).toEqual({
      persistentCacheAllowed: false,
      payloadsAllowedInUrlsLogsOrAnalytics: false,
      fixturesMayContainRealData: false,
      clearOnLogoutOrScopeChange: true,
    });
    expect(brandsManagementDisplayPolicy).toEqual({
      timeZone: "not-applicable-no-instant-field",
      currency: "not-applicable-no-money-field",
      bidiIsolation: true,
    });
  });

  it.each([
    ["loading", "Loading brands", "status", "true"],
    ["empty", "No brands", "status", null],
    ["filtered-empty", "No matching brands", "status", null],
    ["permission-limited", "Brand access is unavailable", "status", null],
    ["validation", "Brand validation failed", "alert", null],
    ["conflict", "Brand changed on the server", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "Brand service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["disabled", "Brands Management is unavailable", "status", null],
    ["submitting", "Saving brand", "status", "true"],
    ["not-found", "Page unavailable", "alert", null],
  ] as const)("renders the %s state", (kind, text, role, busy) => {
    render(<BrandsManagementPage locale="en" scope={scope} state={{ kind }} />);
    const region = screen.getByRole(role);
    expect(region).toHaveTextContent(text);
    if (busy) expect(region).toHaveAttribute("aria-busy", busy);
  });

  it("renders dynamic bilingual records with bidi-safe identifiers", () => {
    const brand = adaptManagedBrand({
      id,
      ikalCompanyId: id,
      legalEntityId: null,
      nameEn: "Dynamic Brand",
      nameAr: "علامة ديناميكية",
      brandCode: "BRAND-X/2026",
      brandType: "GENERAL_RESTAURANT",
      positioning: "CORE",
      descriptionEn: null,
      descriptionAr: null,
      status: "ACTIVE",
    });
    render(
      <BrandsManagementPage
        locale="ar"
        scope={scope}
        state={{ kind: "success", brands: [brand] }}
      />,
    );
    expect(screen.getByText("علامة ديناميكية")).toBeVisible();
    expect(screen.getByText("BRAND-X/2026").tagName).toBe("BDI");
  });
});
