import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { loadEmployeeDetail } from "./api";
import { EmployeeDetailPage } from "./EmployeeDetailPage";
import type { EmployeeDetailState } from "./model";

export function EmployeeDetailRuntimePage(props: {
  readonly employeeId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, props.employeeId]),
    (signal) => loadEmployeeDetail(props.locale, props.employeeId, signal),
  );
  const state: EmployeeDetailState =
    result.kind === "success"
      ? { kind: "success", employee: result.value }
      : result;
  return (
    <EmployeeDetailPage
      {...props}
      canEdit={
        props.session?.effectivePermissions.includes(
          "hr.employee.sensitive.update",
        ) ?? false
      }
      fileAdapterAvailable={false}
      state={state}
    />
  );
}

export default EmployeeDetailRuntimePage;
