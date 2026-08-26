#!/usr/bin/env node
import { dirname, join } from "node:path";
import { readFileSync, writeFileSync } from "node:fs";

const suite = process.argv[2];
const target = process.argv[3];
if ((suite !== "synthetic" && suite !== "real-backend") || !target) {
  console.error(
    "usage: stamp-ifm-suite-evidence.mjs synthetic|real-backend <playwright-json>",
  );
  process.exit(1);
}

const countsAsClientDod = suite === "real-backend";
let playwright = null;
try {
  playwright = JSON.parse(readFileSync(target, "utf8"));
} catch {
  playwright = { missing: true, path: target };
}

let services = null;
let performance = null;
let seedManifest = null;
if (countsAsClientDod) {
  if (playwright?.missing === true || playwright?.stats?.unexpected !== 0) {
    console.error(
      "Refusing to stamp integrated evidence: the Playwright report is missing or unsuccessful.",
    );
    process.exit(1);
  }
  const servicePath = join(dirname(target), "ifm-real-backend-services.json");
  try {
    services = JSON.parse(readFileSync(servicePath, "utf8"));
  } catch {
    console.error(
      `Refusing to stamp integrated evidence without ${servicePath}`,
    );
    process.exit(1);
  }
  if (
    services.suite !== "real-backend" ||
    services.allRequiredServicesUp !== true
  ) {
    console.error(
      "Refusing to stamp integrated evidence: required service attestation is incomplete.",
    );
    process.exit(1);
  }
  const ageMs = Date.now() - Date.parse(String(services.generatedAt));
  if (!Number.isFinite(ageMs) || ageMs < 0 || ageMs > 30 * 60 * 1000) {
    console.error(
      "Refusing to stamp integrated evidence: service attestation is stale.",
    );
    process.exit(1);
  }
  const performancePath = join(
    dirname(target),
    "ifm-real-backend-performance.json",
  );
  try {
    performance = JSON.parse(readFileSync(performancePath, "utf8"));
  } catch {
    console.error(
      `Refusing to stamp integrated evidence without ${performancePath}`,
    );
    process.exit(1);
  }
  const measurements = performance.measurements;
  const maximumMs = Math.max(
    Number(performance.thresholds?.maximumReadMs),
    Number(performance.thresholds?.maximumWriteMs),
  );
  const maximumResponseBytes = Number(
    performance.thresholds?.maximumResponseBytes,
  );
  const performanceAgeMs =
    Date.now() - Date.parse(String(performance.generatedAt));
  if (
    performance.suite !== "real-backend-performance-smoke" ||
    !Array.isArray(measurements) ||
    measurements.length < 10 ||
    !Number.isFinite(maximumMs) ||
    !Number.isFinite(maximumResponseBytes) ||
    !Number.isFinite(performanceAgeMs) ||
    performanceAgeMs < 0 ||
    performanceAgeMs > 30 * 60 * 1000 ||
    measurements.some(
      (measurement) =>
        measurement.status < 200 ||
        measurement.status >= 300 ||
        measurement.durationMs > maximumMs ||
        measurement.responseBytes > maximumResponseBytes,
    )
  ) {
    console.error(
      "Refusing to stamp integrated evidence: performance smoke evidence is incomplete or outside its budget.",
    );
    process.exit(1);
  }
  const seedManifestPath = join(
    dirname(target),
    "ifm-real-backend-seed-manifest.json",
  );
  try {
    seedManifest = JSON.parse(readFileSync(seedManifestPath, "utf8"));
  } catch {
    console.error(
      `Refusing to stamp integrated evidence without ${seedManifestPath}`,
    );
    process.exit(1);
  }
  if (
    seedManifest.schemaVersion !== 1 ||
    typeof seedManifest.data?.seedVersion !== "string" ||
    !Array.isArray(seedManifest.data?.aliases) ||
    "generatedAt" in seedManifest.data ||
    "meta" in seedManifest
  ) {
    console.error(
      "Refusing to stamp integrated evidence: normalized seed manifest is invalid.",
    );
    process.exit(1);
  }
}

const stamped = {
  suite,
  countsAsClientDod,
  rule:
    suite === "synthetic"
      ? "Synthetic Vitest/Playwright results must not be attached to an IFM Client Definition of Done row."
      : "Real-backend E2E may be attached to Client Definition of Done only for screens this report actually executed.",
  playwright,
  requiredServices: services,
  performance,
  seedManifest,
};

writeFileSync(target, `${JSON.stringify(stamped, null, 2)}\n`, "utf8");
console.log(
  `Stamped ${target} suite=${suite} countsAsClientDod=${String(countsAsClientDod)}`,
);
