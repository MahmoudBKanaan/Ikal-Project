import { loadBrandChoices } from "@features/brand-selector/api";
import { loadBranchChoices } from "@features/branch-selector/api";
import { loadLegalEntityChoices } from "@features/legal-entity-selector/api";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { rehydrateCurrentScope } from "./rehydrate-current-scope";

vi.mock("@features/brand-selector/api", () => ({
  loadBrandChoices: vi.fn(),
}));
vi.mock("@features/branch-selector/api", () => ({
  loadBranchChoices: vi.fn(),
}));
vi.mock("@features/legal-entity-selector/api", () => ({
  loadLegalEntityChoices: vi.fn(),
}));

const session: CurrentUserSession = {
  userId: "user",
  ikalCompanyId: "company",
  ikalCompanyNameEn: "Ikal",
  ikalCompanyNameAr: "إكال",
  userType: "INTERNAL",
  status: "ACTIVE",
  mfaEnabled: true,
  effectivePermissions: [],
  resolvedScopes: [{ type: "IKAL_COMPANY", resourceId: "company" }],
};

describe("current scope rehydration", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(loadLegalEntityChoices).mockResolvedValue([
      {
        id: "legal",
        companyId: "company",
        legacyBrandId: null,
        name: { en: "Ikal Foods LLC", ar: "شركة إكال للأغذية" },
        imageUrl: "image",
        city: "Riyadh",
        status: "ACTIVE",
        linkedBrands: [],
        linkedOutletIds: [],
      },
    ]);
    vi.mocked(loadBrandChoices).mockResolvedValue([
      {
        id: "brand",
        companyId: "company",
        legalEntityId: "legal",
        legalEntityName: { en: "Ikal Foods LLC", ar: "شركة إكال للأغذية" },
        name: { en: "Luqma", ar: "لقمة" },
        code: "LUQMA",
        imageUrl: null,
        status: "ACTIVE",
        outletCount: 1,
        effectiveScope: null,
      },
    ]);
    vi.mocked(loadBranchChoices).mockResolvedValue({
      outlets: [
        {
          id: "outlet",
          companyId: "company",
          legalEntityId: "legal",
          legalEntityName: { en: "Ikal Foods LLC", ar: "شركة إكال للأغذية" },
          brandId: "brand",
          brandName: { en: "Luqma", ar: "لقمة" },
          name: { en: "Luqma Branch", ar: "فرع لقمة" },
          type: "RESTAURANT",
          city: "Riyadh",
          status: "ACTIVE",
          weeklyHours: [],
        },
      ],
      kitchens: [
        {
          id: "kitchen",
          companyId: "company",
          outletId: "outlet",
          brandId: "brand",
          brandName: { en: "Luqma", ar: "لقمة" },
          city: "Riyadh",
          name: { en: "Main Kitchen", ar: "المطبخ الرئيسي" },
          type: "PRODUCTION",
          capacityLevel: null,
          status: "ACTIVE",
        },
      ],
    });
  });

  it("revalidates and restores the complete selected hierarchy", async () => {
    const scope = await rehydrateCurrentScope("en", session, {
      companyId: "company",
      legalEntityId: "legal",
      brandId: "brand",
      outletId: "outlet",
      kitchenId: "kitchen",
    });
    expect(scope).toMatchObject({
      company: { id: "company", label: "Ikal" },
      legalEntity: { id: "legal", label: "Ikal Foods LLC" },
      brand: { id: "brand", label: "Luqma" },
      outlet: { id: "outlet", label: "Luqma Branch" },
      kitchen: { id: "kitchen", label: "Main Kitchen" },
    });
  });

  it("does not restore a scope belonging to another company", async () => {
    const scope = await rehydrateCurrentScope("en", session, {
      companyId: "different-company",
      legalEntityId: "legal",
      brandId: "brand",
      outletId: "outlet",
      kitchenId: "kitchen",
    });
    expect(scope.company?.id).toBe("company");
    expect(scope.legalEntity).toBeNull();
    expect(loadLegalEntityChoices).not.toHaveBeenCalled();
  });

  it("rejects a persisted brand that is not present in the session grants", async () => {
    const scope = await rehydrateCurrentScope(
      "en",
      {
        ...session,
        resolvedScopes: [
          {
            type: "BRAND",
            resourceId: "granted-brand",
            nameEn: "Luqma",
            nameAr: "لقمة",
          },
        ],
      },
      {
        companyId: "company",
        legalEntityId: null,
        brandId: "persisted-other-brand",
        outletId: null,
        kitchenId: null,
      },
    );

    expect(scope.brand).toMatchObject({ id: "granted-brand", label: "Luqma" });
    expect(loadBrandChoices).not.toHaveBeenCalled();
  });

  it("restores a narrow brand directly from the authoritative session grant", async () => {
    const scope = await rehydrateCurrentScope(
      "ar",
      {
        ...session,
        resolvedScopes: [
          {
            type: "BRAND",
            resourceId: "brand",
            nameEn: "Luqma",
            nameAr: "لقمة",
          },
        ],
      },
      {
        companyId: "company",
        legalEntityId: null,
        brandId: "brand",
        outletId: null,
        kitchenId: null,
      },
    );

    expect(scope.brand).toMatchObject({
      id: "brand",
      label: "Luqma",
      labels: { en: "Luqma", ar: "لقمة" },
    });
    expect(loadBrandChoices).not.toHaveBeenCalled();
  });
});
