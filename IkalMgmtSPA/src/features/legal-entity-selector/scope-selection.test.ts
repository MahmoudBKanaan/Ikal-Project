import { describe, expect, it, vi } from "vitest";

import type { CurrentScope } from "@shared/scope/current-scope";
import { adaptLegalEntityList } from "./model";
import { selectLegalEntityScope } from "./scope-selection";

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
      legalEntity: { id: "legal-1", label: "Legal Entity" },
      brand: null,
      outlet: null,
      kitchen: null,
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
});
