#!/usr/bin/env node
import { mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { screens } from "./ifm-traceability-screens.mjs";

const root = join(dirname(fileURLToPath(import.meta.url)), "..", "..");
const reportPath = join(
  root,
  "IkalMgmtSPA",
  "reports",
  "ifm-real-backend-e2e.json",
);
const outputPath = join(
  root,
  "IkalMgmtSPA",
  "reports",
  "ifm-operational-acceptance.json",
);
const errors = [];
let stamped;
try {
  stamped = JSON.parse(readFileSync(reportPath, "utf8"));
} catch {
  errors.push("executed real-backend Playwright evidence is missing");
}

if (stamped?.suite !== "real-backend" || stamped?.countsAsClientDod !== true) {
  errors.push(
    "Playwright evidence is not stamped as real-backend Client DoD evidence",
  );
}
if (stamped?.playwright?.stats?.unexpected !== 0) {
  errors.push(
    "real-backend Playwright has unexpected failures or no successful report",
  );
}
if (
  stamped?.seedManifest?.schemaVersion !== 1 ||
  typeof stamped?.seedManifest?.data?.seedVersion !== "string"
) {
  errors.push("normalized seed manifest is missing from real-backend evidence");
}

const serializedEvidence = JSON.stringify(stamped?.playwright ?? {});
for (const screen of screens) {
  const alternative = screen.approvedCanonicalAlternative;
  const approvedAlternative =
    alternative?.decisionId?.startsWith("ADR-") &&
    alternative?.rationale?.length >= 20;
  const hasArabic = serializedEvidence.includes(
    `${screen.id} has a ar workflow against the real backend`,
  );
  const hasEnglish = serializedEvidence.includes(
    `${screen.id} has a en workflow against the real backend`,
  );
  if (!approvedAlternative && (!hasArabic || !hasEnglish)) {
    errors.push(
      `${screen.id}: passing Arabic and English real-backend workflows are required`,
    );
  }
  if (!Array.isArray(screen.operations) || screen.operations.length === 0) {
    errors.push(`${screen.id}: complete operation chain is missing`);
  }
  for (const operation of screen.operations ?? []) {
    if (!operation.id || !operation.method || !operation.path) {
      errors.push(`${screen.id}: incomplete operation contract entry`);
    }
  }
  if (
    !screen.implementation ||
    !screen.queryKeys?.length ||
    !screen.sensitiveCachePolicy
  ) {
    errors.push(`${screen.id}: implementation traceability is incomplete`);
  }
}

const acceptance = {
  schemaVersion: 1,
  status: errors.length === 0 ? "OPERATIONAL" : "NOT_OPERATIONAL",
  rule: "IFM-01 through IFM-48 require a complete contract chain and passing Arabic and English real-backend workflows, unless an ADR-approved canonical alternative is recorded.",
  screenCount: screens.length,
  errors,
};
mkdirSync(dirname(outputPath), { recursive: true });
writeFileSync(outputPath, `${JSON.stringify(acceptance, null, 2)}\n`, "utf8");
if (errors.length > 0) {
  for (const error of errors) console.error(`management-operational: ${error}`);
  process.exit(1);
}
console.log(
  "Management SPA operational acceptance passed for IFM-01 through IFM-48.",
);
