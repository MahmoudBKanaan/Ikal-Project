import { describe, expect, it, vi } from "vitest";
import type { HttpTransport } from "@shared/api/client/transport";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  BrandsManagementClient,
  loadBrandContact,
  saveBrandContact,
} from "./api";
import { apiRequest } from "@shared/api/client/request";

vi.mock("@shared/api/client/request", () => ({
  apiRequest: vi.fn(),
}));
import {
  brandValidationPolicy,
  invalidateAfterBrandMutation,
  requireBrandLifecycleConfirmation,
} from "./mutation-safety";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Brands Management mutations", () => {
  it("uses no retry for every lifecycle mutation", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new BrandsManagementClient(
      { request } as unknown as HttpTransport,
      () => "en",
    );
    const draft = {
      ikalCompanyId: "company",
      nameEn: "Brand",
      nameAr: "علامة",
      brandCode: "CODE",
      brandType: "GENERAL_RESTAURANT",
      positioning: "CORE",
      descriptionEn: null,
      descriptionAr: null,
    };
    await client.create(draft);
    await client.update("id", draft);
    await client.activate("id");
    await client.deactivate("id", "reason");
    expect(request).toHaveBeenCalledTimes(4);
    for (const [call] of request.mock.calls) {
      expect(call).toEqual(expect.objectContaining({ retryMode: "none" }));
    }
  });

  it("requires matching scope, confirmation, and deactivation reason", () => {
    const confirm = vi.fn(() => true);
    expect(
      requireBrandLifecycleConfirmation(
        {
          brandId: "brand",
          targetScopeBrandId: "other",
          action: "activate",
          reason: null,
        },
        confirm,
      ),
    ).toBe(false);
    expect(
      requireBrandLifecycleConfirmation(
        {
          brandId: "brand",
          targetScopeBrandId: "brand",
          action: "deactivate",
          reason: "  operational  ",
        },
        confirm,
      ),
    ).toBe(true);
  });

  it("leaves uniqueness, relationships, and conflicts to backend responses", () => {
    expect(brandValidationPolicy).toEqual({
      uniqueCodeAuthority: "backend-409-or-422",
      relationshipAuthority: "backend-409-or-422",
      optimisticConflict: "reload-latest-and-reapply-explicitly",
      automaticMutationRetry: false,
    });
  });

  it("invalidates selectors, relationships, menus, and content", async () => {
    const invalidateQueries = vi.fn(() => Promise.resolve());
    await invalidateAfterBrandMutation({ invalidateQueries } as never, scope);
    expect(invalidateQueries).toHaveBeenCalledTimes(6);
    expect(invalidateQueries).toHaveBeenCalledWith({
      queryKey: ["menus", "company", "legal", "brand", "outlet", "kitchen"],
      refetchType: "active",
    });
  });

  it("reads and writes brand contact through the management API", async () => {
    const contact = {
      id: "00000000-0000-4000-8000-000000000301",
      brandId: "00000000-0000-4000-8000-000000000104",
      brandCode: "LUQMA",
      phone: "+966172268400",
      email: "hello.luqma@ikal.sa",
      googleMapsUrl:
        "https://www.google.com/maps/search/?api=1&query=Luqma+Abha",
      instagramUrl: "https://www.instagram.com/luqma.ikal",
      tiktokUrl: "https://www.tiktok.com/@luqma.ikal",
      snapchatUrl: "https://www.snapchat.com/add/luqma.ikal",
      version: 0,
    };
    vi.mocked(apiRequest).mockResolvedValue({ data: contact } as never);

    await expect(
      loadBrandContact("en", contact.brandId),
    ).resolves.toMatchObject({
      brandCode: "LUQMA",
      phone: "+966172268400",
    });
    await saveBrandContact("ar", contact.brandId, {
      phone: "+966172268411",
      email: contact.email,
      googleMapsUrl: contact.googleMapsUrl,
      instagramUrl: contact.instagramUrl,
      tiktokUrl: contact.tiktokUrl,
      snapchatUrl: contact.snapchatUrl,
    });

    expect(vi.mocked(apiRequest).mock.calls[0]?.[0]).toEqual(
      expect.objectContaining({
        path: generatedOperationPath("get", {
          path: { brandId: contact.brandId },
        }),
        retryMode: "safe-read",
      }),
    );
    expect(vi.mocked(apiRequest).mock.calls[1]?.[0]).toEqual(
      expect.objectContaining({
        method: "PUT",
        retryMode: "none",
      }),
    );
  });
});
