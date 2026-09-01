import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { EmployeeFormPage } from "./EmployeeFormPage";
import {
  adaptEmployeeForm,
  employeeFormAccess,
  employeeFormContract,
  employeeFormDisplayPolicy,
  employeeFormPrivacyPolicy,
  employeeFormQueryKey,
  employeeFormScopeChanged,
  employeeFormScopePolicy,
  employeeFormUnsupportedFields,
  toCreateEmployeeCommand,
  toUpdateEmployeeCommand,
  validateEmployeeForm,
} from "./model";
import {
  employeeRelationshipContracts,
  employeeRelationshipQueryKey,
  enabledEmployeeRelationshipOptions,
} from "./relationship-options";
import {
  allowEmployeeFormNavigation,
  compareEmployeeFormConflict,
  employeeFormConflictPolicy,
  reapplySelectedEmployeeChanges,
} from "./draft-recovery";
import {
  employeeAccountCreationPolicy,
  employeeDetailPathAfterSave,
  employeeDocumentUploadPolicy,
  invalidateAfterEmployeeSave,
} from "./mutation-safety";
import { mapEmployeeFormErrors } from "./field-errors";
import { Permission } from "@shared/permissions/permission-catalogue";
import { adaptEmployeeCreationOrchestration } from "./orchestration";

const id = "00000000-0000-4000-8000-000000000001";
const legalId = "00000000-0000-4000-8000-000000000002";
const brandId = "00000000-0000-4000-8000-000000000003";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;
const payload = {
  id,
  legalEntityId: legalId,
  brandId,
  employeeNumber: "EMP-001",
  fullNameEn: "Test Employee",
  fullNameAr: "موظف اختبار",
  phone: "+966500000000",
  email: "employee@example.invalid",
  hireDate: "2026-01-15",
  status: "ACTIVE",
};
const relationshipOptions = {
  legalEntities: [
    {
      id: legalId,
      labelAr: "الكيان",
      labelEn: "Legal entity",
      active: true,
      parentId: "company",
    },
  ],
  brands: [
    {
      id: brandId,
      labelAr: "العلامة",
      labelEn: "Brand",
      active: true,
      parentId: "company",
    },
  ],
  outlets: [],
  departments: [],
  costCentres: [],
} as const;

