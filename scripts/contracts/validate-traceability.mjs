#!/usr/bin/env node
import { existsSync, readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { isRealBackendPath, isSyntheticPath } from "./lib/ifm-dod-evidence.mjs";
import { parseYaml } from "./yaml.mjs";

const root = join(dirname(fileURLToPath(import.meta.url)), "..", "..");
const yamlPath = join(root, "contracts", "traceability.yaml");
const permissionsPath = join(root, "contracts", "permissions.json");
const scopesPath = join(root, "contracts", "scopes.json");
const operationsPath = join(
  root,
  "contracts",
  "openapi",
  "operation-index.json",
);
const routeRegistrySource = readFileSync(
  join(root, "IkalMgmtSPA", "src", "routes", "route-registry.ts"),
  "utf8",
);

const REQUIRED_IDS = Array.from(
  { length: 48 },
  (_, i) => `IFM-${String(i + 1).padStart(2, "0")}`,
);

function fail(errors) {
  for (const error of errors) console.error(`traceability: ${error}`);
  process.exit(1);
}

function normalizePath(path) {
  return path
    .replace(/\{[^}]+\}/g, "{}")
    .replace(/:([A-Za-z0-9_]+)/g, "{}")
    .replace(/\/+$/, "");
}

const document = parseYaml(readFileSync(yamlPath, "utf8"));
const permissionsDoc = JSON.parse(readFileSync(permissionsPath, "utf8"));
const scopesDoc = JSON.parse(readFileSync(scopesPath, "utf8"));
const operationsDoc = JSON.parse(readFileSync(operationsPath, "utf8"));

const permissionCodes = new Set(
  permissionsDoc.permissions.map((row) => row.code),
);
const scopeTypes = new Set(scopesDoc.scopeTypes.map((row) => row.type));
const operationById = new Map();
const operationByMethodPath = new Set();
for (const operation of operationsDoc.operations) {
  operationById.set(operation.operationId, operation);
  for (const method of operation.methods) {
    for (const path of operation.paths) {
      operationByMethodPath.add(
        `${method.toUpperCase()} ${normalizePath(path)}`,
      );
    }
  }
}

const screens = document.screens;
const errors = [];
const openapiMetaPath = join(
  root,
  "contracts",
  "openapi",
  "ikal-api.meta.json",
);
if (!existsSync(openapiMetaPath)) {
  errors.push(
    "contracts/openapi/ikal-api.meta.json is required to version the permission catalogue",
  );
} else {
  const openapiMeta = JSON.parse(readFileSync(openapiMetaPath, "utf8"));
  if (permissionsDoc.version !== "3.1") {
    errors.push(
      `permissions.json version must be 3.1 (found ${permissionsDoc.version})`,
    );
  }
  if (permissionsDoc.openapi?.sha256 !== openapiMeta.sha256) {
    errors.push(
      "permissions.json is not versioned with the current OpenAPI baseline; re-run extract-permission-catalogue.mjs",
    );
  }
  if (permissionsDoc.openapi?.backendTree !== openapiMeta.backendTree) {
    errors.push(
      "permissions.json backendTree does not match contracts/openapi/ikal-api.meta.json",
    );
  }
  if (scopesDoc.version !== "3.1") {
    errors.push(`scopes.json version must be 3.1 (found ${scopesDoc.version})`);
  }
  if (scopesDoc.openapi?.sha256 !== openapiMeta.sha256) {
    errors.push(
      "scopes.json is not versioned with the current OpenAPI baseline; re-run extract-scope-catalogue.mjs",
    );
  }
  if (scopesDoc.openapi?.backendTree !== openapiMeta.backendTree) {
    errors.push(
      "scopes.json backendTree does not match contracts/openapi/ikal-api.meta.json",
    );
  }
  if (!Array.isArray(scopesDoc.records) || scopesDoc.records.length === 0) {
    errors.push("scopes.json must include valid seeded scope records");
  }
  if (scopeTypes.size !== 8) {
    errors.push(
      `scopes.json must contain eight canonical scope types (found ${scopeTypes.size})`,
    );
  }
}
if (!Array.isArray(screens)) errors.push("screens must be a list");
for (const code of permissionCodes) {
  if (code.startsWith("crm.customer.")) {
    errors.push(
      `stale alias '${code}' must not appear in the permission catalogue`,
    );
  }
}

