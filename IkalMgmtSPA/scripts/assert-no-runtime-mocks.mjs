import { readdir, readFile } from "node:fs/promises";
import { extname, join, relative } from "node:path";
import { fileURLToPath } from "node:url";

const root = fileURLToPath(new URL("..", import.meta.url));
const failures = [];

const sourceExtensions = new Set([".ts", ".tsx", ".js", ".mjs", ".cjs"]);
const envFileNames = new Set([".env.example"]);

const applicationForbidden = [
  { label: "msw/browser", pattern: /msw\/browser/u },
  { label: "msw/native", pattern: /msw\/native/u },
  { label: "setupWorker", pattern: /setupWorker\s*\(/u },
  { label: "worker.start", pattern: /worker\.start\s*\(/u },
];

const viteForbidden = [
  { label: "ikal-e2e-api plugin", pattern: /name:\s*["']ikal-e2e-api["']/u },
  { label: "e2eApiPlugin", pattern: /function\s+e2eApiPlugin/u },
  { label: "vite-plugin-msw", pattern: /from\s+["']vite-plugin-msw["']/u },
  { label: "vite-plugin-mock", pattern: /from\s+["']vite-plugin-mock["']/u },
];

function isIsolatedTestPath(relativePath) {
  return (
    relativePath.startsWith("src/test/") ||
    /\.test\.(ts|tsx)$/u.test(relativePath) ||
    relativePath.startsWith("e2e/") ||
    relativePath.startsWith("e2e-real/")
  );
}

async function listFiles(directory) {
  const entries = await readdir(directory, { withFileTypes: true });
  const nested = await Promise.all(
    entries.map(async (entry) => {
      if (entry.name === "node_modules" || entry.name === "dist") {
        return [];
      }
      const path = join(directory, entry.name);
      return entry.isDirectory() ? listFiles(path) : [path];
    }),
  );
  return nested.flat();
}

function checkPatterns(content, relativePath, patterns) {
  for (const { label, pattern } of patterns) {
    if (pattern.test(content)) {
      failures.push(
        `${relativePath}: forbidden runtime mock construct (${label})`,
      );
    }
  }
}

const srcFiles = await listFiles(join(root, "src"));
for (const file of srcFiles) {
  if (!sourceExtensions.has(extname(file))) continue;
  const relativePath = relative(root, file).replaceAll("\\", "/");
  if (isIsolatedTestPath(relativePath)) continue;
  const content = await readFile(file, "utf8");
  checkPatterns(content, relativePath, applicationForbidden);
}

const viteConfig = await readFile(join(root, "vite.config.ts"), "utf8");
checkPatterns(viteConfig, "vite.config.ts", viteForbidden);
if (/configureServer[\s\S]{0,400}\/api\/v1/u.test(viteConfig)) {
  failures.push(
    "vite.config.ts: Vite must not serve /api/v1 business payloads from configureServer",
  );
}
if (
  !/["']import\.meta\.env\.VITE_DATA_SOURCE["']\s*:\s*JSON\.stringify\(\s*dataSource\s*\)/u.test(
    viteConfig,
  )
) {
  failures.push(
    "vite.config.ts: application startup must embed VITE_DATA_SOURCE=backend",
  );
}

const rootEntries = await readdir(root);
for (const name of rootEntries) {
  if (!envFileNames.has(name)) continue;
  const content = await readFile(join(root, name), "utf8");
  const match = content.match(/^VITE_DATA_SOURCE=(.*)$/mu);
  if (match === null) {
    failures.push(`${name}: VITE_DATA_SOURCE is required and must be backend`);
    continue;
  }
  if (match[1].trim() !== "backend") {
    failures.push(
      `${name}: VITE_DATA_SOURCE must be backend (found ${match[1].trim()})`,
    );
  }
}

if (failures.length > 0) {
  throw new Error(failures.join("\n"));
}

console.log(
  "Runtime mock audit passed: VITE_DATA_SOURCE=backend on startup env files; no MSW/Vite synthetic business API outside isolated tests.",
);
