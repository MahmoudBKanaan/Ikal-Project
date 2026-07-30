import { parseRetryAfter, RateLimitRegistry } from "./rate-limit";

describe("rate-limit timing", () => {
  it("parses seconds and HTTP dates without moving into the past", () => {
    const now = Date.parse("2026-01-01T00:00:00Z");
    expect(parseRetryAfter("5", now)).toBe(now + 5000);
    expect(parseRetryAfter("Wed, 01 Jan 2026 00:00:10 GMT", now)).toBe(
      now + 10_000,
    );
    expect(parseRetryAfter("bad", now)).toBeNull();
    expect(parseRetryAfter(null, now)).toBeNull();
  });

  it("expires operation blocks", () => {
    const registry = new RateLimitRegistry();
    registry.block("operation", 2000);
    expect(registry.getRetryAt("operation", 1000)).toBe(2000);
    expect(registry.getRetryAt("operation", 2000)).toBeNull();
    expect(registry.getRetryAt("missing", 2000)).toBeNull();
  });
});