const seen = new Set();
for (const screen of screens ?? []) {
  const id = screen.id;
  if (!id) {
    errors.push("screen missing id");
    continue;
  }
  seen.add(id);
  if (screen.status === "active") {
    if (!routeRegistrySource.includes(`"${screen.route}"`)) {
      errors.push(
        `${id}: route '${screen.route}' is absent from the route registry`,
      );
    }
    if (typeof screen.purpose !== "string" || screen.purpose.length < 20) {
      errors.push(`${id}: purpose is missing`);
    }
    if (typeof screen.implementation !== "string") {
      errors.push(`${id}: implementation path is missing`);
    } else {
      if (!existsSync(join(root, screen.implementation))) {
        errors.push(
          `${id}: implementation path missing ${screen.implementation}`,
        );
      }
      if (!existsSync(join(root, screen.implementation, "TRACEABILITY.md"))) {
        errors.push(
          `${id}: implementation-adjacent TRACEABILITY.md is missing`,
        );
      } else if (
        !readFileSync(
          join(root, screen.implementation, "TRACEABILITY.md"),
          "utf8",
        ).includes(`## ${id} —`)
      ) {
        errors.push(
          `${id}: implementation-adjacent traceability section is missing`,
        );
      }
    }
    if (!Array.isArray(screen.queryKeys) || screen.queryKeys.length === 0) {
      errors.push(`${id}: query key contract is missing`);
    }
    if (typeof screen.sensitiveCachePolicy !== "string") {
      errors.push(`${id}: sensitive cache policy is missing`);
    }
    for (const permission of screen.permissions ?? []) {
      if (!permissionCodes.has(permission)) {
        errors.push(
          `${id}: permission '${permission}' is not in the permission catalogue`,
        );
      }
    }
    for (const scope of screen.scopeTypes ?? []) {
      if (!scopeTypes.has(scope)) {
        errors.push(
          `${id}: scope type '${scope}' is not in contracts/scopes.json`,
        );
      }
    }
    const operations = screen.operations ?? [];
    if (operations.length === 0) {
      errors.push(
        `${id}: active screen has no operations to validate against OpenAPI`,
      );
    }
    for (const operation of operations) {
      const key = `${String(operation.method).toUpperCase()} ${normalizePath(operation.path)}`;
      if (!operationByMethodPath.has(key)) {
        errors.push(
          `${id}: OpenAPI is missing ${operation.method} ${operation.path} (operationId ${operation.id})`,
        );
      }
      if (!operationById.has(operation.id)) {
        errors.push(
          `${id}: operationId '${operation.id}' is not in the OpenAPI operation index`,
        );
      }
    }
  }
  if (screen.clientDodSatisfied === true) {
    errors.push(
      `${id}: clientDodSatisfied cannot be true in traceability; only an executed real-backend report may stamp Client DoD`,
    );
  }
  for (const file of screen.syntheticFiles ?? []) {
    if (!isSyntheticPath(file)) {
      errors.push(
        `${id}: synthetic file must live under IkalMgmtSPA/e2e/ (found ${file})`,
      );
    }
    if (!existsSync(join(root, file))) {
      errors.push(`${id}: synthetic file missing ${file}`);
    }
  }
  for (const testId of screen.syntheticTestIds ?? []) {
    if (!/^IFM-SYN-\d{2}$/u.test(String(testId))) {
      errors.push(`${id}: synthetic test id '${testId}' must be IFM-SYN-NN`);
    }
  }
  for (const file of screen.e2eFiles ?? []) {
    if (!isRealBackendPath(file)) {
      errors.push(
        `${id}: IFM-E2E/DoD file must live under IkalMgmtSPA/e2e-real/ (found ${file}). Synthetic e2e/ paths cannot satisfy Client DoD.`,
      );
    }
    if (!existsSync(join(root, file))) {
      errors.push(`${id}: real-backend e2e file missing ${file}`);
    }
  }
  for (const testId of screen.e2eTestIds ?? []) {
    if (!/^IFM-E2E-\d{2}$/u.test(String(testId))) {
      errors.push(`${id}: real-backend test id '${testId}' must be IFM-E2E-NN`);
    }
  }
  if (
    (screen.e2eTestIds ?? []).length > 0 &&
    (screen.e2eFiles ?? []).length === 0
  ) {
    errors.push(`${id}: IFM-E2E id listed without a real-backend e2e file`);
  }
}

for (const id of REQUIRED_IDS) {
  if (!seen.has(id)) errors.push(`missing required screen ${id}`);
}
for (const id of seen) {
  if (!REQUIRED_IDS.includes(id)) errors.push(`unexpected screen id ${id}`);
}

if (errors.length > 0) fail(errors);

console.log(
  `Validated ${screens.length} IFM screens against OpenAPI (${operationsDoc.count} operations) and permission catalogue (${permissionCodes.size} codes).`,
);
