import { existsSync, readFileSync } from "node:fs";
import { describe, expect, it } from "vitest";

describe("Arabic typography", () => {
  const tokens = readFileSync("src/app/design-tokens.css", "utf8");

  it("embeds Sada Regular and assigns it to the Arabic locale token", () => {
    expect(existsSync("src/assets/fonts/Sada-Regular.otf")).toBe(true);
    expect(tokens).toContain('font-family: "Sada Regular"');
    expect(tokens).toContain('url("../assets/fonts/Sada-Regular.otf")');
    expect(tokens).toContain('--font-arabic: "Sada Regular"');
    expect(tokens).toMatch(
      /:lang\(ar\)\s*{[^}]*font-family:\s*var\(--font-arabic\)/s,
    );
  });

  it("increases the complete Arabic type scale by twenty percent", () => {
    expect(tokens).toMatch(/html:lang\(ar\)\s*{[^}]*font-size:\s*120%[^}]*}/s);
    expect(tokens).not.toMatch(
      /html:lang\(en\)\s*{[^}]*font-size:\s*120%[^}]*}/s,
    );
  });
});
