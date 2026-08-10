import { describe, expect, it, vi } from "vitest";
import type { HttpTransport } from "@shared/api/client/transport";
import { BrandsManagementClient } from "./api";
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
});
