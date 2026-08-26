import { mkdir, readdir, rm, writeFile } from "node:fs/promises";
import { resolve } from "node:path";

import {
  buildPermissionArtifacts,
  generatedPermissionsDirectory,
} from "./artifacts.mjs";

const outputDirectory = generatedPermissionsDirectory();
const { files } = buildPermissionArtifacts();

await mkdir(outputDirectory, { recursive: true });
const existing = await readdir(outputDirectory);
await Promise.all(
  existing.map((name) => rm(resolve(outputDirectory, name), { force: true })),
);
for (const [name, content] of Object.entries(files)) {
  await writeFile(resolve(outputDirectory, name), content, "utf8");
  console.log(`Generated ${resolve(outputDirectory, name)}`);
}
