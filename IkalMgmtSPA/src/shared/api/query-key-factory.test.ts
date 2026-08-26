import { createScopedQueryKeyFactory } from "./query-key-factory";
import type { CurrentScope } from "@shared/scope/current-scope";

const scope: CurrentScope = {
  company: { id: "company-1", label: "Company" },
  legalEntity: null,
  brand: { id: "brand-1", label: "Brand" },
  outlet: null,
  kitchen: null,
};

describe("typed query key factory", () => {
  it("separates scope, locale, resource, and canonical filters", () => {
    const key = createScopedQueryKeyFactory("orders", "search");
    const english = key(scope, {
      locale: "en",
      resourceId: "order-1",
      filters: { status: "OPEN", page: 0 },
    });
    const arabic = key(scope, {
      locale: "ar",
      resourceId: "order-1",
      filters: { page: 0, status: "OPEN" },
    });

    expect(english).not.toEqual(arabic);
    expect(english[2]).toMatchObject({
      companyId: "company-1",
      brandId: "brand-1",
    });
    expect(Object.keys(english[5])).toEqual(["page", "status"]);
  });
});
