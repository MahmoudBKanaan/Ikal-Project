import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { CurrentScope } from "@shared/scope/current-scope";
import { downloadCompletedReportExport } from "@shared/reports/report-export";
import { assertBoundedExport } from "@shared/reports/export-workflow";
import {
  adaptAuditEventDetail,
  adaptAuditEventList,
  type AuditViewerSearchInput,
} from "./model";

export async function exportAuditEvents(
  locale: ApiLocale,
  scope: CurrentScope,
  input: AuditViewerSearchInput,
) {
  const enteredFilters = Object.fromEntries(
    Object.entries(input).filter(
      ([, value]) => typeof value === "string" && value.trim().length > 0,
    ),
  ) as Readonly<Record<string, string>>;
  assertBoundedExport({
    kind: "filtered",
    filters: enteredFilters,
    maximumRows: 100,
  });
  const filters = {
    ...enteredFilters,
    ikalCompanyId: scope.company?.id,
    legalEntityId: scope.legalEntity?.id,
    brandId: scope.brand?.id,
  };
  const response = await apiRequest({
    operationKey: "audit.events.export",
    path: generatedOperationPath("exportAuditEvents"),
    locale,
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ ...filters, limit: 100, offset: 0 }),
    parseData: (value) => value as Record<string, unknown>,
    retryMode: "none",
    idempotencyKey: crypto.randomUUID(),
  });
  const created = response.data;
  if (typeof created["id"] !== "string")
    throw new Error("Invalid audit export");
  await downloadCompletedReportExport(
    locale,
    created["id"],
    "audit.events.export-status",
  );
}

export async function searchAuditEvents(
  locale: ApiLocale,
  scope: CurrentScope,
  input: AuditViewerSearchInput,
  signal?: AbortSignal,
) {
  const query = {
    ikalCompanyId: scope.company?.id,
    legalEntityId: scope.legalEntity?.id,
    brandId: scope.brand?.id,
    actorUserId: input.actorUserId || null,
    action: input.action || null,
    resourceType: input.resourceType || null,
    resourceId: input.resourceId || null,
    requestId: input.requestId || null,
    correlationId: input.correlationId || null,
    createdFrom: input.createdFrom
      ? new Date(input.createdFrom).toISOString()
      : null,
    createdTo: input.createdTo ? new Date(input.createdTo).toISOString() : null,
    limit: 100,
    offset: 0,
  };
  return (
    await apiRequest({
      operationKey: "audit.events.search",
      path: generatedOperationPath("searchAuditEvents", { query }),
      locale,
      parseData: adaptAuditEventList,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
export async function loadAuditEventDetail(locale: ApiLocale, id: string) {
  return (
    await apiRequest({
      operationKey: "audit.events.detail",
      path: generatedOperationPath("getAuditEvent", { path: { id } }),
      locale,
      parseData: adaptAuditEventDetail,
      retryMode: "safe-read",
    })
  ).data;
}
