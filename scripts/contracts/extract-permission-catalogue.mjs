#!/usr/bin/env node
/**
 * Builds contracts/permissions.json from the backend permission catalogue
 * (Flyway seeds) union Knowledge Base v3.1 §20 codes.
 *
 * The catalogue is versioned with contracts/openapi/ikal-api.meta.json.
 * Stale aliases (crm.* duplicates, superseded short codes) are excluded.
 */
import { createHash } from "node:crypto";
import {
  existsSync,
  mkdirSync,
  readdirSync,
  readFileSync,
  writeFileSync,
} from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..", "..");
const migrationDir = join(
  root,
  "backend",
  "src",
  "main",
  "resources",
  "db",
  "migration",
);
const kbPath = join(root, "Knowledge Base.txt");
const metaPath = join(root, "contracts", "openapi", "ikal-api.meta.json");
const yamlPath = join(root, "contracts", "openapi", "ikal-api.yaml");
const outDir = join(root, "contracts");
const outFile = join(outDir, "permissions.json");

const PERMISSION_CODE = /^[a-z][a-z0-9_]+(?:\.[a-z][a-z0-9_]+)+$/u;

/** Explicit replacements for superseded backend codes. */
const STALE_ALIAS_OF = {
  "audit.event.read": "audit.read",
  "audit.security_event.read": "audit.security.read",
  "crm.customer.address": "customer.read",
  "crm.customer.export": "customer.export",
  "crm.customer.manage": "customer.manage",
  "crm.customer.read": "customer.read",
  "crm.customer.sensitive.read": "customer.sensitive.read",
  "hr.employee.sensitive": "hr.employee.sensitive.read",
};

function parseKbSection20(text) {
  const header = text.indexOf("Permission code");
  if (header < 0) {
    throw new Error(
      "Knowledge Base.txt is missing the §20 Permission code table",
    );
  }
  const afterHeader = text.slice(header);
  const bodyStart = afterHeader.search(/security\.user\.read/u);
  if (bodyStart < 0) {
    throw new Error(
      "Knowledge Base.txt §20 does not start at security.user.read",
    );
  }
  const body = afterHeader.slice(bodyStart);
  const end = body.search(/Deny by default/u);
  const table = end >= 0 ? body.slice(0, end) : body;
  const fields = table
    .split(/\r/)
    .map((field) => field.trim())
    .filter(Boolean);
  const codes = [];
  const seen = new Set();
  for (let index = 0; index < fields.length; index += 1) {
    const field = fields[index];
    if (!PERMISSION_CODE.test(field)) continue;
    const next = fields[index + 1];
    const meaning =
      next !== undefined && !PERMISSION_CODE.test(next) ? next : "";
    if (seen.has(field)) {
      throw new Error(`Duplicate Knowledge Base §20 permission code: ${field}`);
    }
    seen.add(field);
    codes.push({ code: field, meaning });
    if (meaning) index += 1;
  }
  if (codes.length === 0) {
    throw new Error("Knowledge Base.txt §20 produced no permission codes");
  }
  return codes;
}

