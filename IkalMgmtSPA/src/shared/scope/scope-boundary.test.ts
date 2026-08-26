/* eslint-disable security/detect-non-literal-fs-filename -- scans the application tree */
import { readdirSync, readFileSync, statSync } from "node:fs";
import { join, relative } from "node:path";

import { generatedScopeTypes } from "./generated/catalogue";

const srcRoot = "src";
const allowedLiteralFiles = new Set([
  "src/shared/scope/generated/catalogue.ts",
  "src/shared/scope/scope-catalogue.ts",
  "src/shared/scope/scope-catalogue.test.ts",
  "src/shared/scope/scope-boundary.test.ts",
]);

function walk(directory: string): string[] {
  const files: string[] = [];
  for (const entry of readdirSync(directory)) {
    const fullPath = join(directory, entry);
    if (statSync(fullPath).isDirectory()) {
      files.push(...walk(fullPath));
      continue;
    }
    if (fullPath.endsWith(".ts") || fullPath.endsWith(".tsx")) {
      files.push(fullPath);
    }
  }
  return files;
}

describe("generated scope boundary", () => {
  const productionFiles = walk(srcRoot).filter(
    (file) => !file.includes(".test.") && !file.endsWith(".stories.tsx"),
  );

  it("keeps canonical scope type literals out of production modules", () => {
    const duplicates = productionFiles.flatMap((file) => {
      const rel = relative(".", file).replaceAll("\\", "/");
      if (allowedLiteralFiles.has(rel)) return [];
      if (rel.startsWith("src/shared/api/generated/")) return [];
      const source = readFileSync(file, "utf8");
      return generatedScopeTypes
        .filter(
          (type) =>
            source.includes(`"${type}"`) || source.includes(`'${type}'`),
        )
        .map((type) => `${rel}: ${type}`);
    });
    expect(duplicates).toEqual([]);
  });
});
