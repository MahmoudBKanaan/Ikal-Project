/**
 * S-016 / S-017: Ephemeral grant lifecycle guards (memory only).
 * Never persist completion tokens or signed URLs to draft/storage.
 */

const consumedUploadRequestIds = new Set<string>();
const inFlightUploadRequestIds = new Set<string>();

/** Max remembered ids to avoid unbounded growth in long SPA sessions. */
const MAX_REMEMBERED = 32;

function remember(set: Set<string>, id: string): void {
  set.add(id);
  if (set.size > MAX_REMEMBERED) {
    const first = set.values().next().value;
    if (first !== undefined) set.delete(first);
  }
}

/** S-017: block a second complete for the same one-time upload request id. */
export function beginCvCompletion(uploadRequestId: string): boolean {
  const id = uploadRequestId.trim();
  if (!id) return false;
  if (consumedUploadRequestIds.has(id) || inFlightUploadRequestIds.has(id)) {
    return false;
  }
  remember(inFlightUploadRequestIds, id);
  return true;
}

export function finishCvCompletion(uploadRequestId: string, success: boolean): void {
  const id = uploadRequestId.trim();
  inFlightUploadRequestIds.delete(id);
  if (success) {
    remember(consumedUploadRequestIds, id);
  }
}

export function wasCvCompletionConsumed(uploadRequestId: string): boolean {
  return consumedUploadRequestIds.has(uploadRequestId.trim());
}

/**
 * S-016: drop any in-memory grant tracking when the user removes/replaces a CV.
 * Tokens/URLs are never stored here — only completion id guards.
 */
export function discardEphemeralGrantState(): void {
  inFlightUploadRequestIds.clear();
  // Keep consumed ids so a leaked token cannot be re-completed in-session.
}

/** Test helper. */
export function resetCvGrantLifecycleForTests(): void {
  consumedUploadRequestIds.clear();
  inFlightUploadRequestIds.clear();
}

/** Fields that must never be retained on remove/replace (S-016). */
export const CV_EPHEMERAL_GRANT_FIELDS = [
  'completionToken',
  'uploadUrl',
  'uploadRequestId',
  'requiredHeaders',
  'signedUrl',
] as const;

export type ClearedCvAttachment = Readonly<{
  cvFileName: '';
  cvFileId: '';
  cvScanStatus: '';
  cvAssetStatus: '';
}>;

/** S-016: draft patch that clears CV attachment without grant artifacts. */
export function clearedCvAttachment(): ClearedCvAttachment {
  return Object.freeze({
    cvFileName: '',
    cvFileId: '',
    cvScanStatus: '',
    cvAssetStatus: '',
  });
}
