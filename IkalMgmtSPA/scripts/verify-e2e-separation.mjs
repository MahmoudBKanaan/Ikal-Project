#!/usr/bin/env node
import { readFileSync, readdirSync } from "node:fs";
import { join } from "node:path";

const realConfig = readFileSync("playwright.real-backend.config.ts", "utf8");
const syntheticConfig = readFileSync("playwright.config.ts", "utf8");
const failures = [];

function requireText(source, pattern, message) {
  if (!pattern.test(source)) failures.push(message);
}

requireText(
  realConfig,
  /testDir:\s*"\.\/e2e-real"/u,
  "real suite must use e2e-real",
);
requireText(
  realConfig,
  /countsAsClientDod:\s*true/u,
  "real suite must identify integrated evidence",
);
requireText(
  realConfig,
  /syntheticRoutesAllowed:\s*false/u,
  "real suite must prohibit synthetic routes",
);
requireText(
  realConfig,
  /VITE_DATA_SOURCE:\s*"backend"/u,
  "real suite must use backend data",
);
requireText(
  realConfig,
  /VITE_AUTH_MODE:\s*"oidc"/u,
  "real suite must use OIDC mode",
);
requireText(
  syntheticConfig,
  /countsAsClientDod:\s*false/u,
  "synthetic suite must not count as completion evidence",
);

if (/dev:e2e|test-adapter/u.test(realConfig))
  failures.push("real suite must not launch the synthetic Vite adapter");
const intercept =
  /\b(?:page|context)\.route\s*\(|route\.fulfill\s*\(|routeFromHAR\s*\(/u;
function sourceFiles(directory) {
  return readdirSync(directory, { withFileTypes: true }).flatMap((entry) => {
    const path = join(directory, entry.name);
    return entry.isDirectory()
      ? sourceFiles(path)
      : entry.name.endsWith(".ts")
        ? [path]
        : [];
  });
}
for (const path of sourceFiles("e2e-real")) {
  if (intercept.test(readFileSync(path, "utf8")))
    failures.push(`${path} intercepts network traffic`);
}

if (failures.length > 0) {
  for (const failure of failures) console.error(`ERROR ${failure}`);
  process.exit(1);
}
console.log(
  "E2E suite separation verified: synthetic results cannot be filed as integrated evidence.",
);
