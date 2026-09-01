import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { BrandsManagementPage } from "./BrandsManagementPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  adaptBrandContact,
  adaptManagedBrand,
  adaptManagedBrandSummary,
  brandsManagementAccess,
  brandsManagementDisplayPolicy,
  brandsManagementPrivacyPolicy,
  brandsManagementQueryKey,
  isAllowedBrandDestinationUrl,
  validateBrandContactDraft,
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
  it("allows only HTTPS and the allowlisted app deep-link scheme", () => {
    expect(
      isAllowedBrandDestinationUrl("WEBSITE", "https://example.test"),
    ).toBe(true);
    expect(
      isAllowedBrandDestinationUrl("APP_DEEP_LINK", "ikal://brands/example"),
    ).toBe(true);
    expect(
      isAllowedBrandDestinationUrl("WEBSITE", "ikal://brands/example"),
    ).toBe(false);
    expect(isAllowedBrandDestinationUrl("OTHER", "javascript:alert(1)")).toBe(
      false,
    );
  });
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

  it("adapts the lightweight brand search projection without inventing editable fields", () => {
    expect(
      adaptManagedBrandSummary({
        id,
        ikalCompanyId: id,
        legalEntityId: null,
        nameEn: "Brand",
        nameAr: "علامة",
        brandCode: "BRAND-X",
        status: "ACTIVE",
      }),
    ).toEqual({
      id,
      companyId: id,
      legalEntityId: null,
      name: { en: "Brand", ar: "علامة" },
      code: "BRAND-X",
      status: "ACTIVE",
    });
  });
  it("separates permissions and keys every scope", () => {
    expect(
      brandsManagementAccess(
        new Set([Permission.BrandRead, Permission.OutletRead]),
      ),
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

  it("keeps editable brand controls available from the organized card", async () => {
    const user = userEvent.setup();
    const onUpdate = vi.fn(async () => undefined);
    const brand = adaptManagedBrand({
      id,
      ikalCompanyId: id,
      legalEntityId: null,
      nameEn: "Dynamic Brand",
      nameAr: "علامة ديناميكية",
      brandCode: "BRAND-X",
      brandType: "GENERAL_RESTAURANT",
      positioning: "CORE",
      descriptionEn: "Description",
      descriptionAr: "وصف",
      status: "ACTIVE",
    });
    render(
      <BrandsManagementPage
        canManage
        locale="en"
        onUpdate={onUpdate}
        scope={scope}
        state={{ kind: "success", brands: [brand] }}
      />,
    );

    await user.click(screen.getByRole("button", { name: "Edit brand" }));
    expect(screen.getByRole("dialog", { name: "Edit brand" })).toBeVisible();
    expect(screen.getByDisplayValue("Dynamic Brand")).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Save" }));
    expect(onUpdate).toHaveBeenCalledWith(
      id,
      expect.objectContaining({
        nameEn: "Dynamic Brand",
        brandCode: "BRAND-X",
        brandType: "GENERAL_RESTAURANT",
      }),
    );
  });

  it("adapts backend-owned brand contact destinations", () => {
    expect(
      adaptBrandContact({
        id,
        brandId: "00000000-0000-0000-0000-000000000104",
        brandCode: "LUQMA",
        phone: "+966172268400",
        email: "hello.luqma@ikal.sa",
        googleMapsUrl:
          "https://www.google.com/maps/search/?api=1&query=Luqma+Abha",
        instagramUrl: "https://www.instagram.com/luqma.ikal",
        tiktokUrl: "https://www.tiktok.com/@luqma.ikal",
        snapchatUrl: "https://www.snapchat.com/add/luqma.ikal",
        version: 0,
      }),
    ).toMatchObject({
      brandCode: "LUQMA",
      brandId: "00000000-0000-0000-0000-000000000104",
      phone: "+966172268400",
      email: "hello.luqma@ikal.sa",
    });
    expect(
      adaptBrandContact({
        id: null,
        brandId: id,
        brandCode: "LUQMA",
        phone: null,
        email: null,
        googleMapsUrl: null,
        instagramUrl: null,
        tiktokUrl: null,
        snapchatUrl: null,
        version: null,
      }).phone,
    ).toBeNull();
  });

  it("rejects placeholder contact drafts before save", () => {
    const valid = {
      phone: "+966172268400",
      email: "hello.luqma@ikal.sa",
      googleMapsUrl:
        "https://www.google.com/maps/search/?api=1&query=Luqma+Abha",
      instagramUrl: "https://www.instagram.com/luqma.ikal",
      tiktokUrl: "https://www.tiktok.com/@luqma.ikal",
      snapchatUrl: "https://www.snapchat.com/add/luqma.ikal",
    };
    expect(validateBrandContactDraft(valid)).toBeNull();
    expect(validateBrandContactDraft({ ...valid, phone: "+15555550100" })).toBe(
      "phone",
    );
    expect(
      validateBrandContactDraft({ ...valid, email: "hello@example.com" }),
    ).toBeNull();
    expect(
      validateBrandContactDraft({
        ...valid,
        googleMapsUrl: "https://example.com/maps",
      }),
    ).toBe("googleMapsUrl");
    expect(
      validateBrandContactDraft({
        ...valid,
        instagramUrl: "http://instagram.com/luqma.ikal",
      }),
    ).toBe("instagramUrl");
  });
});
