export type DecimalString = string & {
  readonly __decimalString: unique symbol;
};

export interface Money {
  readonly amount: DecimalString;
  readonly currency: string;
}

export interface MoneyRequest {
  readonly amount: string;
  readonly currency: string;
}

// Fixed, anchored grammar; input remains a bounded API/form string.
// eslint-disable-next-line security/detect-unsafe-regex
const DECIMAL_PATTERN = /^(?:0|[1-9]\d*)(?:\.\d+)?$/u;
// Display-only values may be signed (for example, an accounting running balance).
// eslint-disable-next-line security/detect-unsafe-regex
const SIGNED_DECIMAL_PATTERN = /^-?(?:0|[1-9]\d*)(?:\.\d+)?$/u;

const isIsoCurrencyCode = (value: string): boolean => {
  if (value.length !== 3) return false;
  for (let index = 0; index < value.length; index++) {
    const code = value.charCodeAt(index);
    if (code < 65 || code > 90) return false;
  }
  return true;
};

export function parseDecimalString(value: unknown): DecimalString {
  if (typeof value !== "string" || !DECIMAL_PATTERN.test(value)) {
    throw new TypeError("Money amount must be a non-negative decimal string");
  }
  return value as DecimalString;
}

export function parseMoney(value: unknown): Money {
  if (typeof value !== "object" || value === null) {
    throw new TypeError("Money must be an object");
  }
  const record = value as Record<string, unknown>;
  if (
    typeof record["currency"] !== "string" ||
    !isIsoCurrencyCode(record["currency"])
  ) {
    throw new TypeError("Money currency must be an ISO 4217 code");
  }
  return Object.freeze({
    amount: parseDecimalString(record["amount"]),
    currency: record["currency"],
  });
}

export function formatMoney(money: Money, locale: "ar" | "en"): string {
  return formatCurrencyAmount(money.amount, money.currency, locale);
}

export function formatCurrencyAmount(
  amount: string,
  currency: string,
  locale: "ar" | "en",
): string {
  if (!SIGNED_DECIMAL_PATTERN.test(amount)) {
    throw new TypeError("Displayed money amount must be a decimal string");
  }
  if (!isIsoCurrencyCode(currency)) {
    throw new TypeError("Displayed money currency must be an ISO 4217 code");
  }

  const negativeInput = amount.startsWith("-");
  const unsigned = negativeInput ? amount.slice(1) : amount;
  const [sourceInteger = "0", sourceFraction = ""] = unsigned.split(".");
  const roundingDigits = sourceFraction.padEnd(3, "0");
  let minorUnits =
    BigInt(sourceInteger) * 100n + BigInt(roundingDigits.slice(0, 2));
  if ((roundingDigits[2] ?? "0") >= "5") minorUnits += 1n;

  const integer = (minorUnits / 100n).toString();
  const fraction = (minorUnits % 100n).toString().padStart(2, "0");
  const negative = negativeInput && minorUnits !== 0n;
  const groups: string[] = [];
  for (let end = integer.length; end > 0; end -= 3) {
    groups.unshift(integer.slice(Math.max(0, end - 3), end));
  }
  const tag = locale === "ar" ? "ar-SA" : "en-SA";
  const decimalParts = new Intl.NumberFormat(tag).formatToParts(1.1);
  const group =
    new Intl.NumberFormat(tag)
      .formatToParts(1000)
      .find((part) => part.type === "group")?.value ?? ",";
  const decimal =
    decimalParts.find((part) => part.type === "decimal")?.value ?? ".";
  const digits = Array.from({ length: 10 }, (_, digit) =>
    new Intl.NumberFormat(tag, { useGrouping: false }).format(digit),
  );
  const localizeDigits = (value: string): string =>
    Array.from(value, (character) => {
      const digit = character.charCodeAt(0) - 48;
      return digit >= 0 && digit <= 9
        ? (digits[digit] ?? character)
        : character;
    }).join("");
  const grouped = groups.map(localizeDigits).join(group);
  const exact = `${grouped}${decimal}${localizeDigits(fraction)}`;
  const template = new Intl.NumberFormat(tag, {
    style: "currency",
    currency,
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).formatToParts(negative ? -0 : 0);
  const firstNumber = template.findIndex((part) => part.type === "integer");
  let lastNumber = firstNumber;
  while (
    lastNumber + 1 < template.length &&
    ["integer", "group", "decimal", "fraction"].includes(
      template[lastNumber + 1]?.type ?? "",
    )
  )
    lastNumber += 1;
  const trailingParts = template.slice(lastNumber + 1);
  const localizedTrailingParts = trailingParts.map((part, index) => {
    const followedByCurrency = trailingParts[index + 1]?.type === "currency";
    if (locale !== "ar" || part.type !== "literal" || !followedByCurrency) {
      return part.value;
    }
    // Use non-breaking spaces so HTML preserves the requested visual gap.
    return part.value.replace(/\s+/gu, "\u00A0\u00A0");
  });
  return [
    ...template.slice(0, firstNumber).map((part) => part.value),
    exact,
    ...localizedTrailingParts,
  ].join("");
}

export function formatSar(amount: DecimalString, locale: "ar" | "en"): string {
  return formatMoney(Object.freeze({ amount, currency: "SAR" }), locale);
}

/** Request serialization never consumes localized display output. */
export function moneyForRequest(money: Money): MoneyRequest {
  return Object.freeze({ amount: money.amount, currency: money.currency });
}
