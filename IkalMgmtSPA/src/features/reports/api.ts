import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { CurrentScope } from "@shared/scope/current-scope";
import {
  adaptReportDefinitions,
  adaptReportResult,
  type ReportParameters,
} from "./model";

function scopeValues(scope: CurrentScope) {
  return {
    legalEntityId: scope.legalEntity?.id ?? null,
    brandId: scope.brand?.id ?? null,
    outletId: scope.outlet?.id ?? null,
    kitchenId: scope.kitchen?.id ?? null,
  };
}
function body(scope: CurrentScope, parameters: ReportParameters) {
  return JSON.stringify({
    dateFrom: parameters.dateFrom || null,
    dateTo: parameters.dateTo || null,
    ...scopeValues(scope),
    limit: 50,
  });
}
export async function loadReportDefinitions(
  locale: ApiLocale,
  scope: CurrentScope,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "reports.definitions",
      path: generatedOperationPath("reportDefinitions", {
        query: scopeValues(scope),
      }),
      locale,
      parseData: adaptReportDefinitions,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
export async function runReport(
  locale: ApiLocale,
  scope: CurrentScope,
  code: string,
  parameters: ReportParameters,
) {
  return (
    await apiRequest({
      operationKey: `reports.run.${code}`,
      path: generatedOperationPath("runReport", { path: { code } }),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: body(scope, parameters),
      parseData: adaptReportResult,
      retryMode: "none",
      idempotencyKey: crypto.randomUUID(),
    })
  ).data;
}
export async function createReportExport(
  locale: ApiLocale,
  scope: CurrentScope,
  code: string,
  parameters: ReportParameters,
) {
  return (
    await apiRequest({
      operationKey: `reports.export.${code}`,
      path: generatedOperationPath("exportReport", { path: { code } }),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: body(scope, parameters),
      parseData: (value) => value as { readonly id?: unknown },
      retryMode: "none",
      idempotencyKey: crypto.randomUUID(),
    })
  ).data;
}
