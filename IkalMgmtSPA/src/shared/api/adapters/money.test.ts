import {
  formatCurrencyAmount,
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

  it("rounds display output to exactly two decimals without changing the exact value", () => {
    const money = parseMoney({ amount: "1234.56700", currency: "USD" });
    expect(formatMoney(money, "en")).toContain("1,234.57");
    expect(formatMoney(money, "ar")).toContain("١٬٢٣٤٫٥٧");
    expect(money).toEqual({ amount: "1234.56700", currency: "USD" });
  });

  it("formats signed display-only accounting values to two decimals", () => {
    const signed = formatCurrencyAmount("-12.3450", "SAR", "en");
    expect(signed).toContain("-");
    expect(signed).toContain("12.35");
    expect(formatCurrencyAmount("1", "SAR", "en")).toContain("1.00");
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

  it("places two visible non-breaking spaces between Arabic amounts and currency", () => {
    const formatted = formatCurrencyAmount("1234.50", "SAR", "ar");

    expect(formatted).toContain("١٬٢٣٤٫٥٠\u00A0\u00A0ر.س.");
    expect(formatted).not.toContain("١٬٢٣٤٫٥٠\u00A0ر.س.");
  });
});
