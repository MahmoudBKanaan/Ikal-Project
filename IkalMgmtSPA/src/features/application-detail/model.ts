import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import {
  resolveFileDisplayState,
  type FileDisplayState,
  type FileScanStatus,
  type FileStatus,
} from "@shared/files/file-state";

export const applicationDetailPermissions = Object.freeze({
  read: Permission.RecruitmentApplicationRead,
  manage: Permission.RecruitmentApplicationManage,
  sensitiveRead: Permission.RecruitmentApplicationSensitiveRead,
  notesWrite: Permission.RecruitmentManage,
  fileDownload: Permission.FileSensitiveDownload,
  fileManage: Permission.FileManage,
});

export const applicationDetailSectionIds = [
  "identity",
  "answers",
  "cv",
  "notes",
  "interviews",
  "timeline",
  "communication",
] as const;
export type ApplicationDetailSectionId =
  (typeof applicationDetailSectionIds)[number];

export function applicationDetailAccess(permissions: ReadonlySet<string>) {
  const mayRead = permissions.has(applicationDetailPermissions.read);
  const mayReadSensitive = permissions.has(
    applicationDetailPermissions.sensitiveRead,
  );
  const mayManageApplication = permissions.has(
    applicationDetailPermissions.manage,
  );
  const mayWriteNotes = permissions.has(
    applicationDetailPermissions.notesWrite,
  );
  const mayInvokeFileDownload =
    permissions.has(applicationDetailPermissions.fileDownload) ||
    permissions.has(applicationDetailPermissions.fileManage);
  return Object.freeze({
    mayRead,
    mayReadSensitive,
    mayReadIdentity: mayRead && mayReadSensitive,
    mayReadAnswers: mayRead && mayReadSensitive,
    mayReadCv: mayRead && mayReadSensitive,
    mayChangeStatus: mayManageApplication,
    mayRequestCvDownload: mayRead && mayInvokeFileDownload,
    mayReadNotes: mayRead || mayWriteNotes,
    mayWriteNotes,
    mayReadInterviews: mayManageApplication,
    mayScheduleInterview: mayManageApplication,
    mayUpdateInterview: mayManageApplication,
    mayCommunicate: mayManageApplication,
    mayReadTimeline: mayRead,
  });
}
export type ApplicationDetailAccess = ReturnType<
  typeof applicationDetailAccess
>;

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

/** Mirrors backend `JobApplication.allowedTargets`; the server remains authority. */
export const applicationStatusTransitions = Object.freeze({
  SUBMITTED: ["UNDER_REVIEW", "WITHDRAWN"],
  UNDER_REVIEW: ["SHORTLISTED", "REJECTED", "WITHDRAWN"],
  SHORTLISTED: ["INTERVIEW", "REJECTED", "WITHDRAWN"],
  INTERVIEW: ["ACCEPTED", "REJECTED", "WITHDRAWN"],
  ACCEPTED: [],
  REJECTED: [],
  WITHDRAWN: [],
} as const satisfies Record<ApplicationStatus, readonly ApplicationStatus[]>);

export function allowedApplicationStatusTargets(
  current: ApplicationStatus,
): readonly ApplicationStatus[] {
  return applicationStatusTransitions[current];
}

export const applicantVisibleNotificationStatuses = Object.freeze([
  "SHORTLISTED",
  "INTERVIEW",
  "ACCEPTED",
  "REJECTED",
] as const satisfies readonly ApplicationStatus[]);

export function statusChangeNotifiesApplicant(
  status: ApplicationStatus,
): boolean {
  return (applicantVisibleNotificationStatuses as readonly string[]).includes(
    status,
  );
}

