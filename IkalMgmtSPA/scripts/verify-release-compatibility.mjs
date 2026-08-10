import { readFile } from "node:fs/promises";

const frontendRelease = process.env.VITE_RELEASE_ID?.trim();
const backendRelease = process.env.IFM_BACKEND_RELEASE?.trim();
const openApiDigest = process.env.IFM_OPENAPI_SHA256?.trim();

if (!frontendRelease || !backendRelease || !openApiDigest) {
  throw new Error(
    "Release compatibility requires VITE_RELEASE_ID, IFM_BACKEND_RELEASE and IFM_OPENAPI_SHA256",
  );
}

const matrix = JSON.parse(
  await readFile(
    new URL("../config/release-compatibility.json", import.meta.url),
    "utf8",
  ),
);

const approved = matrix.approvedCombinations?.some(
  (entry) =>
    entry.frontendRelease === frontendRelease &&
    entry.backendRelease === backendRelease &&
    entry.openApiSha256 === openApiDigest &&
    entry.status === "approved",
);

if (!approved) {
  throw new Error(
    `Unsupported IFM/backend release combination: ${frontendRelease} / ${backendRelease}`,
  );
}
