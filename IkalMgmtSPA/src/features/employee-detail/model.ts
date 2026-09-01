import {
  parseDateOnly,
  parseUtcInstant,
  type DateOnly,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import { generatedOperationDescriptor } from "@shared/api/adapters/generated-operations";
import { isCanonicalPostgresUuid } from "@shared/api/adapters/postgres-uuid";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { maskPii } from "@shared/privacy/pii";

export const employeeSensitiveReadPermission =
  Permission.HrEmployeeSensitiveRead;
const employeeStatuses = [
  "ACTIVE",
  "ON_LEAVE",
  "SUSPENDED",
  "TERMINATED",
] as const;
const documentStatuses = ["ACTIVE", "EXPIRED", "REVOKED"] as const;
const documentTypes = [
  "NATIONAL_ID",
  "IQAMA",
  "PASSPORT",
  "EMPLOYMENT_CONTRACT",
  "MEDICAL_CERTIFICATE",
  "QUALIFICATION",
  "OTHER",
] as const;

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
  readonly status: (typeof employeeStatuses)[number];
}

export interface EmployeeAssignmentViewModel {
  readonly id: string;
  readonly legalEntityId: string | null;
  readonly brandId: string | null;
  readonly outletId: string | null;
  readonly departmentId: string | null;
  readonly positionTitleEn: string;
  readonly positionTitleAr: string;
  readonly startDate: DateOnly;
  readonly endDate: DateOnly | null;
  readonly status: string;
}

export interface EmployeeDocumentViewModel {
  readonly id: string;
  readonly fileId: string;
  readonly type: (typeof documentTypes)[number];
  readonly status: (typeof documentStatuses)[number];
  readonly expiresAt: DateOnly | null;
}

export interface EmployeeAttendanceViewModel {
  readonly id: string;
  readonly status: string;
  readonly workDate: DateOnly;
  readonly checkInAt: UtcInstant | null;
  readonly checkOutAt: UtcInstant | null;
  readonly scheduledStart: UtcInstant | null;
  readonly scheduledEnd: UtcInstant | null;
  readonly exceptions: readonly string[];
}

export interface EmployeeHrRequestViewModel {
  readonly id: string;
  readonly type: string;
  readonly title: string;
  readonly status: string;
  readonly createdAt: UtcInstant;
}

export interface EmployeePayrollSummaryViewModel {
  readonly id: string;
  readonly currency: string;
  readonly baseSalary: string;
  readonly allowances: string;
  readonly deductions: string;
  readonly effectiveFrom: DateOnly;
  readonly effectiveTo: DateOnly | null;
  readonly status: string;
}

export interface EmployeeLifecycleViewModel {
  readonly id: string;
  readonly kind: "ONBOARDING" | "TERMINATION";
  readonly status: string;
  readonly effectiveAt: UtcInstant | null;
}

export type EmployeeSectionState<T> =
  | { readonly kind: "permission-limited" }
  | { readonly kind: "validation" }
  | { readonly kind: "conflict" }
  | { readonly kind: "rate-limited" }
  | { readonly kind: "integration-error" }
  | { readonly kind: "offline" }
  | { readonly kind: "success"; readonly items: readonly T[] };

export interface EmployeeSectionPermissions {
  readonly assignments: boolean;
  readonly documents: boolean;
  readonly documentDownload: boolean;
  readonly documentRevoke: boolean;
  readonly attendance: boolean;
  readonly hrRequests: boolean;
  readonly payroll: boolean;
  readonly lifecycle: boolean;
}

export function employeeDetailAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayLoad: permissions.has(employeeSensitiveReadPermission),
  });
}

export function employeeDetailSectionAccess(
  permissions: ReadonlySet<string>,
): EmployeeSectionPermissions {
  const has = (permission: string) => permissions.has(permission);
  return Object.freeze({
    assignments: has(Permission.HrEmployeeManage),
    documents: has(Permission.HrEmployeeSensitiveRead),
    documentDownload:
      has(Permission.FileSensitiveDownload) || has(Permission.FileManage),
    documentRevoke: has(Permission.HrEmployeeManage),
    attendance: has(Permission.HrAttendanceManage),
    hrRequests: has(Permission.HrRequestRead),
    payroll:
      has(Permission.PayrollManage) ||
      has(Permission.PayrollApprove) ||
      has(Permission.PayrollSalaryProfileRead),
    lifecycle: has(Permission.HrEmployeeManage),
  });
}

export function adaptEmployeeDetail(value: unknown): EmployeeDetailViewModel {
  const data = record(value, "employee detail");
  return Object.freeze({
    id: uuid(data["id"], "id"),
    legalEntityId: optionalUuid(data["legalEntityId"], "legalEntityId"),
    brandId: optionalUuid(data["brandId"], "brandId"),
    employeeNumber: text(data["employeeNumber"], "employeeNumber"),
    fullNameEn: text(data["fullNameEn"], "fullNameEn"),
    fullNameAr: text(data["fullNameAr"], "fullNameAr"),
    maskedPhone: maskPii(text(data["phone"], "phone"), "phone"),
    maskedEmail: maskOptionalPii(optionalText(data["email"], "email")),
    hireDate: parseDateOnly(data["hireDate"]),
    status: enumValue(data["status"], employeeStatuses, "status"),
  });
}

