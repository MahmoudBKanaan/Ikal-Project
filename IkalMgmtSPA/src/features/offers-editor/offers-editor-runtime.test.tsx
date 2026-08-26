import { MemoryRouter } from "react-router-dom";
import { render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { Permission } from "@shared/permissions/permission-catalogue";
import type { CurrentScope } from "@shared/scope/current-scope";
import { OffersEditorRuntimePage } from "./OffersEditorRuntimePage";
import { loadCampaignOptions, loadCampaigns } from "./api";

vi.mock("./api", () => ({
  createCampaign: vi.fn(),
  createCoupon: vi.fn(),
  createCouponBatch: vi.fn(),
  deactivateCampaign: vi.fn(),
  deactivateCoupon: vi.fn(),
  loadCampaign: vi.fn(),
  loadCampaigns: vi.fn(),
  loadCampaignOptions: vi.fn(),
  loadCoupons: vi.fn(),
  loadRedemptions: vi.fn(),
  publishCampaign: vi.fn(),
  simulateCampaign: vi.fn(),
  updateCampaign: vi.fn(),
}));

const brandId = "00000000-0000-0000-0000-000000000104";
const scope: CurrentScope = {
  company: { id: "company", label: "Ikal" },
  legalEntity: null,
  brand: { id: brandId, label: "Luqma" },
  outlet: null,
  kitchen: null,
};
const session = (
  permissions: CurrentUserSession["effectivePermissions"],
): CurrentUserSession => ({
  userId: "user",
  ikalCompanyId: "company",
  userType: "INTERNAL",
  status: "ACTIVE",
  mfaEnabled: true,
  effectivePermissions: permissions,
  resolvedScopes: [{ type: "BRAND", resourceId: brandId }],
});

describe("OffersEditorRuntimePage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(loadCampaigns).mockResolvedValue([]);
    vi.mocked(loadCampaignOptions).mockResolvedValue({
      salesChannels: [],
      menuItems: [],
      audienceSegments: [],
    });
  });

  it("loads selectable campaign scope options for the create page", async () => {
    render(
      <MemoryRouter>
        <OffersEditorRuntimePage
          locale="en"
          scope={scope}
          session={session([Permission.PromotionManage])}
          mode="create"
          campaignId={null}
        />
      </MemoryRouter>,
    );

    await screen.findByRole("combobox", { name: "Channel (optional)" });
    expect(loadCampaignOptions).toHaveBeenCalledWith(
      "en",
      brandId,
      expect.any(AbortSignal),
    );
  });

  it("loads brand offers for a manage-only user", async () => {
    render(
      <MemoryRouter>
        <OffersEditorRuntimePage
          locale="en"
          scope={scope}
          session={session([Permission.PromotionManage])}
          mode="list"
          campaignId={null}
        />
      </MemoryRouter>,
    );

    await screen.findByText("No campaigns.");
    expect(loadCampaigns).toHaveBeenCalledWith(
      "en",
      brandId,
      expect.any(AbortSignal),
    );
    expect(screen.getByRole("link", { name: "Create campaign" })).toBeVisible();
  });

  it("does not call the offers API when canonical permission is absent", async () => {
    render(
      <MemoryRouter>
        <OffersEditorRuntimePage
          locale="en"
          scope={scope}
          session={session([])}
          mode="list"
          campaignId={null}
        />
      </MemoryRouter>,
    );

    expect(await screen.findByRole("alert")).toHaveTextContent(
      "You do not have permission to view offers for this brand.",
    );
    await waitFor(() => {
      expect(loadCampaigns).not.toHaveBeenCalled();
    });
  });
});
