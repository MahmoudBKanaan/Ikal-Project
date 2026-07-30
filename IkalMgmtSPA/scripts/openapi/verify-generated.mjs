import { readFile } from "node:fs/promises";
import { resolve } from "node:path";
import { pathToFileURL } from "node:url";

import openapiTS, { astToString } from "openapi-typescript";
import SwaggerParser from "@apidevtools/swagger-parser";

const snapshot = resolve(
  process.env.IFM_OPENAPI_SNAPSHOT ?? "contracts/openapi/staging-v1.json",
);
const generated = resolve("src/shared/api/generated/schema.d.ts");
await SwaggerParser.validate(snapshot);
const nodes = await openapiTS(pathToFileURL(snapshot));
const expected = astToString(nodes);
const actual = await readFile(generated, "utf8");
if (actual !== expected) {
  throw new Error(
    "Generated OpenAPI types drifted. Run pnpm api:generate and review the contract change.",
  );
}
console.log("Generated OpenAPI types match the versioned snapshot.");
