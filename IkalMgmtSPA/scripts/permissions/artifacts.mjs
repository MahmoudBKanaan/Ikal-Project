import { createHash } from "node:crypto";
import { readFileSync } from "node:fs";
import { relative, resolve } from "node:path";

const PERMISSION_CODE = /^[a-z][a-z0-9_]+(?:\.[a-z][a-z0-9_]+)+$/u;

export function permissionCataloguePath(cwd = process.cwd()) {
  return resolve(cwd, "..", "contracts", "permissions.json");
}

export function generatedPermissionsDirectory(cwd = process.cwd()) {
  return resolve(cwd, "src/shared/permissions/generated");
}

export function permissionConstName(code) {
  return code
    .split(/[._]/u)
    .map((part) => `${part.slice(0, 1).toUpperCase()}${part.slice(1)}`)
    .join("");
}

export function buildPermissionArtifacts(cwd = process.cwd()) {
  const cataloguePath = permissionCataloguePath(cwd);
  let raw;
  try {
    raw = readFileSync(cataloguePath);
  } catch {
    throw new Error(
      "Missing contracts/permissions.json. Generate the backend permission catalogue before typed frontend constants.",
    );
  }
  const document = JSON.parse(raw.toString("utf8"));
  if (document.version !== "3.1") {
    throw new Error(
      `permissions.json version must be 3.1 (found ${String(document.version)})`,
    );
  }
  if (
    !Array.isArray(document.permissions) ||
    document.permissions.length === 0
  ) {
    throw new Error("permissions.json has no permission codes");
  }
  const codes = [];
  const names = new Map();
  for (const row of document.permissions) {
    const code = row?.code;
    if (typeof code !== "string" || !PERMISSION_CODE.test(code)) {
      throw new Error(`Invalid permission code in catalogue: ${String(code)}`);
    }
    if (codes.includes(code)) {
      throw new Error(`Duplicate permission code in catalogue: ${code}`);
    }
    const name = permissionConstName(code);
    if (names.has(name)) {
      throw new Error(
        `Permission constant name collision: ${name} (${names.get(name)} vs ${code})`,
      );
    }
    names.set(name, code);
    codes.push(code);
  }
  codes.sort((left, right) => left.localeCompare(right, "en"));

  const catalogueRel = relative(cwd, cataloguePath).replaceAll("\\", "/");
  const sha256 = createHash("sha256").update(raw).digest("hex");
  const openapi = document.openapi ?? {};
  const banner = `/**
 * @generated from ${catalogueRel}
 * Do not edit. Run \`pnpm permissions:generate\`.
 */`;

  const permissionObject = codes
    .map((code) => `  ${permissionConstName(code)}: "${code}",`)
    .join("\n");

  const provenance = {
    generator: "IkalMgmtSPA/scripts/permissions/generate.mjs",
    catalogue: catalogueRel,
    catalogueSha256: sha256,
    count: codes.length,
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
export const generatedPermissionCodes = ${JSON.stringify(codes, null, 2)} as const;

export type GeneratedPermissionCode =
  (typeof generatedPermissionCodes)[number];

export const GeneratedPermission = {
${permissionObject}
} as const satisfies Record<string, GeneratedPermissionCode>;

export type GeneratedPermissionName = keyof typeof GeneratedPermission;
`,
      "index.ts": `${banner}
export {
  generatedPermissionCodes,
  GeneratedPermission,
  type GeneratedPermissionCode,
  type GeneratedPermissionName,
} from "./catalogue";
`,
      "README.md": `# Generated permission catalogue

This directory is produced by \`pnpm permissions:generate\` from
\`${catalogueRel}\` (SHA-256 \`${sha256}\`).

Do not edit these files. UI and features import
\`@shared/permissions/permission-catalogue\`, not this directory.

Unknown permission codes fail closed: they are not members of
\`GeneratedPermissionCode\` and are dropped from session projections.
`,
      "provenance.json": `${JSON.stringify(provenance, null, 2)}\n`,
    },
  };
}
