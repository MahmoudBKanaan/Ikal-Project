import { readdirSync, readFileSync } from "node:fs";
import { join, relative } from "node:path";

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
    args.match(/(?:value|path)\s*=\s*\{?\s*"([^"]+)"/) || args.match(/"([^"]+)"/);
  return value ? value[1] : "";
}

function joinPath(prefix, suffix) {
  const left = prefix.replace(/\/$/, "");
  if (!suffix || suffix === "" || suffix === "/") return left || "/";
  if (suffix.startsWith("/")) return `${left}${suffix}`;
  return `${left}/${suffix}`;
}

const METHOD_ANNOTATIONS = [
  ["GetMapping", "GET"],
  ["PostMapping", "POST"],
  ["PutMapping", "PUT"],
  ["PatchMapping", "PATCH"],
  ["DeleteMapping", "DELETE"],
];

function implementationKind(rel, path) {
  if (rel.endsWith("IfmCompletenessController.java")) return "generic";
  if (rel.endsWith("IfmSupportController.java")) {
    if (
      path.startsWith("/api/v1/organization/company") ||
      path.startsWith("/api/v1/blacklist-cases")
    ) {
      return "domain";
    }
    return "generic";
  }
  return "domain";
}

export function expandActionPath(path) {
  const match = path.match(/\{action:([^}]+)\}/u);
  if (!match) return [path];
  return match[1].split("|").map((action) => path.replace(/\{action:[^}]+\}/u, action));
}

export function extractBackendEndpoints(root) {
  const javaRoot = join(root, "backend", "src", "main", "java");
  const endpoints = [];
  for (const file of walk(javaRoot)) {
    const source = readFileSync(file, "utf8");
    if (!source.includes("@RestController") && !source.includes("@Controller")) continue;
    const prefix = classRequestMapping(source);
    const rel = relative(root, file).replaceAll("\\", "/");
    const regex =
      /@(GetMapping|PostMapping|PutMapping|PatchMapping|DeleteMapping)\s*(?:\(([^)]*)\))?(?:[ \t]+@[A-Za-z][\w]*(?:\((?:[^()]|\([^()]*\))*\))?)*\s*(?:\n\s*@[^\n]+)*\s*(?:public|protected|private)\s+[\w.<>,\[\]\s]+\s+(\w+)\s*\(/g;
    let match;
    while ((match = regex.exec(source)) !== null) {
      const annotation = match[1];
      const args = match[2] ?? "";
      const operationId = match[3];
      const http = METHOD_ANNOTATIONS.find(([name]) => name === annotation)?.[1] ?? null;
      let suffix = "";
      const pathMatch =
        args.match(/(?:value|path)\s*=\s*\{?\s*"([^"]*)"/) || args.match(/^\s*"([^"]*)"/);
      if (pathMatch && pathMatch[1] !== undefined) suffix = pathMatch[1];
      else if (args.trim().startsWith('"')) {
        const quoted = args.match(/"([^"]*)"/);
        suffix = quoted ? quoted[1] : "";
      }
      const rawPath = joinPath(prefix, suffix);
      for (const path of expandActionPath(rawPath)) {
        endpoints.push({
          method: http,
          path,
          operationId,
          source: rel,
          implementation: implementationKind(rel, path),
        });
      }
    }
  }
  endpoints.sort((a, b) =>
    `${a.method} ${a.path}`.localeCompare(`${b.method} ${b.path}`, "en"),
  );
  return endpoints;
}
