export type UtcInstant = string & { readonly __utcInstant: unique symbol };
export type DateOnly = string & { readonly __dateOnly: unique symbol };

// Fixed, anchored ISO grammar; semantic validity is checked separately.
// eslint-disable-next-line security/detect-unsafe-regex
const UTC_INSTANT_PATTERN = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?Z$/u;
const DATE_ONLY_PATTERN = /^\d{4}-\d{2}-\d{2}$/u;
// Fixed and anchored; every capture is bounded and semantic validity is checked.
const RIYADH_LOCAL_PATTERN =
  /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::(\d{2}))?$/u; // eslint-disable-line security/detect-unsafe-regex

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

/** Converts a datetime-local control value interpreted explicitly in Riyadh. */
export function parseRiyadhLocalDateTime(value: unknown): UtcInstant {
  if (typeof value !== "string")
    throw new TypeError("Expected a Riyadh local date-time");
  const match = RIYADH_LOCAL_PATTERN.exec(value);
  if (match === null) throw new TypeError("Expected a Riyadh local date-time");
  const [, year, month, day, hour, minute, second = "00"] = match;
  const parts = [year, month, day, hour, minute, second].map(Number);
  const [y = 0, m = 0, d = 0, h = 0, min = 0, s = 0] = parts;
  const utcMs = Date.UTC(y, m - 1, d, h - 3, min, s);
  const riyadhCheck = new Date(utcMs + 3 * 60 * 60_000);
  if (
    riyadhCheck.getUTCFullYear() !== y ||
    riyadhCheck.getUTCMonth() + 1 !== m ||
    riyadhCheck.getUTCDate() !== d ||
    riyadhCheck.getUTCHours() !== h ||
    riyadhCheck.getUTCMinutes() !== min ||
    riyadhCheck.getUTCSeconds() !== s
  )
    throw new TypeError("Expected a valid Riyadh local date-time");
  return parseUtcInstant(new Date(utcMs).toISOString().replace(".000Z", "Z"));
}

/** Produces a locale-independent datetime-local value in Asia/Riyadh. */
export function riyadhLocalDateTimeForInput(instant: UtcInstant): string {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Riyadh",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    hourCycle: "h23",
  }).formatToParts(new Date(instant));
  const read = (type: Intl.DateTimeFormatPartTypes): string =>
    parts.find((part) => part.type === type)?.value ?? "";
  return `${read("year")}-${read("month")}-${read("day")}T${read("hour")}:${read("minute")}`;
}

export function utcInstantForRequest(instant: UtcInstant): string {
  return instant;
}

export function dateOnlyForRequest(date: DateOnly): string {
  return date;
}
