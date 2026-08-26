import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { FileScanStatus, FileStatus } from "@shared/files/file-state";
import {
  directPrivateUpload,
  executeCompleteUploadLifecycle,
  type FileLifecycleReceipt,
  type UploadGrant,
  type UploadLifecycleState,
} from "@shared/files/upload-flow";

export async function uploadEmployeeDocument(
  locale: ApiLocale,
  file: File,
  onState?: (state: UploadLifecycleState) => void,
): Promise<string> {
  const receipt = await executeCompleteUploadLifecycle(
    {
      originalFilename: file.name,
      contentType: file.type || "application/octet-stream",
      sizeBytes: file.size,
      purpose: "EMPLOYEE_DOCUMENT",
    },
    file,
    {
      requestUpload: async (body) =>
        (
          await apiRequest({
            operationKey: "hr.employee-document.upload-request",
            path: generatedOperationPath("createFileUploadRequest"),
            locale,
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body),
            parseData: adaptUploadGrant,
            retryMode: "none",
            idempotencyKey: crypto.randomUUID(),
          })
        ).data,
      uploadPrivate: (upload, blob, onProgress) =>
        directPrivateUpload(upload, blob, undefined, onProgress),
      completeUpload: async (requestId, completionToken) =>
        (
          await apiRequest({
            operationKey: "hr.employee-document.upload-complete",
            path: generatedOperationPath("completeFileUploadRequest", {
              path: { id: requestId },
            }),
            locale,
            method: "POST",
            ...(completionToken === undefined
              ? {}
              : { headers: { "X-Completion-Token": completionToken } }),
            parseData: adaptFileReceipt,
            retryMode: "none",
            idempotencyKey: crypto.randomUUID(),
          })
        ).data,
      readFileStatus: async (fileId) =>
        (
          await apiRequest({
            operationKey: "hr.employee-document.scan-status",
            path: generatedOperationPath("getFileScanStatus", {
              path: { id: fileId },
            }),
            locale,
            parseData: (value) => adaptFileReceipt(value, fileId),
            retryMode: "safe-read",
          })
        ).data,
      ...(onState === undefined ? {} : { onState }),
    },
  );
  return receipt.fileId;
}

function adaptUploadGrant(value: unknown): UploadGrant {
  const record = object(value);
  const target = object(record["upload"]);
  if (
    typeof record["uploadRequestId"] !== "string" ||
    typeof record["safeDisplayFilename"] !== "string" ||
    typeof target["uploadUrl"] !== "string" ||
    typeof target["expiresAt"] !== "string" ||
    !isStringRecord(target["requiredHeaders"])
  )
    throw new Error("Invalid employee-document upload grant");
  return {
    uploadRequestId: record["uploadRequestId"],
    ...(typeof record["completionToken"] === "string"
      ? { completionToken: record["completionToken"] }
      : {}),
    safeDisplayFilename: record["safeDisplayFilename"],
    upload: {
      uploadUrl: target["uploadUrl"],
      expiresAt: target["expiresAt"],
      requiredHeaders: target["requiredHeaders"],
    },
  };
}

function adaptFileReceipt(
  value: unknown,
  knownFileId?: string,
): FileLifecycleReceipt {
  const record = object(value);
  const scanStatus = record["scanStatus"] as FileScanStatus;
  const status = record["status"] as FileStatus;
  const fileId = typeof record["id"] === "string" ? record["id"] : knownFileId;
  if (
    fileId === undefined ||
    !["PENDING", "CLEAN", "INFECTED", "FAILED"].includes(scanStatus) ||
    !["PENDING", "ACTIVE", "REJECTED", "QUARANTINED", "DELETED"].includes(
      status,
    )
  )
    throw new Error("Invalid employee-document scan receipt");
  return { fileId, scanStatus, status };
}

function object(value: unknown): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new Error("Invalid employee-document response");
  return value as Record<string, unknown>;
}

function isStringRecord(
  value: unknown,
): value is Readonly<Record<string, string>> {
  return (
    typeof value === "object" &&
    value !== null &&
    !Array.isArray(value) &&
    Object.values(value).every((item) => typeof item === "string")
  );
}
