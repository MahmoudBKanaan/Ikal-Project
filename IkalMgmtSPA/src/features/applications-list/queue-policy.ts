import type { ApplicationFilters } from "./model";

export const applicationQueuePolicy = Object.freeze({
  contactSource: "backend-full-current-contract-masked-immediately",
  fullDetailFetchForRows: false,
  jobFilter: "server-supported",
  statusFilter: "server-supported",
  shortlistState: "server-status-SHORTLISTED",
  textSearch: "unsupported-no-server-parameter",
  sorting: "unsupported-no-server-parameter",
  boundedResults: "blocked-unbounded-list-contract",
  cvIndicator: "unsupported-detail-only-cv-id",
});

export const applicationCvPolicy = Object.freeze({
  listFetchesCv: false,
  listFetchesFileStatus: false,
  scanPendingState: "blocked-no-list-file-status",
  rejectedState: "blocked-no-list-file-status",
  signedUrlInList: false,
  signedUrlPersistence: false,
  detailDownload: "on-demand-server-authorized-only",
});

let returnFilters: ApplicationFilters | null = null;

export function mayNavigateToApplicationDetail(input: {
  readonly applicationId: string;
  readonly effectivePermissions: ReadonlySet<string>;
  readonly detailRouteEnabled: boolean;
}): boolean {
  return (
    input.detailRouteEnabled &&
    input.effectivePermissions.has("recruitment.application.read") &&
    /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
      input.applicationId,
    )
  );
}

export function preserveApplicationReturnFilters(
  filters: ApplicationFilters,
): void {
  returnFilters = Object.freeze({ ...filters });
}

export function consumeApplicationReturnFilters(): ApplicationFilters | null {
  const filters = returnFilters;
  returnFilters = null;
  return filters;
}

export function clearApplicationReturnFilters(): void {
  returnFilters = null;
}
