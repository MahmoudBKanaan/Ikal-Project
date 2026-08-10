import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { loadEmployees } from "./api";
import { EmployeeListPage } from "./EmployeeListPage";
import type { EmployeeListState } from "./model";

export function EmployeeListRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope]),
    (signal) => loadEmployees(props.locale, signal),
  );
  const state: EmployeeListState =
    result.kind === "success"
      ? result.value.length === 0
        ? { kind: "empty" }
        : { kind: "success", employees: result.value }
      : result;
  return (
    <EmployeeListPage
      {...props}
      canCreate={
        props.session?.effectivePermissions.includes("hr.employee.manage") ??
        false
      }
      canViewDetail={
        props.session?.effectivePermissions.includes(
          "hr.employee.sensitive.read",
        ) ?? false
      }
      state={state}
    />
  );
}

export default EmployeeListRuntimePage;
