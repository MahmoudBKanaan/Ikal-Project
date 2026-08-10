/**
 * S-010–S-013: CV grant → signed private PUT → complete → scan receipt.
 *
 * Contract:
 * - POST /api/v1/public/job-applications/cv/upload-request (create)
 * - PUT to grant.upload.uploadUrl with requiredHeaders (not multipart to API)
 * - POST .../cv/upload-request/{id}/complete (complete)
 * - Scan status is returned on the completion receipt only — no public poll operation.
 */

import { complete, create } from '@shared/api/generated/sdk.gen';
import { publicApiClient } from '@shared/api/public-client';
import { interpretPublicClientResult } from '@shared/api/public-result';
import { runPublicWrite } from '@shared/api/write-policy';
import { getActiveLocale } from '@shared/i18n/locale';

import {
  beginCvCompletion,
  finishCvCompletion,
} from './cv-grant-lifecycle';

import type { PublicFailureKind } from '@shared/api/error-mapping';
import type {
  ApplicantCvFileReceipt,
  ApplicantCvUploadGrant,
  PublicCvUploadRequestWritable,
  SignedUploadUrl,
} from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function asString(value: unknown): string | undefined {
  return typeof value === 'string' && value.trim().length > 0 ? value.trim() : undefined;
}

function asStringMap(value: unknown): Readonly<Record<string, string>> | undefined {
  if (!isRecord(value)) return undefined;
  const entries: Record<string, string> = {};
  for (const [key, entry] of Object.entries(value)) {
    if (typeof entry === 'string' && entry.length > 0) {
      entries[key] = entry;
    }
  }
  return Object.keys(entries).length > 0 ? Object.freeze(entries) : undefined;
}

export function parseCvUploadGrant(data: unknown): ApplicantCvUploadGrant {
  if (!isRecord(data)) {
    throw new Error('CV upload grant must be an object.');
  }
  const uploadRaw = data.upload;
  let upload: SignedUploadUrl | undefined;
  if (isRecord(uploadRaw)) {
    upload = {
      uploadUrl: asString(uploadRaw.uploadUrl),
      expiresAt: asString(uploadRaw.expiresAt),
      requiredHeaders: asStringMap(uploadRaw.requiredHeaders)
        ? { ...asStringMap(uploadRaw.requiredHeaders) }
        : undefined,
    };
  }
  return {
    uploadRequestId: asString(data.uploadRequestId),
    completionToken: asString(data.completionToken),
    safeDisplayFilename: asString(data.safeDisplayFilename),
    upload,
  };
}

export function parseCvFileReceipt(data: unknown): ApplicantCvFileReceipt {
  if (!isRecord(data)) {
    throw new Error('CV file receipt must be an object.');
  }
  const scanRaw = asString(data.scanStatus);
  const statusRaw = asString(data.status);
  const scanStatus =
    scanRaw === 'PENDING' ||
    scanRaw === 'CLEAN' ||
    scanRaw === 'INFECTED' ||
    scanRaw === 'FAILED'
      ? scanRaw
      : undefined;
  const status =
    statusRaw === 'PENDING' ||
    statusRaw === 'ACTIVE' ||
    statusRaw === 'QUARANTINED' ||
    statusRaw === 'REJECTED' ||
    statusRaw === 'DELETED'
      ? statusRaw
      : undefined;
  return {
    fileId: asString(data.fileId),
    scanStatus,
    status,
  };
}

/** S-010: one-time upload grant from the local public backend. */
export async function requestCvUploadGrant(
  body: PublicCvUploadRequestWritable,
): Promise<PublicApiResult<ApplicantCvUploadGrant>> {
  return runPublicWrite({
    operationKey: 'job-application.cv-grant',
    invoke: async () => {
      const raw = await create({
        client: publicApiClient,
        body,
      });
      return interpretPublicClientResult(raw, parseCvUploadGrant, {
        requestedLocale: getActiveLocale(),
      });
    },
  });
}

export type DirectUploadResult =
  | Readonly<{ ok: true; status: number }>
  | Readonly<{
      ok: false;
      failureKind: Extract<PublicFailureKind, 'network-offline' | 'network-error' | 'server-error'>;
      status: number | null;
    }>;