export function adaptEmployeeAssignments(
  value: unknown,
): readonly EmployeeAssignmentViewModel[] {
  return array(value, "employee assignments").map((entry) => {
    const data = record(entry, "employee assignment");
    return Object.freeze({
      id: uuid(data["id"], "assignment.id"),
      legalEntityId: optionalUuid(
        data["legalEntityId"],
        "assignment.legalEntityId",
      ),
      brandId: optionalUuid(data["brandId"], "assignment.brandId"),
      outletId: optionalUuid(data["outletId"], "assignment.outletId"),
      departmentId: optionalUuid(
        data["departmentId"],
        "assignment.departmentId",
      ),
      positionTitleEn: text(
        data["positionTitleEn"],
        "assignment.positionTitleEn",
      ),
      positionTitleAr: text(
        data["positionTitleAr"],
        "assignment.positionTitleAr",
      ),
      startDate: parseDateOnly(data["startDate"]),
      endDate: data["endDate"] == null ? null : parseDateOnly(data["endDate"]),
      status: text(data["status"], "assignment.status"),
    });
  });
}

export function adaptEmployeeDocuments(
  value: unknown,
): readonly EmployeeDocumentViewModel[] {
  return array(value, "employee documents").map((entry) => {
    const data = record(entry, "employee document");
    return Object.freeze({
      id: uuid(data["id"], "document.id"),
      fileId: uuid(data["fileId"], "document.fileId"),
      type: enumValue(data["type"], documentTypes, "document.type"),
      status: enumValue(data["status"], documentStatuses, "document.status"),
      expiresAt:
        data["expiresAt"] == null ? null : parseDateOnly(data["expiresAt"]),
    });
  });
}

export function adaptEmployeeAttendance(
  value: unknown,
): readonly EmployeeAttendanceViewModel[] {
  return array(value, "employee attendance").map((entry) => {
    const data = record(entry, "attendance record");
    return Object.freeze({
      id: uuid(data["id"], "attendance.id"),
      status: optionalText(data["status"], "attendance.status") ?? "UNKNOWN",
      workDate: parseDateOnly(data["workDate"]),
      checkInAt: optionalInstant(data["effectiveCheckInAt"]),
      checkOutAt: optionalInstant(data["effectiveCheckOutAt"]),
      scheduledStart: optionalInstant(data["scheduledStart"]),
      scheduledEnd: optionalInstant(data["scheduledEnd"]),
      exceptions: stringArray(data["exceptions"], "attendance.exceptions"),
    });
  });
}

export function adaptEmployeePayrollSummaries(
  value: unknown,
): readonly EmployeePayrollSummaryViewModel[] {
  return array(value, "employee payroll summaries").map((entry) => {
    const data = record(entry, "payroll summary");
    return Object.freeze({
      id: uuid(data["id"], "payroll.id"),
      currency: text(data["currency"], "payroll.currency"),
      baseSalary: decimal(data["baseSalary"], "payroll.baseSalary"),
      allowances: decimal(data["allowances"], "payroll.allowances"),
      deductions: decimal(data["deductions"], "payroll.deductions"),
      effectiveFrom: parseDateOnly(data["effectiveFrom"]),
      effectiveTo:
        data["effectiveTo"] == null ? null : parseDateOnly(data["effectiveTo"]),
      status: text(data["status"], "payroll.status"),
    });
  });
}

export function adaptEmployeeLifecycle(
  onboarding: unknown,
  terminations: unknown,
  employeeId: string,
): readonly EmployeeLifecycleViewModel[] {
  const items: EmployeeLifecycleViewModel[] = [];
  for (const entry of array(onboarding, "onboarding cases")) {
    const data = record(entry, "onboarding case");
    if (data["employeeId"] !== employeeId) continue;
    items.push(
      Object.freeze({
        id: uuid(data["id"], "onboarding.id"),
        kind: "ONBOARDING",
        status: text(data["status"], "onboarding.status"),
        effectiveAt:
          data["activatedAt"] == null
            ? null
            : parseUtcInstant(data["activatedAt"]),
      }),
    );
  }
  for (const entry of array(terminations, "termination cases")) {
    const data = record(entry, "termination case");
    if (data["employeeId"] !== employeeId) continue;
    items.push(
      Object.freeze({
        id: uuid(data["id"], "termination.id"),
        kind: "TERMINATION",
        status: text(data["status"], "termination.status"),
        effectiveAt:
          data["effectiveAt"] == null
            ? null
            : parseUtcInstant(data["effectiveAt"]),
      }),
    );
  }
  return Object.freeze(items);
}

export function employeeDetailQueryKey(
  scope: CurrentScope,
  employeeId: string,
  accessSignature = "",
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
    accessSignature,
  ] as const;
}

