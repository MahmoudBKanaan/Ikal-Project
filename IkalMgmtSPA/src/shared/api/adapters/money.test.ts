import {
  formatMoney,
  formatSar,
  moneyForRequest,
  parseDecimalString,
  parseMoney,
} from "./money";

describe("money adapter", () => {
  it("preserves exact decimal strings without binary floating point", () => {
    const money = parseMoney({
      amount: "9007199254740993.10",
      currency: "SAR",
    });
    expect(money.amount).toBe("9007199254740993.10");
    expect(formatMoney(money, "en")).toContain("9,007,199,254,740,993.10");
    expect(formatMoney(money, "ar")).toContain("٩٬٠٠٧٬١٩٩٬٢٥٤٬٧٤٠٬٩٩٣٫١٠");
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
    expect(formatMoney(money, "en")).toContain("1,234.56700");
    expect(formatMoney(money, "ar")).toContain("١٬٢٣٤٫٥٦٧٠٠");
    expect(money).toEqual({ amount: "1234.56700", currency: "USD" });
  });

  it("formats SAR by locale while preserving one locale-independent request", () => {
    const amount = parseDecimalString("1234.50");
    const money = parseMoney({ amount, currency: "SAR" });
    expect(formatSar(amount, "en")).toContain("1,234.50");
    expect(formatSar(amount, "ar")).toContain("١٬٢٣٤٫٥٠");
    expect(moneyForRequest(money)).toEqual({
      amount: "1234.50",
      currency: "SAR",
    });
  });
});
