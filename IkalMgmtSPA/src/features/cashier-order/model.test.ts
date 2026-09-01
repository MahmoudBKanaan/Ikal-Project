import { describe, expect, it } from "vitest";
import { cashierPaymentMethods } from "./model";

describe("cashier payment methods", () => {
  it("offers only Cash and Mada", () => {
    expect(cashierPaymentMethods).toEqual(["CASH", "MADA"]);
    expect(cashierPaymentMethods).not.toContain("CARD");
  });
});
