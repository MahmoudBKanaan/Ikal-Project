import { readdir, readFile } from "node:fs/promises";
import { resolve } from "node:path";

import {
  buildPermissionArtifacts,
  generatedPermissionsDirectory,
  permissionCataloguePath,
} from "./artifacts.mjs";

const outputDirectory = generatedPermissionsDirectory();
const { files } = buildPermissionArtifacts();
const actualNames = new Set(await readdir(outputDirectory));
const expectedNames = new Set(Object.keys(files));

for (const name of expectedNames) {
  if (!actualNames.has(name)) {
    throw new Error(
      `Missing generated permission artifact src/shared/permissions/generated/${name}`,
    );
  }
  const actual = await readFile(resolve(outputDirectory, name), "utf8");
  if (actual !== files[name]) {
    throw new Error(
      `Generated permission artifact drifted: src/shared/permissions/generated/${name}. Run pnpm permissions:generate.`,
    );
  }
}
for (const name of actualNames) {
  if (!expectedNames.has(name)) {
    throw new Error(
      `Unexpected file src/shared/permissions/generated/${name}. Only pnpm permissions:generate may write this directory.`,
    );
  }
}

console.log(
  `Generated permission constants match ${permissionCataloguePath().replaceAll("\\", "/")}.`,
);
