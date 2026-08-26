import type { SignedDownloadGrant } from "@shared/files/download";

export type ExportJobStatus =
  "QUEUED" | "RUNNING" | "READY" | "FAILED" | "EXPIRED";

export interface ExportJob {
  readonly id: string;
  readonly status: ExportJobStatus;
  readonly expiresAt: string;
}

export type BoundedExportSelection =
  | {
      readonly kind: "filtered";
      readonly filters: Readonly<Record<string, string | number | boolean>>;
      readonly maximumRows: number;
    }
  | {
      readonly kind: "selected";
      readonly resourceIds: readonly string[];
      readonly maximumRows: number;
    };

export type ExportWorkflowState =
  | { readonly phase: "requesting" }
  | {
      readonly phase: "polling";
      readonly attempt: number;
      readonly status: ExportJobStatus;
    }
  | { readonly phase: "downloading" }
  | { readonly phase: "complete" };

export interface ExportWorkflowDependencies {
  readonly requestExport: (
    selection: BoundedExportSelection,
  ) => Promise<ExportJob>;
  readonly readExport: (exportId: string) => Promise<ExportJob>;
  /** This authenticated call records the user and purpose before issuing a URL. */
  readonly requestAuditedDownload: (
    exportId: string,
  ) => Promise<SignedDownloadGrant>;
  readonly openDownload: (url: string) => void;
  readonly onState?: (state: ExportWorkflowState) => void;
  readonly now?: () => number;
  readonly sleep?: (milliseconds: number) => Promise<void>;
  readonly pollIntervalMs?: number;
  readonly maximumPollAttempts?: number;
}

export class ExportPolicyError extends Error {
  override readonly name = "ExportPolicyError";
}

export class ExportTerminalError extends Error {
  override readonly name = "ExportTerminalError";
}

export function assertBoundedExport(selection: BoundedExportSelection): void {
  if (
    !Number.isInteger(selection.maximumRows) ||
    selection.maximumRows < 1 ||
    selection.maximumRows > 10_000
  ) {
    throw new ExportPolicyError("Export row bound must be between 1 and 10000");
  }
  if (selection.kind === "selected" && selection.resourceIds.length === 0) {
    throw new ExportPolicyError("An unrestricted list export is prohibited");
  }
  if (
    selection.kind === "filtered" &&
    Object.keys(selection.filters).length === 0
  ) {
    throw new ExportPolicyError("An unrestricted list export is prohibited");
  }
}

export async function runBoundedExportWorkflow(
  selection: BoundedExportSelection,
  dependencies: ExportWorkflowDependencies,
): Promise<void> {
  assertBoundedExport(selection);
  const emit = dependencies.onState ?? (() => undefined);
  emit(Object.freeze({ phase: "requesting" }));
  const job = await dependencies.requestExport(selection);
  await finishExportJob(job, dependencies);
}

export async function resumeBoundedExportWorkflow(
  exportId: string,
  dependencies: Omit<ExportWorkflowDependencies, "requestExport">,
): Promise<void> {
  if (exportId.trim().length === 0)
    throw new ExportPolicyError("Export ID is required");
  const job = await dependencies.readExport(exportId);
  await finishExportJob(job, dependencies);
}

async function finishExportJob(
  initialJob: ExportJob,
  dependencies: Omit<ExportWorkflowDependencies, "requestExport">,
): Promise<void> {
  const emit = dependencies.onState ?? (() => undefined);
  const now = dependencies.now ?? Date.now;
  const sleep =
    dependencies.sleep ??
    ((milliseconds: number) =>
      new Promise<void>((resolve) => {
        setTimeout(resolve, milliseconds);
      }));
  let job = initialJob;
  const maximumAttempts = dependencies.maximumPollAttempts ?? 30;
  for (let attempt = 1; attempt <= maximumAttempts; attempt += 1) {
    const expiry = Date.parse(job.expiresAt);
    if (!Number.isFinite(expiry) || expiry <= now()) {
      throw new ExportTerminalError("Export expired");
    }
    if (job.status === "FAILED" || job.status === "EXPIRED") {
      throw new ExportTerminalError(`Export ${job.status.toLowerCase()}`);
    }
    if (job.status === "READY") {
      emit(Object.freeze({ phase: "downloading" }));
      const grant = await dependencies.requestAuditedDownload(job.id);
      const grantExpiry = Date.parse(grant.expiresAt);
      if (!Number.isFinite(grantExpiry) || grantExpiry <= now()) {
        throw new ExportTerminalError("Audited download grant expired");
      }
      dependencies.openDownload(grant.downloadUrl);
      emit(Object.freeze({ phase: "complete" }));
      return;
    }
    emit(Object.freeze({ phase: "polling", attempt, status: job.status }));
    if (attempt === maximumAttempts) break;
    await sleep(dependencies.pollIntervalMs ?? 1_000);
    job = await dependencies.readExport(job.id);
  }
  throw new ExportTerminalError("Export polling limit reached");
}
