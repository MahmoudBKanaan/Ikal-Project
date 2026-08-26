#!/usr/bin/env node
import { createHash } from "node:crypto";
import { execSync } from "node:child_process";
import { existsSync, readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..", "..");
const yamlPath = join(root, "contracts", "openapi", "ikal-api.yaml");
const metaPath = join(root, "contracts", "openapi", "ikal-api.meta.json");

function git(args) {
  return execSync(`git ${args}`, { cwd: root, encoding: "utf8" }).trim();
}

if (!existsSync(yamlPath) || !existsSync(metaPath)) {
  throw new Error(
    "Missing contracts/openapi/ikal-api.yaml or ikal-api.meta.json. Run node scripts/contracts/export-ikal-openapi.mjs",
  );
}

const yamlBytes = readFileSync(yamlPath);
const yamlText = yamlBytes.toString("utf8");
const meta = JSON.parse(readFileSync(metaPath, "utf8"));
const digest = createHash("sha256").update(yamlBytes).digest("hex");
const errors = [];

if (!yamlText.startsWith("openapi:")) {
  errors.push("ikal-api.yaml must be a YAML OpenAPI document (starts with openapi:)");
}
if (meta.artifact !== "contracts/openapi/ikal-api.yaml") {
  errors.push("meta.artifact must be contracts/openapi/ikal-api.yaml");
}
if (meta.group !== "ikal-api-v1") {
  errors.push("meta.group must be ikal-api-v1");
}
if (digest !== meta.sha256) {
  errors.push(`SHA-256 mismatch: file ${digest} meta ${meta.sha256}`);
}
if (yamlBytes.length !== meta.byteLength) {
  errors.push(`byteLength mismatch: file ${yamlBytes.length} meta ${meta.byteLength}`);
}
if (!/^[0-9a-f]{40}$/u.test(meta.backendCommit ?? "")) {
  errors.push("meta.backendCommit must be a 40-character Git SHA");
}
if (!/^[0-9a-f]{40}$/u.test(meta.backendTree ?? "")) {
  errors.push("meta.backendTree must be a 40-character Git tree SHA");
}

const currentTree = git("rev-parse HEAD:backend/src/main");
if (meta.backendTree !== currentTree) {
  errors.push(
    `ikal-api.yaml is tied to backend/src/main tree ${meta.backendTree}; HEAD:backend/src/main is ${currentTree}. Re-run node scripts/contracts/export-ikal-openapi.mjs`,
  );
}

if (errors.length > 0) {
  for (const error of errors) console.error(`ikal-openapi: ${error}`);
  process.exit(1);
}

console.log(
  `Verified contracts/openapi/ikal-api.yaml sha256=${digest} backendTree=${meta.backendTree} commit=${meta.backendCommit.slice(0, 7)}`,
);
