import { readFileSync } from "node:fs";

const METHODS = new Set(["GET", "POST", "PUT", "PATCH", "DELETE"]);

export function parseKbApiInventory(kbText) {
  const start = kbText.indexOf("61. Endpoint Contract Rules");
  const endMarker = kbText.indexOf("\nXI\n", start);
  const section = kbText.slice(start, endMarker > start ? endMarker : kbText.length);
  const tokens = section.split(/\r\n?|\n/);
  let familyId = "";
  let familyName = "";
  const operations = [];
  for (let i = 0; i < tokens.length; i += 1) {
    const token = tokens[i].trim();
    const heading = token.match(/^61\.(\d+)\s+(.+)$/u);
    if (heading) {
      familyId = `61.${heading[1]}`;
      familyName = heading[2].trim();
      continue;
    }
    if (!METHODS.has(token)) continue;
    const path = (tokens[i + 1] ?? "").trim();
    if (!path.startsWith("/api/v1/")) continue;
    operations.push({
      familyId,
      familyName,
      method: token,
      path,
      purpose: (tokens[i + 2] ?? "").trim(),
      access: (tokens[i + 3] ?? "").trim(),
      permission: (tokens[i + 4] ?? "").trim(),
      idempotency: (tokens[i + 5] ?? "").trim(),
    });
  }
  return operations;
}

export function isManagementFamily(operation) {
  const path = operation.path;
  if (path.startsWith("/api/v1/public/")) return false;
  if (path.startsWith("/api/v1/customer/")) return false;
  if (path.startsWith("/api/v1/applicant/")) return false;
  if (path.startsWith("/api/v1/employee/")) return false;
  if (path.startsWith("/api/v1/dev/")) return false;
  if (operation.familyId === "61.41") return false;
  if (path === "/api/v1/openapi") return false;
  return true;
}

export function loadKbManagementOperations(kbPath) {
  const operations = parseKbApiInventory(readFileSync(kbPath, "utf8")).filter(
    isManagementFamily,
  );
  return operations;
}

export const V31_ADDENDA_MANAGEMENT = [
  {
    familyId: "v3.1-hero",
    familyName: "Backend-managed brand home hero carousels",
    method: "GET",
    path: "/api/v1/content/hero-images",
    purpose: "Ordered management list",
    access: "INTERNAL exact scope",
    permission: "content.manage",
    idempotency: "No",
  },
  {
    familyId: "v3.1-hero",
    familyName: "Backend-managed brand home hero carousels",
    method: "POST",
    path: "/api/v1/content/hero-images",
    purpose: "Attach scanned hero image",
    access: "INTERNAL exact scope",
    permission: "content.manage + file.manage",
    idempotency: "Required",
  },
  {
    familyId: "v3.1-hero",
    familyName: "Backend-managed brand home hero carousels",
    method: "PUT",
    path: "/api/v1/content/hero-images/order",
    purpose: "Reorder active hero images",
    access: "INTERNAL exact scope",
    permission: "content.manage",
    idempotency: "Required",
  },
  {
    familyId: "v3.1-hero",
    familyName: "Backend-managed brand home hero carousels",
    method: "DELETE",
    path: "/api/v1/content/hero-images/{id}",
    purpose: "Soft-remove one hero image",
    access: "INTERNAL exact scope",
    permission: "content.manage",
    idempotency: "Required",
  },
];
