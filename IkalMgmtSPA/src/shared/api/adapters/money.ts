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
  const [integer = "0", fraction] = money.amount.split(".");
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
  const exact =
    fraction === undefined
      ? grouped
      : `${grouped}${decimal}${localizeDigits(fraction)}`;
  const template = new Intl.NumberFormat(tag, {
    style: "currency",
    currency: money.currency,
    minimumFractionDigits: 0,
    maximumFractionDigits: 0,
  }).formatToParts(0);
  const firstNumber = template.findIndex((part) => part.type === "integer");
  let lastNumber = firstNumber;
  while (
    lastNumber + 1 < template.length &&
    ["integer", "group", "decimal", "fraction"].includes(
      template[lastNumber + 1]?.type ?? "",
    )
  )
    lastNumber += 1;
  return [
    ...template.slice(0, firstNumber).map((part) => part.value),
    exact,
    ...template.slice(lastNumber + 1).map((part) => part.value),
  ].join("");
}

export function formatSar(amount: DecimalString, locale: "ar" | "en"): string {
  return formatMoney(Object.freeze({ amount, currency: "SAR" }), locale);
}

/** Request serialization never consumes localized display output. */
export function moneyForRequest(money: Money): MoneyRequest {
  return Object.freeze({ amount: money.amount, currency: money.currency });
}
