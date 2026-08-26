#!/usr/bin/env node
import { execSync } from "node:child_process";
import { mkdirSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { extractBackendEndpoints } from "./lib/backend-endpoints.mjs";
import {
  DOCUMENT_FAMILIES,
  SHARED_MIGRATION_STEPS,
  SUPPORT_PLANS,
  familyForPath,
} from "./lib/generic-completeness-plans.mjs";

const root = join(dirname(fileURLToPath(import.meta.url)), "..", "..");
const DOMAIN_TABLE_CUTOVER_FAMILIES = new Set([
  "PROMOTION", "COUPON", "COUPON_REDEMPTION", "LOYALTY_RULE", "LOYALTY_TIER",
  "LOYALTY_ADJUSTMENT", "WALLET_ACCOUNT", "WALLET_ADJUSTMENT", "ATTENDANCE_SHIFT",
  "ATTENDANCE_RECORD", "ATTENDANCE_CORRECTION", "APPLICATION_NOTE",
  "SALARY_PROFILE",
]);

function git(command) {
  try {
    return execSync(command, { cwd: root, stdio: ["ignore", "pipe", "ignore"] })
      .toString()
      .trim();
  } catch {
    return "";
  }
}

function planFor(endpoint) {
  if (endpoint.source.endsWith("IfmSupportController.java")) {
    const support = SUPPORT_PLANS.find((item) => item.match(endpoint.method, endpoint.path));
    if (support) {
      return {
        kind: support.kind,
        module: support.module,
        aggregate: support.aggregate,
        kb: support.kb,
        ifm: support.ifm,
        documentFamily: null,
        disposition: support.disposition,
        plan: support.plan,
      };
    }
  }
  const family = familyForPath(endpoint.path);
  const owner = family ? DOCUMENT_FAMILIES[family] : null;
  if (!owner) {
    return {
      kind: "unmapped",
      module: "unknown",
      aggregate: "UNMAPPED",
      kb: "",
      ifm: "",
      documentFamily: family,
      disposition: "unmapped",
      plan: "Map this path to a KB aggregate before treating it as in-scope.",
    };
  }
  if (DOMAIN_TABLE_CUTOVER_FAMILIES.has(family)) {
    return {
      kind: "domain-table-compatibility-api",
      module: owner.module,
      aggregate: owner.aggregate,
      kb: owner.kb,
      ifm: owner.ifm,
      documentFamily: family,
      disposition: "domain-table-cutover-complete",
      plan: family === "SALARY_PROFILE"
        ? "V204 backfilled the seed into salary_profiles; the endpoint already delegates to PayrollService and does not use ManagementDocumentService. Relocate the method in a later API-only change."
        : `V204 backfilled ${family} into its dedicated family table and the compatibility service no longer reads or writes management_documents. Replace the broad compatibility DTO/controller with the aggregate-specific contract in a later API-only change.`,
    };
  }
  return {
    kind: "management-document",
    module: owner.module,
    aggregate: owner.aggregate,
    kb: owner.kb,
    ifm: owner.ifm,
    documentFamily: family,
    disposition: "migrate-to-domain",
    plan: `Replace management_documents family ${family} with ${owner.module}.${owner.aggregate}. ${SHARED_MIGRATION_STEPS[0]}`,
  };
}

const endpoints = extractBackendEndpoints(root).filter((item) => {
  const source = item.source.replaceAll("\\", "/");
  return (
    source.includes("IfmCompletenessController.java") ||
    source.includes("IfmSupportController.java")
  );
});

const operations = endpoints.map((endpoint) => {
  const plan = planFor(endpoint);
  return {
    method: endpoint.method,
    path: endpoint.path,
    operationId: endpoint.operationId,
    source: endpoint.source,
    temporaryStatus: "temporary-local-dev",
    approvedBy: "ADR-051",
    final: false,
    ...plan,
  };
});

const unmapped = operations.filter((item) => item.disposition === "unmapped");
const byDisposition = {};
const byModule = {};
for (const operation of operations) {
  byDisposition[operation.disposition] = (byDisposition[operation.disposition] ?? 0) + 1;
  byModule[operation.module] = (byModule[operation.module] ?? 0) + 1;
}

const report = {
  generatedAt: git("git show -s --format=%cI HEAD") || new Date().toISOString(),
  commit: git("git rev-parse HEAD"),
  commitShort: git("git rev-parse --short HEAD"),
  authority: "Knowledge Base v3.1; ADR-051",
  rule: "Generic completeness/support/document operations are not final domain implementations.",
  sharedMigrationSteps: SHARED_MIGRATION_STEPS,
  counts: {
    operations: operations.length,
    byDisposition,
    byModule,
    unmapped: unmapped.length,
  },
  operations,
};

const outDir = join(root, "contracts", "reports");
mkdirSync(outDir, { recursive: true });
const outFile = join(outDir, "generic-completeness.json");
writeFileSync(outFile, `${JSON.stringify(report, null, 2)}\n`, "utf8");
console.log(
  `Wrote ${operations.length} generic operations to ${outFile} (${unmapped.length} unmapped)`,
);
if (unmapped.length > 0) {
  for (const item of unmapped) {
    console.error(`unmapped ${item.method} ${item.path}`);
  }
  process.exit(1);
}
