// @vitest-environment node

import { describe, expect, it } from "vitest";

import { packageNameFromModuleId } from "./vite.config";

describe("packageNameFromModuleId", () => {
  it("uses the actual package segment instead of pnpm peer metadata", () => {
    expect(
      packageNameFromModuleId(
        "/work/node_modules/.pnpm/@radix-ui+react-slot@1.2.4_react-dom@19.2.4/node_modules/@radix-ui/react-slot/dist/index.mjs",
      ),
    ).toBe("@radix-ui/react-slot");
  });

  it("normalizes Windows module paths", () => {
    expect(
      packageNameFromModuleId(
        "D:\\work\\node_modules\\.pnpm\\react-dom@19.2.4_react@19.2.4\\node_modules\\react-dom\\client.js",
      ),
    ).toBe("react-dom");
  });

  it("ignores application modules", () => {
    expect(packageNameFromModuleId("/work/src/main.tsx")).toBeUndefined();
  });
});
