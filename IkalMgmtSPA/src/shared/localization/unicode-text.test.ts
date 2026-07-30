import { normalizeUserText, safeDisplayFilename } from "./unicode-text";

describe("safe Unicode text", () => {
  it("preserves Arabic, punctuation, numerals, and mixed identifiers", () => {
    const result = normalizeUserText("  طلب  SH’Hala-١٢٣،  جاهز؟  ", 40);
    expect(result.value).toBe("طلب SH’Hala-١٢٣، جاهز؟");
    expect(result.codePointLength).toBe(Array.from(result.value).length);
  });

  it("preserves a normalized Arabic display filename", () => {
    expect(safeDisplayFilename("قائمة يوليو ٢٠٢٦.pdf").value).toBe(
      "قائمة يوليو ٢٠٢٦.pdf",
    );
  });

  it("rejects concealed control characters and counts code points", () => {
    expect(() => normalizeUserText("safe\u202Ehidden", 100)).toThrow(TypeError);
    expect(() => normalizeUserText("👍🏽👍🏽", 3)).toThrow(RangeError);
  });
});
