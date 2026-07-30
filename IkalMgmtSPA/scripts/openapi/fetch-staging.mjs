import { createHash } from "node:crypto";
import { mkdir, writeFile } from "node:fs/promises";
import { resolve } from "node:path";

import SwaggerParser from "@apidevtools/swagger-parser";

import { canonicalJson } from "./canonicalize.mjs";

const endpoint = process.env.IFM_STAGING_OPENAPI_URL;
const token = process.env.IFM_STAGING_OPENAPI_TOKEN;
const version = process.env.IFM_OPENAPI_VERSION;
const backendCommit = process.env.IFM_BACKEND_COMMIT;

if (!endpoint || !token || !version || !backendCommit) {
  throw new Error(
    "IFM_STAGING_OPENAPI_URL, IFM_STAGING_OPENAPI_TOKEN, IFM_OPENAPI_VERSION, and IFM_BACKEND_COMMIT are required",
  );
}

const url = new URL(endpoint);
if (url.protocol !== "https:") {
  throw new Error("The staging OpenAPI endpoint must use HTTPS");
}
if (!/^v[1-9]\d*$/u.test(version)) {
  throw new Error(
    "IFM_OPENAPI_VERSION must use v followed by a positive integer",
  );
}

const response = await fetch(url, {
  headers: {
    Accept: "application/json",
    Authorization: `Bearer ${token}`,
  },
  redirect: "error",
});
if (!response.ok) {
  throw new Error(
    `Staging OpenAPI retrieval failed with HTTP ${response.status}`,
  );
}

const document = await response.json();
await SwaggerParser.validate(document);
const content = canonicalJson(document);
const digest = createHash("sha256").update(content).digest("hex");
const directory = resolve("contracts/openapi");
const snapshotPath = resolve(directory, `staging-${version}.json`);
const metadataPath = resolve(directory, `staging-${version}.metadata.json`);

await mkdir(directory, { recursive: true });
await writeFile(snapshotPath, content, { encoding: "utf8", flag: "wx" });
await writeFile(
  metadataPath,
  canonicalJson({
    artifact: `staging-${version}.json`,
    backendCommit,
    capturedAt: new Date().toISOString(),
    environment: "staging",
    group: "ikal-management-api-v1",
    sha256: digest,
  }),
  { encoding: "utf8", flag: "wx" },
);

console.log(`Captured ${snapshotPath}`);
console.log(`SHA-256 ${digest}`);