export const employeeDetailContract = Object.freeze({
  endpoint: generatedOperationDescriptor("getEmployee"),
  permission: employeeSensitiveReadPermission,
  authorizedScope: "exact-legal-entity-or-brand",
  concealedNotFound: true,
  sensitiveReadServerAudited: true,
  subordinateReadsAfterBaseAuthorizationOnly: true,
  documentHttpContract: true,
  separatelyPermissionedSections: true,
});

export const employeeDetailSections = Object.freeze({
  identity: Permission.HrEmployeeSensitiveRead,
  assignment: Permission.HrEmployeeManage,
  documents: Permission.HrEmployeeSensitiveRead,
  attendance: Permission.HrAttendanceManage,
  hrRequests: Permission.HrRequestRead,
  payroll: [
    Permission.PayrollSalaryProfileRead,
    Permission.PayrollManage,
    Permission.PayrollApprove,
  ],
  lifecycle: Permission.HrEmployeeManage,
} as const);

export const employeeDetailAuditPolicy = Object.freeze({
  profileReadEvent: "hr.employee.sensitive_data.read",
  employeeDocumentDownloadEvent: "file.sensitive.downloaded",
  employeeDocumentRevokeEvent: "hr.employee.document.revoked",
  employeeDocumentPurpose: "EMPLOYEE_DOCUMENT",
  frontendIsAuditAuthority: false,
  signedGrantConsumedImmediately: true,
  visibleServerAuditAcknowledgement: true,
});

export const employeeDetailCacheEvictionPolicy = Object.freeze({
  persistentCacheAllowed: false,
  routeExit: "cancel-and-clear",
  logout: "cancel-and-clear",
  scopeChange: "cancel-and-clear",
  permissionChange: "cancel-and-clear",
  resourceKeyIncludesSessionPermissionsAndExactScopes: true,
});

export const employeeDetailPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  prefetchAllowed: false,
  opaqueEmployeeIdOnlyInUrl: true,
  payloadsAllowedInUrlsLogsAnalyticsOrScreenshots: false,
  browserStorageAllowed: false,
  clearOnLogoutPermissionScopeOrTerminalSessionChange: true,
  signedUrlsAllowed: false,
  signedUrlsMayBeConsumedEphemerally: true,
});

export const employeeDetailDisplayPolicy = Object.freeze({
  bilingualNames: true,
  bidiIsolation: true,
  hireDateIsDateOnly: true,
  timeZone: "Asia/Riyadh",
  timeZoneConversionAppliedToHireDate: false,
  payrollMoneyFromServerOnly: true,
});

export type EmployeeDetailState =
  | { readonly kind: "loading" }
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
      readonly employee: EmployeeDetailViewModel;
      readonly assignments: EmployeeSectionState<EmployeeAssignmentViewModel>;
      readonly documents: EmployeeSectionState<EmployeeDocumentViewModel>;
      readonly attendance: EmployeeSectionState<EmployeeAttendanceViewModel>;
      readonly hrRequests: EmployeeSectionState<EmployeeHrRequestViewModel>;
      readonly payroll: EmployeeSectionState<EmployeePayrollSummaryViewModel>;
      readonly lifecycle: EmployeeSectionState<EmployeeLifecycleViewModel>;
    };

function record(value: unknown, name: string): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new Error(`Invalid ${name}`);
  return value as Record<string, unknown>;
}

function array(value: unknown, name: string): readonly unknown[] {
  if (!Array.isArray(value)) throw new Error(`Invalid ${name}`);
  return value;
}

function text(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new Error(`Invalid ${field}`);
  return value;
}

function optionalText(value: unknown, field: string): string | null {
  return value == null ? null : text(value, field);
}

function optionalInstant(value: unknown): UtcInstant | null {
  return value == null ? null : parseUtcInstant(value);
}

function stringArray(value: unknown, field: string): readonly string[] {
  if (value == null) return Object.freeze([]);
  return Object.freeze(array(value, field).map((entry) => text(entry, field)));
}

function maskOptionalPii(value: string | null): string | null {
  return value === null ? null : maskPii(value, "email");
}

function uuid(value: unknown, field: string): string {
  const result = text(value, field);
  if (!isCanonicalPostgresUuid(result)) throw new Error(`Invalid ${field}`);
  return result;
}

function optionalUuid(value: unknown, field: string): string | null {
  return value == null ? null : uuid(value, field);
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

function decimal(value: unknown, field: string): string {
  const result = typeof value === "number" ? String(value) : value;
  if (typeof result !== "string" || !isUnsignedDecimal(result))
    throw new Error(`Invalid ${field}`);
  return result;
}

function isUnsignedDecimal(value: string): boolean {
  const [whole, fraction, ...remainder] = value.split(".");
  return (
    remainder.length === 0 &&
    whole !== undefined &&
    whole.length > 0 &&
    allAsciiDigits(whole) &&
    (fraction === undefined ||
      (fraction.length > 0 && fraction.length <= 4 && allAsciiDigits(fraction)))
  );
}

function allAsciiDigits(value: string): boolean {
  for (const character of value) {
    if (character < "0" || character > "9") return false;
  }
  return true;
}
