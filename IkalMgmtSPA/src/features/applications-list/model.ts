import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";

export const applicationsReadPermission = "recruitment.application.read";

export function applicationsAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayLoad: permissions.has(applicationsReadPermission),
  });
}

const statuses = [
  "SUBMITTED",
  "UNDER_REVIEW",
  "SHORTLISTED",
  "INTERVIEW",
  "ACCEPTED",
  "REJECTED",
  "WITHDRAWN",
] as const;

export interface ApplicationListItem {
  readonly id: string;
  readonly jobPostId: string;
  readonly applicantName: string;
  readonly maskedEmail: string;
  readonly maskedPhone: string;
  readonly status: (typeof statuses)[number];
  readonly submittedAt: UtcInstant;
}

export function adaptApplicationListItem(value: unknown): ApplicationListItem {
  if (!record(value)) throw new Error("Invalid application");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    jobPostId: uuid(value["jobPostId"], "jobPostId"),
    applicantName: text(value["applicantName"], "applicantName"),
    maskedEmail: maskEmail(text(value["applicantEmail"], "applicantEmail")),
    maskedPhone: maskPhone(text(value["applicantPhone"], "applicantPhone")),
    status: enumValue(value["status"], statuses, "status"),
    submittedAt: parseUtcInstant(value["submittedAt"]),
  });
}

export interface ApplicationFilters {
  readonly jobPostId: string | null;
  readonly status: (typeof statuses)[number] | null;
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
  ] as const;
}

export const applicationsContract = Object.freeze({
  serverJobFilter: true,
  serverStatusFilter: true,
  serverPagination: false,
  serverTextSearch: false,
  serverSort: false,
  cvIndicator: false,
  applicantName: true,
  contactsReturnedByBackend: true,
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
      readonly applications: readonly ApplicationListItem[];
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

function maskEmail(value: string): string {
  const at = value.lastIndexOf("@");
  return at < 1 ? "***" : `${value[0] ?? "*"}***${value.slice(at)}`;
}

function maskPhone(value: string): string {
  const digits = value.replace(/\D/gu, "");
  return digits.length < 4 ? "***" : `***${digits.slice(-4)}`;
}
