import { spawnSync } from "node:child_process";
import { access, mkdtemp, writeFile } from "node:fs/promises";
import { tmpdir } from "node:os";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";

import SwaggerParser from "@apidevtools/swagger-parser";

import { resolveOpenApiSnapshot } from "./snapshot.mjs";

const GIT_BASELINE_PATH = "contracts/openapi/ikal-api.yaml";
const HTTP_METHODS = [
  "get",
  "put",
  "post",
  "delete",
  "options",
  "head",
  "patch",
  "trace",
];

export { resolveOpenApiSnapshot, HTTP_METHODS };

export function repositoryRoot() {
  const fromScript = resolve(
    dirname(fileURLToPath(import.meta.url)),
    "../../..",
  );
  const shown = spawnSync("git", ["rev-parse", "--show-toplevel"], {
    encoding: "utf8",
    cwd: fromScript,
  });
  if (shown.status === 0 && shown.stdout.trim()) {
    return shown.stdout.trim();
  }
  return fromScript;
}

export async function assertOpenApiBaselineExists(
  path = resolveOpenApiSnapshot(),
) {
  try {
    await access(path);
  } catch {
    throw new Error(
      `Missing OpenAPI baseline ${path}. Export contracts/openapi/ikal-api.yaml before running api:verify, api:breaking, or api:compatibility.`,
    );
  }
  return path;
}

export async function loadOpenApiDocument(path) {
  await assertOpenApiBaselineExists(path);
  return SwaggerParser.validate(path);
}

export function isUsableGitRef(ref) {
  return typeof ref === "string" && ref.length > 0 && !/^0+$/u.test(ref);
}

export async function loadComparisonBaseline(ref, currentPath) {
  const fallback = await loadOpenApiDocument(currentPath);
  if (!isUsableGitRef(ref)) {
    return { document: fallback, label: currentPath };
  }
  try {
    return {
      document: await loadOpenApiDocumentFromGit(ref),
      label: `${ref}:${GIT_BASELINE_PATH}`,
    };
  } catch (error) {
    const message = error instanceof Error ? error.message : String(error);
    if (!message.includes("Missing OpenAPI baseline on ref")) {
      throw error;
    }
    return { document: fallback, label: currentPath };
  }
}

export async function loadOpenApiDocumentFromGit(ref) {
  if (!isUsableGitRef(ref)) {
    throw new Error(
      `Missing OpenAPI baseline comparison ref. Set IFM_OPENAPI_BASELINE_REF or pass baseline and candidate paths.`,
    );
  }
  const shown = spawnSync("git", ["show", `${ref}:${GIT_BASELINE_PATH}`], {
    encoding: "utf8",
    cwd: repositoryRoot(),
  });
  if (shown.status !== 0) {
    throw new Error(
      `Missing OpenAPI baseline on ref ${ref} (${GIT_BASELINE_PATH}). A missing baseline fails CI; informational skip is not allowed.`,
    );
  }
  const directory = await mkdtemp(join(tmpdir(), "ifm-openapi-"));
  const file = join(directory, "ikal-api.yaml");
  await writeFile(file, shown.stdout);
  return loadOpenApiDocument(file);
}

export function catalogueOperations(document) {
  const operations = [];
  for (const [path, pathItem] of Object.entries(document.paths ?? {})) {
    if (!pathItem || typeof pathItem !== "object") continue;
    for (const method of HTTP_METHODS) {
      const operation = pathItem[method];
      if (!operation || typeof operation !== "object") continue;
      if (typeof operation.operationId !== "string") continue;
      operations.push({
        operationId: operation.operationId,
        method: method.toUpperCase(),
        path,
      });
    }
  }
  return operations;
}
