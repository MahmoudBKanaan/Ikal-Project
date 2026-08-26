import { readdir, readFile } from "node:fs/promises";
import { resolve } from "node:path";

import { buildGeneratedArtifacts, generatedDirectory } from "./artifacts.mjs";
import { assertOpenApiBaselineExists } from "./baseline.mjs";

await assertOpenApiBaselineExists();
const outputDirectory = generatedDirectory();
const { files } = await buildGeneratedArtifacts();
const actualNames = new Set(await readdir(outputDirectory));
const expectedNames = new Set(Object.keys(files));

for (const name of expectedNames) {
  if (!actualNames.has(name)) {
    throw new Error(
      `Missing generated artifact src/shared/api/generated/${name}`,
    );
  }
  const actual = await readFile(resolve(outputDirectory, name), "utf8");
  if (actual !== files[name]) {
    throw new Error(
      `Generated OpenAPI artifact drifted: src/shared/api/generated/${name}. Run pnpm api:generate.`,
    );
  }
}
for (const name of actualNames) {
  if (!expectedNames.has(name)) {
    throw new Error(
      `Unexpected file src/shared/api/generated/${name}. Only pnpm api:generate may write this directory.`,
    );
  }
}

console.log("Generated OpenAPI types and clients match the snapshot.");
