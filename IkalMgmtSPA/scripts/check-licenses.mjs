import { spawnSync } from "node:child_process";
import { readFile } from "node:fs/promises";

const approved = new Set([
  "0BSD",
  "Apache-2.0",
  "BSD-2-Clause",
  "BSD-3-Clause",
  "ISC",
  "MIT",
  "MPL-2.0",
]);
const exceptionPath = new URL(
  "../config/license-exceptions.json",
  import.meta.url,
);
const exceptions = JSON.parse(await readFile(exceptionPath, "utf8"));
const packageManagerScript = process.env.npm_execpath;
if (packageManagerScript === undefined) {
  throw new Error("Run this check through pnpm so npm_execpath is available");
}

const result = spawnSync(
  process.execPath,
  [packageManagerScript, "licenses", "list", "--prod", "--json"],
  { encoding: "utf8" },
);

if (result.status !== 0) {
  throw new Error(result.stderr || "Unable to inspect production licenses");
}

const inventory = JSON.parse(result.stdout);
const rejected = [];

for (const [license, packages] of Object.entries(inventory)) {
  if (approved.has(license)) continue;

  for (const dependency of packages) {
    const key = `${dependency.name}@${dependency.versions.join(",")}`;
    const exception = exceptions.exceptions.find(
      (entry) =>
        entry.dependency === key && Date.parse(entry.expiresOn) >= Date.now(),
    );
    if (!exception) rejected.push(`${key}: ${license}`);
  }
}

if (rejected.length > 0) {
  throw new Error(`Unapproved production licenses:\n${rejected.join("\n")}`);
}

console.log("All production dependency licenses are approved.");
