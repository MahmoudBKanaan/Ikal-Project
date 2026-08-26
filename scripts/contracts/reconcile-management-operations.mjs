#!/usr/bin/env node
import { execSync } from "node:child_process";
import { mkdirSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { extractBackendEndpoints } from "./lib/backend-endpoints.mjs";
import {
  V31_ADDENDA_MANAGEMENT,
  loadKbManagementOperations,
} from "./lib/kb-api-inventory.mjs";

const root = join(dirname(fileURLToPath(import.meta.url)), "..", "..");
const EXPECTED_KB_COUNT = 429;

function git(command) {
  try {
    return execSync(command, { cwd: root, stdio: ["ignore", "pipe", "ignore"] })
      .toString()
      .trim();
  } catch {
    return "";
  }
}

export function normalizePath(path) {
  return path
    .replace(/\{[^}]+\}/g, "{}")
    .replace(/\/+$/u, "")
    .replace(/\/\{\}$/u, "/{}");
}

function key(method, path) {
  return `${method.toUpperCase()} ${normalizePath(path)}`;
}

const ALIASES = [
  {
    from: "/api/v1/menu/prices/{priceId}",
    to: "/api/v1/menu/items/prices/{priceId}",
    reason: "KB /menu/prices vs backend /menu/items/prices",
  },
  {
    from: "/api/v1/menu/prices/{priceId}/deactivate",
    to: "/api/v1/menu/items/prices/{priceId}/deactivate",
    reason: "KB /menu/prices vs backend /menu/items/prices",
  },
  {
    from: "/api/v1/auth/internal/login",
    to: "/api/v1/auth/login",
    reason: "KB internal login vs local password login (ADR-048)",
  },
  {
    from: "/api/v1/me",
    to: "/api/v1/auth/session",
    reason: "KB /me vs backend /auth/session",
  },
  {
    from: "/api/v1/organization/cost-centres",
    to: "/api/v1/organization/cost-centers",
    reason: "British vs American spelling",
  },
  {
    from: "/api/v1/organization/cost-centres/{id}",
    to: "/api/v1/organization/cost-centers/{id}",
    reason: "British vs American spelling",
  },
  {
    from: "/api/v1/complaints/{id}/messages",
    to: "/api/v1/complaints/{id}/reply",
    reason: "KB staff messages vs backend /reply",
  },
  {
    from: "/api/v1/organization/departments",
    to: "/api/v1/departments",
    reason: "KB /organization/departments vs backend /departments",
  },
  {
    from: "/api/v1/organization/departments/{id}",
    to: "/api/v1/departments/{departmentId}",
    reason: "KB /organization/departments vs backend /departments",
  },
  {
    from: "/api/v1/organization/departments/{id}/activate",
    to: "/api/v1/departments/{departmentId}/activate",
    reason: "KB nested organization path vs backend /departments",
  },
  {
    from: "/api/v1/organization/departments/{id}/deactivate",
    to: "/api/v1/departments/{departmentId}/deactivate",
    reason: "KB nested organization path vs backend /departments",
  },
  {
    from: "/api/v1/organization/cost-centres",
    to: "/api/v1/cost-centers",
    reason: "KB /organization/cost-centres vs backend /cost-centers",
  },
  {
    from: "/api/v1/organization/cost-centres/{id}",
    to: "/api/v1/cost-centers/{costCenterId}",
    reason: "KB /organization/cost-centres vs backend /cost-centers",
  },
  {
    from: "/api/v1/menu/specification-options/{id}",
    to: "/api/v1/menu/specification-group-options/{id}",
    reason: "KB specification-options vs backend specification-group-options",
  },
  {
    from: "/api/v1/kitchens/{id}/brand-assignments",
    to: "/api/v1/kitchens/brand-assignments",
    reason: "KB nested kitchen brand-assignments vs backend collection path",
  },
  {
    from: "/api/v1/kitchens/{id}/brand-assignments/{brandId}",
    to: "/api/v1/kitchens/brand-assignments/{id}",
    reason: "KB nested unassign vs backend assignment id",
  },
  {
    from: "/api/v1/auth/customers/login",
    to: "/api/v1/auth/customer/login",
    reason: "KB /auth/customers/login vs backend /auth/customer/login",
  },
  {
    from: "/api/v1/auth/oauth/google/exchange",
    to: "/api/v1/auth/oauth/google",
    reason: "KB /exchange suffix vs backend oauth callback path",
  },
  {
    from: "/api/v1/auth/oauth/apple/exchange",
    to: "/api/v1/auth/oauth/apple",
    reason: "KB /exchange suffix vs backend oauth callback path",
  },
  {
    from: "/api/v1/auth/otp/request",
    to: "/api/v1/auth/otp/whatsapp/request",
    reason: "KB generic OTP request vs backend WhatsApp OTP request",
  },
  {
    from: "/api/v1/auth/otp/verify",
    to: "/api/v1/auth/otp/whatsapp/verify",
    reason: "KB generic OTP verify vs backend WhatsApp OTP verify",
  },
];

