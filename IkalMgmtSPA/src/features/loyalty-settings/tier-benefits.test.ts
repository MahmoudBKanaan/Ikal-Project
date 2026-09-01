import { describe, expect, it } from "vitest";
import { buildTierBenefits, tierBenefitLabels } from "./tier-benefits";

describe("tier benefits", () => {
  it("transforms structured fields into the backend JSON contract", () => {
    const data = new FormData();
    data.set("pointsMultiplier", "1.5");
    data.set("orderDiscountPercent", "12.5");
    data.set("birthdayBonusPoints", "250");
    data.set("freeDelivery", "true");
    data.set("exclusiveOffers", "false");
    data.set("prioritySupport", "true");
    data.set("benefitDescriptionEn", "Early access");
    data.set("benefitDescriptionAr", "وصول مبكر");

    expect(buildTierBenefits(data)).toEqual({
      pointsMultiplier: 1.5,
      orderDiscountPercent: 12.5,
      birthdayBonusPoints: 250,
      freeDelivery: true,
      exclusiveOffers: false,
      prioritySupport: true,
      descriptionEn: "Early access",
      descriptionAr: "وصول مبكر",
    });
  });

  it("omits benefits that the manager leaves unconfigured", () => {
    expect(buildTierBenefits(new FormData())).toEqual({});
  });

  it("rejects an out-of-range numeric benefit", () => {
    const data = new FormData();
    data.set("orderDiscountPercent", "101");
    expect(() => buildTierBenefits(data)).toThrow(
      "orderDiscountPercent must be between 0 and 100",
    );
  });

  it("rejects fractional birthday points", () => {
    const data = new FormData();
    data.set("birthdayBonusPoints", "2.5");
    expect(() => buildTierBenefits(data)).toThrow(
      "birthdayBonusPoints must be a whole number",
    );
  });

  it("creates readable labels for saved benefits", () => {
    expect(
      tierBenefitLabels(
        {
          pointsMultiplier: 2,
          freeDelivery: true,
          exclusiveOffers: false,
          descriptionEn: "Member events",
        },
        false,
      ),
    ).toEqual(["2× points multiplier", "Free delivery", "Member events"]);
  });
});
