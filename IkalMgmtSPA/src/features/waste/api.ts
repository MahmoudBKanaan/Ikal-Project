import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  adaptInventoryItems,
  adaptInventoryLocations,
  adaptInventoryLots,
} from "@features/inventory/model";
import type { FileScanStatus, FileStatus } from "@shared/files/file-state";
import {
  directPrivateUpload,
  executeCompleteUploadLifecycle,
  type FileLifecycleReceipt,
  type UploadGrant,
  type UploadLifecycleState,
} from "@shared/files/upload-flow";
import {
  adaptWasteEvent,
  adaptWasteEvents,
  type WasteEventView,
  type WasteWorkspace,
} from "./model";

export interface WasteDraftInput {
  readonly locationId: string;
  readonly itemId: string;
  readonly lotId: string | null;
  readonly quantity: string;
  readonly reasonCode: string;
  readonly reasonNotes: string;
  readonly unitCost: string;
  readonly currency: string;
  readonly evidenceFileId: string | null;
  readonly occurredAt: string;
}

async function read<T>(
  locale: ApiLocale,
  operationId: Parameters<typeof generatedOperationPath>[0],
  parseData: (value: unknown) => T,
  signal?: AbortSignal,
  path?: Readonly<Record<string, string>>,
): Promise<T> {
  return (
    await apiRequest({
      operationKey: `waste.${operationId}`,
      path: generatedOperationPath(operationId, path ? { path } : undefined),
      locale,
      parseData,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadWasteWorkspace(
  locale: ApiLocale,
  eventId: string | null,
  signal?: AbortSignal,
): Promise<WasteWorkspace> {
  const [events, selected, items, locations, lots] = await Promise.all([
    read(locale, "searchWasteEvents", adaptWasteEvents, signal),
    eventId === null
      ? Promise.resolve(null)
      : read(locale, "getWasteEvent", adaptWasteEvent, signal, { id: eventId }),
    read(locale, "searchInventoryItems", adaptInventoryItems, signal),
    read(locale, "searchStorageLocations", adaptInventoryLocations, signal),
    read(locale, "searchInventoryLots", adaptInventoryLots, signal),
  ]);
  return Object.freeze({ events, selected, items, locations, lots });
}

async function command(
  locale: ApiLocale,
  operationId: Parameters<typeof generatedOperationPath>[0],
  method: "POST" | "PATCH",
  path?: Readonly<Record<string, string>>,
  body?: unknown,
): Promise<WasteEventView> {
  return (
    await apiRequest({
      operationKey: `waste.${operationId}`,
      path: generatedOperationPath(operationId, path ? { path } : undefined),
      locale,
      method,
      ...(body === undefined
        ? {}
        : {
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body),
          }),
      idempotencyKey: crypto.randomUUID(),
      parseData: adaptWasteEvent,
      retryMode: "none",
    })
  ).data;
}

const requestBody = (input: WasteDraftInput) => ({
  ...input,
  lotId: input.lotId ?? undefined,
  evidenceFileId: input.evidenceFileId ?? undefined,
  reasonNotes: input.reasonNotes.trim() || undefined,
});

export const createWasteEvent = (locale: ApiLocale, input: WasteDraftInput) =>
  command(locale, "createWasteEvent", "POST", undefined, requestBody(input));
export const updateWasteEvent = (
  locale: ApiLocale,
  id: string,
  input: WasteDraftInput,
) => command(locale, "updateWasteEvent", "PATCH", { id }, requestBody(input));
export const approveWasteEvent = (locale: ApiLocale, id: string) =>
  command(locale, "approveWasteEvent", "POST", { id });
export const rejectWasteEvent = (
  locale: ApiLocale,
  id: string,
  reason: string,
) => command(locale, "rejectWasteEvent", "POST", { id }, { reason });

export async function uploadWasteEvidence(
  locale: ApiLocale,
  file: File,
  onState?: (state: UploadLifecycleState) => void,
): Promise<string> {
  const receipt = await executeCompleteUploadLifecycle(
    {
      originalFilename: file.name,
      contentType: file.type || "application/octet-stream",
      sizeBytes: file.size,
      purpose: "WASTE_EVIDENCE",
    },
    file,
    {
      requestUpload: async (body) =>
        (
          await apiRequest({
            operationKey: "waste.evidence.upload-request",
            path: generatedOperationPath("createFileUploadRequest"),
            locale,
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body),
            idempotencyKey: crypto.randomUUID(),
            parseData: adaptUploadGrant,
            retryMode: "none",
          })
        ).data,
      uploadPrivate: (upload, blob, onProgress) =>
        directPrivateUpload(upload, blob, undefined, onProgress),
      completeUpload: async (requestId, completionToken) =>
        (
          await apiRequest({
            operationKey: "waste.evidence.complete",
            path: generatedOperationPath("completeFileUploadRequest", {
              path: { id: requestId },
            }),
            locale,
            method: "POST",
            ...(completionToken
              ? { headers: { "X-Completion-Token": completionToken } }
              : {}),
            idempotencyKey: crypto.randomUUID(),
            parseData: adaptFileReceipt,
            retryMode: "none",
          })
        ).data,
      readFileStatus: async (fileId) =>
        (
          await apiRequest({
            operationKey: "waste.evidence.scan-status",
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
  const source = object(value);
  const upload = object(source["upload"]);
  if (
    typeof source["uploadRequestId"] !== "string" ||
    typeof source["safeDisplayFilename"] !== "string" ||
    typeof upload["uploadUrl"] !== "string" ||
    typeof upload["expiresAt"] !== "string" ||
    typeof upload["requiredHeaders"] !== "object" ||
    upload["requiredHeaders"] === null
  )
    throw new TypeError("Invalid waste evidence upload grant");
  return {
    uploadRequestId: source["uploadRequestId"],
    ...(typeof source["completionToken"] === "string"
      ? { completionToken: source["completionToken"] }
      : {}),
    safeDisplayFilename: source["safeDisplayFilename"],
    upload: {
      uploadUrl: upload["uploadUrl"],
      expiresAt: upload["expiresAt"],
      requiredHeaders: upload["requiredHeaders"] as Record<string, string>,
    },
  };
}

function adaptFileReceipt(
  value: unknown,
  knownFileId?: string,
): FileLifecycleReceipt {
  const source = object(value);
  const scanStatus = source["scanStatus"] as FileScanStatus;
  const status = source["status"] as FileStatus;
  const fileId = typeof source["id"] === "string" ? source["id"] : knownFileId;
  if (
    fileId === undefined ||
    !["PENDING", "CLEAN", "INFECTED", "FAILED"].includes(scanStatus) ||
    !["PENDING", "ACTIVE", "REJECTED", "QUARANTINED", "DELETED"].includes(
      status,
    )
  )
    throw new TypeError("Invalid waste evidence file status");
  return { fileId, scanStatus, status };
}

function object(value: unknown): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new TypeError("Invalid waste response");
  return value as Record<string, unknown>;
}
