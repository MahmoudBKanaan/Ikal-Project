import { parseDateOnly, type DateOnly } from "@shared/api/adapters/date-time";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const employeeSensitiveReadPermission = "hr.employee.sensitive.read";
const statuses = ["ACTIVE", "ON_LEAVE", "SUSPENDED", "TERMINATED"] as const;

export function employeeDetailAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayLoad: permissions.has(employeeSensitiveReadPermission),
  });
}

export interface EmployeeDetailViewModel {
  readonly id: string;
  readonly legalEntityId: string | null;
  readonly brandId: string | null;
  readonly employeeNumber: string;
  readonly fullNameEn: string;
  readonly fullNameAr: string;
  readonly maskedPhone: string;
  readonly maskedEmail: string | null;
  readonly hireDate: DateOnly;
  readonly status: (typeof statuses)[number];
}

export function adaptEmployeeDetail(value: unknown): EmployeeDetailViewModel {
  if (!record(value)) throw new Error("Invalid employee detail");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    legalEntityId: optionalUuid(value["legalEntityId"], "legalEntityId"),
    brandId: optionalUuid(value["brandId"], "brandId"),
    employeeNumber: text(value["employeeNumber"], "employeeNumber"),
    fullNameEn: text(value["fullNameEn"], "fullNameEn"),
    fullNameAr: text(value["fullNameAr"], "fullNameAr"),
    maskedPhone: maskPhone(text(value["phone"], "phone")),
    maskedEmail: maskEmail(optionalText(value["email"], "email")),
    hireDate: parseDateOnly(value["hireDate"]),
    status: enumValue(value["status"], statuses, "status"),
  });
}

export function employeeDetailQueryKey(
  scope: CurrentScope,
  employeeId: string,
) {
  return [
    "hr",
    "employee-detail",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    employeeId,
  ] as const;
}

export const employeeDetailContract = Object.freeze({
  endpoint: "GET /api/v1/hr/employees/{id}",
  permission: employeeSensitiveReadPermission,
  authorizedScope: "legal-entity-or-brand",
  concealedNotFound: true,
  sensitiveReadServerAudited: true,
  outletProjection: false,
  documentsProjection: false,
  salaryProjection: false,
  accountStatusProjection: false,
  timelineProjection: false,
  auditTrailProjection: false,
  hrRequestsProjection: false,
  documentHttpContract: false,
  explicitRevealContract: false,
});

export const employeeDetailSections = Object.freeze({
  identity: "base-detail",
  assignment: "base-detail",
  contact: "base-detail-masked",
  employmentStatus: "base-detail",
  documents: "http-contract-required",
  hrRequests: "contract-required",
  accountStatus: "contract-required",
  timeline: "contract-required",
  auditTrail: "contract-required",
} as const);

export const employeeDetailActionPolicy = Object.freeze({
  editPermission: "hr.employee.sensitive.update",
  editRouteAvailable: false,
  hirePermission: null,
  hireContractAvailable: false,
  terminationPermission: null,
  terminationContractAvailable: false,
});

export const employeeDetailAuditPolicy = Object.freeze({
  profileReadEvent: "hr.employee.sensitive_data.read",
  profileReadEvidence: "server-recorded-after-authorization",
  profileAuditIncludesSensitiveValues: false,
  employeeDocumentDownloadEvent: "file.sensitive.downloaded",
  employeeDocumentPurpose: "EMPLOYEE_DOCUMENT",
  documentAuditIncludesMetadataOrContent: false,
  documentDownloadAuditedAfterAuthorizationAndScan: true,
  frontendIsAuditAuthority: false,
  documentDownloadFrontendReachable: false,
  blocker: "IFM-BE-029",
});

export function employeeDetailActions(
  permissions: ReadonlySet<string>,
  destinations: { readonly editRouteEnabled: boolean } = {
    editRouteEnabled: false,
  },
) {
  return Object.freeze({
    mayEdit:
      destinations.editRouteEnabled &&
      permissions.has(employeeDetailActionPolicy.editPermission),
    mayHire: false,
    mayTerminate: false,
  });
}

export const employeeDetailPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  prefetchAllowed: false,
  opaqueEmployeeIdOnlyInUrl: true,
  payloadsAllowedInUrlsLogsAnalyticsOrScreenshots: false,
  browserStorageAllowed: false,
  clearOnLogoutPermissionScopeOrTerminalSessionChange: true,
  realEmployeeDataInFixtures: false,
  signedUrlsAllowed: false,
  contactAllowedInUrl: false,
  contactAllowedInTelemetryOrSupportBreadcrumbs: false,
  screenshotsMayContainRealEmployeeData: false,
});

export const employeeDetailDisplayPolicy = Object.freeze({
  directionSource: "locale-and-backend-meta",
  bilingualNames: true,
  bidiIsolation: true,
  hireDateIsDateOnly: true,
  timeZone: "Asia/Riyadh",
  timeZoneConversionAppliedToHireDate: false,
  currency: "not-applicable-no-money-field",
});

export type EmployeeDetailState =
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
  | { readonly kind: "success"; readonly employee: EmployeeDetailViewModel };

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function text(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new Error(`Invalid ${field}`);
  return value;
}

function optionalText(value: unknown, field: string): string | null {
  return value === null ? null : text(value, field);
}

function maskEmail(value: string | null): string | null {
  if (value === null) return null;
  const at = value.lastIndexOf("@");
  return at < 1 ? "***" : `${value[0] ?? "*"}***${value.slice(at)}`;
}

function maskPhone(value: string): string {
  const digits = value.replace(/\D/gu, "");
  return digits.length < 4 ? "***" : `***${digits.slice(-4)}`;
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
  return value === null ? null : uuid(value, field);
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