const METHOD_ALIASES = [
  {
    kbMethod: "POST",
    kbPath: "/api/v1/customers/exports",
    backendMethod: "GET",
    backendPath: "/api/v1/customers/export",
    reason: "KB POST /customers/exports vs backend GET /customers/export",
  },
  {
    kbMethod: "GET",
    kbPath: "/api/v1/me/permissions",
    backendMethod: "GET",
    backendPath: "/api/v1/auth/session",
    reason: "Permissions are a field on /auth/session, not a separate resource",
  },
  {
    kbMethod: "POST",
    kbPath: "/api/v1/auth/sessions/revoke-all",
    backendMethod: "POST",
    backendPath: "/api/v1/auth/session/revoke-all",
    reason: "KB /auth/sessions/revoke-all vs backend /auth/session/revoke-all",
  },
  {
    kbMethod: "POST",
    kbPath: "/api/v1/files/{id}/download-url",
    backendMethod: "GET",
    backendPath: "/api/v1/files/{id}/download-url",
    reason: "KB POST download-url vs backend GET download-url",
  },
  {
    kbMethod: "POST",
    kbPath: "/api/v1/hr/employee-documents/{id}/revoke",
    backendMethod: "DELETE",
    backendPath: "/api/v1/hr/employees/{employeeId}/documents/{documentId}",
    reason: "KB document revoke vs backend document DELETE",
  },
  {
    kbMethod: "POST",
    kbPath: "/api/v1/auth/refresh",
    backendMethod: "POST",
    backendPath: "/api/v1/auth/refresh",
    reason: "identity",
  },
];

function indexBackend(endpoints) {
  const byKey = new Map();
  for (const endpoint of endpoints) {
    const k = key(endpoint.method, endpoint.path);
    const list = byKey.get(k) ?? [];
    list.push(endpoint);
    byKey.set(k, list);
  }
  return byKey;
}

function chooseImplementation(matches) {
  if (matches.some((item) => item.implementation === "domain")) return "domain";
  if (matches.some((item) => item.implementation === "generic")) return "generic";
  return "domain";
}

function lookup(index, method, path) {
  return index.get(key(method, path)) ?? [];
}

function classify(kbOp, index) {
  const exact = lookup(index, kbOp.method, kbOp.path);
  if (exact.length > 0) {
    const implementation = chooseImplementation(exact);
    return {
      classification:
        implementation === "generic" ? "implemented-generic" : "implemented-domain",
      match: "exact",
      backend: summarize(exact),
    };
  }

  const methodAlias = METHOD_ALIASES.find(
    (alias) =>
      alias.kbMethod === kbOp.method &&
      normalizePath(alias.kbPath) === normalizePath(kbOp.path),
  );
  if (methodAlias) {
    const matches = lookup(index, methodAlias.backendMethod, methodAlias.backendPath);
    if (matches.length > 0) {
      return {
        classification: "alias/mismatch",
        match: "method-or-path-alias",
        reason: methodAlias.reason,
        backend: summarize(matches),
      };
    }
  }

  for (const pathAlias of ALIASES) {
    if (normalizePath(pathAlias.from) !== normalizePath(kbOp.path)) continue;
    const matches = lookup(index, kbOp.method, pathAlias.to);
    if (matches.length > 0) {
      return {
        classification: "alias/mismatch",
        match: "path-alias",
        reason: pathAlias.reason,
        backend: summarize(matches),
      };
    }
  }

  const actionMatches = lookupActionTemplate(kbOp.method, kbOp.path);
  if (actionMatches.length > 0) {
    return {
      classification: "alias/mismatch",
      match: "action-template",
      reason: "KB concrete action path vs backend /{action} template",
      backend: summarize(actionMatches),
    };
  }

  return {
    classification: "missing",
    match: "none",
    backend: [],
  };
}

const ACTION_SEGMENTS = new Set([
  "accept",
  "activate",
  "approve",
  "assign",
  "calculate",
  "cancel",
  "close",
  "complete",
  "deactivate",
  "delivered",
  "execute",
  "failed",
  "location",
  "out-for-delivery",
  "picked-up",
  "post",
  "publish",
  "reject",
  "reopen",
  "submit",
]);

function lookupActionTemplate(method, path) {
  const segments = path.split("/");
  const last = segments.pop();
  if (!ACTION_SEGMENTS.has(last)) return [];
  const template = [...segments, "{action}"].join("/");
  return backend.filter(
    (endpoint) =>
      endpoint.method === method &&
      (endpoint.path === template || normalizePath(endpoint.path) === normalizePath(path)),
  );
}

