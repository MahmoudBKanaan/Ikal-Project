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

export class DownloadWindowUnavailableError extends Error {
  override readonly name = "DownloadWindowUnavailableError";
}

export interface ReservedDownloadWindow {
  readonly closed: boolean;
  opener: unknown;
  readonly location: {
    replace(url: string): void;
  };
  close(): void;
}

export interface NewTabDownloadDependencies {
  /** Must run synchronously in the originating click handler. */
  readonly reserveWindow: () => ReservedDownloadWindow | null;
  /** Must call the authenticated backend endpoint; sensitive purposes are audited there. */
  readonly requestSignedDownload: (
    fileId: string,
  ) => Promise<SignedDownloadGrant>;
  readonly now?: () => number;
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

/**
 * Reserves a tab while browser user activation is still available, then navigates
 * that tab after the asynchronous signed-link request completes.
 */
export async function requestAndOpenDownloadInNewTab(
  fileId: string,
  dependencies: NewTabDownloadDependencies,
): Promise<void> {
  const reservedWindow = dependencies.reserveWindow();
  if (reservedWindow === null) {
    throw new DownloadWindowUnavailableError(
      "The browser did not allow an attachment window to open",
    );
  }

  reservedWindow.opener = null;
  try {
    await requestAndOpenDownload(fileId, {
      requestSignedDownload: dependencies.requestSignedDownload,
      ...(dependencies.now === undefined ? {} : { now: dependencies.now }),
      openDownload: (url) => {
        if (reservedWindow.closed) {
          throw new DownloadWindowUnavailableError(
            "The attachment window was closed before the download was ready",
          );
        }
        reservedWindow.location.replace(url);
      },
    });
  } catch (error) {
    if (!reservedWindow.closed) reservedWindow.close();
    throw error;
  }
}