export interface ApplicationDetailViewModel {
  readonly id: string;
  readonly jobPostId: string;
  readonly applicantName: string;
  readonly applicantEmail: string;
  readonly applicantPhone: string;
  readonly cvFileId: string | null;
  readonly coverLetter: string | null;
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
    cvFileId: optionalUuid(value["cvFileId"], "cvFileId"),
    coverLetter: optionalText(value["coverLetter"], "coverLetter"),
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

export function applicationNotesQueryKey(
  scope: CurrentScope,
  applicationId: string,
) {
  return [...applicationDetailQueryKey(scope, applicationId), "notes"] as const;
}

export function applicationInterviewsQueryKey(
  scope: CurrentScope,
  applicationId: string,
) {
  return [
    ...applicationDetailQueryKey(scope, applicationId),
    "interviews",
  ] as const;
}

export const applicationDetailOperations = Object.freeze({
  detail: "getRecruitmentApplication",
  notes: "applicationNotes",
  createNote: "createApplicationNote",
  interviews: "listApplicationInterviews",
  createInterview: "createApplicationInterview",
  updateInterview: "updateApplicationInterview",
  communicate: "sendApplicantCommunication",
  changeStatus: "changeRecruitmentApplicationStatus",
  cvScan: "getFileScanStatus",
  cvDownload: "createFileDownloadUrl",
} as const);

export const applicationDetailContract = Object.freeze({
  restrictedDetail: true,
  jobIdentifier: true,
  jobSummary: false,
  coverLetter: true,
  cvFileId: true,
  cvScanState: true,
  statusMutation: true,
  statusHistory: false,
  internalNotes: true,
  auditInformation: false,
  detailReadIsServerAudited: true,
  cvDownloadIsServerAudited: true,
  statusChangeIsServerAudited: true,
  statusReasonOrNotes: false,
  statusNotificationTriggered: true,
  statusNotificationResult: false,
  reply: true,
  interviewScheduling: true,
  interviewUpdate: true,
  optimisticVersion: false,
  questionAnswersProjection: false,
  communicationListProjection: false,
  downloadAuthorization:
    "authenticated-plus-purpose-aware-recruitment.application.read",
  downloadEndpointPermissions: Object.freeze([
    Permission.FileSensitiveDownload,
    Permission.FileManage,
  ]),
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
  crossScopeExistenceDisclosure: false,
  concealedNotFound: true,
});

export const applicationDetailSections = Object.freeze({
  identity: "separately-permissioned",
  answers: "separately-permissioned",
  cv: "separately-permissioned",
  notes: "separately-permissioned",
  interviews: "separately-permissioned",
  timeline: "separately-permissioned",
  communication: "separately-permissioned",
  applicantDetail: "available",
  jobSummary: "contract-required",
  coverLetter: "available",
  statusTimeline: "current-status-only",
  internalNotes: "available",
  interviewScheduling: "available",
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
  applicantVisibleStatuses: applicantVisibleNotificationStatuses,
  frontendMustNotClaimDelivery: true,
});

export const applicationCommunicationPolicy = Object.freeze({
  channels: ["EMAIL", "SMS", "WHATSAPP"] as const,
  listProjection: false,
  queuedIsNotDelivered: true,
  deliveryOwnedByBackend: true,
  confirmationRequired: true,
});

export const applicationInterviewPolicy = Object.freeze({
  createStatus: "SCHEDULED",
  notificationOwnedByBackend: true,
  frontendMustNotClaimDelivery: true,
  confirmationRequired: true,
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

export interface ApplicationCvScan {
  readonly fileId: string;
  readonly scanStatus: FileScanStatus;
  readonly status: FileStatus;
  readonly downloadable: boolean;
  readonly displayState: FileDisplayState;
  readonly availability: CvDownloadAvailability;
}

export function adaptApplicationCvScan(
  value: unknown,
  knownFileId?: string,
): ApplicationCvScan {
  if (!record(value)) throw new Error("Invalid CV scan status");
  const fileId =
    optionalUuid(value["fileId"], "fileId") ??
    (knownFileId === undefined ? null : uuid(knownFileId, "fileId"));
  if (fileId === null) throw new Error("Invalid fileId");
  const scanStatus = enumValue(
    value["scanStatus"],
    ["PENDING", "CLEAN", "INFECTED", "FAILED"] as const,
    "scanStatus",
  );
  const status = enumValue(
    value["status"],
    ["PENDING", "ACTIVE", "REJECTED", "QUARANTINED", "DELETED"] as const,
    "status",
  );
  const downloadable = value["downloadable"] === true;
  const displayState = resolveFileDisplayState({ scanStatus, status });
  return Object.freeze({
    fileId,
    scanStatus,
    status,
    downloadable,
    displayState,
    availability: cvAvailabilityFromScan({
      downloadable,
      displayState,
    }),
  });
}

export function cvAvailabilityFromScan(input: {
  readonly downloadable: boolean;
  readonly displayState: FileDisplayState;
}): CvDownloadAvailability {
  if (input.displayState === "scan-pending") return "scan-pending";
  if (input.displayState === "rejected") return "scan-rejected";
  if (input.displayState === "failed") return "scan-failed";
  if (input.displayState === "deactivated") return "deactivated";
  if (input.downloadable && input.displayState === "clean-active") {
    return "available";
  }
  return "unavailable";
}

export interface SignedCvDownloadGrant {
  readonly downloadUrl: string;
  readonly expiresAt: UtcInstant;
}

export function adaptSignedCvDownloadGrant(
  value: unknown,
): SignedCvDownloadGrant {
  if (!record(value)) throw new Error("Invalid signed download");
  const downloadUrl = text(value["downloadUrl"], "downloadUrl");
  if (!/^https?:\/\//iu.test(downloadUrl)) {
    throw new Error("Invalid downloadUrl");
  }
  return Object.freeze({
    downloadUrl,
    expiresAt: parseUtcInstant(value["expiresAt"]),
  });
}

export interface ApplicationNote {
  readonly id: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly notes: string | null;
  readonly createdAt: UtcInstant | null;
}

export function adaptApplicationNotes(
  value: unknown,
): readonly ApplicationNote[] {
  if (!Array.isArray(value)) throw new Error("Invalid application notes");
  return Object.freeze(value.map(adaptApplicationNote));
}

export function adaptApplicationNote(value: unknown): ApplicationNote {
  if (!record(value)) throw new Error("Invalid application note");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    nameEn: optionalText(value["nameEn"], "nameEn") ?? "",
    nameAr: optionalText(value["nameAr"], "nameAr") ?? "",
    notes: optionalText(value["notes"], "notes"),
    createdAt:
      value["createdAt"] === undefined || value["createdAt"] === null
        ? null
        : parseUtcInstant(value["createdAt"]),
  });
}

export const interviewStatuses = [
  "SCHEDULED",
  "COMPLETED",
  "CANCELLED",
  "NO_SHOW",
] as const;
export type InterviewStatus = (typeof interviewStatuses)[number];

export interface ApplicationInterview {
  readonly id: string;
  readonly applicationId: string;
  readonly scheduledAt: UtcInstant;
  readonly location: string | null;
  readonly meetingUrl: string | null;
  readonly status: InterviewStatus;
  readonly notes: string | null;
}

export function adaptApplicationInterviews(
  value: unknown,
): readonly ApplicationInterview[] {
  if (!Array.isArray(value)) throw new Error("Invalid interviews");
  return Object.freeze(value.map(adaptApplicationInterview));
}

export function adaptApplicationInterview(
  value: unknown,
): ApplicationInterview {
  if (!record(value)) throw new Error("Invalid interview");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    applicationId: uuid(value["applicationId"], "applicationId"),
    scheduledAt: parseUtcInstant(value["scheduledAt"]),
    location: optionalText(value["location"], "location"),
    meetingUrl: optionalText(value["meetingUrl"], "meetingUrl"),
    status: enumValue(value["status"], interviewStatuses, "status"),
    notes: optionalText(value["notes"], "notes"),
  });
}

