import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { OffersEditorPage } from "./OffersEditorPage";
import { campaignFormValues } from "./form-values";
import {
  adaptCampaign,
  offersAuthorityPolicy,
  offersEditorQueryKey,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Offers Editor", () => {
  it("shows Arabic option labels while preserving campaign API values", () => {
    render(
      <MemoryRouter>
        <OffersEditorPage
          locale="ar"
          scope={scope}
          mode="create"
          state={{
            kind: "success",
            campaigns: [],
            campaign: null,
            coupons: [],
            redemptions: [],
            canManage: true,
            simulation: null,
            options: {
              salesChannels: [],
              menuItems: [],
              audienceSegments: [],
            },
          }}
        />
      </MemoryRouter>,
    );

    expect(screen.getByRole("option", { name: "خصم على الطلب" })).toHaveValue(
      "ORDER_DISCOUNT",
    );
    expect(screen.getByRole("option", { name: "نسبة مئوية" })).toHaveValue(
      "PERCENTAGE",
    );
    expect(screen.getByRole("option", { name: "جميع العملاء" })).toHaveValue(
      "ALL_CUSTOMERS",
    );
  });

  it("keys reads by scope and resource", () => {
    expect(offersEditorQueryKey(scope, "campaign")).toEqual([
      "offers",
      "editor",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      "campaign",
    ]);
  });

  it("keeps eligibility and totals server-authoritative", () => {
    expect(offersAuthorityPolicy).toEqual({
      browserCalculatesEligibility: false,
      browserCalculatesDiscountedTotals: false,
      simulationRequiresServerValidation: true,
      publicationRequiresExplicitConfirmation: true,
    });
  });

  it("renders the canonical campaign list and create route", () => {
    render(
      <MemoryRouter>
        <OffersEditorPage
          locale="en"
          scope={scope}
          mode="list"
          state={{
            kind: "success",
            campaigns: [],
            campaign: null,
            coupons: [],
            redemptions: [],
            canManage: true,
            simulation: null,
          }}
        />
      </MemoryRouter>,
    );
    expect(
      screen.getByRole("heading", { name: "Offers and coupons" }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("link", { name: "Create campaign" }),
    ).toHaveAttribute("href", "/marketing/offers/new");
    expect(screen.getByRole("link", { name: "Create campaign" })).toHaveClass(
      "offers-editor-primary-action",
    );
    expect(
      screen
        .getByRole("link", { name: "Create campaign" })
        .closest(".offers-editor-title-row"),
    ).toContainElement(
      screen.getByRole("heading", { name: "Offers and coupons" }),
    );
  });

  it("renders every campaign as a structured Material 3 card", () => {
    const campaign = adaptCampaign({
      id: "campaign-card",
      brandId: "brand",
      salesChannelId: "channel-id",
      salesChannelNameEn: "Luqma app",
      salesChannelNameAr: "تطبيق لقمة",
      code: "WELCOME_10",
      titleEn: "Welcome offer",
      titleAr: "عرض الترحيب",
      descriptionEn: "Ten percent off the first order.",
      descriptionAr: "خصم عشرة بالمئة على الطلب الأول.",
      promotionType: "ORDER_DISCOUNT",
      discountType: "PERCENTAGE",
      discountValue: "10.0000",
      minimumSubtotal: "25.0000",
      priority: 10,
      combinable: false,
      automaticApply: true,
      menuItems: [
        {
          value: "menu-item-id",
          labelEn: "Classic burger",
          labelAr: "برجر كلاسيك",
        },
      ],
      audienceType: "ALL_CUSTOMERS",
      audienceSegmentCode: null,
      conditions: {},
      effectRules: {},
      startsAt: "2026-08-25T00:00:00Z",
      endsAt: null,
      perCustomerLimit: null,
      totalRedemptionLimit: null,
      status: "PUBLISHED",
      version: 1,
    });

    const listView = render(
      <MemoryRouter>
        <OffersEditorPage
          locale="en"
          scope={scope}
          mode="list"
          state={{
            kind: "success",
            campaigns: [campaign],
            campaign: null,
            coupons: [],
            redemptions: [],
            canManage: true,
            simulation: null,
          }}
        />
      </MemoryRouter>,
    );

    const card = screen.getByRole("article");
    expect(card).toHaveClass("offers-campaign-card");
    expect(card).not.toHaveClass("offer-card");
    expect(card).toHaveAttribute("data-status", "PUBLISHED");
    expect(screen.getByText("Ten percent off the first order.")).toBeVisible();
    expect(screen.getByText("Automatic")).toBeVisible();
    expect(screen.getByText("Exclusive")).toBeVisible();
    expect(
      screen.getByRole("link", { name: /View campaign/u }),
    ).toHaveAttribute("href", "/marketing/offers/campaign-card");

    listView.unmount();
    render(
      <MemoryRouter>
        <OffersEditorPage
          locale="en"
          scope={scope}
          mode="detail"
          state={{
            kind: "success",
            campaigns: [],
            campaign,
            coupons: [],
            redemptions: [],
            canManage: true,
            simulation: null,
          }}
        />
      </MemoryRouter>,
    );

    expect(
      screen.queryByRole("heading", { name: "Rule simulation" }),
    ).toBeNull();
    expect(screen.getByDisplayValue("Luqma app")).toHaveAttribute("readonly");
    expect(screen.getByDisplayValue("Classic burger")).toHaveAttribute(
      "readonly",
    );
    expect(screen.getByDisplayValue("channel-id")).not.toBeVisible();
    expect(screen.getByDisplayValue("menu-item-id")).not.toBeVisible();
    expect(
      document.querySelector<HTMLInputElement>(
        'input[type="hidden"][name="salesChannelId"]',
      ),
    ).toHaveValue("channel-id");
    expect(
      document.querySelector<HTMLInputElement>(
        'input[type="hidden"][name="menuItemIds"]',
      ),
    ).toHaveValue("menu-item-id");
    const couponsCard = screen
      .getByRole("heading", { name: "Coupons" })
      .closest(".offers-m3-card");
    const publicationCard = screen
      .getByRole("heading", { name: "Publication" })
      .closest(".offers-m3-card");
    expect(couponsCard).not.toBeNull();
    expect(publicationCard).not.toBeNull();
    if (couponsCard === null || publicationCard === null)
      throw new Error("Expected both offer detail cards");
    expect(couponsCard.compareDocumentPosition(publicationCard)).toBe(
      Node.DOCUMENT_POSITION_FOLLOWING,
    );
  });

  it("preserves decimal inputs as strings and parses rule JSON", () => {
    const data = new FormData();
    for (const [name, value] of Object.entries({
      code: "summer",
      titleEn: "Summer",
      titleAr: "الصيف",
      descriptionEn: "Offer",
      descriptionAr: "عرض",
      promotionType: "ORDER_DISCOUNT",
      discountType: "PERCENTAGE",
      discountValue: "12.5000",
      minimumSubtotal: "50.0000",
      priority: "10",
      audienceType: "ALL_CUSTOMERS",
      conditions: "{}",
      effectRules: '{"cap":"20.0000"}',
      startsAt: "2026-08-22T12:00",
    }))
      data.set(name, value);
    data.append("menuItemIds", "burger");
    data.append("menuItemIds", "drink");
    const values = campaignFormValues(data, "brand");
    expect(values.discountValue).toBe("12.5000");
    expect(values.effectRules).toEqual({ cap: "20.0000" });
    expect(values.menuItemIds).toEqual(["burger", "drink"]);
  });

  it("uses catalogue-backed selection lists for new campaign scope fields", () => {
    render(
      <MemoryRouter>
        <OffersEditorPage
          locale="en"
          scope={scope}
          mode="create"
          state={{
            kind: "success",
            campaigns: [],
            campaign: null,
            coupons: [],
            redemptions: [],
            canManage: true,
            simulation: null,
            options: {
              salesChannels: [
                { value: "app", label: { en: "Luqma app", ar: "تطبيق لقمة" } },
              ],
              menuItems: [
                {
                  value: "burger",
                  label: { en: "Classic burger", ar: "برجر كلاسيك" },
                },
              ],
              audienceSegments: [
                { value: "GOLD", label: { en: "Gold", ar: "ذهبي" } },
              ],
            },
          }}
        />
      </MemoryRouter>,
    );

    expect(
      screen.getByRole("combobox", { name: "Channel (optional)" }),
    ).toHaveTextContent("Luqma app");
    expect(
      screen.getByRole("listbox", { name: "Menu items (optional)" }),
    ).toHaveAttribute("multiple");
    expect(
      screen.getByRole("listbox", { name: "Menu items (optional)" }),
    ).toHaveTextContent("Classic burger");
    expect(
      screen.getByRole("combobox", { name: "Audience segment" }),
    ).toHaveTextContent("Gold");
    const definitionTitle = screen.getByRole("heading", {
      name: "Campaign definition",
    });
    expect(definitionTitle.closest("fieldset")).toHaveClass(
      "offers-campaign-fieldset",
    );
    expect(document.querySelector('input[name="salesChannelId"]')).toBeNull();
    expect(document.querySelector('input[name="menuItemIds"]')).toBeNull();
    expect(
      document.querySelector('input[name="audienceSegmentCode"]'),
    ).toBeNull();
  });

  it("submits every selected menu item from the multi-choice control", async () => {
    const onSave = vi.fn<(data: FormData) => void>();
    render(
      <MemoryRouter>
        <OffersEditorPage
          locale="en"
          scope={scope}
          mode="create"
          onSave={onSave}
          state={{
            kind: "success",
            campaigns: [],
            campaign: null,
            coupons: [],
            redemptions: [],
            canManage: true,
            simulation: null,
            options: {
              salesChannels: [],
              menuItems: [
                { value: "burger", label: { en: "Burger", ar: "برجر" } },
                { value: "drink", label: { en: "Drink", ar: "مشروب" } },
              ],
              audienceSegments: [],
            },
          }}
        />
      </MemoryRouter>,
    );
    const selector = screen.getByRole("listbox", {
      name: "Menu items (optional)",
    });
    await userEvent.selectOptions(selector, ["burger", "drink"]);

    const form = selector.closest("form");
    if (form === null) throw new Error("Expected campaign form");
    fireEvent.submit(form);

    expect(onSave).toHaveBeenCalledOnce();
    expect(onSave.mock.calls[0]?.[0].getAll("menuItemIds")).toEqual([
      "burger",
      "drink",
    ]);
  });

  it("adapts the backend campaign contract without browser-side pricing", () => {
    expect(
      adaptCampaign({
        id: "campaign",
        brandId: "brand",
        salesChannelId: null,
        code: "WELCOME_10",
        titleEn: "Welcome",
        titleAr: "ترحيب",
        descriptionEn: "Welcome offer",
        descriptionAr: "عرض ترحيبي",
        promotionType: "ORDER_DISCOUNT",
        discountType: "PERCENTAGE",
        discountValue: "10.0000",
        minimumSubtotal: "0.0000",
        priority: 10,
        combinable: false,
        automaticApply: true,
        menuItems: [],
        audienceType: "ALL_CUSTOMERS",
        audienceSegmentCode: null,
        conditions: {},
        effectRules: {},
        startsAt: "2026-08-25T00:00:00Z",
        endsAt: null,
        perCustomerLimit: null,
        totalRedemptionLimit: null,
        status: "PUBLISHED",
        version: 2,
      }).discountValue,
    ).toBe("10.0000");
  });

  it("distinguishes permission failures and supports retryable integration failures", async () => {
    const retry = vi.fn();
    const { rerender } = render(
      <MemoryRouter>
        <OffersEditorPage
          locale="en"
          scope={scope}
          mode="list"
          state={{ kind: "permission-limited" }}
          onRetry={retry}
        />
      </MemoryRouter>,
    );
    expect(screen.getByRole("alert")).toHaveTextContent(
      "You do not have permission to view offers for this brand.",
    );
    expect(screen.queryByRole("button", { name: "Retry" })).toBeNull();

    rerender(
      <MemoryRouter>
        <OffersEditorPage
          locale="en"
          scope={scope}
          mode="list"
          state={{ kind: "integration-error" }}
          onRetry={retry}
        />
      </MemoryRouter>,
    );
    await userEvent.click(screen.getByRole("button", { name: "Retry" }));
    expect(retry).toHaveBeenCalledOnce();
  });
});
