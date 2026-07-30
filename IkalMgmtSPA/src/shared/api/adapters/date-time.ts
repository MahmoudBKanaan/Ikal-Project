export type UtcInstant = string & { readonly __utcInstant: unique symbol };
export type DateOnly = string & { readonly __dateOnly: unique symbol };

// Fixed, anchored ISO grammar; semantic validity is checked separately.
// eslint-disable-next-line security/detect-unsafe-regex
const UTC_INSTANT_PATTERN = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?Z$/u;
const DATE_ONLY_PATTERN = /^\d{4}-\d{2}-\d{2}$/u;

export function parseUtcInstant(value: unknown): UtcInstant {
  if (
    typeof value !== "string" ||
    !UTC_INSTANT_PATTERN.test(value) ||
    Number.isNaN(Date.parse(value))
  ) {
    throw new TypeError("Expected an ISO-8601 UTC instant");
  }
  return value as UtcInstant;
}

export function parseDateOnly(value: unknown): DateOnly {
  if (typeof value !== "string" || !DATE_ONLY_PATTERN.test(value)) {
    throw new TypeError("Expected an ISO date-only value");
  }
  const [year, month, day] = value.split("-").map(Number);
  const check = new Date(Date.UTC(year ?? 0, (month ?? 0) - 1, day));
  if (
    check.getUTCFullYear() !== year ||
    check.getUTCMonth() + 1 !== month ||
    check.getUTCDate() !== day
  ) {
    throw new TypeError("Expected a valid date-only value");
  }
  return value as DateOnly;
}

export function formatRiyadhInstant(
  instant: UtcInstant,
  locale: "ar" | "en",
): string {
  return new Intl.DateTimeFormat(locale === "ar" ? "ar-SA" : "en-GB", {
    dateStyle: "medium",
    timeStyle: "short",
    timeZone: "Asia/Riyadh",
  }).format(new Date(instant));
}

export function formatDateOnly(date: DateOnly, locale: "ar" | "en"): string {
  const [year, month, day] = date.split("-").map(Number);
  return new Intl.DateTimeFormat(locale === "ar" ? "ar-SA" : "en-GB", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    timeZone: "UTC",
  }).format(new Date(Date.UTC(year ?? 0, (month ?? 0) - 1, day)));
}

export function utcInstantForRequest(instant: UtcInstant): string {
  return instant;
}

export function dateOnlyForRequest(date: DateOnly): string {
  return date;
}