export const communicationChannels = ["EMAIL", "SMS", "WHATSAPP"] as const;
export type CommunicationChannel = (typeof communicationChannels)[number];
export const communicationStatuses = ["QUEUED", "SENT", "FAILED"] as const;
export type CommunicationStatus = (typeof communicationStatuses)[number];

export interface ApplicantCommunication {
  readonly id: string;
  readonly applicationId: string;
  readonly channel: CommunicationChannel;
  readonly subjectEn: string;
  readonly subjectAr: string;
  readonly bodyEn: string;
  readonly bodyAr: string;
  readonly status: CommunicationStatus;
  readonly queuedAt: UtcInstant;
}

export function adaptApplicantCommunication(
  value: unknown,
): ApplicantCommunication {
  if (!record(value)) throw new Error("Invalid applicant communication");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    applicationId: uuid(value["applicationId"], "applicationId"),
    channel: enumValue(value["channel"], communicationChannels, "channel"),
    subjectEn: text(value["subjectEn"], "subjectEn"),
    subjectAr: text(value["subjectAr"], "subjectAr"),
    bodyEn: text(value["bodyEn"], "bodyEn"),
    bodyAr: text(value["bodyAr"], "bodyAr"),
    status: enumValue(value["status"], communicationStatuses, "status"),
    queuedAt: parseUtcInstant(value["queuedAt"]),
  });
}

export function communicationDeliveryClaim(
  status: CommunicationStatus,
): "queued-not-delivered" | "sent-by-backend" | "failed" {
  if (status === "QUEUED") return "queued-not-delivered";
  if (status === "SENT") return "sent-by-backend";
  return "failed";
}

export const applicationDetailDisplayPolicy = Object.freeze({
  directionSource: "locale-and-backend-meta",
  bidiIsolation: true,
  timeZone: "Asia/Riyadh",
  currency: "not-applicable-no-money-field",
});

export type ApplicationSectionLoad<T> =
  | { readonly kind: "hidden" }
  | { readonly kind: "loading" }
  | { readonly kind: "permission-limited" }
  | { readonly kind: "empty" }
  | { readonly kind: "validation" }
  | { readonly kind: "conflict" }
  | { readonly kind: "rate-limited" }
  | { readonly kind: "integration-error" }
  | { readonly kind: "offline" }
  | { readonly kind: "success"; readonly value: T };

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
      readonly access?: ApplicationDetailAccess;
      readonly notes?:
        readonly ApplicationNote[] | readonly Record<string, unknown>[];
      readonly interviews?:
        readonly ApplicationInterview[] | readonly Record<string, unknown>[];
      readonly cvScan?: ApplicationCvScan | null;
      readonly lastCommunication?: ApplicantCommunication | null;
      readonly lastStatusChange?: ApplicationStatusChangeResult | null;
      readonly relatedLoading?: boolean;
      readonly notesState?: ApplicationSectionLoad<readonly ApplicationNote[]>;
      readonly interviewsState?: ApplicationSectionLoad<
        readonly ApplicationInterview[]
      >;
      readonly cvState?: ApplicationSectionLoad<ApplicationCvScan | null>;
    };

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function text(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new Error(`Invalid ${field}`);
  return value;
}

function optionalText(value: unknown, field: string): string | null {
  if (value === undefined || value === null || value === "") return null;
  return text(value, field);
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

function optionalUuid(value: unknown, field: string): string | null {
  if (value === undefined || value === null || value === "") return null;
  return uuid(value, field);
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
