import { readdir, readFile } from "node:fs/promises";
import { resolve } from "node:path";

import {
  buildScopeArtifacts,
  generatedScopesDirectory,
  scopeCataloguePath,
} from "./artifacts.mjs";

const outputDirectory = generatedScopesDirectory();
const { files } = buildScopeArtifacts();
const actualNames = new Set(await readdir(outputDirectory));
const expectedNames = new Set(Object.keys(files));

for (const name of expectedNames) {
  if (!actualNames.has(name)) {
    throw new Error(
      `Missing generated scope artifact src/shared/scope/generated/${name}`,
    );
  }
  const actual = await readFile(resolve(outputDirectory, name), "utf8");
  if (actual !== files[name]) {
    throw new Error(
      `Generated scope artifact drifted: src/shared/scope/generated/${name}. Run pnpm scopes:generate.`,
    );
  }
}
for (const name of actualNames) {
  if (!expectedNames.has(name)) {
    throw new Error(
      `Unexpected file src/shared/scope/generated/${name}. Only pnpm scopes:generate may write this directory.`,
    );
  }
}

console.log(
  `Generated scope constants match ${scopeCataloguePath().replaceAll("\\", "/")}.`,
);
