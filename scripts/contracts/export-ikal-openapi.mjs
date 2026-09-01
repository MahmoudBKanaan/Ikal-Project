#!/usr/bin/env node
/**
 * Export Springdoc group ikal-api-v1 to contracts/openapi/ikal-api.yaml
 * and stamp checksum + backend tree identity.
 *
 * Prefers a running dev server (GET /api-docs.yaml/ikal-api-v1) when
 * IKAL_DEV_ADMIN_PASSWORD is set. Otherwise runs the Maven export test
 * against this commit's application (same Springdoc document).
 */
import { createHash } from "node:crypto";
import { execFileSync, execSync } from "node:child_process";
import { existsSync, readFileSync, writeFileSync, mkdirSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..", "..");
const yamlPath = join(root, "contracts", "openapi", "ikal-api.yaml");
const metaPath = join(root, "contracts", "openapi", "ikal-api.meta.json");
const backend = join(root, "backend");
const origin = (
  process.env.IKAL_BACKEND_BASE_URL ?? "http://127.0.0.1:8080"
).replace(/\/$/, "");
const group = "ikal-api-v1";

function git(args, cwd = root) {
  return execSync(`git ${args}`, { cwd, encoding: "utf8" }).trim();
}

function sha256(bytes) {
  return createHash("sha256").update(bytes).digest("hex");
}

function writeMeta({ source, yamlBytes }) {
  const meta = {
    artifact: "contracts/openapi/ikal-api.yaml",
    group,
    source,
    backendCommit: git("rev-parse HEAD"),
    backendTree: git("rev-parse HEAD:backend/src/main"),
    backendWorkingTreeDirty:
      git("status --porcelain -- backend/src/main") !== "",
    sha256: sha256(yamlBytes),
    byteLength: yamlBytes.length,
    generatedAt: new Date().toISOString(),
    authority:
      "Knowledge Base v3.1; Springdoc from the Ikal Operations Server at this backend tree",
  };
  mkdirSync(dirname(metaPath), { recursive: true });
  writeFileSync(metaPath, `${JSON.stringify(meta, null, 2)}\n`, "utf8");
  return meta;
}

async function fetchLive() {
  const password = process.env.IKAL_DEV_ADMIN_PASSWORD;
  const email = process.env.IKAL_DEV_ADMIN_EMAIL ?? "admin@ikal.test";
  const headers = { Accept: "application/yaml, application/json" };
  if (password) {
    const login = await fetch(`${origin}/api/v1/auth/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Origin: origin },
      body: JSON.stringify({ email, password }),
    });
    if (!login.ok) {
      throw new Error(`Login for OpenAPI export failed: HTTP ${login.status}`);
    }
    const cookies = login.headers.getSetCookie?.() ?? [];
    if (cookies.length > 0) {
      headers.Cookie = cookies.map((c) => c.split(";")[0]).join("; ");
    }
  }
  const yamlUrl = `${origin}/api-docs.yaml/${group}`;
  const jsonUrl = `${origin}/api-docs/${group}`;
  let response = await fetch(yamlUrl, { headers });
  if (response.status === 404 || response.status === 406) {
    response = await fetch(jsonUrl, {
      headers: { ...headers, Accept: "application/json" },
    });
  }
  if (response.status === 401) {
    return null;
  }
  if (!response.ok) {
    throw new Error(
      `OpenAPI export HTTP ${response.status} from ${response.url}`,
    );
  }
  const text = await response.text();
  if (!text.includes("openapi")) {
    throw new Error("Response is not an OpenAPI document");
  }
  return { text, source: response.url };
}

function exportViaMaven() {
  const mvnw = join(
    backend,
    process.platform === "win32" ? "mvnw.cmd" : "mvnw",
  );
  // A relative output path keeps the Windows -D value free of spaces. Maven's
  // batch wrapper otherwise preserves the closing quote as part of the system
  // property value, which makes Path.of(...) reject the generated path.
  const outputPath =
    process.platform === "win32"
      ? "..\\contracts\\openapi\\ikal-api.yaml"
      : yamlPath;
  const args = [
    "-Dtest=ExportIkalOpenApiTest",
    "-Dikal.openapi.export=true",
    `-Dikal.openapi.output=${outputPath}`,
    "test",
  ];
  if (process.platform === "win32") {
    // The child already runs with backend/ as its working directory. Invoking the
    // wrapper by name avoids cmd.exe/Node double-quoting an absolute path when the
    // repository directory contains spaces (for example, "Ikal Project").
    const command = `call mvnw.cmd ${args.join(" ")}`;
    execFileSync(process.env.ComSpec ?? "cmd.exe", ["/d", "/c", command], {
      cwd: backend,
      stdio: "inherit",
      timeout: 600_000,
    });
  } else {
    execFileSync(mvnw, args, {
      cwd: backend,
      stdio: "inherit",
      timeout: 600_000,
    });
  }
  return {
    source: "ExportIkalOpenApiTest (Springdoc ikal-api-v1, addFilters=false)",
  };
}

const live = await fetchLive().catch((error) => {
  console.warn(`Live export skipped: ${error.message}`);
  return null;
});

if (live?.text) {
  mkdirSync(dirname(yamlPath), { recursive: true });
  const text = live.text.endsWith("\n") ? live.text : `${live.text}\n`;
  writeFileSync(yamlPath, text, "utf8");
  const meta = writeMeta({
    source: live.source,
    yamlBytes: Buffer.from(text, "utf8"),
  });
  console.log(`Wrote ${yamlPath}`);
  console.log(`source=${meta.source}`);
  console.log(`backendCommit=${meta.backendCommit}`);
  console.log(`backendTree=${meta.backendTree}`);
  console.log(`sha256=${meta.sha256}`);
} else if (process.argv.includes("--stamp-only") && existsSync(yamlPath)) {
  const yamlBytes = readFileSync(yamlPath);
  const meta = writeMeta({
    source: "ExportIkalOpenApiTest (Springdoc ikal-api-v1)",
    yamlBytes,
  });
  console.log(`Stamped ${yamlPath}`);
  console.log(`backendCommit=${meta.backendCommit}`);
  console.log(`backendTree=${meta.backendTree}`);
  console.log(`sha256=${meta.sha256}`);
} else {
  console.log("Exporting OpenAPI from this commit via Maven/Springdoc…");
  exportViaMaven();
  if (!existsSync(yamlPath)) {
    throw new Error(`Maven export did not write ${yamlPath}`);
  }
  const yamlBytes = readFileSync(yamlPath);
  const meta = writeMeta({
    source: "ExportIkalOpenApiTest (Springdoc ikal-api-v1)",
    yamlBytes,
  });
  console.log(`Wrote ${yamlPath}`);
  console.log(`source=${meta.source}`);
  console.log(`backendCommit=${meta.backendCommit}`);
  console.log(`backendTree=${meta.backendTree}`);
  console.log(`sha256=${meta.sha256}`);
}
