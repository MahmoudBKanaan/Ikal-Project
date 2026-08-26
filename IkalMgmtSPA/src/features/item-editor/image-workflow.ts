import {
  executeCompleteUploadLifecycle,
  type CompleteUploadLifecycleDependencies,
  type FileLifecycleReceipt,
} from "@shared/files/upload-flow";
import type { FileDisplayState } from "@shared/files/file-state";

export interface MenuImageUploadRequest {
  readonly originalFilename: string;
  readonly contentType: string;
  readonly sizeBytes: number;
  readonly purpose: "MENU_IMAGE";
}

export interface MenuImageReceipt {
  readonly id: string;
  readonly scanStatus: "PENDING" | "CLEAN" | "INFECTED" | "FAILED";
  readonly status:
    "PENDING" | "ACTIVE" | "REJECTED" | "QUARANTINED" | "DELETED";
}

export async function replaceMenuItemImage(
  file: File,
  previousFileId: string | null,
  dependencies: Omit<
    CompleteUploadLifecycleDependencies<MenuImageUploadRequest>,
    "completeUpload" | "readFileStatus" | "onState"
  > & {
    readonly completeUpload: (
      uploadRequestId: string,
      completionToken: string | undefined,
    ) => Promise<MenuImageReceipt>;
    readonly readFileStatus: (fileId: string) => Promise<MenuImageReceipt>;
    readonly attachImage: (fileId: string) => Promise<void>;
    readonly deactivateFile: (fileId: string) => Promise<void>;
    readonly onState: (state: FileDisplayState) => void;
  },
): Promise<MenuImageReceipt> {
  const receipt = await executeCompleteUploadLifecycle(
    {
      originalFilename: file.name,
      contentType: file.type,
      sizeBytes: file.size,
      purpose: "MENU_IMAGE",
    },
    file,
    {
      ...dependencies,
      completeUpload: async (requestId, completionToken) => {
        return toLifecycleReceipt(
          await dependencies.completeUpload(requestId, completionToken),
        );
      },
      readFileStatus: async (fileId) =>
        toLifecycleReceipt(await dependencies.readFileStatus(fileId)),
      onState: (state) => {
        switch (state.phase) {
          case "ticket":
          case "upload":
            dependencies.onState("uploading");
            break;
          case "completion":
            dependencies.onState("completing");
            break;
          case "scan":
            dependencies.onState("scan-pending");
            break;
          case "active":
            dependencies.onState("clean-active");
            break;
          case "rejected":
            dependencies.onState("rejected");
            break;
        }
      },
    },
  );
  await dependencies.attachImage(receipt.fileId);
  if (previousFileId !== null && previousFileId !== receipt.fileId) {
    await dependencies.deactivateFile(previousFileId);
  }
  return {
    id: receipt.fileId,
    scanStatus: receipt.scanStatus,
    status: receipt.status,
  };
}

function toLifecycleReceipt(receipt: MenuImageReceipt): FileLifecycleReceipt {
  return Object.freeze({
    fileId: receipt.id,
    scanStatus: receipt.scanStatus,
    status: receipt.status,
  });
}
