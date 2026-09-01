#!/usr/bin/env node
import { execFileSync } from "node:child_process";
import {
  cpSync,
  mkdirSync,
  readFileSync,
  readdirSync,
  rmSync,
  statSync,
  writeFileSync,
} from "node:fs";
import { createHash } from "node:crypto";
import { dirname, join, relative } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..", "..");
const snapshot = join(
  root,
  "IkalMgmtSPA",
  "reports",
  "local-integration-snapshot",
);
const required = [
  "contracts/openapi/ikal-api.yaml",
  "contracts/openapi/ikal-api.meta.json",
  "contracts/permissions.json",
  "contracts/scopes.json",
  "contracts/traceability.yaml",
  "IkalMgmtSPA/reports/ifm-operational-acceptance.json",
  "IkalMgmtSPA/reports/ifm-real-backend-e2e.json",
  "IkalMgmtSPA/reports/ifm-real-backend-services.json",
  "IkalMgmtSPA/reports/ifm-real-backend-performance.json",
  "IkalMgmtSPA/reports/ifm-real-backend-seed-manifest.json",
];
const generatedEvidence = new Set([
  "IkalMgmtSPA/reports/ifm-operational-acceptance.json",
  "IkalMgmtSPA/reports/ifm-real-backend-performance.json",
  "IkalMgmtSPA/reports/ifm-real-backend-seed-manifest.json",
  "IkalMgmtSPA/reports/ifm-real-backend-services.json",
  "IkalMgmtSPA/reports/route-chunks.json",
]);
const allowGeneratedEvidence = process.argv.includes(
  "--allow-generated-evidence",
);

const acceptance = JSON.parse(readFileSync(join(root, required[5]), "utf8"));
if (acceptance.status !== "OPERATIONAL") {
  throw new Error(
    "Refusing snapshot: Management SPA is not operationally accepted",
  );
}
const modifiedTrackedInputs = git("diff", "--name-only", "HEAD", "--")
  .split("\n")
  .filter(Boolean)
  .filter((path) => !allowGeneratedEvidence || !generatedEvidence.has(path));
if (modifiedTrackedInputs.length > 0)
  throw new Error(
    `Refusing reproducible snapshot with modified tracked inputs: ${modifiedTrackedInputs.join(", ")}`,
  );

rmSync(snapshot, { recursive: true, force: true });
mkdirSync(snapshot, { recursive: true });
const files = [];
for (const source of required) {
  const absolute = join(root, source);
  const destination = join(snapshot, source);
  mkdirSync(dirname(destination), { recursive: true });
  cpSync(absolute, destination);
  files.push({
    path: source,
    sha256: sha256File(absolute),
    bytes: statSync(absolute).size,
  });
}

const artifactRoot = join(root, "IkalMgmtSPA", "dist");
const artifactFiles = walk(artifactRoot).map((path) => ({
  path: relative(artifactRoot, path).replaceAll("\\", "/"),
  sha256: sha256File(path),
  bytes: statSync(path).size,
}));
const artifactDigest = sha256Text(
  artifactFiles
    .map((file) => `${file.path}\0${file.sha256}\0${file.bytes}`)
    .join("\n"),
);
const openapiMeta = JSON.parse(readFileSync(join(root, required[1]), "utf8"));
if (sha256File(join(root, required[0])) !== openapiMeta.sha256) {
  throw new Error("OpenAPI checksum does not match ikal-api.meta.json");
}

const manifest = {
  schemaVersion: 1,
  commit: git("rev-parse", "HEAD"),
  commitTime: git("show", "-s", "--format=%cI", "HEAD"),
  artifact: {
    path: "IkalMgmtSPA/dist",
    sha256: artifactDigest,
    files: artifactFiles,
  },
  openapiSha256: openapiMeta.sha256,
  permissionCatalogueSha256: sha256File(join(root, required[2])),
  scopeCatalogueSha256: sha256File(join(root, required[3])),
  evidence: files,
};
writeFileSync(
  join(snapshot, "snapshot.json"),
  `${JSON.stringify(manifest, null, 2)}\n`,
  "utf8",
);
console.log(`Created reproducible local integration snapshot ${snapshot}`);

function git(...args) {
  return execFileSync(
    "git",
    ["-c", `safe.directory=${root.replaceAll("\\", "/")}`, ...args],
    {
      cwd: root,
      encoding: "utf8",
    },
  ).trim();
}
function sha256File(path) {
  return createHash("sha256").update(readFileSync(path)).digest("hex");
}
function sha256Text(value) {
  return createHash("sha256").update(value, "utf8").digest("hex");
}
function walk(directory) {
  return readdirSync(directory, { withFileTypes: true })
    .flatMap((entry) => {
      const path = join(directory, entry.name);
      return entry.isDirectory() ? walk(path) : [path];
    })
    .sort();
}