describe("Employee Form foundation", () => {
  it("adapts edit projection and excludes server-owned fields from update", () => {
    const form = adaptEmployeeForm(payload);
    expect(form).not.toHaveProperty("status");
    expect(toUpdateEmployeeCommand(form)).toEqual({
      legalEntityId: legalId,
      brandId,
      fullNameEn: "Test Employee",
      fullNameAr: "موظف اختبار",
      phone: "+966500000000",
      email: "employee@example.invalid",
      hireDate: "2026-01-15",
    });
    expect(employeeFormContract.employeeNumberMutableOnEdit).toBe(false);
    expect(toCreateEmployeeCommand(form)).toEqual({
      employeeNumber: "EMP-001",
      legalEntityId: legalId,
      brandId,
      fullNameEn: "Test Employee",
      fullNameAr: "موظف اختبار",
      phone: "+966500000000",
      email: "employee@example.invalid",
      hireDate: "2026-01-15",
    });
  });

  it("validates backend field lengths, email, and date-only values", () => {
    expect(validateEmployeeForm(adaptEmployeeForm(payload))).toEqual({});
    expect(
      validateEmployeeForm({
        ...adaptEmployeeForm(payload),
        email: "not-an-email",
        phone: "x".repeat(51),
      }),
    ).toEqual({ email: "invalid", phone: "invalid" });
  });

  it("prohibits sensitive browser persistence and unsupported controls", () => {
    expect(employeeFormPrivacyPolicy).toMatchObject({
      urlFields: ["employeeId"],
      persistentStorage: false,
      persistentQueryCache: false,
      analyticsPayload: false,
      consoleLogging: false,
      productionScreenshots: false,
      fixtures: "synthetic-invalid-domain-only",
    });
    expect(employeeFormUnsupportedFields).toEqual({
      outletId: "assignment-step-server-selector",
      status: "server-owned",
      createAccount: "orchestration-optional-compensated",
      documentChecklist: "register-clean-file-ids-only",
    });
  });

  it("uses only active server relationship options and scope-keys the reads", () => {
    const disabledBrand = {
      ...relationshipOptions.brands[0],
      id: "00000000-0000-4000-8000-000000000004",
      active: false,
    } as const;
    expect(
      enabledEmployeeRelationshipOptions({
        ...relationshipOptions,
        brands: [...relationshipOptions.brands, disabledBrand],
      }).brands,
    ).toEqual(relationshipOptions.brands);
    expect(employeeRelationshipQueryKey(scope)).toEqual([
      "hr",
      "employee-form-relationships",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
    expect(employeeRelationshipContracts).toMatchObject({
      source: "server-only",
      backendValidationFinal: true,
      outletFormField: true,
    });
  });

  it("guards dirty drafts and permits only explicit conflict reapply", () => {
    expect(allowEmployeeFormNavigation(false, () => false)).toBe(true);
    expect(allowEmployeeFormNavigation(true, () => false)).toBe(false);
    expect(
      compareEmployeeFormConflict(
        { fullNameEn: "Attempted", employeeNumber: "changed" },
        { fullNameEn: "Latest", employeeNumber: "original" },
      ),
    ).toEqual([
      { field: "fullNameEn", attempted: "Attempted", latest: "Latest" },
    ]);
    expect(
      reapplySelectedEmployeeChanges(
        { fullNameEn: "Latest", employeeNumber: "original" },
        { fullNameEn: "Attempted", employeeNumber: "changed" },
        ["fullNameEn", "employeeNumber"],
      ),
    ).toEqual({ fullNameEn: "Attempted", employeeNumber: "original" });
    expect(employeeFormConflictPolicy.blindReplay).toBe(false);
  });

  it("maps safe backend field errors without exposing rejected values", () => {
    const mapped = mapEmployeeFormErrors(
      {
        code: "VALIDATION_ERROR",
        message: "Invalid request",
        messageAr: null,
        details: [],
        fieldErrors: [
          {
            field: "phone",
            code: "invalid",
            message: "Invalid phone",
            rejectedValue: "+966-secret",
          },
        ],
      },
      "en",
    );
    expect(mapped.fields).toEqual({
      phone: "Check the value and try again.",
    });
    expect(JSON.stringify(mapped)).not.toContain("+966-secret");
  });

  it("fails closed for account/documents and invalidates after save", async () => {
    expect(employeeAccountCreationPolicy.selectable).toBe(true);
    expect(employeeDocumentUploadPolicy.enabled).toBe(true);
    expect(employeeDetailPathAfterSave(id)).toBe(`/hr/employees/${id}`);
    expect(() => employeeDetailPathAfterSave("not-an-id")).toThrow();
    const invalidateQueries = vi.fn().mockResolvedValue(undefined);
    await invalidateAfterEmployeeSave({ invalidateQueries }, scope, id);
    expect(invalidateQueries).toHaveBeenCalledTimes(3);
  });

  it("keeps create and edit permissions independent", () => {
    expect(
      employeeFormAccess(new Set([Permission.HrEmployeeManage]), "create"),
    ).toEqual({ mayLoad: true, maySave: true });
    expect(
      employeeFormAccess(
        new Set([
          Permission.HrEmployeeSensitiveRead,
          Permission.HrEmployeeSensitiveUpdate,
        ]),
        "edit",
      ),
    ).toEqual({ mayLoad: true, maySave: true });
    expect(
      employeeFormAccess(new Set([Permission.HrEmployeeManage]), "edit"),
    ).toEqual({ mayLoad: false, maySave: false });
  });

  it("keys edit reads by every scope and employee ID", () => {
    expect(employeeFormQueryKey(scope, id)).toEqual([
      "hr",
      "employee-form",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      id,
    ]);
    expect(
      employeeFormScopeChanged(scope, {
        ...scope,
        outlet: { id: "other-outlet", label: "Other outlet" },
      }),
    ).toBe(true);
    expect(employeeFormScopeChanged(scope, { ...scope })).toBe(false);
    expect(employeeFormScopePolicy).toMatchObject({
      cancelInFlightOnChange: true,
      clearReadCacheOnChange: true,
      clearFormOnChange: true,
      closeSensitiveViewOnChange: true,
      persistentCache: false,
    });
  });

  it("preserves date-only values and declares time/currency non-applicable", () => {
    expect(adaptEmployeeForm(payload).hireDate).toBe("2026-01-15");
    expect(employeeFormDisplayPolicy).toEqual({
      hireDate: "date-only-no-timezone-conversion",
      instantTimezone: "Asia/Riyadh",
      moneyFields: false,
      currency: "backend-only-not-applicable",
      identifiers: "bidi-isolated",
    });
  });

  it("renders bilingual form with immutable employee number", () => {
    render(
      <EmployeeFormPage
        employeeId={id}
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          employee: adaptEmployeeForm(payload),
          canSave: true,
        }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Edit employee" }),
    ).toBeVisible();
    expect(screen.getByDisplayValue("EMP-001")).toHaveAttribute("readonly");
    expect(screen.getByText(id)).toHaveAttribute("dir", "auto");
    expect(screen.getByRole("button", { name: "Save" })).toBeEnabled();
    expect(screen.getByRole("note")).toHaveTextContent(
      "Employee status is server-owned",
    );
  });

  it("renders supported create fields without making employee number immutable", () => {
    render(
      <EmployeeFormPage
        employeeId=""
        locale="en"
        mode="create"
        relationshipOptions={relationshipOptions}
        scope={scope}
        state={{
          kind: "success",
          employee: adaptEmployeeForm(payload),
          canSave: true,
        }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Create employee" }),
    ).toBeVisible();
    expect(screen.getByLabelText("Employee number")).not.toHaveAttribute(
      "readonly",
    );
    expect(screen.getByLabelText("Legal entity")).toHaveValue(legalId);
    expect(screen.getByLabelText("Brand")).toHaveValue(brandId);
    expect(
      screen.getByRole("list", { name: "Employee creation steps" }),
    ).toHaveClass("employee-creation-steps");
    expect(screen.getByRole("group", { name: "Identity" })).toBeVisible();
    expect(
      screen.getByRole("heading", { name: "Identity", level: 2 }),
    ).toBeVisible();
  });

  it("adapts compensated and recoverable partial orchestration state", () => {
    expect(
      adaptEmployeeCreationOrchestration({
        status: "PARTIAL",
        employeeId: id,
        userId: null,
        assignmentId: null,
        recoverable: true,
        steps: [
          {
            id: "IDENTITY",
            status: "COMPLETED",
            resourceId: id,
            errorCode: null,
          },
          {
            id: "ACCOUNT",
            status: "COMPENSATED",
            resourceId: null,
            errorCode: "integration-error",
          },
          {
            id: "ROLES",
            status: "BLOCKED",
            resourceId: null,
            errorCode: "account-missing",
          },
        ],
      }),
    ).toMatchObject({
      status: "PARTIAL",
      employeeId: id,
      recoverable: true,
      steps: [
        { id: "IDENTITY", status: "COMPLETED" },
        { id: "ACCOUNT", status: "COMPENSATED" },
        { id: "ROLES", status: "BLOCKED" },
      ],
    });
  });

  it("renders equivalent Arabic RTL fields and actions", () => {
    render(
      <EmployeeFormPage
        employeeId={id}
        locale="ar"
        scope={scope}
        state={{
          kind: "success",
          employee: adaptEmployeeForm(payload),
          canSave: true,
        }}
      />,
    );
    expect(screen.getByRole("heading", { name: "تعديل الموظف" })).toBeVisible();
    expect(screen.getByLabelText("الاسم بالعربية")).toHaveAttribute(
      "dir",
      "rtl",
    );
    expect(screen.getByLabelText("English name")).toHaveAttribute("dir", "ltr");
    expect(screen.getByRole("button", { name: "حفظ" })).toBeEnabled();
  });

  it.each([
    ["loading", "Loading employee form", "status", "true"],
    ["empty", "No employee data", "status", null],
    [
      "filtered-empty",
      "No employee data in the selected scope",
      "status",
      null,
    ],
    [
      "permission-limited",
      "Employee edit access is unavailable",
      "status",
      null,
    ],
    ["validation", "Employee validation failed", "alert", null],
    ["conflict", "Employee changed on the server", "alert", null],
    ["stale-version", "The displayed employee data is stale", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "HR service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["disabled", "Employee Form is unavailable", "status", null],
    ["submitting", "Saving employee", "status", "true"],
    ["not-found", "Page unavailable", "alert", null],
  ] as const)("renders %s accessibly", (kind, label, role, busy) => {
    render(
      <EmployeeFormPage
        employeeId={id}
        locale="en"
        scope={scope}
        state={{ kind }}
      />,
    );
    const region = screen.getByRole(role);
    expect(region).toHaveTextContent(label);
    if (busy) expect(region).toHaveAttribute("aria-busy", busy);
  });
});
