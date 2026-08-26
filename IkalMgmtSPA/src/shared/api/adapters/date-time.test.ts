import {
  dateOnlyForRequest,
  formatDateOnly,
  formatRiyadhInstant,
  parseDateOnly,
  parseRiyadhLocalDateTime,
  parseUtcInstant,
  riyadhLocalDateTimeForInput,
  utcInstantForRequest,
} from "./date-time";

describe("date and time adapter", () => {
  it("renders UTC instants in Asia/Riyadh", () => {
    const instant = parseUtcInstant("2026-07-29T12:00:00Z");
    expect(formatRiyadhInstant(instant, "en")).toContain("15:00");
    expect(formatRiyadhInstant(instant, "ar")).toBeTruthy();
    expect(utcInstantForRequest(instant)).toBe("2026-07-29T12:00:00Z");
  });

  it("preserves date-only values without timezone conversion", () => {
    const date = parseDateOnly("2026-01-01");
    expect(formatDateOnly(date, "en")).toBe("01/01/2026");
    expect(formatDateOnly(date, "ar")).toContain("٢٠٢٦");
    expect(dateOnlyForRequest(date)).toBe("2026-01-01");
  });

  it("commits Riyadh local controls as UTC independent of display locale", () => {
    const instant = parseRiyadhLocalDateTime("2026-07-29T15:30");
    expect(instant).toBe("2026-07-29T12:30:00Z");
    expect(riyadhLocalDateTimeForInput(instant)).toBe("2026-07-29T15:30");
    expect(utcInstantForRequest(instant)).toBe("2026-07-29T12:30:00Z");
  });

  it.each(["2026-01-01T00:00:00+03:00", "invalid", 1])(
    "rejects non-UTC instant %s",
    (value) => {
      expect(() => parseUtcInstant(value)).toThrow(TypeError);
    },
  );

  it.each(["2026-02-30", "01/01/2026", 1])(
    "rejects invalid date-only value %s",
    (value) => {
      expect(() => parseDateOnly(value)).toThrow(TypeError);
    },
  );

  it.each(["2026-02-30T12:00", "2026-01-01 12:00", "", 1])(
    "rejects invalid Riyadh local date-time %s",
    (value) => {
      expect(() => parseRiyadhLocalDateTime(value)).toThrow(TypeError);
    },
  );
});
