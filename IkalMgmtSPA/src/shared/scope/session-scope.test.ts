import { describe, expect, it, vi } from "vitest";

import { initializeCurrentScopeFromSession } from "./session-scope";
import type { CurrentScope } from "./current-scope";

const companyId = "7b1f4c2e-3a91-4d55-9f0a-2c8b6d1e0a44";
const session = {
  userId: "u",
  ikalCompanyId: companyId,
  ikalCompanyNameEn: "Ikal",
  ikalCompanyNameAr: "إيكال",
  userType: "INTERNAL" as const,
  status: "ACTIVE" as const,
  mfaEnabled: false,
  effectivePermissions: [],
  resolvedScopes: [],
};

describe("session scope bootstrap", () => {
  it("defaults a narrowly scoped menu user to its named brand grant", () => {
    const initialize = vi.fn();
    const luqmaSession = {
      ...session,
      resolvedScopes: [
        {
          type: "BRAND" as const,
          resourceId: "00000000-0000-4000-8000-000000000104",
          nameEn: "Luqma",
          nameAr: "لقمة",
        },
      ],
    };

    initializeCurrentScopeFromSession(
      luqmaSession,
      {
        company: {
          id: companyId,
          label: "Ikal",
          labels: { en: "Ikal", ar: "إيكال" },
        },
        legalEntity: null,
        brand: null,
        outlet: null,
        kitchen: null,
      },
      initialize,
    );

    expect(initialize).toHaveBeenCalledWith(
      expect.objectContaining({
        brand: {
          id: "00000000-0000-4000-8000-000000000104",
          label: "Luqma",
          labels: { en: "Luqma", ar: "لقمة" },
        },
      }),
    );
  });

  it("keeps company context only when the company is explicitly granted", () => {
    const initialize = vi.fn();
    initializeCurrentScopeFromSession(
      {
        ...session,
        resolvedScopes: [
          { type: "IKAL_COMPANY" as const, resourceId: companyId },
          {
            type: "BRAND" as const,
            resourceId: "00000000-0000-4000-8000-000000000104",
            nameEn: "Luqma",
          },
        ],
      },
      {
        company: null,
        legalEntity: null,
        brand: null,
        outlet: null,
        kitchen: null,
      },
      initialize,
    );

    expect(initialize.mock.calls[0]?.[0]).toMatchObject({
      company: { id: companyId, label: "Ikal" },
      brand: null,
    });
  });

  it("uses backend company names instead of the company UUID", () => {
    const initialize = vi.fn();
    initializeCurrentScopeFromSession(
      session,
      {
        company: null,
        legalEntity: null,
        brand: null,
        outlet: null,
        kitchen: null,
      },
      initialize,
    );
    expect(initialize).toHaveBeenCalledWith(
      expect.objectContaining({
        company: {
          id: companyId,
          label: "Ikal",
          labels: { en: "Ikal", ar: "إيكال" },
        },
      }),
    );
  });

  it("relabels an already selected company UUID without clearing descendants", () => {
    const initialize = vi.fn();
    initializeCurrentScopeFromSession(
      {
        ...session,
        resolvedScopes: [
          {
            type: "BRAND" as const,
            resourceId: "brand-1",
            nameEn: "Luqma",
          },
        ],
      },
      {
        company: { id: companyId, label: companyId },
        legalEntity: null,
        brand: { id: "brand-1", label: "Luqma" },
        outlet: null,
        kitchen: null,
      },
      initialize,
    );
    expect(initialize).toHaveBeenCalledWith(
      expect.objectContaining({
        company: {
          id: companyId,
          label: "Ikal",
          labels: { en: "Ikal", ar: "إيكال" },
        },
        brand: expect.objectContaining({ id: "brand-1", label: "Luqma" }),
      }),
    );
  });

  it("rejects a persisted hierarchy from another company", () => {
    const initialize = vi.fn();
    initializeCurrentScopeFromSession(
      session,
      {
        company: { id: "different-company", label: "Different" },
        legalEntity: { id: "legal", label: "Legal" },
        brand: { id: "brand", label: "Brand" },
        outlet: { id: "outlet", label: "Outlet" },
        kitchen: null,
      },
      initialize,
    );
    const restored = initialize.mock.calls[0]?.[0] as CurrentScope | undefined;
    expect(restored?.company?.id).toBe(companyId);
    expect(restored?.legalEntity).toBeNull();
    expect(restored?.brand).toBeNull();
    expect(restored?.outlet).toBeNull();
  });
});
