export interface SignedDownloadGrant {
  readonly downloadUrl: string;
  readonly expiresAt: string;
}

export interface DownloadDependencies {
  /** Must call the authenticated backend endpoint; sensitive purposes are audited there. */
  readonly requestSignedDownload: (
    fileId: string,
  ) => Promise<SignedDownloadGrant>;
  readonly openDownload: (url: string) => void;
  readonly now?: () => number;
}

export class SignedDownloadExpiredError extends Error {
  override readonly name = "SignedDownloadExpiredError";
}

/**
 * Requests a fresh grant for each user action and consumes it immediately.
 * The signed URL is deliberately neither returned nor cached.
 */
export async function requestAndOpenDownload(
  fileId: string,
  dependencies: DownloadDependencies,
): Promise<void> {
  const grant = await dependencies.requestSignedDownload(fileId);
  const now = dependencies.now?.() ?? Date.now();
  const expiry = Date.parse(grant.expiresAt);
  if (!Number.isFinite(expiry) || expiry <= now) {
    throw new SignedDownloadExpiredError(
      "Download link expired; request a new link",
    );
  }
  dependencies.openDownload(grant.downloadUrl);
}
