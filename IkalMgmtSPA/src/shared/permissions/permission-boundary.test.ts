/* eslint-disable security/detect-non-literal-fs-filename -- scans the application tree */
import { readdirSync, readFileSync, statSync } from "node:fs";
import { join, relative } from "node:path";

import { generatedPermissionCodes } from "./generated/catalogue";

const srcRoot = "src";
const allowedLiteralFiles = new Set([
  "src/shared/permissions/generated/catalogue.ts",
  "src/shared/permissions/permission-catalogue.ts",
  "src/shared/permissions/permission-catalogue.test.ts",
  "src/shared/permissions/permission-boundary.test.ts",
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

describe("generated permission boundary", () => {
  const productionFiles = walk(srcRoot).filter(
    (file) => !file.includes(".test.") && !file.endsWith(".stories.tsx"),
  );

  it("keeps catalogue permission literals out of production modules", () => {
    const codes = [...generatedPermissionCodes].sort(
      (left, right) => right.length - left.length,
    );
    const duplicates = productionFiles.flatMap((file) => {
      const rel = relative(".", file).replaceAll("\\", "/");
      if (allowedLiteralFiles.has(rel)) return [];
      const source = readFileSync(file, "utf8");
      return codes
        .filter(
          (code) =>
            source.includes(`"${code}"`) || source.includes(`'${code}'`),
        )
        .map((code) => `${rel}: ${code}`);
    });
    expect(duplicates).toEqual([]);
  });
});
