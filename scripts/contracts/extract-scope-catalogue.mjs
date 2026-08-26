#!/usr/bin/env node
/**
 * Builds contracts/scopes.json from Knowledge Base v3.1 §19, the backend
 * ScopeType enum, Flyway access_scopes seeds, and the OpenAPI ResolvedScope
 * record. The catalogue is versioned with contracts/openapi/ikal-api.meta.json.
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

const CANONICAL_TYPES = [
  "IKAL_COMPANY",
  "LEGAL_ENTITY",
  "BRAND",
  "OUTLET",
  "KITCHEN",
  "DEPARTMENT",
  "SALES_CHANNEL",
  "SELF",
];

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/iu;

const root = join(dirname(fileURLToPath(import.meta.url)), "..", "..");
const kbPath = join(root, "Knowledge Base.txt");
const enumPath = join(
  root,
  "backend",
  "src",
  "main",
  "java",
  "com",
  "ikal",
  "ops",
  "security",
  "ScopeType.java",
);
const migrationDir = join(
  root,
  "backend",
  "src",
  "main",
  "resources",
  "db",
  "migration",
);
const metaPath = join(root, "contracts", "openapi", "ikal-api.meta.json");
const yamlPath = join(root, "contracts", "openapi", "ikal-api.yaml");
const outFile = join(root, "contracts", "scopes.json");

function parseKbSection19(text) {
  const header = text.indexOf(
    "19. Authorization: RBAC + Permission + Exact Scope",
  );
  if (header < 0) {
    throw new Error("Knowledge Base.txt is missing §19 Authorization");
  }
  const after = text.slice(header);
  const start = after.search(/IKAL_COMPANY/u);
  if (start < 0) {
    throw new Error("Knowledge Base.txt §19 does not start at IKAL_COMPANY");
  }
  const body = after.slice(start);
  const end = body.search(/No implicit inheritance/u);
  const table = end >= 0 ? body.slice(0, end) : body;
  const fields = table
    .split(/\r/)
    .map((field) => field.trim())
    .filter(Boolean);
  const meanings = new Map();
  for (let index = 0; index < fields.length; index += 1) {
    const field = fields[index];
    if (!CANONICAL_TYPES.includes(field)) continue;
    const next = fields[index + 1];
    const meaning =
      next !== undefined && !CANONICAL_TYPES.includes(next) ? next : "";
    if (meanings.has(field)) {
      throw new Error(`Duplicate Knowledge Base §19 scope type: ${field}`);
    }
    meanings.set(field, meaning);
    if (meaning) index += 1;
  }
  for (const type of CANONICAL_TYPES) {
    if (!meanings.has(type)) {
      throw new Error(`Knowledge Base.txt §19 is missing scope type ${type}`);
    }
  }
  return meanings;
}

function parseBackendEnum(source) {
  const block = /public enum ScopeType \{([^}]+)\}/u.exec(source);
  if (block?.[1] === undefined) {
    throw new Error("Unable to parse backend ScopeType enum");
  }
  const types = block[1]
    .split(",")
    .map((item) => item.replace(/\/\/.*$/u, "").trim())
    .filter(Boolean);
  return types;
}

function parseOpenApiResolvedScope(yaml) {
  const start = yaml.indexOf("    ResolvedScope:");
  if (start < 0) {
    throw new Error(
      "ikal-api.yaml is missing components.schemas.ResolvedScope",
    );
  }
  const slice = yaml.slice(start, start + 800);
  const types = [...slice.matchAll(/^\s+- ([A-Z_]+)$/gm)].map(
    (match) => match[1],
  );
  if (!slice.includes("format: uuid")) {
    throw new Error("ResolvedScope.resourceId must be format uuid");
  }
  return types;
}

function parseAccessScopeRecords() {
  const files = readdirSync(migrationDir)
    .filter((name) => name.endsWith(".sql"))
    .sort((left, right) => left.localeCompare(right, "en"));
  const records = [];
  const seen = new Set();
  for (const name of files) {
    const sql = readFileSync(join(migrationDir, name), "utf8");
    const blocks = sql.split(/INSERT INTO access_scopes/i).slice(1);
    for (const block of blocks) {
      const valuesStart = block.search(/values/i);
      if (valuesStart < 0) continue;
      const values = block.slice(valuesStart);
      const tuplePattern =
        /\(\s*'([0-9a-f-]{36})'\s*,\s*'([0-9a-f-]{36})'\s*,\s*'([A-Z_]+)'\s*,\s*'([0-9a-f-]{36})'\s*,\s*'((?:\\'|[^'])*)'\s*,\s*(?:'((?:\\'|[^'])*)'|NULL)/giu;
      let match;
      while ((match = tuplePattern.exec(values)) !== null) {
        const [, id, companyId, type, resourceId, nameEn, nameAr] = match;
        if (!CANONICAL_TYPES.includes(type)) {
          throw new Error(
            `Flyway access_scopes seed uses unknown scope type ${type} in ${name}`,
          );
        }
        if (!UUID.test(id) || !UUID.test(companyId) || !UUID.test(resourceId)) {
          throw new Error(
            `Flyway access_scopes seed has a non-UUID in ${name}`,
          );
        }
        const key = `${type}:${resourceId}`;
        if (seen.has(key)) continue;
        seen.add(key);
        records.push({
          id,
          type,
          resourceId,
          companyId,
          nameEn: nameEn.replaceAll("\\'", "'"),
          ...(nameAr ? { nameAr: nameAr.replaceAll("\\'", "'") } : {}),
          sources: [name],
        });
      }
    }
  }
  records.sort((left, right) => {
    const typeOrder = left.type.localeCompare(right.type, "en");
    return typeOrder !== 0
      ? typeOrder
      : left.resourceId.localeCompare(right.resourceId, "en");
  });
  return records;
}

function sameTypes(actual, label) {
  const extra = actual.filter((type) => !CANONICAL_TYPES.includes(type));
  const missing = CANONICAL_TYPES.filter((type) => !actual.includes(type));
  if (extra.length > 0 || missing.length > 0) {
    throw new Error(
      `${label} scope types must be exactly the eight canonical types. missing=${missing.join(",") || "none"} extra=${extra.join(",") || "none"}`,
    );
  }
}

if (!existsSync(metaPath) || !existsSync(yamlPath)) {
  throw new Error(
    "Missing contracts/openapi/ikal-api.yaml or ikal-api.meta.json. Version the scope catalogue with OpenAPI by exporting the baseline first.",
  );
}

const meta = JSON.parse(readFileSync(metaPath, "utf8"));
const yaml = readFileSync(yamlPath);
const yamlDigest = createHash("sha256").update(yaml).digest("hex");
if (yamlDigest !== meta.sha256) {
  throw new Error(
    `OpenAPI SHA-256 ${yamlDigest} does not match ikal-api.meta.json ${meta.sha256}. Re-export OpenAPI before generating scopes.json.`,
  );
}

const kbMeanings = parseKbSection19(readFileSync(kbPath, "utf8"));
sameTypes([...kbMeanings.keys()], "Knowledge Base §19");
sameTypes(parseBackendEnum(readFileSync(enumPath, "utf8")), "ScopeType.java");
sameTypes(
  parseOpenApiResolvedScope(yaml.toString("utf8")),
  "OpenAPI ResolvedScope",
);

const records = parseAccessScopeRecords();
if (records.length === 0) {
  throw new Error(
    "No valid access_scopes records found in Flyway migrations. The catalogue must include seeded scope records.",
  );
}

const scopeTypes = CANONICAL_TYPES.map((type) => ({
  type,
  kb: true,
  backend: true,
  meaning: kbMeanings.get(type),
}));

mkdirSync(dirname(outFile), { recursive: true });
const document = {
  version: "3.1",
  generatedFrom: "backend/src/main/java/com/ikal/ops/security/ScopeType.java",
  kb: "Knowledge Base.txt §19",
  openapi: {
    artifact: meta.artifact,
    group: meta.group,
    sha256: meta.sha256,
    backendTree: meta.backendTree,
    backendCommit: meta.backendCommit,
  },
  record: {
    required: ["type", "resourceId"],
    resourceIdFormat: "uuid",
    schema: "ResolvedScope",
  },
  count: {
    types: scopeTypes.length,
    records: records.length,
  },
  scopeTypes,
  records,
};
writeFileSync(outFile, `${JSON.stringify(document, null, 2)}\n`, "utf8");
console.log(
  `Wrote ${scopeTypes.length} scope types and ${records.length} records to ${outFile} (OpenAPI ${meta.sha256.slice(0, 12)}…)`,
);
