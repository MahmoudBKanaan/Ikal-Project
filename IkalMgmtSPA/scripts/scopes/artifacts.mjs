import { createHash } from "node:crypto";
import { readFileSync } from "node:fs";
import { relative, resolve } from "node:path";

const SCOPE_TYPE = /^[A-Z][A-Z0-9]*(?:_[A-Z0-9]+)*$/u;
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/iu;

export function scopeCataloguePath(cwd = process.cwd()) {
  return resolve(cwd, "..", "contracts", "scopes.json");
}

export function generatedScopesDirectory(cwd = process.cwd()) {
  return resolve(cwd, "src/shared/scope/generated");
}

export function scopeConstName(type) {
  return type
    .split("_")
    .map((part) => `${part.slice(0, 1)}${part.slice(1).toLowerCase()}`)
    .join("");
}

export function buildScopeArtifacts(cwd = process.cwd()) {
  const cataloguePath = scopeCataloguePath(cwd);
  let raw;
  try {
    raw = readFileSync(cataloguePath);
  } catch {
    throw new Error(
      "Missing contracts/scopes.json. Generate the backend scope catalogue before typed frontend constants.",
    );
  }
  const document = JSON.parse(raw.toString("utf8"));
  if (document.version !== "3.1") {
    throw new Error(
      `scopes.json version must be 3.1 (found ${String(document.version)})`,
    );
  }
  if (!Array.isArray(document.scopeTypes) || document.scopeTypes.length !== 8) {
    throw new Error(
      "scopes.json must contain exactly eight canonical scope types",
    );
  }
  if (!Array.isArray(document.records) || document.records.length === 0) {
    throw new Error("scopes.json has no valid scope records");
  }
  const types = [];
  const names = new Map();
  for (const row of document.scopeTypes) {
    const type = row?.type;
    if (typeof type !== "string" || !SCOPE_TYPE.test(type)) {
      throw new Error(`Invalid scope type in catalogue: ${String(type)}`);
    }
    if (types.includes(type)) {
      throw new Error(`Duplicate scope type in catalogue: ${type}`);
    }
    const name = scopeConstName(type);
    if (names.has(name)) {
      throw new Error(
        `Scope constant name collision: ${name} (${names.get(name)} vs ${type})`,
      );
    }
    names.set(name, type);
    types.push(type);
  }
  for (const record of document.records) {
    if (!types.includes(record?.type) || !UUID.test(record?.resourceId ?? "")) {
      throw new Error(
        `Invalid scope record in catalogue: ${JSON.stringify(record)}`,
      );
    }
  }

  const catalogueRel = relative(cwd, cataloguePath).replaceAll("\\", "/");
  const sha256 = createHash("sha256").update(raw).digest("hex");
  const openapi = document.openapi ?? {};
  const banner = `/**
 * @generated from ${catalogueRel}
 * Do not edit. Run \`pnpm scopes:generate\`.
 */`;

  const scopeObject = types
    .map((type) => `  ${scopeConstName(type)}: "${type}",`)
    .join("\n");

  const provenance = {
    generator: "IkalMgmtSPA/scripts/scopes/generate.mjs",
    catalogue: catalogueRel,
    catalogueSha256: sha256,
    typeCount: types.length,
    recordCount: document.records.length,
    version: document.version,
    openapi: {
      artifact: openapi.artifact ?? null,
      group: openapi.group ?? null,
      sha256: openapi.sha256 ?? null,
      backendTree: openapi.backendTree ?? null,
      backendCommit: openapi.backendCommit ?? null,
    },
  };

  return {
    cataloguePath,
    files: {
      "catalogue.ts": `${banner}
export const generatedScopeTypes = ${JSON.stringify(types, null, 2)} as const;

export type GeneratedScopeType = (typeof generatedScopeTypes)[number];

export const GeneratedScope = {
${scopeObject}
} as const satisfies Record<string, GeneratedScopeType>;

export type GeneratedScopeName = keyof typeof GeneratedScope;
`,
      "index.ts": `${banner}
export {
  generatedScopeTypes,
  GeneratedScope,
  type GeneratedScopeType,
  type GeneratedScopeName,
} from "./catalogue";
`,
      "README.md": `# Generated scope catalogue

This directory is produced by \`pnpm scopes:generate\` from
\`${catalogueRel}\` (SHA-256 \`${sha256}\`).

Do not edit these files. UI and features import
\`@shared/scope/scope-catalogue\`, not this directory.

Unknown scope types and non-UUID resource IDs fail closed.
`,
      "provenance.json": `${JSON.stringify(provenance, null, 2)}\n`,
    },
  };
}
