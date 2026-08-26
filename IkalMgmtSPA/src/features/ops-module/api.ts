import { apiRequest, dangerousApiMutation } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { collectionContent } from "@shared/api/adapters/collection";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { adaptOpsRecord, type OpsRecord } from "./model";
import type { OpsModuleDefinition } from "./catalog";

function asList(value: unknown): readonly unknown[] {
  if (Array.isArray(value)) return value;
  const content = collectionContent(value);
  if (Array.isArray(content)) return content;
  if (value && typeof value === "object") return [value];
  return [];
}

export async function loadOpsRecords(
  locale: ApiLocale,
  module: OpsModuleDefinition,
  signal?: AbortSignal,
): Promise<readonly OpsRecord[]> {
  return (
    await apiRequest({
      operationKey: `ops.${module.id}.list`,
      path: module.listPath,
      locale,
      parseData: (value) => Object.freeze(asList(value).map(adaptOpsRecord)),
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}

export async function loadOpsExtraList(
  locale: ApiLocale,
  path: `/${string}`,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: `ops.extra.${path}`,
      path,
      locale,
      parseData: (value): readonly OpsRecord[] =>
        Object.freeze(asList(value).map(adaptOpsRecord)),
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}

export async function createOpsRecord(
  locale: ApiLocale,
  module: OpsModuleDefinition,
  request: Record<string, unknown>,
  path: `/${string}` = module.createPath,
) {
  return dangerousApiMutation({
    operationKey: `ops.${module.id}.create`,
    path,
    locale,
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(request),
    parseData: adaptOpsRecord,
    replayProtection: {
      kind: "idempotency-key",
      value: crypto.randomUUID(),
    },
  });
}

export async function runOpsAction(
  locale: ApiLocale,
  module: OpsModuleDefinition,
  id: string,
  action: string,
  reason?: string,
) {
  const suffix: `/${string}` =
    module.id === "payroll"
      ? payrollActionPath(id, action)
      : module.id === "blacklist" && action === "restore"
        ? generatedOperationPath("restoreBlacklist", { path: { id } })
        : module.id === "reports"
          ? generatedOperationPath("runReport", { path: { code: id } })
          : (`${module.listPath}/${encodeURIComponent(id)}/${action}` as `/${string}`);
  return dangerousApiMutation({
    operationKey: `ops.${module.id}.${action}`,
    path: suffix,
    locale,
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ reason }),
    parseData: adaptOpsRecord,
    replayProtection: {
      kind: "idempotency-key",
      value: crypto.randomUUID(),
    },
  });
}

function payrollActionPath(id: string, action: string): `/${string}` {
  switch (action) {
    case "calculate":
      return generatedOperationPath("calculatePayrollRun", { path: { id } });
    case "submit":
      return generatedOperationPath("submitPayrollRun", { path: { id } });
    case "approve":
      return generatedOperationPath("approvePayrollRun", { path: { id } });
    case "post":
      return generatedOperationPath("postPayrollRun", { path: { id } });
    default:
      throw new Error(`Unsupported payroll action: ${action}`);
  }
}
