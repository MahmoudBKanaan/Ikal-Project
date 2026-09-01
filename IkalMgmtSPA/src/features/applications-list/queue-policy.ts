import type { ApplicationFilters } from "./model";
import { Permission } from "@shared/permissions/permission-catalogue";
import { isCanonicalPostgresUuid } from "@shared/api/adapters/postgres-uuid";

export const applicationQueuePolicy = Object.freeze({
  contactSource: "backend-masked-projection",
  fullDetailFetchForRows: false,
  jobFilter: "server-supported",
  statusFilter: "server-supported",
  cvFilter: "server-supported",
  interviewFilter: "server-supported",
  shortlistState: "server-status-SHORTLISTED",
  textSearch: "unsupported-no-server-parameter",
  sorting: "server-allowlist-submittedAt-status-applicantName",
  stableSortTiebreaker: "id-desc",
  boundedResults: "server-page-max-100",
  cvIndicator: "cvPresent-and-safe-scan-state",
});

export const applicationCvPolicy = Object.freeze({
  listFetchesCv: false,
  listFetchesFileStatus: false,
  scanPendingState: "server-cvScanStatus-PENDING",
  rejectedState: "server-cvScanStatus-REJECTED",
  signedUrlInList: false,
  signedUrlPersistence: false,
  detailDownload: "on-demand-server-authorized-only",
});

let returnFilters: ApplicationFilters | null = null;

export function mayUseApplicationDetailRoute(input: {
  readonly effectivePermissions: ReadonlySet<string>;
  readonly detailRouteEnabled: boolean;
}): boolean {
  return (
    input.detailRouteEnabled &&
    input.effectivePermissions.has(Permission.RecruitmentApplicationRead)
  );
}

export function mayNavigateToApplicationDetail(input: {
  readonly applicationId: string;
  readonly effectivePermissions: ReadonlySet<string>;
  readonly detailRouteEnabled: boolean;
}): boolean {
  return (
    mayUseApplicationDetailRoute(input) &&
    isCanonicalPostgresUuid(input.applicationId)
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
