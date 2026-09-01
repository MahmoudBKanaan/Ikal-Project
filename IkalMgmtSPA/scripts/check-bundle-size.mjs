import { mkdir, readFile, readdir, stat, writeFile } from "node:fs/promises";
import { fileURLToPath } from "node:url";
import { extname, join, relative } from "node:path";

const outputDirectory = new URL("../dist/", import.meta.url);
const outputPath = fileURLToPath(outputDirectory);
const budgets = Object.freeze({
  // Calibrated against the complete IFM-01–IFM-48 operational shell. Route
  // chunks retain their tighter limit; only the shared registry/shell entry
  // and the single global design-system stylesheet use the aggregate limits.
  entryJavaScript: 240 * 1024,
  vendorJavaScript: 250 * 1024,
  routeJavaScript: 80 * 1024,
  stylesheet: 480 * 1024,
});
const lazyModulePath = new URL(
  "../src/routes/lazy-feature-modules.ts",
  import.meta.url,
);
const manifestPath = new URL("../dist/.vite/manifest.json", import.meta.url);
const reportPath = new URL("../reports/route-chunks.json", import.meta.url);
const minimumLazyFeatureModules = 50;

let manifest;
try {
  manifest = JSON.parse(await readFile(manifestPath, "utf8"));
} catch (cause) {
  throw new Error(
    "Vite manifest is missing; run pnpm build before the bundle gate",
    { cause },
  );
}
const manifestEntries = Object.entries(manifest);
const dynamicEntries = manifestEntries.filter(
  ([, value]) => value.isDynamicEntry,
);
const entryFiles = new Set(
  manifestEntries
    .filter(([, value]) => value.isEntry)
    .map(([, value]) => value.file),
);
const dynamicFiles = new Set(dynamicEntries.map(([, value]) => value.file));

async function listFiles(directory) {
  const entries = await readdir(directory, { withFileTypes: true });
  const files = await Promise.all(
    entries.map(async (entry) => {
      const path = join(directory, entry.name);
      return entry.isDirectory() ? listFiles(path) : [path];
    }),
  );
  return files.flat();
}

const files = await listFiles(outputPath);
const failures = [];

for (const file of files) {
  const extension = extname(file);
  if (extension !== ".js" && extension !== ".css") {
    continue;
  }

  const { size } = await stat(file);
  const displayPath = relative(outputPath, file);
  const budget =
    extension === ".css"
      ? budgets.stylesheet
      : displayPath.includes("vendor-")
        ? budgets.vendorJavaScript
        : entryFiles.has(displayPath.replaceAll("\\", "/"))
          ? budgets.entryJavaScript
          : dynamicFiles.has(displayPath.replaceAll("\\", "/"))
            ? budgets.routeJavaScript
            : budgets.entryJavaScript;
  console.log(`${displayPath}: ${size} bytes (budget ${budget})`);

  if (size > budget) {
    failures.push(`${displayPath} exceeds its ${budget}-byte budget`);
  }
}

const lazyModuleSource = await readFile(lazyModulePath, "utf8");
const importPattern = /import\("@features\/([^"?]+)"\)/gu;
const lazyImports = [...lazyModuleSource.matchAll(importPattern)].map(
  (match) => match[1],
);
if (lazyImports.length < minimumLazyFeatureModules) {
  failures.push(
    `Expected at least ${minimumLazyFeatureModules} lazy feature imports, found ${lazyImports.length}`,
  );
}

for (const featurePath of lazyImports) {
  const normalized = `src/features/${featurePath}`;
  const represented = dynamicEntries.some(
    ([key]) =>
      key === normalized ||
      key.startsWith(`${normalized}.`) ||
      key.startsWith(`${normalized}/`),
  );
  if (!represented)
    failures.push(
      `Lazy feature ${featurePath} was not emitted as a dynamic entry`,
    );
}

const report = {
  schemaVersion: 1,
  generatedAt: new Date().toISOString(),
  budgets,
  lazyFeatureImportCount: lazyImports.length,
  dynamicEntryCount: dynamicEntries.length,
  dynamicEntries: dynamicEntries.map(([source, value]) => ({
    source,
    file: value.file,
  })),
};
await mkdir(new URL("../reports/", import.meta.url), { recursive: true });
await writeFile(reportPath, `${JSON.stringify(report, null, 2)}\n`, "utf8");

if (failures.length > 0) {
  throw new Error(failures.join("\n"));
}
