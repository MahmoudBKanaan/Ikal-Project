export interface FileWorkflowCapabilities {
  readonly objectStorageSigningReady: boolean;
  readonly malwareScanningReady: boolean;
}

export function isFileWorkflowEnabled(
  environment: "local" | "dev" | "staging" | "production",
  capabilities: FileWorkflowCapabilities,
): boolean {
  return (
    environment !== "production" ||
    (capabilities.objectStorageSigningReady &&
      capabilities.malwareScanningReady)
  );
}