function summarize(matches) {
  return matches.map((item) => ({
    method: item.method,
    path: item.path,
    operationId: item.operationId,
    source: item.source,
    implementation: item.implementation,
  }));
}

function extraBackend(endpoints, kbOps) {
  const kbKeys = new Set(kbOps.map((op) => key(op.method, op.path)));
  const aliasTargets = new Set(
    ALIASES.map((alias) => key("GET", alias.to)).concat(
      ALIASES.flatMap((alias) =>
        ["GET", "POST", "PUT", "PATCH", "DELETE"].map((method) =>
          key(method, alias.to),
        ),
      ),
    ),
  );
  for (const alias of METHOD_ALIASES) {
    aliasTargets.add(key(alias.backendMethod, alias.backendPath));
  }
  const extras = [];
  const seen = new Set();
  for (const endpoint of endpoints) {
    const k = key(endpoint.method, endpoint.path);
    if (kbKeys.has(k) || aliasTargets.has(k) || seen.has(k)) continue;
    if (endpoint.path.startsWith("/api/v1/public/")) continue;
    if (endpoint.path.startsWith("/api/v1/customer/")) continue;
    if (endpoint.path.startsWith("/api/v1/applicant/")) continue;
    seen.add(k);
    extras.push({
      method: endpoint.method,
      path: endpoint.path,
      operationId: endpoint.operationId,
      source: endpoint.source,
      implementation: endpoint.implementation,
    });
  }
  return extras.sort((a, b) =>
    `${a.method} ${a.path}`.localeCompare(`${b.method} ${b.path}`, "en"),
  );
}

const kbPath = join(root, "Knowledge Base.txt");
const kbOperations = loadKbManagementOperations(kbPath);
const addenda = V31_ADDENDA_MANAGEMENT;
const backend = extractBackendEndpoints(root);
const index = indexBackend(backend);

const kbRows = kbOperations.map((op) => {
  const result = classify(op, index);
  return {
    familyId: op.familyId,
    familyName: op.familyName,
    method: op.method,
    path: op.path,
    purpose: op.purpose,
    access: op.access,
    permission: op.permission,
    ...result,
  };
});

const addendaRows = addenda.map((op) => {
  const result = classify(op, index);
  return {
    familyId: op.familyId,
    familyName: op.familyName,
    method: op.method,
    path: op.path,
    purpose: op.purpose,
    access: op.access,
    permission: op.permission,
    addendum: true,
    ...result,
  };
});

function tally(rows) {
  const counts = {
    "implemented-domain": 0,
    "implemented-generic": 0,
    "alias/mismatch": 0,
    missing: 0,
  };
  for (const row of rows) counts[row.classification] += 1;
  return counts;
}

const commit = git("git rev-parse HEAD");
const short = git("git rev-parse --short HEAD");
const committedAt = git("git show -s --format=%cI HEAD");

const report = {
  generatedAt: committedAt || new Date().toISOString(),
  commit,
  commitShort: short,
  kb: {
    path: "Knowledge Base.txt",
    version: "3.1",
    sha256: "4c892b3deb8825e7c0b0407014ed9ce57d0c50a0b34744b7ba8ff8b8a5fe965c",
    section: "61",
    expectedManagementFamilyCount: EXPECTED_KB_COUNT,
    parsedManagementFamilyCount: kbOperations.length,
    inclusion:
      "§61 operations except public, customer-self, applicant-self, employee-self, §61.41 dev simulation, and GET /api/v1/openapi",
  },
  backend: {
    source: "backend/src/main/java controllers at this commit",
    endpointCount: backend.length,
    uniqueMethodPathCount: index.size,
  },
  counts: tally(kbRows),
  addendaCounts: tally(addendaRows),
  operations: kbRows,
  addenda: addendaRows,
  extraBackendManagementEndpoints: extraBackend(backend, [...kbOperations, ...addenda]),
};

const outDir = join(root, "contracts", "reports");
mkdirSync(outDir, { recursive: true });
const outFile = join(outDir, "management-operations.json");
writeFileSync(outFile, `${JSON.stringify(report, null, 2)}\n`, "utf8");

const counts = report.counts;
console.log(
  `KB management families parsed=${kbOperations.length} expected=${EXPECTED_KB_COUNT} commit=${short || "unknown"}`,
);
console.log(
  `implemented-domain=${counts["implemented-domain"]} implemented-generic=${counts["implemented-generic"]} alias/mismatch=${counts["alias/mismatch"]} missing=${counts.missing}`,
);
console.log(`Wrote ${outFile}`);
if (kbOperations.length !== EXPECTED_KB_COUNT) {
  console.error(
    `traceability: parsed management family count ${kbOperations.length} !== ${EXPECTED_KB_COUNT}`,
  );
  process.exit(1);
}
