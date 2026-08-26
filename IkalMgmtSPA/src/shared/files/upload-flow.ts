import { transportFetch } from "@shared/api/client/fetch-bridge";
import type { FileScanStatus, FileStatus } from "./file-state";

export interface UploadGrant {
  readonly uploadRequestId: string;
  readonly completionToken?: string;
  readonly safeDisplayFilename: string;
  readonly upload: {
    readonly uploadUrl: string;
    readonly expiresAt: string;
    readonly requiredHeaders: Readonly<Record<string, string>>;
  };
}

export async function directPrivateUpload(
  upload: UploadGrant["upload"],
  file: Blob,
  fetchImplementation?: typeof fetch,
  onProgress?: (percentage: number) => void,
): Promise<void> {
  onProgress?.(0);
  const response = await transportFetch(fetchImplementation, upload.uploadUrl, {
    method: "PUT",
    headers: upload.requiredHeaders,
    body: file,
    credentials: "omit",
  });
  if (!response.ok) throw new PrivateUploadError(response.status);
  onProgress?.(100);
}

export class PrivateUploadError extends Error {
  override readonly name = "PrivateUploadError";

  constructor(readonly status: number) {
    super(`Private storage rejected the upload with HTTP ${String(status)}`);
  }
}

export interface FileLifecycleReceipt {
  readonly fileId: string;
  readonly scanStatus: FileScanStatus;
  readonly status: FileStatus;
}

export type UploadLifecycleState =
  | { readonly phase: "ticket" }
  | { readonly phase: "upload"; readonly progress: number }
  | { readonly phase: "completion" }
  | { readonly phase: "scan"; readonly attempt: number }
  | { readonly phase: "active"; readonly fileId: string }
  | {
      readonly phase: "rejected";
      readonly fileId: string;
      readonly scanStatus: FileScanStatus;
      readonly status: FileStatus;
    };

export interface CompleteUploadLifecycleDependencies<TRequest> {
  readonly requestUpload: (request: TRequest) => Promise<UploadGrant>;
  readonly uploadPrivate: (
    upload: UploadGrant["upload"],
    file: Blob,
    onProgress: (percentage: number) => void,
  ) => Promise<void>;
  readonly completeUpload: (
    uploadRequestId: string,
    completionToken: string | undefined,
  ) => Promise<FileLifecycleReceipt>;
  readonly readFileStatus: (fileId: string) => Promise<FileLifecycleReceipt>;
  readonly onState?: (state: UploadLifecycleState) => void;
  readonly now?: () => number;
  readonly sleep?: (milliseconds: number) => Promise<void>;
  readonly scanIntervalMs?: number;
  readonly maximumScanAttempts?: number;
}

export class UploadRejectedError extends Error {
  override readonly name = "UploadRejectedError";

  constructor(
    readonly reason:
      | "malware-detected"
      | "scan-failed"
      | "quarantined"
      | "deleted"
      | "server-rejected",
    readonly receipt: FileLifecycleReceipt,
  ) {
    super(`Uploaded file was rejected: ${reason}`);
  }
}

export class UploadScanTimeoutError extends Error {
  override readonly name = "UploadScanTimeoutError";
}

export class UploadTicketExpiredError extends Error {
  override readonly name = "UploadTicketExpiredError";
}

function rejectionReason(
  receipt: FileLifecycleReceipt,
): UploadRejectedError["reason"] {
  if (receipt.scanStatus === "INFECTED") return "malware-detected";
  if (receipt.scanStatus === "FAILED") return "scan-failed";
  if (receipt.status === "QUARANTINED") return "quarantined";
  if (receipt.status === "DELETED") return "deleted";
  return "server-rejected";
}

/** Runs the single ticket-to-CLEAN/ACTIVE lifecycle. */
export async function executeCompleteUploadLifecycle<TRequest>(
  request: TRequest,
  file: Blob,
  dependencies: CompleteUploadLifecycleDependencies<TRequest>,
): Promise<FileLifecycleReceipt> {
  const emit = dependencies.onState ?? (() => undefined);
  emit(Object.freeze({ phase: "ticket" }));
  const grant = await dependencies.requestUpload(request);
  const now = dependencies.now?.() ?? Date.now();
  if (
    !Number.isFinite(Date.parse(grant.upload.expiresAt)) ||
    Date.parse(grant.upload.expiresAt) <= now
  ) {
    throw new UploadTicketExpiredError("Upload ticket expired before use");
  }
  await dependencies.uploadPrivate(grant.upload, file, (progress) => {
    const bounded = Math.max(0, Math.min(100, Math.round(progress)));
    emit(Object.freeze({ phase: "upload", progress: bounded }));
  });
  emit(Object.freeze({ phase: "completion" }));
  let receipt = await dependencies.completeUpload(
    grant.uploadRequestId,
    grant.completionToken,
  );
  const maximumAttempts = dependencies.maximumScanAttempts ?? 30;
  const sleep =
    dependencies.sleep ??
    ((milliseconds: number) =>
      new Promise<void>((resolve) => {
        setTimeout(resolve, milliseconds);
      }));
  for (let attempt = 1; attempt <= maximumAttempts; attempt += 1) {
    if (receipt.scanStatus === "CLEAN" && receipt.status === "ACTIVE") {
      emit(Object.freeze({ phase: "active", fileId: receipt.fileId }));
      return receipt;
    }
    if (
      receipt.scanStatus === "INFECTED" ||
      receipt.scanStatus === "FAILED" ||
      receipt.status === "REJECTED" ||
      receipt.status === "QUARANTINED" ||
      receipt.status === "DELETED"
    ) {
      emit(
        Object.freeze({
          phase: "rejected",
          fileId: receipt.fileId,
          scanStatus: receipt.scanStatus,
          status: receipt.status,
        }),
      );
      throw new UploadRejectedError(rejectionReason(receipt), receipt);
    }
    emit(Object.freeze({ phase: "scan", attempt }));
    if (attempt === maximumAttempts) break;
    await sleep(dependencies.scanIntervalMs ?? 1_000);
    receipt = await dependencies.readFileStatus(receipt.fileId);
  }
  throw new UploadScanTimeoutError("File scan did not reach a terminal state");
}