/**
 * S-011: PUT bytes to the signed private object destination.
 * Not a public API multipart call. Never logs uploadUrl or tokens.
 */
export async function uploadToSignedPrivateDestination(options: {
  uploadUrl: string;
  requiredHeaders: Readonly<Record<string, string>>;
  body: Blob;
  fetchImpl?: typeof fetch;
}): Promise<DirectUploadResult> {
  const fetchImpl = options.fetchImpl ?? globalThis.fetch;
  if (!options.uploadUrl.trim()) {
    return Object.freeze({ ok: false, failureKind: 'server-error', status: null });
  }

  const headers = new Headers();
  for (const [key, value] of Object.entries(options.requiredHeaders)) {
    // Browsers ignore forbidden Content-Length; body size still matches declared bytes.
    if (key.toLowerCase() === 'content-length') continue;
    headers.set(key, value);
  }

  try {
    const response = await fetchImpl(options.uploadUrl, {
      method: 'PUT',
      headers,
      body: options.body,
      credentials: 'omit',
      mode: 'cors',
      cache: 'no-store',
    });
    if (!response.ok) {
      return Object.freeze({
        ok: false,
        failureKind: 'server-error',
        status: response.status,
      });
    }
    return Object.freeze({ ok: true, status: response.status });
  } catch {
    const offline = typeof navigator !== 'undefined' && !navigator.onLine;
    return Object.freeze({
      ok: false,
      failureKind: offline ? 'network-offline' : 'network-error',
      status: null,
    });
  }
}

/** S-012 / S-017: one-time completion contract; rejects duplicate complete for same grant. */
export async function completeCvUpload(options: {
  uploadRequestId: string;
  completionToken: string;
}): Promise<PublicApiResult<ApplicantCvFileReceipt>> {
  const uploadRequestId = options.uploadRequestId.trim();
  if (!beginCvCompletion(uploadRequestId)) {
    return Object.freeze({
      ok: false,
      failureKind: 'conflict',
      status: 409,
      error: null,
      meta: null,
      retryAfterSeconds: null,
      supportIds: Object.freeze({}),
      privateStateCleared: false,
    });
  }

  try {
    const result = await runPublicWrite({
      // Per-grant key so concurrent completes for different tickets do not coalesce (S-017).
      operationKey: `job-application.cv-complete:${uploadRequestId}`,
      invoke: async () => {
        const raw = await complete({
          client: publicApiClient,
          path: { id: uploadRequestId },
          body: { completionToken: options.completionToken },
        });
        return interpretPublicClientResult(raw, parseCvFileReceipt, {
          requestedLocale: getActiveLocale(),
        });
      },
    });
    finishCvCompletion(uploadRequestId, result.ok);
    return result;
  } catch (error) {
    finishCvCompletion(uploadRequestId, false);
    throw error;
  }
}

export type CvScanInterpretation = Readonly<{
  /** Usable for application attach only when CLEAN + ACTIVE (or CLEAN with ACTIVE). */
  usable: boolean;
  phase: 'scan-pending' | 'clean' | 'rejected' | 'error';
  scanStatus: ApplicantCvFileReceipt['scanStatus'];
  status: ApplicantCvFileReceipt['status'];
  fileId: string | undefined;
  /**
   * S-013: there is no public scan-status poll in OpenAPI.
   * The completion receipt is the only backend query surface for scan state.
   */
  publicPollAvailable: false;
}>;

/**
 * S-013: interpret scan/file status from the completion receipt (query, not invent poll).
 */
export function interpretCvScanReceipt(receipt: ApplicantCvFileReceipt): CvScanInterpretation {
  const trimmedId = receipt.fileId?.trim();
  const fileId = trimmedId && trimmedId.length > 0 ? trimmedId : undefined;
  const scanStatus = receipt.scanStatus;
  const status = receipt.status;

  if (scanStatus === 'CLEAN' && (status === 'ACTIVE' || status === undefined)) {
    return Object.freeze({
      usable: Boolean(fileId),
      phase: 'clean',
      scanStatus,
      status,
      fileId,
      publicPollAvailable: false,
    });
  }

  if (scanStatus === 'PENDING' || status === 'PENDING') {
    return Object.freeze({
      usable: false,
      phase: 'scan-pending',
      scanStatus: scanStatus ?? 'PENDING',
      status: status ?? 'PENDING',
      fileId,
      publicPollAvailable: false,
    });
  }

  if (scanStatus === 'INFECTED' || status === 'REJECTED' || status === 'QUARANTINED') {
    return Object.freeze({
      usable: false,
      phase: 'rejected',
      scanStatus,
      status,
      fileId,
      publicPollAvailable: false,
    });
  }

  return Object.freeze({
    usable: false,
    phase: 'error',
    scanStatus,
    status,
    fileId,
    publicPollAvailable: false,
  });
}

