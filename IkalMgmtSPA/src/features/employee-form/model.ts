import { parseDateOnly, type DateOnly } from "@shared/api/adapters/date-time";
import { generatedOperationDescriptor } from "@shared/api/adapters/generated-operations";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const employeeFormPermissions = Object.freeze({
  create: Permission.HrEmployeeManage,
  edit: Permission.HrEmployeeSensitiveUpdate,
  loadEdit: Permission.HrEmployeeSensitiveRead,
});

export function employeeFormAccess(
  permissions: ReadonlySet<string>,
  mode: "create" | "edit",
) {
  return Object.freeze({
    mayLoad:
      mode === "create"
        ? permissions.has(employeeFormPermissions.create)
        : permissions.has(employeeFormPermissions.loadEdit),
    maySave:
      mode === "create"
        ? permissions.has(employeeFormPermissions.create)
        : permissions.has(employeeFormPermissions.edit),
  });
}

export interface EmployeeFormViewModel {
  readonly id: string;
  readonly legalEntityId: string | null;
  readonly brandId: string | null;
  readonly employeeNumber: string;
  readonly fullNameEn: string;
  readonly fullNameAr: string;
  readonly phone: string;
  readonly email: string | null;
  readonly hireDate: DateOnly;
}

export function adaptEmployeeForm(value: unknown): EmployeeFormViewModel {
  if (!record(value)) throw new Error("Invalid employee form projection");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    legalEntityId: optionalUuid(value["legalEntityId"], "legalEntityId"),
    brandId: optionalUuid(value["brandId"], "brandId"),
    employeeNumber: text(value["employeeNumber"], "employeeNumber"),
    fullNameEn: text(value["fullNameEn"], "fullNameEn"),
    fullNameAr: text(value["fullNameAr"], "fullNameAr"),
    phone: text(value["phone"], "phone"),
    email: optionalText(value["email"], "email"),
    hireDate: parseDateOnly(value["hireDate"]),
  });
}

export interface UpdateEmployeeCommand {
  readonly legalEntityId: string | null;
  readonly brandId: string | null;
  readonly fullNameEn: string;
  readonly fullNameAr: string;
  readonly phone: string;
  readonly email: string | null;
  readonly hireDate: string;
}

export interface CreateEmployeeCommand extends UpdateEmployeeCommand {
  readonly employeeNumber: string;
}

export function toCreateEmployeeCommand(
  form: EmployeeFormViewModel,
): CreateEmployeeCommand {
  return Object.freeze({
    employeeNumber: form.employeeNumber,
    ...toUpdateEmployeeCommand(form),
  });
}

export function toUpdateEmployeeCommand(
  form: EmployeeFormViewModel,
): UpdateEmployeeCommand {
  return Object.freeze({
    legalEntityId: form.legalEntityId,
    brandId: form.brandId,
    fullNameEn: form.fullNameEn,
    fullNameAr: form.fullNameAr,
    phone: form.phone,
    email: form.email,
    hireDate: form.hireDate,
  });
}

export function employeeFormQueryKey(scope: CurrentScope, employeeId: string) {
  return [
    "hr",
    "employee-form",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    employeeId,
  ] as const;
}

export function employeeFormScopeChanged(
  previous: CurrentScope,
  next: CurrentScope,
): boolean {
  return (
    previous.company?.id !== next.company?.id ||
    previous.legalEntity?.id !== next.legalEntity?.id ||
    previous.brand?.id !== next.brand?.id ||
    previous.outlet?.id !== next.outlet?.id ||
    previous.kitchen?.id !== next.kitchen?.id
  );
}

export const employeeFormScopePolicy = Object.freeze({
  cancelInFlightOnChange: true,
  clearReadCacheOnChange: true,
  clearFormOnChange: true,
  closeSensitiveViewOnChange: true,
  returnToPath: "/hr/employees",
  persistentCache: false,
});

export const employeeFormDisplayPolicy = Object.freeze({
  hireDate: "date-only-no-timezone-conversion",
  instantTimezone: "Asia/Riyadh",
  moneyFields: false,
  currency: "backend-only-not-applicable",
  identifiers: "bidi-isolated",
});

export const employeeFormPrivacyPolicy = Object.freeze({
  urlFields: ["employeeId"],
  persistentStorage: false,
  persistentQueryCache: false,
  analyticsPayload: false,
  consoleLogging: false,
  productionScreenshots: false,
  fixtures: "synthetic-invalid-domain-only",
  clearOn: [
    "logout",
    "terminal-session-failure",
    "permission-loss",
    "scope-change",
  ],
});

export const employeeFormUnsupportedFields = Object.freeze({
  outletId: "assignment-step-server-selector",
  status: "server-owned",
  createAccount: "orchestration-optional-compensated",
  documentChecklist: "register-clean-file-ids-only",
});

export type EmployeeFormField =
  | "employeeNumber"
  | "fullNameEn"
  | "fullNameAr"
  | "phone"
  | "email"
  | "hireDate";

export function validateEmployeeForm(
  form: EmployeeFormViewModel,
): Readonly<Partial<Record<EmployeeFormField, string>>> {
  const errors: Partial<Record<EmployeeFormField, string>> = {};
  if (
    form.employeeNumber.trim().length === 0 ||
    form.employeeNumber.length > 100
  )
    errors.employeeNumber = "invalid";
  if (form.fullNameEn.trim().length === 0 || form.fullNameEn.length > 255)
    errors.fullNameEn = "invalid";
  if (form.fullNameAr.trim().length === 0 || form.fullNameAr.length > 255)
    errors.fullNameAr = "invalid";
  if (form.phone.trim().length === 0 || form.phone.length > 50)
    errors.phone = "invalid";
  if (
    form.email !== null &&
    (form.email.length > 255 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/u.test(form.email))
  )
    errors.email = "invalid";
  try {
    parseDateOnly(form.hireDate);
  } catch {
    errors.hireDate = "invalid";
  }
  return Object.freeze(errors);
}

export const employeeFormContract = Object.freeze({
  editLoad: generatedOperationDescriptor("getEmployee"),
  editMutation: generatedOperationDescriptor("updateEmployee"),
  createMutation: generatedOperationDescriptor("createEmployee"),
  createOrchestration: generatedOperationDescriptor(
    "orchestrateEmployeeCreation",
  ),
  resumeOrchestration: generatedOperationDescriptor("resumeEmployeeCreation"),
  editRouteOnly: false,
  employeeNumberMutableOnEdit: false,
  statusMutableOnEdit: false,
  companyServerOwned: true,
  initialStatusServerOwned: true,
  optimisticVersion: false,
  editAuditEvent: "hr.employee.sensitive_data.updated",
  recoverablePartialState: true,
  authoritativeAssignmentAccountAccessAndDocuments: true,
});

export type EmployeeFormState =
  | { readonly kind: "loading" }
  | { readonly kind: "empty" }
  | { readonly kind: "filtered-empty" }
  | { readonly kind: "permission-limited" }
  | { readonly kind: "validation" }
  | { readonly kind: "conflict" }
  | { readonly kind: "stale-version" }
  | { readonly kind: "rate-limited" }
  | { readonly kind: "integration-error" }
  | { readonly kind: "offline" }
  | { readonly kind: "disabled" }
  | { readonly kind: "submitting" }
  | { readonly kind: "not-found" }
  | {
      readonly kind: "success";
      readonly employee: EmployeeFormViewModel;
      readonly canSave: boolean;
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
  return value === null ? null : text(value, field);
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
