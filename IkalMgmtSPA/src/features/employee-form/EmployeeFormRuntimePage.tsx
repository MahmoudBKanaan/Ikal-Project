import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useState } from "react";
import { parseDateOnly } from "@shared/api/adapters/date-time";
import { navigateTo } from "@routes/navigation";
import { useBackendResource } from "@shared/api/use-backend-resource";
import {
  createEmployee,
  loadEmployeeForm,
  loadEmployeeRelationshipOptions,
  updateEmployee,
} from "./api";
import { EmployeeFormPage } from "./EmployeeFormPage";
import {
  toCreateEmployeeCommand,
  toUpdateEmployeeCommand,
  type EmployeeFormState,
  type EmployeeFormViewModel,
} from "./model";

export function EmployeeFormRuntimePage(props: {
  readonly employeeId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const creating = props.employeeId === "new";
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const companyId = props.scope.company?.id ?? "";
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, props.employeeId, generation]),
    async (signal) => {
      if (companyId === "") throw new Error("Company scope is required");
      const [employee, relationshipOptions] = await Promise.all([
        creating
          ? Promise.resolve({
              id: "new",
              legalEntityId: props.scope.legalEntity?.id ?? null,
              brandId: props.scope.brand?.id ?? null,
              employeeNumber: "",
              fullNameEn: "",
              fullNameAr: "",
              phone: "",
              email: null,
              hireDate: parseDateOnly(new Date().toISOString().slice(0, 10)),
            })
          : loadEmployeeForm(props.locale, props.employeeId, signal),
        loadEmployeeRelationshipOptions(props.locale, companyId, signal),
      ]);
      return { employee, relationshipOptions };
    },
  );
  const state: EmployeeFormState =
    result.kind === "success"
      ? {
          kind: "success",
          employee: result.value.employee,
          canSave:
            props.session?.effectivePermissions.includes(
              creating ? "hr.employee.manage" : "hr.employee.sensitive.update",
            ) ?? false,
        }
      : result;
  const save = async (employee: EmployeeFormViewModel) => {
    if (submitting) return;
    setSubmitting(true);
    try {
      if (creating) {
        const created = await createEmployee(
          props.locale,
          toCreateEmployeeCommand(employee),
        );
        navigateTo(`/hr/employees/${created.id}`);
      } else {
        await updateEmployee(
          props.locale,
          props.employeeId,
          toUpdateEmployeeCommand(employee),
        );
        setGeneration((value) => value + 1);
      }
    } finally {
      setSubmitting(false);
    }
  };
  return (
    <EmployeeFormPage
      {...props}
      mode={creating ? "create" : "edit"}
      onSave={save}
      {...(result.kind === "success"
        ? { relationshipOptions: result.value.relationshipOptions }
        : {})}
      state={submitting ? { kind: "submitting" } : state}
    />
  );
}

export default EmployeeFormRuntimePage;
