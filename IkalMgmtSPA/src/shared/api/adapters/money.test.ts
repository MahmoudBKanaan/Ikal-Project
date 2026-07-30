import { formatMoney, parseDecimalString, parseMoney } from "./money";

describe("money adapter", () => {
  it("preserves exact decimal strings without binary floating point", () => {
    const money = parseMoney({
      amount: "9007199254740993.10",
      currency: "SAR",
    });
    expect(money.amount).toBe("9007199254740993.10");
    expect(formatMoney(money, "en")).toBe("SAR 9,007,199,254,740,993.10");
    expect(formatMoney(money, "ar")).toBe("9,007,199,254,740,993.10 ر.س");
  });

  it.each([1.1, "-1.00", "01.00", "1e3", "NaN"])(
    "rejects non-contract decimal value %s",
    (value) => {
      expect(() => parseDecimalString(value)).toThrow(TypeError);
    },
  );

  it("rejects invalid currency and object shapes", () => {
    expect(() => parseMoney(null)).toThrow(TypeError);
    expect(() => parseMoney({ amount: "1.00", currency: "sar" })).toThrow(
      TypeError,
    );
  });

  it("uses the backend currency code and never rounds the exact value", () => {
    const money = parseMoney({ amount: "1234.56700", currency: "USD" });
    expect(formatMoney(money, "en")).toBe("USD 1,234.56700");
    expect(formatMoney(money, "ar")).toBe("1,234.56700 USD");
    expect(money).toEqual({ amount: "1234.56700", currency: "USD" });
  });
});
