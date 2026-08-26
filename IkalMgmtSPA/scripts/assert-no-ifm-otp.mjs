import { readdir, readFile } from "node:fs/promises";
import { extname, join, relative } from "node:path";
import { fileURLToPath } from "node:url";

const root = fileURLToPath(new URL("..", import.meta.url));
const dist = join(root, "dist");
const inspectedExtensions = new Set([".html", ".js", ".css", ".json"]);
const forbidden = [
  { label: "legacy IFM OTP route", pattern: /\/auth\/otp(?:[/?#"']|$)/u },
  { label: "OTP API traffic", pattern: /\/api\/v1\/auth\/otp(?:[/?#"']|$)/u },
];

async function files(directory) {
  const entries = await readdir(directory, { withFileTypes: true });
  return (
    await Promise.all(
      entries.map((entry) => {
        const path = join(directory, entry.name);
        return entry.isDirectory() ? files(path) : [path];
      }),
    )
  ).flat();
}

const failures = [];
for (const file of await files(dist)) {
  if (!inspectedExtensions.has(extname(file))) continue;
  const content = await readFile(file, "utf8");
  for (const check of forbidden) {
    if (check.pattern.test(content))
      failures.push(`${relative(root, file)} contains ${check.label}`);
  }
}

if (failures.length > 0) throw new Error(failures.join("\n"));
console.log(
  "IFM OTP audit passed: built assets contain no legacy OTP route or OTP API endpoint.",
);
