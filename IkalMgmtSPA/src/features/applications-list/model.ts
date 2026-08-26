import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import { maskPii } from "@shared/privacy/pii";

export const applicationsReadPermission = Permission.RecruitmentApplicationRead;

export function applicationsAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayLoad: permissions.has(applicationsReadPermission),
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

export const applicationCvScanStates = [
  "NONE",
  "PENDING",
  "CLEAN",
  "REJECTED",
  "FAILED",
] as const;

export const applicationInterviewStatuses = [
  "SCHEDULED",
  "COMPLETED",
  "CANCELLED",
  "NO_SHOW",
] as const;

export type ApplicationStatus = (typeof applicationStatuses)[number];
export type ApplicationCvScanState = (typeof applicationCvScanStates)[number];
export type ApplicationInterviewStatus =
  (typeof applicationInterviewStatuses)[number];

export const APPLICATION_QUEUE_PAGE_SIZE = 20;
export const APPLICATION_QUEUE_MAX_PAGE_SIZE = 100;

export interface ApplicationListItem {
  readonly id: string;
  readonly jobPostId: string;
  readonly applicantName: string;
  readonly maskedEmail: string;
  readonly maskedPhone: string;
  readonly status: ApplicationStatus;
  readonly submittedAt: UtcInstant;
  readonly cvPresent: boolean;
  readonly cvScanStatus: ApplicationCvScanState;
  readonly interviewStatus: ApplicationInterviewStatus | null;
}

export interface ApplicationFilters {
  readonly jobPostId: string | null;
  readonly status: ApplicationStatus | null;
  readonly hasCv: boolean | null;
  readonly cvScanStatus: ApplicationCvScanState | null;
  readonly hasInterview: boolean | null;
  readonly interviewStatus: ApplicationInterviewStatus | null;
  readonly page: number;
  readonly size: number;
}

export const defaultApplicationFilters: ApplicationFilters = Object.freeze({
  jobPostId: null,
  status: null,
  hasCv: null,
  cvScanStatus: null,
  hasInterview: null,
  interviewStatus: null,
  page: 0,
  size: APPLICATION_QUEUE_PAGE_SIZE,
});

export interface ApplicationQueuePage {
  readonly applications: readonly ApplicationListItem[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
  readonly hasNext: boolean;
  readonly hasPrevious: boolean;
}

export function adaptApplicationListItem(value: unknown): ApplicationListItem {
  if (!record(value)) throw new Error("Invalid application");
  if ("cvFileId" in value || "coverLetter" in value) {
    throw new Error("Queue projection must not include CV or cover letter");
  }
  const cvPresent =
    typeof value["cvPresent"] === "boolean" ? value["cvPresent"] : false;
  return Object.freeze({
    id: uuid(value["id"], "id"),
    jobPostId: uuid(value["jobPostId"], "jobPostId"),
    applicantName: text(value["applicantName"], "applicantName"),
    maskedEmail: maskedContact(value, "maskedEmail", "applicantEmail", "email"),
    maskedPhone: maskedContact(value, "maskedPhone", "applicantPhone", "phone"),
    status: enumValue(value["status"], applicationStatuses, "status"),
    submittedAt: parseUtcInstant(value["submittedAt"]),
    cvPresent,
    cvScanStatus: cvPresent
      ? enumValue(
          value["cvScanStatus"] ?? "PENDING",
          applicationCvScanStates,
          "cvScanStatus",
        )
      : "NONE",
    interviewStatus:
      value["interviewStatus"] == null
        ? null
        : enumValue(
            value["interviewStatus"],
            applicationInterviewStatuses,
            "interviewStatus",
          ),
  });
}

export function adaptApplicationQueuePage(
  value: unknown,
): ApplicationQueuePage {
  if (!record(value) || !Array.isArray(value["content"])) {
    throw new Error("Invalid application page");
  }
  const size = nonNegativeInteger(value, "size");
  if (size < 1 || size > APPLICATION_QUEUE_MAX_PAGE_SIZE) {
    throw new Error("Invalid application page size");
  }
  const page = nonNegativeInteger(value, "page");
  const totalElements = nonNegativeInteger(value, "totalElements");
  const totalPages = nonNegativeInteger(value, "totalPages");
  return Object.freeze({
    applications: Object.freeze(value["content"].map(adaptApplicationListItem)),
    page,
    size,
    totalElements,
    totalPages,
    hasNext:
      typeof value["hasNext"] === "boolean"
        ? value["hasNext"]
        : totalPages > 0 && page < totalPages - 1,
    hasPrevious:
      typeof value["hasPrevious"] === "boolean"
        ? value["hasPrevious"]
        : page > 0 && totalPages > 0,
  });
}

export function applicationFiltersAreActive(filters: ApplicationFilters) {
  return (
    filters.jobPostId !== null ||
    filters.status !== null ||
    filters.hasCv !== null ||
    filters.cvScanStatus !== null ||
    filters.hasInterview !== null ||
    filters.interviewStatus !== null
  );
}

export function applicationsQueryKey(
  scope: CurrentScope,
  filters: ApplicationFilters,
) {
  return [
    "recruitment",
    "applications",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    filters.jobPostId,
    filters.status,
    filters.hasCv,
    filters.cvScanStatus,
    filters.hasInterview,
    filters.interviewStatus,
    filters.page,
    filters.size,
  ] as const;
}

export const applicationsContract = Object.freeze({
  serverJobFilter: true,
  serverStatusFilter: true,
  serverCvFilter: true,
  serverInterviewFilter: true,
  serverPagination: true,
  serverTextSearch: false,
  serverSort: true,
  stableSort: "submittedAt-desc-id-desc",
  cvIndicator: true,
  applicantName: true,
  contactsReturnedByBackend: "masked",
  contactsMaskedImmediatelyByAdapter: true,
});

export const applicationsPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  rawContactInViewModel: false,
  payloadsAllowedInUrlsLogsOrAnalytics: false,
  screenshotsMayContainRealApplicantData: false,
  realApplicantDataInFixtures: false,
  clearOnLogoutOrScopeChange: true,
});

export const applicationsDisplayPolicy = Object.freeze({
  directionSource: "locale-and-backend-meta",
  bidiIsolation: true,
  timeZone: "Asia/Riyadh",
  currency: "not-applicable-no-money-field",
});

export type ApplicationsListState =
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
      readonly page: ApplicationQueuePage;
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

function maskedContact(
  value: Record<string, unknown>,
  maskedField: string,
  rawField: string,
  kind: "email" | "phone",
): string {
  const masked = value[maskedField];
  if (typeof masked === "string" && masked.trim() !== "") return masked;
  const raw = value[rawField];
  if (typeof raw === "string" && raw.trim() !== "") return maskPii(raw, kind);
  throw new Error(`Invalid ${maskedField}`);
}

function nonNegativeInteger(
  value: Record<string, unknown>,
  field: string,
): number {
  const raw = value[field];
  if (typeof raw !== "number" || !Number.isInteger(raw) || raw < 0) {
    throw new Error(`Invalid ${field}`);
  }
  return raw;
}
