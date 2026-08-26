import { readFileSync } from "node:fs";
import { describe, expect, it } from "vitest";

describe("management shell overflow", () => {
  const tokens = readFileSync("src/app/design-tokens.css", "utf8");

  it("keeps app-root scrolling functional while hiding its scrollbar", () => {
    const rootRule = /#root\s*{([^}]*)}/s.exec(tokens)?.[1];

    expect(rootRule).toBeDefined();
    expect(rootRule).toMatch(/overflow-y:\s*auto/);
    expect(rootRule).toMatch(/scrollbar-width:\s*none/);
    expect(rootRule).not.toMatch(/overflow:\s*hidden/);
    expect(tokens).toMatch(/#root::-webkit-scrollbar\s*{[^}]*display:\s*none/s);
  });

  it("keeps desktop navigation scrollable while hiding its scrollbar", () => {
    const sidebarRule = /\.desktop-sidebar\s*{([^}]*)}/s.exec(tokens)?.[1];

    expect(sidebarRule).toBeDefined();
    expect(sidebarRule).toMatch(/overflow-y:\s*auto/);
    expect(sidebarRule).toMatch(/scrollbar-width:\s*none/);
    expect(tokens).toMatch(
      /\.desktop-sidebar::-webkit-scrollbar\s*{[^}]*display:\s*none/s,
    );
  });

  it("keeps main content scrollable while hiding its scrollbar", () => {
    const contentRule = /\.shell-content\s*{([^}]*)}/s.exec(tokens)?.[1];

    expect(contentRule).toBeDefined();
    expect(contentRule).toMatch(/overflow:\s*auto/);
    expect(contentRule).toMatch(/scrollbar-width:\s*none/);
    expect(tokens).toMatch(
      /\.shell-content::-webkit-scrollbar\s*{[^}]*display:\s*none/s,
    );
  });
});
