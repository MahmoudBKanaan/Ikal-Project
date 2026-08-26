import { describe, expect, it, vi } from "vitest";

import type { CurrentScope } from "@shared/scope/current-scope";
import { adaptLegalEntityList } from "./model";
import { selectLegalEntityScope } from "./scope-selection";
import { queryClient } from "@shared/api/server-state";
import { prepareScopeTransition } from "@shared/scope/scope-transition";

vi.mock("@routes/navigation", () => ({ replaceRoute: vi.fn() }));

const currentScope: CurrentScope = {
  company: { id: "company-1", label: "Company" },
  legalEntity: null,
  brand: { id: "brand-1", label: "Brand" },
  outlet: { id: "outlet-1", label: "Outlet" },
  kitchen: { id: "kitchen-1", label: "Kitchen" },
};
const dto = {
  id: "legal-1",
  ikalCompanyId: "company-1",
  brandId: null,
  legalNameEn: "Legal Entity",
  legalNameAr: "كيان قانوني",
  commercialRegistrationNumber: null,
  vatRegistrationNumber: null,
  nationalAddress: null,
  city: "Riyadh",
  countryCode: "SA",
  status: "ACTIVE",
  relatedBrands: [],
  relatedOutlets: [],
};

describe("legal entity scope selection", () => {
  it("clears brand, outlet and kitchen descendants", async () => {
    const entity = adaptLegalEntityList([dto])[0];
    if (entity === undefined) throw new Error("Expected legal entity");
    const changeScope = vi.fn().mockResolvedValue(undefined);
    await selectLegalEntityScope({
      entity,
      companyWideAllowed: false,
      currentScope,
      changeScope,
    });
    expect(changeScope).toHaveBeenCalledWith({
      company: currentScope.company,
      legalEntity: {
        id: "legal-1",
        label: "Legal Entity",
        labels: { en: "Legal Entity", ar: "كيان قانوني" },
      },
      brand: null,
      outlet: null,
      kitchen: null,
      department: null,
      salesChannel: null,
      self: null,
    });
  });

  it("clears linked brand and outlet descendants instead of preserving them", async () => {
    const entity = adaptLegalEntityList([
      {
        ...dto,
        relatedBrands: [
          {
            id: "brand-1",
            nameEn: "Brand",
            nameAr: "علامة",
            status: "ACTIVE",
            code: "B1",
          },
        ],
        relatedOutlets: [
          {
            id: "outlet-1",
            nameEn: "Outlet",
            nameAr: "فرع",
            status: "ACTIVE",
            code: null,
          },
        ],
      },
    ])[0];
    if (entity === undefined) throw new Error("Expected legal entity");
    const changeScope = vi.fn().mockResolvedValue(undefined);

    await selectLegalEntityScope({
      entity,
      companyWideAllowed: false,
      currentScope,
      changeScope,
    });

    expect(changeScope).toHaveBeenCalledWith({
      company: currentScope.company,
      legalEntity: {
        id: "legal-1",
        label: "Legal Entity",
        labels: { en: "Legal Entity", ar: "كيان قانوني" },
      },
      brand: null,
      outlet: null,
      kitchen: null,
      department: null,
      salesChannel: null,
      self: null,
    });
  });

  it("rejects company-wide context unless explicitly granted", async () => {
    await expect(
      selectLegalEntityScope({
        entity: null,
        companyWideAllowed: false,
        currentScope,
        changeScope: vi.fn(),
      }),
    ).rejects.toThrow("not authorized");
  });

  it("allows incomplete optional tax fields in the selector adapter", () => {
    expect(adaptLegalEntityList([dto])).toHaveLength(1);
  });

  it("evicts prior legal-entity cache entries before activating the new entity", async () => {
    queryClient.setQueryData(["brands", "legal-1"], [{ id: "brand-1" }]);
    queryClient.setQueryData(["outlets", "legal-1"], [{ id: "outlet-1" }]);

    await prepareScopeTransition("/scope/legal-entities");

    expect(queryClient.getQueryCache().getAll()).toHaveLength(0);
  });
});
