import { existsSync, readFileSync } from "node:fs";
import { resolve } from "node:path";

import { describe, expect, it } from "vitest";

describe("Arabic typography", () => {
  const tokensPath = resolve(process.cwd(), "src/app/design-tokens.css");
  const fontPath = resolve(process.cwd(), "src/assets/fonts/Sada-Regular.otf");
  const tokens = readFileSync(tokensPath, "utf8");

  it("embeds Sada Regular and assigns it to the Arabic locale token", () => {
    expect(existsSync(fontPath)).toBe(true);
    expect(tokens).toContain('font-family: "Sada Regular"');
    expect(tokens).toContain('url("../assets/fonts/Sada-Regular.otf")');
    expect(tokens).toContain('--font-arabic: "Sada Regular"');
    expect(tokens).toMatch(/:lang\(ar\)\s*{[^}]*font-family:\s*var\(--font-arabic\)/s);
  });
});
