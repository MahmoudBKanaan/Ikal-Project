import { resolve } from "node:path";

/** Local-dev Springdoc aggregate from ticket 11. Staging snapshots remain separate. */
export function resolveOpenApiSnapshot() {
  return resolve(
    process.env.IFM_OPENAPI_SNAPSHOT ?? "../contracts/openapi/ikal-api.yaml",
  );
}