export type CvUploadPipelineSuccess = Readonly<{
  ok: true;
  safeDisplayFilename: string;
  interpretation: CvScanInterpretation;
}>;

export type CvUploadPipelineFailure = Readonly<{
  ok: false;
  stage: 'grant' | 'direct-upload' | 'complete' | 'contract' | 'duplicate-complete';
  failureKind?: PublicFailureKind;
  messageKey:
    | 'grant-failed'
    | 'direct-upload-failed'
    | 'complete-failed'
    | 'missing-grant-fields'
    | 'scan-not-usable'
    | 'duplicate-complete';
  interpretation?: CvScanInterpretation;
}>;

export type CvUploadPipelineResult = CvUploadPipelineSuccess | CvUploadPipelineFailure;

/**
 * Full local CV pipeline for a pre-validated file (S-010–S-013).
 * Completion token and signed URL live only in this stack frame — never draft/storage.
 */
export async function runCvUploadPipeline(options: {
  jobPostId: string;
  file: File;
  originalFilename: string;
  contentType: string;
  sizeBytes: number;
  captchaToken?: string;
  fetchImpl?: typeof fetch;
}): Promise<CvUploadPipelineResult> {
  const grantBody: PublicCvUploadRequestWritable = {
    jobPostId: options.jobPostId,
    originalFilename: options.originalFilename,
    contentType: options.contentType,
    sizeBytes: options.sizeBytes,
    ...(options.captchaToken ? { captchaToken: options.captchaToken } : {}),
  };

  const grantResult = await requestCvUploadGrant(grantBody);
  if (!grantResult.ok) {
    return Object.freeze({
      ok: false,
      stage: 'grant',
      failureKind: grantResult.failureKind,
      messageKey: 'grant-failed',
    });
  }

  const grant = grantResult.data;
  const uploadRequestId = grant.uploadRequestId?.trim();
  const completionToken = grant.completionToken?.trim();
  const uploadUrl = grant.upload?.uploadUrl?.trim();
  const requiredHeaders = grant.upload?.requiredHeaders ?? {};
  const displayFromGrant = grant.safeDisplayFilename?.trim();
  const safeDisplayFilename =
    displayFromGrant && displayFromGrant.length > 0
      ? displayFromGrant
      : options.originalFilename;

  if (!uploadRequestId || !completionToken || !uploadUrl) {
    return Object.freeze({
      ok: false,
      stage: 'contract',
      messageKey: 'missing-grant-fields',
    });
  }

  const putResult = await uploadToSignedPrivateDestination({
    uploadUrl,
    requiredHeaders,
    body: options.file,
    fetchImpl: options.fetchImpl,
  });

  if (!putResult.ok) {
    const uploadFailureKind = putResult.failureKind;
    return Object.freeze({
      ok: false,
      stage: 'direct-upload' as const,
      failureKind: uploadFailureKind,
      messageKey: 'direct-upload-failed' as const,
    });
  }

  // S-016/S-017: completionToken used once in this stack frame only — never returned to draft.
  const completeResult = await completeCvUpload({
    uploadRequestId,
    completionToken,
  });

  if (!completeResult.ok) {
    return Object.freeze({
      ok: false,
      stage: completeResult.failureKind === 'conflict' ? 'duplicate-complete' : 'complete',
      failureKind: completeResult.failureKind,
      messageKey:
        completeResult.failureKind === 'conflict' ? 'duplicate-complete' : 'complete-failed',
    });
  }

  const interpretation = interpretCvScanReceipt(completeResult.data);
  return Object.freeze({
    ok: true,
    safeDisplayFilename,
    interpretation,
  });
}
