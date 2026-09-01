import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import {
  requestAndOpenDownload,
  requestAndOpenDownloadInNewTab,
  SignedDownloadExpiredError,
} from "./download";
import { resolveFileDisplayState } from "./file-state";
import { FileStateIndicator } from "./FileStateIndicator";
import { isFileWorkflowEnabled } from "./file-workflow-gate";

describe("file lifecycle", () => {
  it.each([
    [{ clientPhase: "uploading" as const }, "uploading"],
    [{ clientPhase: "completing" as const }, "completing"],
    [
      { scanStatus: "PENDING" as const, status: "PENDING" as const },
      "scan-pending",
    ],
    [
      { scanStatus: "CLEAN" as const, status: "ACTIVE" as const },
      "clean-active",
    ],
    [
      { scanStatus: "INFECTED" as const, status: "REJECTED" as const },
      "rejected",
    ],
    [
      { scanStatus: "FAILED" as const, status: "QUARANTINED" as const },
      "failed",
    ],
    [
      { scanStatus: "CLEAN" as const, status: "DELETED" as const },
      "deactivated",
    ],
  ])("maps backend/client state %o to %s", (input, expected) => {
    expect(resolveFileDisplayState(input)).toBe(expected);
  });

  it("announces a textual state", () => {
    render(<FileStateIndicator state="scan-pending" />);
    expect(screen.getByRole("status")).toHaveTextContent(
      "Security scan pending",
    );
  });
});

describe("signed downloads", () => {
  it("requests from the backend on demand and does not return the URL", async () => {
    const requestSignedDownload = vi.fn().mockResolvedValue({
      downloadUrl: "https://private.invalid/one-time",
      expiresAt: "2030-01-01T00:00:00Z",
    });
    const openDownload = vi.fn();
    await requestAndOpenDownload("file-1", {
      requestSignedDownload,
      openDownload,
      now: () => Date.parse("2029-01-01T00:00:00Z"),
    });
    expect(requestSignedDownload).toHaveBeenCalledWith("file-1");
    expect(openDownload).toHaveBeenCalledWith(
      "https://private.invalid/one-time",
    );
  });

  it("rejects expired grants so retry obtains a new backend grant", async () => {
    const requestSignedDownload = vi
      .fn()
      .mockResolvedValueOnce({
        downloadUrl: "https://private.invalid/expired",
        expiresAt: "2028-01-01T00:00:00Z",
      })
      .mockResolvedValueOnce({
        downloadUrl: "https://private.invalid/fresh",
        expiresAt: "2030-01-01T00:00:00Z",
      });
    const openDownload = vi.fn();
    const dependencies = {
      requestSignedDownload,
      openDownload,
      now: () => Date.parse("2029-01-01T00:00:00Z"),
    };
    await expect(
      requestAndOpenDownload("file-1", dependencies),
    ).rejects.toBeInstanceOf(SignedDownloadExpiredError);
    await requestAndOpenDownload("file-1", dependencies);
    expect(requestSignedDownload).toHaveBeenCalledTimes(2);
    expect(openDownload).toHaveBeenCalledWith("https://private.invalid/fresh");
  });

  it("reserves a tab before awaiting the signed URL and then navigates it", async () => {
    let resolveGrant!: (grant: {
      downloadUrl: string;
      expiresAt: string;
    }) => void;
    const grantPromise = new Promise<{
      downloadUrl: string;
      expiresAt: string;
    }>((resolve) => {
      resolveGrant = resolve;
    });
    const replace = vi.fn();
    const reservedWindow = {
      closed: false,
      opener: {} as unknown,
      location: { replace },
      close: vi.fn(),
    };
    const reserveWindow = vi.fn(() => reservedWindow);
    const requestSignedDownload = vi.fn(() => grantPromise);

    const opening = requestAndOpenDownloadInNewTab("file-1", {
      reserveWindow,
      requestSignedDownload,
      now: () => Date.parse("2029-01-01T00:00:00Z"),
    });

    expect(reserveWindow).toHaveBeenCalledOnce();
    expect(requestSignedDownload).toHaveBeenCalledWith("file-1");
    expect(replace).not.toHaveBeenCalled();
    expect(reservedWindow.opener).toBeNull();

    resolveGrant({
      downloadUrl: "https://private.invalid/one-time",
      expiresAt: "2030-01-01T00:00:00Z",
    });
    await opening;

    expect(replace).toHaveBeenCalledWith("https://private.invalid/one-time");
    expect(reservedWindow.close).not.toHaveBeenCalled();
  });

  it("closes the reserved tab when the signed-link request fails", async () => {
    const reservedWindow = {
      closed: false,
      opener: {} as unknown,
      location: { replace: vi.fn() },
      close: vi.fn(),
    };

    await expect(
      requestAndOpenDownloadInNewTab("file-1", {
        reserveWindow: () => reservedWindow,
        requestSignedDownload: () => Promise.reject(new Error("network")),
      }),
    ).rejects.toThrow("network");

    expect(reservedWindow.close).toHaveBeenCalledOnce();
    expect(reservedWindow.location.replace).not.toHaveBeenCalled();
  });
});

describe("production file workflow gate", () => {
  it("requires signing and scanning adapters in production", () => {
    expect(
      isFileWorkflowEnabled("production", {
        objectStorageSigningReady: true,
        malwareScanningReady: false,
      }),
    ).toBe(false);
    expect(
      isFileWorkflowEnabled("production", {
        objectStorageSigningReady: true,
        malwareScanningReady: true,
      }),
    ).toBe(true);
  });
});
