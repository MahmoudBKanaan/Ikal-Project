export type DecimalString = string & {
  readonly __decimalString: unique symbol;
};

export interface Money {
  readonly amount: DecimalString;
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
  const grouped = groups.join(",");
  const exact = fraction === undefined ? grouped : `${grouped}.${fraction}`;
  return locale === "ar"
    ? `${exact} ${money.currency === "SAR" ? "ر.س" : money.currency}`
    : `${money.currency} ${exact}`;
}
