#!/usr/bin/env node
import { execFileSync } from "node:child_process";
import { mkdirSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { screens } from "./ifm-traceability-screens.mjs";
import { buildDodEvidenceReport } from "./lib/ifm-dod-evidence.mjs";

const root = join(dirname(fileURLToPath(import.meta.url)), "..", "..");

function git(command) {
  return execFileSync(
    "git",
    [
      "-c",
      `safe.directory=${root.replaceAll("\\", "/")}`,
      ...command.split(" "),
    ],
    { cwd: root, encoding: "utf8" },
  ).trim();
}

const commit = git("rev-parse HEAD");
const generatedAt = new Date().toISOString();
const report = buildDodEvidenceReport(screens, { commit, generatedAt });

if (report.counts.clientDodSatisfied !== 0) {
  throw new Error(
    "ifm-dod-evidence: clientDodSatisfied must stay 0 unless an executed real-backend report stamps a row. Synthetic passes are forbidden as DoD evidence.",
  );
}

const jsonPath = join(root, "contracts", "reports", "ifm-dod-evidence.json");
mkdirSync(dirname(jsonPath), { recursive: true });
writeFileSync(jsonPath, `${JSON.stringify(report, null, 2)}\n`, "utf8");

const mdLines = [
  "# IFM Client Definition of Done evidence",
  "",
  `Commit \`${report.commit.slice(0, 7)}\`. Knowledge Base v3.1 §64.`,
  "",
  report.rule,
  "",
  `| Class | Count |`,
  `| --- | ---: |`,
  `| Screens | ${String(report.counts.screens)} |`,
  `| Synthetic-only (not DoD) | ${String(report.counts.syntheticOnly)} |`,
  `| Real-backend mapped (not yet satisfied) | ${String(report.counts.realBackendMapped)} |`,
  `| Missing automated evidence | ${String(report.counts.missing)} |`,
  `| **Client DoD satisfied** | **${String(report.counts.clientDodSatisfied)}** |`,
  "",
  "| ID | Screen | Evidence class | DoD satisfied |",
  "| --- | --- | --- | --- |",
  ...report.screens.map(
    (row) =>
      `| ${row.id} | ${row.title} | ${row.dodEvidenceClass} | ${row.clientDodSatisfied ? "yes" : "no"} |`,
  ),
  "",
];
writeFileSync(
  join(root, "contracts", "reports", "ifm-dod-evidence.md"),
  mdLines.join("\n"),
  "utf8",
);

console.log(
  `Wrote IFM DoD evidence: ${String(report.counts.clientDodSatisfied)} satisfied, ${String(report.counts.syntheticOnly)} synthetic-only, ${String(report.counts.realBackendMapped)} real-backend-mapped.`,
);