function parseBackendCatalogue() {
  const files = readdirSync(migrationDir)
    .filter((name) => name.endsWith(".sql"))
    .sort((left, right) => left.localeCompare(right, "en"));
  const codes = new Map();
  for (const name of files) {
    const sql = readFileSync(join(migrationDir, name), "utf8");
    const insertBlocks = sql.split(/INSERT INTO permissions/i).slice(1);
    for (const block of insertBlocks) {
      const valuesStart = block.search(/values/i);
      if (valuesStart < 0) continue;
      const values = block.slice(valuesStart);
      const tuplePattern = /\(\s*'([a-z][a-z0-9_.]+)'/g;
      let match;
      while ((match = tuplePattern.exec(values)) !== null) {
        const code = match[1];
        if (!PERMISSION_CODE.test(code)) continue;
        if (!codes.has(code)) {
          codes.set(code, { code, sources: [] });
        }
        const entry = codes.get(code);
        if (!entry.sources.includes(name)) entry.sources.push(name);
      }
    }
  }
  return codes;
}

function resolveAlias(code, canonical) {
  if (Object.hasOwn(STALE_ALIAS_OF, code)) {
    return STALE_ALIAS_OF[code];
  }
  if (code.startsWith("crm.")) {
    const stripped = code.slice(4);
    if (canonical.has(stripped)) return stripped;
  }
  const withRead = `${code}.read`;
  if (canonical.has(withRead)) return withRead;
  return null;
}

if (!existsSync(metaPath) || !existsSync(yamlPath)) {
  throw new Error(
    "Missing contracts/openapi/ikal-api.yaml or ikal-api.meta.json. Version the permission catalogue with OpenAPI by exporting the baseline first.",
  );
}

const meta = JSON.parse(readFileSync(metaPath, "utf8"));
const yamlDigest = createHash("sha256")
  .update(readFileSync(yamlPath))
  .digest("hex");
if (yamlDigest !== meta.sha256) {
  throw new Error(
    `OpenAPI SHA-256 ${yamlDigest} does not match ikal-api.meta.json ${meta.sha256}. Re-export OpenAPI before generating permissions.json.`,
  );
}

const kbCodes = parseKbSection20(readFileSync(kbPath, "utf8"));
const backendCodes = parseBackendCatalogue();
const canonical = new Set([
  ...kbCodes.map((row) => row.code),
  ...backendCodes.keys(),
]);
for (const alias of Object.keys(STALE_ALIAS_OF)) {
  canonical.delete(alias);
}
for (const code of [...canonical]) {
  if (resolveAlias(code, canonical) !== null) canonical.delete(code);
}

const kbByCode = new Map(kbCodes.map((row) => [row.code, row]));
const permissions = [];
const seen = new Set();

function addPermission(code) {
  if (seen.has(code)) return;
  if (
    resolveAlias(code, canonical) !== null ||
    Object.hasOwn(STALE_ALIAS_OF, code)
  ) {
    return;
  }
  seen.add(code);
  const backend = backendCodes.get(code);
  const kb = kbByCode.get(code);
  permissions.push({
    code,
    kb: kb !== undefined,
    seeded: backend !== undefined,
    ...(kb?.meaning ? { meaning: kb.meaning } : {}),
    sources: backend?.sources ?? (kb ? ["Knowledge Base.txt §20"] : []),
  });
}

for (const code of [...backendCodes.keys()].sort((left, right) =>
  left.localeCompare(right, "en"),
)) {
  addPermission(code);
}
for (const row of kbCodes) {
  addPermission(row.code);
}

permissions.sort((left, right) => left.code.localeCompare(right.code, "en"));

const missingKb = kbCodes
  .map((row) => row.code)
  .filter((code) => !seen.has(code));
if (missingKb.length > 0) {
  throw new Error(
    `Permission catalogue is missing Knowledge Base v3.1 codes:\n${missingKb.join("\n")}`,
  );
}

const leakedAliases = permissions
  .map((row) => row.code)
  .filter(
    (code) =>
      Object.hasOwn(STALE_ALIAS_OF, code) ||
      resolveAlias(code, canonical) !== null,
  );
if (leakedAliases.length > 0) {
  throw new Error(
    `Permission catalogue contains stale aliases:\n${leakedAliases.join("\n")}`,
  );
}

mkdirSync(outDir, { recursive: true });
const document = {
  version: "3.1",
  generatedFrom: "backend/src/main/resources/db/migration",
  kb: "Knowledge Base.txt §20",
  openapi: {
    artifact: meta.artifact,
    group: meta.group,
    sha256: meta.sha256,
    backendTree: meta.backendTree,
    backendCommit: meta.backendCommit,
  },
  count: permissions.length,
  permissions,
};
writeFileSync(outFile, `${JSON.stringify(document, null, 2)}\n`, "utf8");
console.log(
  `Wrote ${permissions.length} permission codes to ${outFile} (OpenAPI ${meta.sha256.slice(0, 12)}…; ${kbCodes.length} KB v3.1 codes)`,
);
