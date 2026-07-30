export type FileScanStatus = "PENDING" | "CLEAN" | "INFECTED" | "FAILED";
export type FileStatus =
  "PENDING" | "ACTIVE" | "REJECTED" | "QUARANTINED" | "DELETED";

export type FileDisplayState =
  | "uploading"
  | "completing"
  | "scan-pending"
  | "clean-active"
  | "rejected"
  | "failed"
  | "deactivated";

export function resolveFileDisplayState(input: {
  readonly clientPhase?: "uploading" | "completing";
  readonly scanStatus?: FileScanStatus;
  readonly status?: FileStatus;
}): FileDisplayState {
  if (input.clientPhase) return input.clientPhase;
  if (input.status === "DELETED") return "deactivated";
  if (input.scanStatus === "INFECTED" || input.status === "REJECTED") {
    return "rejected";
  }
  if (input.scanStatus === "FAILED" || input.status === "QUARANTINED") {
    return "failed";
  }
  if (input.scanStatus === "CLEAN" && input.status === "ACTIVE") {
    return "clean-active";
  }
  return "scan-pending";
}

export const fileStateLabels: Readonly<Record<FileDisplayState, string>> = {
  uploading: "Uploading",
  completing: "Completing upload",
  "scan-pending": "Security scan pending",
  "clean-active": "Ready",
  rejected: "Rejected",
  failed: "Scan failed",
  deactivated: "Deactivated",
};
