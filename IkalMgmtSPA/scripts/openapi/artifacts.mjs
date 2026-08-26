import { createHash } from "node:crypto";
import { readFile } from "node:fs/promises";
import { relative, resolve } from "node:path";
import { pathToFileURL } from "node:url";

import openapiTS, { astToString } from "openapi-typescript";
import SwaggerParser from "@apidevtools/swagger-parser";

import { resolveOpenApiSnapshot } from "./snapshot.mjs";

const HTTP_METHODS = [
  "get",
  "put",
  "post",
  "delete",
  "options",
  "head",
  "patch",
  "trace",
];

export async function buildGeneratedArtifacts(cwd = process.cwd()) {
  const snapshot = resolveOpenApiSnapshot();
  const snapshotBytes = await readFile(snapshot);
  const snapshotText = snapshotBytes.toString("utf8");
  if (snapshotText.trim().length === 0) {
    throw new Error("OpenAPI snapshot is empty");
  }

  const document = await SwaggerParser.validate(snapshot);
  const nodes = await openapiTS(pathToFileURL(snapshot));
  const snapshotRel = relative(cwd, snapshot).replaceAll("\\", "/");
  const banner = `/**
 * @generated from ${snapshotRel}
 * Do not edit. Run \`pnpm api:generate\`.
 */`;

  const operations = [];
  for (const [path, pathItem] of Object.entries(document.paths ?? {})) {
    // Customer/mobile OTP is intentionally outside the Management SPA runtime
    // catalogue. The schema remains available for ecosystem compatibility, but
    // these paths must never be reachable or embedded as IFM transport operations.
    if (path.startsWith("/api/v1/auth/otp/")) continue;
    if (!pathItem || typeof pathItem !== "object") continue;
    for (const method of HTTP_METHODS) {
      const operation = pathItem[method];
      if (!operation || typeof operation !== "object") continue;
      const operationId =
        typeof operation.operationId === "string" &&
        operation.operationId.length > 0
          ? operation.operationId
          : `${method}_${path.replaceAll(/[^A-Za-z0-9]+/g, "_")}`;
      operations.push({
        operationId,
        method: method.toUpperCase(),
        path,
      });
    }
  }
  operations.sort((left, right) => {
    const pathOrder = left.path.localeCompare(right.path);
    return pathOrder !== 0
      ? pathOrder
      : left.method.localeCompare(right.method);
  });

  const snapshotSha256 = createHash("sha256")
    .update(snapshotBytes)
    .digest("hex");
  const provenance = {
    generator: "IkalMgmtSPA/scripts/openapi/generate.mjs",
    openapiTypescript: "7.10.1",
    snapshot: snapshotRel,
    snapshotSha256,
    operationCount: operations.length,
  };

  return {
    snapshot,
    files: {
      "schema.d.ts": `${banner}\n${astToString(nodes)}`,
      "operations.ts": `${banner}\nexport const generatedOperations = ${JSON.stringify(operations, null, 2)} as const;\n\nexport type GeneratedOperation = (typeof generatedOperations)[number];\n`,
      "index.ts": `${banner}\nexport type * from "./schema";\nexport {\n  generatedOperations,\n  type GeneratedOperation,\n} from "./operations";\n`,
      "README.md": `# Generated API boundary

This directory is produced by \`pnpm api:generate\` from
\`${snapshotRel}\` (SHA-256 \`${snapshotSha256}\`).

Do not edit these files. UI and features import adapters, not this directory.

- \`schema.d.ts\` — OpenAPI transport types (\`paths\`, \`components\`, \`operations\`)
- \`operations.ts\` — method/path catalogue for generated clients
- \`index.ts\` — public generated exports
- \`provenance.json\` — snapshot digest and generator identity
`,
      "provenance.json": `${JSON.stringify(provenance, null, 2)}\n`,
    },
  };
}

export function generatedDirectory(cwd = process.cwd()) {
  return resolve(cwd, "src/shared/api/generated");
}
