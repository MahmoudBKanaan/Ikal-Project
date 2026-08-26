import { spawnSync } from "node:child_process";
import { existsSync, readdirSync } from "node:fs";
import path from "node:path";
import process from "node:process";

const rawArgs = process.argv.slice(2);
const args = new Set(rawArgs);
const lintOnly = args.has("--lint-only");
const runTests = !lintOnly && !args.has("--no-tests");
const projectRoot = process.cwd();
const projectDirectory = path.basename(projectRoot);

function run(command, commandArgs, options = {}) {
  const result = spawnSync(command, commandArgs, {
    cwd: options.cwd ?? projectRoot,
    encoding: "utf8",
    shell: process.platform === "win32",
    stdio: options.capture ? "pipe" : "inherit",
  });

  if (result.error) throw result.error;
  if (options.capture) {
    if (result.status !== 0) {
      process.stderr.write(result.stderr ?? "");
      process.exit(result.status ?? 1);
    }
    return result.stdout ?? "";
  }
  if (result.status !== 0) process.exit(result.status ?? 1);
  return "";
}

const repositoryRoot = run("git", ["rev-parse", "--show-toplevel"], {
  capture: true,
}).trim();

function gitLines(commandArgs) {
  return run("git", commandArgs, { capture: true, cwd: repositoryRoot })
    .split(/\r?\n/u)
    .map((line) => line.trim())
    .filter(Boolean);
}

function toProjectRelative(file) {
  const normalized = file.replaceAll("\\", "/");
  const prefix = `${projectDirectory}/`;
  return normalized.startsWith(prefix) ? normalized.slice(prefix.length) : null;
}

const explicitFiles = rawArgs.filter((arg) => !arg.startsWith("--"));
const candidateFiles =
  explicitFiles.length > 0
    ? explicitFiles.map((file) =>
        path.relative(projectRoot, path.resolve(projectRoot, file)),
      )
    : [
        ...gitLines([
          "diff",
          "--name-only",
          "--diff-filter=ACMR",
          "HEAD",
          "--",
          projectDirectory,
        ]).map(toProjectRelative),
        ...gitLines([
          "ls-files",
          "--others",
          "--exclude-standard",
          "--",
          projectDirectory,
        ]).map(toProjectRelative),
      ];
const changedFiles = [...new Set(candidateFiles)]
  .filter((file) => file !== null)
  .map((file) => file.replaceAll("\\", "/"))
  .filter(
    (file) =>
      !file.startsWith("../") && existsSync(path.join(projectRoot, file)),
  );

if (changedFiles.length === 0) {
  console.log("No changed Management SPA files to validate.");
  process.exit(0);
}

const lintable = changedFiles.filter((file) =>
  /\.(?:[cm]?js|jsx|ts|tsx)$/u.test(file),
);
const formattable = changedFiles.filter((file) =>
  /\.(?:[cm]?js|jsx|ts|tsx|css|html|json|md|ya?ml)$/u.test(file),
);
const relatedSources = changedFiles.filter(
  (file) => file.startsWith("src/") && /\.(?:ts|tsx)$/u.test(file),
);
const testFiles = [
  ...new Set(
    relatedSources.flatMap((file) => {
      if (/\.(?:test|spec)\.(?:ts|tsx)$/u.test(file)) return [file];

      const directory = path.dirname(file);
      const sourceName = path.basename(file).replace(/\.(?:ts|tsx)$/u, "");
      return readdirSync(path.join(projectRoot, directory))
        .filter(
          (entry) =>
            entry.startsWith(`${sourceName}.`) &&
            /\.(?:test|spec)\.(?:ts|tsx)$/u.test(entry),
        )
        .map((entry) => path.join(directory, entry).replaceAll("\\", "/"));
    }),
  ),
];

console.log(
  `Validating ${changedFiles.length} changed Management SPA file(s).`,
);

if (lintable.length > 0) {
  run("corepack", [
    "pnpm",
    "exec",
    "eslint",
    "--cache",
    "--cache-location",
    "node_modules/.cache/eslint/.eslintcache",
    "--max-warnings",
    "0",
    ...lintable,
  ]);
}

if (!lintOnly && formattable.length > 0) {
  run("corepack", ["pnpm", "exec", "prettier", "--check", ...formattable]);
}

if (runTests && testFiles.length > 0) {
  run("corepack", [
    "pnpm",
    "exec",
    "vitest",
    "--run",
    "--passWithNoTests",
    "--pool=threads",
    ...testFiles,
  ]);
} else if (runTests && relatedSources.length > 0) {
  console.log(
    "No co-located tests matched; run `corepack pnpm test` before release or merge.",
  );
}

const fullSuiteInputs = new Set([
  "package.json",
  "pnpm-lock.yaml",
  "vite.config.ts",
  "vitest.config.ts",
  "tsconfig.json",
  "tsconfig.app.json",
  "tsconfig.node.json",
]);
if (changedFiles.some((file) => fullSuiteInputs.has(file))) {
  console.log(
    "Configuration changed: run `corepack pnpm check` before release or merge.",
  );
}

console.log("Fast changed-file validation passed.");
