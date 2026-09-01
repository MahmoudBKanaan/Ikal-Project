import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { adaptCustomerListPage } from "./model";
import {
  runBoundedExportWorkflow,
  type ExportWorkflowState,
} from "@shared/reports/export-workflow";

export interface CustomerSearchParameters {
  readonly query: string;
  readonly status: string | null;
  readonly page: number;
  readonly size: number;
  readonly sortBy: "createdAt" | "fullName" | "status";
  readonly sortDirection: "ASC" | "DESC";
}

export async function loadCustomers(
  locale: ApiLocale,
  parameters: CustomerSearchParameters,
  signal?: AbortSignal,
) {
  const query = new URLSearchParams({
    page: String(parameters.page),
    size: String(parameters.size),
    sortBy: parameters.sortBy,
    sortDirection: parameters.sortDirection,
  });
  if (parameters.query.trim() !== "")
    query.set("query", parameters.query.trim());
  if (parameters.status !== null) query.set("status", parameters.status);
  return (
    await apiRequest({
      operationKey: "customers.search",
      path: generatedOperationPath("searchCustomers", { query }),
      locale,
      parseData: adaptCustomerListPage,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

function exportJob(value: unknown) {
  if (typeof value !== "object" || value === null)
    throw new TypeError("Invalid customer export job");
  const job = value as Record<string, unknown>;
  if (
    typeof job["id"] !== "string" ||
    typeof job["status"] !== "string" ||
    typeof job["expiresAt"] !== "string"
  )
    throw new TypeError("Invalid customer export job");
  return {
    id: job["id"],
    status: job["status"] as
      "QUEUED" | "RUNNING" | "READY" | "FAILED" | "EXPIRED",
    expiresAt: job["expiresAt"],
  };
}

export async function exportCustomers(
  locale: ApiLocale,
  parameters: CustomerSearchParameters,
  onState: (state: ExportWorkflowState) => void,
) {
  const filters: Record<string, string> = {};
  if (parameters.query.trim()) filters["query"] = parameters.query.trim();
  if (parameters.status) filters["status"] = parameters.status;
  await runBoundedExportWorkflow(
    { kind: "filtered", filters, maximumRows: 1000 },
    {
      requestExport: async () =>
        (
          await apiRequest({
            operationKey: "customers.exports.create",
            path: generatedOperationPath("createCustomerExport"),
            locale,
            method: "POST",
            headers: {
              "Content-Type": "application/json",
              "Idempotency-Key": crypto.randomUUID(),
            },
            body: JSON.stringify({
              query: parameters.query.trim() || undefined,
              status: parameters.status ?? undefined,
              sortBy: parameters.sortBy,
              sortDirection: parameters.sortDirection,
              maximumRows: 1000,
            }),
            parseData: exportJob,
            retryMode: "none",
          })
        ).data,
      readExport: async (id) =>
        (
          await apiRequest({
            operationKey: "customers.exports.get",
            path: generatedOperationPath("getCustomerExport", { path: { id } }),
            locale,
            parseData: exportJob,
            retryMode: "safe-read",
          })
        ).data,
      requestAuditedDownload: async (id) =>
        (
          await apiRequest({
            operationKey: "customers.exports.download",
            path: generatedOperationPath("downloadCustomerExport", {
              path: { id },
            }),
            locale,
            method: "POST",
            parseData: (value) => {
              if (typeof value !== "object" || value === null)
                throw new TypeError("Invalid download grant");
              const grant = value as Record<string, unknown>;
              if (
                typeof grant["downloadUrl"] !== "string" ||
                typeof grant["expiresAt"] !== "string"
              )
                throw new TypeError("Invalid download grant");
              return {
                downloadUrl: grant["downloadUrl"],
                expiresAt: grant["expiresAt"],
              };
            },
            retryMode: "none",
          })
        ).data,
      openDownload: (url) => {
        window.location.assign(url);
      },
      onState,
      pollIntervalMs: 1000,
      maximumPollAttempts: 30,
    },
  );
}
