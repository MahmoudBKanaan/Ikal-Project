#!/usr/bin/env node
/**
 * Builds contracts/openapi/operation-index.json from Spring MVC controllers
 * (springdoc default operationId = Java method name) plus any checked-in OpenAPI
 * snapshots.
 */
import {
  readdirSync,
  readFileSync,
  writeFileSync,
  mkdirSync,
  existsSync,
} from "node:fs";
import { dirname, join, relative } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..", "..");
const javaRoot = join(root, "backend", "src", "main", "java");
const outDir = join(root, "contracts", "openapi");
const outFile = join(outDir, "operation-index.json");

function walk(dir, acc = []) {
  for (const entry of readdirSync(dir, { withFileTypes: true })) {
    const path = join(dir, entry.name);
    if (entry.isDirectory()) walk(path, acc);
    else if (entry.isFile() && entry.name.endsWith(".java")) acc.push(path);
  }
  return acc;
}

function classRequestMapping(source) {
  const match = source.match(/@RequestMapping\s*(?:\(([^)]*)\)|("([^"]+)")|)/);
  if (!match) return "";
  const args = match[1] ?? match[2] ?? "";
  const value =
    args.match(/(?:value|path)\s*=\s*\{?\s*"([^"]+)"/) ||
    args.match(/"([^"]+)"/);
  return value ? value[1] : "";
}

function joinPath(prefix, suffix) {
  const left = prefix.replace(/\/$/, "");
  if (!suffix || suffix === "" || suffix === "/") return left || "/";
  if (suffix.startsWith("http") || suffix.startsWith("${")) return suffix;
  if (suffix.startsWith("/")) return `${left}${suffix}`;
  return `${left}/${suffix}`;
}

const methodAnnotations = [
  ["GetMapping", "GET"],
  ["PostMapping", "POST"],
  ["PutMapping", "PUT"],
  ["PatchMapping", "PATCH"],
  ["DeleteMapping", "DELETE"],
  ["RequestMapping", null],
];

const operations = new Map();

function addOperation({ operationId, method, path, source }) {
  if (!operationId) return;
  const key = operationId;
  const existing = operations.get(key) ?? {
    operationId,
    methods: [],
    paths: [],
    sources: [],
  };
  if (method && !existing.methods.includes(method))
    existing.methods.push(method);
  if (path && !existing.paths.includes(path)) existing.paths.push(path);
  if (!existing.sources.includes(source)) existing.sources.push(source);
  existing.methods.sort();
  existing.paths.sort();
  existing.sources.sort();
  operations.set(key, existing);
}

for (const file of walk(javaRoot)) {
  if (!file.includes(`${join("api")}`) && !/Controller\.java$/.test(file))
    continue;
  const source = readFileSync(file, "utf8");
  if (!source.includes("@RestController") && !source.includes("@Controller"))
    continue;
  const prefix = classRequestMapping(source);
  const rel = relative(root, file).replaceAll("\\", "/");

  const regex =
    /@(GetMapping|PostMapping|PutMapping|PatchMapping|DeleteMapping|RequestMapping)\s*(?:\(([^)]*)\))?/g;
  let match;
  while ((match = regex.exec(source)) !== null) {
    const annotation = match[1];
    const args = match[2] ?? "";
    const following = source.slice(regex.lastIndex);
    const nextMapping = following.search(
      /\n\s*@(GetMapping|PostMapping|PutMapping|PatchMapping|DeleteMapping|RequestMapping)\b/u,
    );
    const declarationWindow =
      nextMapping >= 0 ? following.slice(0, nextMapping) : following;
    const methodMatch =
      /\b(?:public|protected|private)\s+[\w.<>,?\[\]\s]+\s+(\w+)\s*\(/u.exec(
        declarationWindow,
      );
    if (
      !methodMatch ||
      /\bclass\s+\w+/u.test(declarationWindow.slice(0, methodMatch.index))
    ) {
      continue;
    }
    const methodName = methodMatch[1];
    let http =
      methodAnnotations.find(([name]) => name === annotation)?.[1] ?? null;
    if (annotation === "RequestMapping") {
      const methodMatch = args.match(/method\s*=\s*RequestMethod\.([A-Z]+)/);
      http = methodMatch ? methodMatch[1] : "GET";
    }
    const pathMatch =
      args.match(/(?:value|path)\s*=\s*\{?\s*"([^"]*)"/) ||
      args.match(/^\s*"([^"]*)"/) ||
      args.match(/produces/);
    let suffix = "";
    if (pathMatch && pathMatch[1] !== undefined) suffix = pathMatch[1];
    else if (args.trim().startsWith('"')) {
      const quoted = args.match(/"([^"]*)"/);
      suffix = quoted ? quoted[1] : "";
    }
    const path = joinPath(prefix, suffix);
    addOperation({
      operationId: methodName,
      method: http,
      path,
      source: rel,
    });
  }
}

const snapshotCandidates = [
  join(root, "IkalFoodsSPA", "contracts", "openapi", "ikal-public-api-v1.json"),
  join(root, "IkalMgmtSPA", "contracts", "openapi", "staging-v1.json"),
];

for (const snapshot of snapshotCandidates) {
  if (!existsSync(snapshot)) continue;
  const document = JSON.parse(readFileSync(snapshot, "utf8"));
  const rel = relative(root, snapshot).replaceAll("\\", "/");
  for (const [path, methods] of Object.entries(document.paths ?? {})) {
    for (const [method, operation] of Object.entries(methods)) {
      if (!operation || typeof operation !== "object") continue;
      const operationId = operation.operationId;
      if (typeof operationId !== "string") continue;
      addOperation({
        operationId,
        method: method.toUpperCase(),
        path: path.startsWith("/api/")
          ? path
          : `/api/v1${path.startsWith("/") ? path : `/${path}`}`,
        source: rel,
      });
    }
  }
}

const index = {
  generatedFrom: [
    "backend/src/main/java/**/*Controller.java (springdoc default operationId = method name)",
    "checked-in OpenAPI snapshots when present",
  ],
  count: operations.size,
  operations: [...operations.values()].sort((a, b) =>
    a.operationId.localeCompare(b.operationId, "en"),
  ),
};

mkdirSync(outDir, { recursive: true });
writeFileSync(outFile, `${JSON.stringify(index, null, 2)}\n`, "utf8");
console.log(`Wrote ${index.count} operation IDs to ${outFile}`);
