import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  resumeBoundedExportWorkflow,
  type ExportJob,
  type ExportJobStatus,
} from "./export-workflow";

interface ReportExportMetadata extends ExportJob {
  readonly downloadUrl: string | null;
  readonly downloadUrlExpiresAt: string | null;
}

const statuses = new Set<ExportJobStatus>([
  "QUEUED",
  "RUNNING",
  "READY",
  "FAILED",
  "EXPIRED",
]);

function adaptReportExport(value: unknown): ReportExportMetadata {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new TypeError("Report export metadata must be an object");
  const record = value as Record<string, unknown>;
  if (typeof record["id"] !== "string" || record["id"].length === 0)
    throw new TypeError("Report export ID is required");
  if (
    typeof record["status"] !== "string" ||
    !statuses.has(record["status"] as ExportJobStatus)
  )
    throw new TypeError("Report export status is invalid");
  if (typeof record["expiresAt"] !== "string")
    throw new TypeError("Report export expiry is required");
  return Object.freeze({
    id: record["id"],
    status: record["status"] as ExportJobStatus,
    expiresAt: record["expiresAt"],
    downloadUrl:
      typeof record["downloadUrl"] === "string" ? record["downloadUrl"] : null,
    downloadUrlExpiresAt:
      typeof record["downloadUrlExpiresAt"] === "string"
        ? record["downloadUrlExpiresAt"]
        : null,
  });
}

async function readReportExport(
  locale: ApiLocale,
  exportId: string,
  operationKey: string,
) {
  return (
    await apiRequest({
      operationKey,
      path: generatedOperationPath("getReportExport", {
        path: { id: exportId },
      }),
      locale,
      parseData: adaptReportExport,
      retryMode: "safe-read",
    })
  ).data;
}

export async function downloadCompletedReportExport(
  locale: ApiLocale,
  exportId: string,
  operationKey: string,
) {
  await resumeBoundedExportWorkflow(exportId, {
    readExport: (id) => readReportExport(locale, id, operationKey),
    requestAuditedDownload: async (id) => {
      const metadata = await readReportExport(
        locale,
        id,
        `${operationKey}.download`,
      );
      if (
        metadata.downloadUrl === null ||
        metadata.downloadUrlExpiresAt === null
      )
        throw new Error("Report download metadata is unavailable");
      return {
        downloadUrl: metadata.downloadUrl,
        expiresAt: metadata.downloadUrlExpiresAt,
      };
    },
    openDownload: (url) => {
      const link = document.createElement("a");
      link.href = url;
      link.rel = "noopener noreferrer";
      link.download = "";
      link.click();
    },
    maximumPollAttempts: 20,
  });
}
