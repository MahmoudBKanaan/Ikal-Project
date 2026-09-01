import { describe, expect, it } from "vitest";
import { adaptLookups, adaptSuppliers } from "./model";

describe("purchasing collection adapters", () => {
  it("accepts paginated collection envelopes returned by search operations", () => {
    expect(
      adaptSuppliers({
        content: [
          {
            id: "supplier-1",
            legalEntityId: "legal-entity-1",
            code: "SUP-1",
            nameEn: "Supplier",
            nameAr: "المورد",
            contactName: null,
            contactEmail: null,
            contactPhone: null,
            taxReference: null,
            status: "ACTIVE",
          },
        ],
      }),
    ).toHaveLength(1);

    expect(
      adaptLookups({
        content: [
          {
            id: "item-1",
            code: "ITEM-1",
            nameEn: "Item",
            nameAr: "الصنف",
          },
        ],
      }),
    ).toHaveLength(1);
  });
});
