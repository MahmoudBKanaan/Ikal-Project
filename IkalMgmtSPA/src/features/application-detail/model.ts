import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";

export const applicationDetailPermissions = Object.freeze({
  read: "recruitment.application.read",
  manage: "recruitment.manage",
});

export function applicationDetailAccess(permissions: ReadonlySet<string>) {
  const mayRead = permissions.has(applicationDetailPermissions.read);
  return Object.freeze({
    mayRead,
    mayChangeStatus: permissions.has(applicationDetailPermissions.manage),
    mayRequestCvDownload: mayRead,
  });
}

export const applicationStatuses = [
  "SUBMITTED",
  "UNDER_REVIEW",
  "SHORTLISTED",
  "INTERVIEW",
  "ACCEPTED",
  "REJECTED",
  "WITHDRAWN",
] as const;
export type ApplicationStatus = (typeof applicationStatuses)[number];

export interface ApplicationDetailViewModel {
  readonly id: string;
  readonly jobPostId: string;
  readonly applicantName: string;
  readonly applicantEmail: string;
  readonly applicantPhone: string;
  readonly cvFileId: string;
  readonly coverLetter: string;
  readonly status: ApplicationStatus;
  readonly submittedAt: UtcInstant;
}

export function adaptApplicationDetail(
  value: unknown,
): ApplicationDetailViewModel {
  if (!record(value)) throw new Error("Invalid application detail");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    jobPostId: uuid(value["jobPostId"], "jobPostId"),
    applicantName: text(value["applicantName"], "applicantName"),
    applicantEmail: text(value["applicantEmail"], "applicantEmail"),
    applicantPhone: text(value["applicantPhone"], "applicantPhone"),
    cvFileId: uuid(value["cvFileId"], "cvFileId"),
    coverLetter: text(value["coverLetter"], "coverLetter"),
    status: enumValue(value["status"], applicationStatuses, "status"),
    submittedAt: parseUtcInstant(value["submittedAt"]),
  });
}

export function applicationDetailQueryKey(
  scope: CurrentScope,
  applicationId: string,
) {
  return [
    "recruitment",
    "application-detail",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    applicationId,
  ] as const;
}

export const applicationDetailContract = Object.freeze({
  restrictedDetail: true,
  jobIdentifier: true,
  jobSummary: false,
  coverLetter: true,
  cvFileId: true,
  cvScanState: false,
  statusMutation: true,
  statusHistory: false,
  internalNotes: false,
  auditInformation: false,
  detailReadIsServerAudited: true,
  cvDownloadIsServerAudited: true,
  statusChangeIsServerAudited: true,
  statusReasonOrNotes: false,
  statusNotificationTriggered: true,
  statusNotificationResult: false,
  reply: false,
  interviewScheduling: false,
  optimisticVersion: false,
  downloadAuthorization:
    "authenticated-plus-purpose-aware-recruitment.application.read",
});

export const applicationDetailPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  detailAllowedInUrl: false,
  opaqueApplicationIdOnlyInUrl: true,
  payloadsAllowedInLogsOrAnalytics: false,
  screenshotsMayContainRealApplicantData: false,
  realApplicantDataInFixtures: false,
  signedUrlPersistenceAllowed: false,
  clearOnLogoutOrScopeChange: true,
  clearOnPermissionLossOrTerminalSessionFailure: true,
  prefetchAllowed: false,
  browserStorageAllowed: false,
});

export const applicationDetailSections = Object.freeze({
  applicantDetail: "available",
  jobSummary: "contract-required",
  coverLetter: "available",
  statusTimeline: "contract-required",
  internalNotes: "policy-and-contract-required",
  auditInformation: "contract-required",
} as const);

export interface ApplicationStatusChangeRequest {
  readonly status: ApplicationStatus;
}

export interface ApplicationStatusChangeResult {
  readonly applicationId: string;
  readonly status: ApplicationStatus;
  readonly changedAt: UtcInstant;
}

export const applicationStatusChangePolicy = Object.freeze({
  confirmationRequired: true,
  reasonSupportedByBackend: false,
  notesSupportedByBackend: false,
  notificationTriggeredByBackend: true,
  notificationResultReturned: false,
  automaticRetryAllowed: false,
});

export function createApplicationStatusChangeRequest(
  status: unknown,
): ApplicationStatusChangeRequest {
  return Object.freeze({
    status: enumValue(status, applicationStatuses, "status"),
  });
}

export function adaptApplicationStatusChangeResult(
  value: unknown,
): ApplicationStatusChangeResult {
  if (!record(value)) throw new Error("Invalid application status result");
  return Object.freeze({
    applicationId: uuid(value["applicationId"], "applicationId"),
    status: enumValue(value["status"], applicationStatuses, "status"),
    changedAt: parseUtcInstant(value["changedAt"]),
  });
}

export type CvDownloadAvailability =
  | "available"
  | "scan-pending"
  | "scan-rejected"
  | "scan-failed"
  | "deactivated"
  | "permission-limited"
  | "unavailable";

export function cvDownloadAvailabilityFromFailure(input: {
  readonly status?: number;
  readonly code?: string;
}): CvDownloadAvailability {
  if (input.status === 403) return "permission-limited";
  if (input.status === 404) return "deactivated";
  if (input.code === "upload.file.scan_pending") return "scan-pending";
  if (input.code === "upload.file.scan_failed") return "scan-failed";
  if (input.code === "upload.file.rejected") return "scan-rejected";
  return "unavailable";
}

export const applicationDetailDisplayPolicy = Object.freeze({
  directionSource: "locale-and-backend-meta",
  bidiIsolation: true,
  timeZone: "Asia/Riyadh",
  currency: "not-applicable-no-money-field",
});

export type ApplicationDetailState =
  | { readonly kind: "loading" }
  | { readonly kind: "empty" }
  | { readonly kind: "filtered-empty" }
  | { readonly kind: "permission-limited" }
  | { readonly kind: "validation" }
  | { readonly kind: "conflict" }
  | { readonly kind: "rate-limited" }
  | { readonly kind: "integration-error" }
  | { readonly kind: "offline" }
  | { readonly kind: "disabled" }
  | { readonly kind: "submitting" }
  | { readonly kind: "not-found" }
  | {
      readonly kind: "success";
      readonly application: ApplicationDetailViewModel;
      readonly canChangeStatus: boolean;
      readonly canDownloadCv: boolean;
    };

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function text(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new Error(`Invalid ${field}`);
  return value;
}

function uuid(value: unknown, field: string): string {
  const result = text(value, field);
  if (
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
      result,
    )
  )
    throw new Error(`Invalid ${field}`);
  return result;
}

function enumValue<T extends string>(
  value: unknown,
  allowed: readonly T[],
  field: string,
): T {
  if (typeof value !== "string" || !allowed.includes(value as T))
    throw new Error(`Invalid ${field}`);
  return value as T;
}
