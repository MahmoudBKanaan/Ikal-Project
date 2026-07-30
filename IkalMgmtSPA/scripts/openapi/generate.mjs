import { mkdir, readFile, writeFile } from "node:fs/promises";
import { dirname, resolve } from "node:path";
import { pathToFileURL } from "node:url";

import openapiTS, { astToString } from "openapi-typescript";
import SwaggerParser from "@apidevtools/swagger-parser";

const snapshot = resolve(
  process.env.IFM_OPENAPI_SNAPSHOT ?? "contracts/openapi/staging-v1.json",
);
const output = resolve("src/shared/api/generated/schema.d.ts");

await SwaggerParser.validate(snapshot);
const nodes = await openapiTS(pathToFileURL(snapshot));
const content = astToString(nodes);

await mkdir(dirname(output), { recursive: true });
await writeFile(output, content, "utf8");

// Ensure the input remains readable after generation and fail on an empty artifact.
if ((await readFile(snapshot, "utf8")).trim().length === 0) {
  throw new Error("OpenAPI snapshot is empty");
}
console.log(`Generated ${output}`);
