import { readdir, stat } from "node:fs/promises";
import { fileURLToPath } from "node:url";
import { extname, join, relative } from "node:path";

const outputDirectory = new URL("../dist/", import.meta.url);
const outputPath = fileURLToPath(outputDirectory);
const budgets = new Map([
  [".js", 250 * 1024],
  [".css", 50 * 1024],
]);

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
  const budget = budgets.get(extension);

  if (budget === undefined) {
    continue;
  }

  const { size } = await stat(file);
  const displayPath = relative(outputPath, file);
  console.log(`${displayPath}: ${size} bytes (budget ${budget})`);

  if (size > budget) {
    failures.push(`${displayPath} exceeds its ${budget}-byte budget`);
  }
}

if (failures.length > 0) {
  throw new Error(failures.join("\n"));
}
