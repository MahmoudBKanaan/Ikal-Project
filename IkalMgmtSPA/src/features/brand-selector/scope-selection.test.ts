import { describe, expect, it, vi } from "vitest";

import type { CurrentScope } from "@shared/scope/current-scope";
import { adaptBrandList } from "./model";
import { selectAuthorizedBrand } from "./scope-selection";

const scope: CurrentScope = {
  company: { id: "company-1", label: "Company" },
  legalEntity: null,
  brand: null,
  outlet: { id: "old-outlet", label: "Old outlet" },
  kitchen: { id: "old-kitchen", label: "Old kitchen" },
};

const dto = {
  id: "brand-1",
  ikalCompanyId: "company-1",
  legalEntityId: "legal-1",
  legalEntityNameEn: "Ikal Foods LLC",
  legalEntityNameAr: "شركة إكال للأغذية",
  nameEn: "Brand",
  nameAr: "علامة",
  brandCode: "BRAND",
  brandType: "VIRTUAL",
  positioning: "VALUE",
  descriptionEn: null,
  descriptionAr: null,
  status: "ACTIVE",
};

describe("brand scope selection", () => {
  it("changes scope before persisting only the opaque brand ID", async () => {
    const values = new Map<string, string>();
    const storage = {
      setItem: vi.fn((key: string, value: string) => values.set(key, value)),
      removeItem: vi.fn((key: string) => values.delete(key)),
    };
    const changeScope = vi.fn().mockResolvedValue(undefined);
    const brand = adaptBrandList([dto])[0];
    if (brand === undefined) throw new Error("Expected adapted brand");

    await selectAuthorizedBrand({
      brand,
      currentScope: scope,
      changeScope,
      storage,
    });

    expect(changeScope).toHaveBeenCalledWith({
      company: scope.company,
      legalEntity: {
        id: "legal-1",
        label: "Ikal Foods LLC",
        labels: { en: "Ikal Foods LLC", ar: "شركة إكال للأغذية" },
      },
      brand: {
        id: "brand-1",
        label: "Brand",
        labels: { en: "Brand", ar: "علامة" },
      },
      outlet: null,
      kitchen: null,
      department: null,
      salesChannel: null,
      self: null,
    });
    expect([...values.values()]).toEqual(["brand-1"]);
    expect(JSON.stringify([...values])).not.toContain("علامة");
  });

  it("rejects inactive and cross-company options without persistence", async () => {
    const storage = { setItem: vi.fn(), removeItem: vi.fn() };
    const changeScope = vi.fn().mockResolvedValue(undefined);
    const active = adaptBrandList([dto])[0];
    if (active === undefined) throw new Error("Expected adapted brand");

    await expect(
      selectAuthorizedBrand({
        brand: { ...active, status: "INACTIVE" },
        currentScope: scope,
        changeScope,
        storage,
      }),
    ).rejects.toThrow();
    await expect(
      selectAuthorizedBrand({
        brand: { ...active, companyId: "company-2" },
        currentScope: scope,
        changeScope,
        storage,
      }),
    ).rejects.toThrow();
    expect(changeScope).not.toHaveBeenCalled();
    expect(storage.setItem).not.toHaveBeenCalled();
  });
});
