import {
  executeUploadFlow,
  type UploadFlowDependencies,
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
  dependencies: UploadFlowDependencies<
    MenuImageUploadRequest,
    MenuImageReceipt
  > & {
    readonly attachImage: (fileId: string) => Promise<void>;
    readonly deactivateFile: (fileId: string) => Promise<void>;
    readonly onState: (state: FileDisplayState) => void;
  },
): Promise<MenuImageReceipt> {
  dependencies.onState("uploading");
  const receipt = await executeUploadFlow(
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
        dependencies.onState("completing");
        return dependencies.completeUpload(requestId, completionToken);
      },
    },
  );
  dependencies.onState("scan-pending");
  if (receipt.scanStatus === "CLEAN" && receipt.status === "ACTIVE") {
    dependencies.onState("clean-active");
    await dependencies.attachImage(receipt.id);
    if (previousFileId !== null && previousFileId !== receipt.id) {
      await dependencies.deactivateFile(previousFileId);
    }
  }
  return receipt;
}
