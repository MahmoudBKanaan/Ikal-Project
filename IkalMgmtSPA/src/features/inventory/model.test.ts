import { describe, expect, it } from "vitest";
import { adaptInventoryItems } from "./model";

describe("inventory collection adapters", () => {
  it("accepts paginated collection envelopes returned by search operations", () => {
    expect(
      adaptInventoryItems({
        content: [
          {
            id: "item-1",
            productVariantId: "variant-1",
            code: "ITEM-1",
            nameEn: "Item",
            nameAr: "الصنف",
            baseUnit: "EA",
            reorderLevel: "1.0000",
            status: "ACTIVE",
          },
        ],
      }),
    ).toHaveLength(1);
  });
});
