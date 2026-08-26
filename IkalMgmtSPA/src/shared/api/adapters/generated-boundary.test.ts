/* eslint-disable security/detect-non-literal-fs-filename -- scans the feature tree */
/* eslint-disable security/detect-unsafe-regex, security/detect-non-literal-regexp -- bounded source scanners */
import { readdirSync, readFileSync, statSync } from "node:fs";
import { join, relative } from "node:path";

const featuresRoot = "src/features";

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

function generatedSchemaNames(): ReadonlySet<string> {
  const source = readFileSync("src/shared/api/generated/schema.d.ts", "utf8");
  const block =
    /export interface components \{\s*schemas: \{([\s\S]*?)\n\s{4}responses:/.exec(
      source,
    );
  if (block?.[1] === undefined) {
    throw new Error("Unable to parse generated schema names");
  }
  const names = new Set<string>();
  for (const match of block[1].matchAll(/^\s{8}([A-Za-z][A-Za-z0-9]+): \{/gm)) {
    const name = match[1];
    if (name !== undefined) names.add(name);
  }
  return names;
}

describe("generated OpenAPI boundary", () => {
  const featureFiles = walk(featuresRoot).filter(
    (file) => !file.includes(".test.") && !file.endsWith(".stories.tsx"),
  );
  const schemaNames = generatedSchemaNames();

  it("keeps /api/v1/ path literals out of feature modules", () => {
    const duplicates = featureFiles.flatMap((file) => {
      const source = readFileSync(file, "utf8");
      return [...source.matchAll(/\/api\/v1\/[^\s`'"]*/g)].map(
        (match) => `${relative(".", file)}: ${match[0]}`,
      );
    });
    expect(duplicates).toEqual([]);
  });

  it("does not redeclare generated transport schemas in feature modules", () => {
    expect(schemaNames.size).toBeGreaterThan(0);
    const duplicates: string[] = [];
    const declaration =
      /^(?:export\s+)?(?:interface|type)\s+([A-Za-z][A-Za-z0-9]+)(?:\s*=|\s+\{|\s+extends)/gm;
    for (const file of featureFiles) {
      const source = readFileSync(file, "utf8");
      for (const match of source.matchAll(declaration)) {
        const name = match[1];
        if (name === undefined || !schemaNames.has(name)) continue;
        const aliased = new RegExp(
          String.raw`(?:export\s+)?type\s+${name}\s*=\s*GeneratedSchema<`,
        ).test(source);
        if (!aliased) duplicates.push(`${relative(".", file)}: ${name}`);
      }
    }
    expect(duplicates).toEqual([]);
  });
});
