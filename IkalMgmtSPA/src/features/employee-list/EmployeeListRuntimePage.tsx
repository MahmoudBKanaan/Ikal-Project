import { useMemo, useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import { loadEmployees } from "./api";
import { EmployeeListPage } from "./EmployeeListPage";
import type { EmployeeListFilters, EmployeeListState } from "./model";

const initialFilters: EmployeeListFilters = Object.freeze({
  legalEntityId: null,
  departmentId: null,
  brandId: null,
  outletId: null,
  status: null,
  documentExpiry: null,
  query: null,
  page: 0,
  size: 20,
});

export function EmployeeListRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [filters, setFilters] = useState<EmployeeListFilters>(initialFilters);
  const effectiveFilters = useMemo<EmployeeListFilters>(
    () => ({
      ...filters,
      legalEntityId: props.scope.legalEntity?.id ?? filters.legalEntityId,
      departmentId: props.scope.department?.id ?? filters.departmentId,
      brandId: props.scope.brand?.id ?? filters.brandId,
      outletId: props.scope.outlet?.id ?? filters.outletId,
    }),
    [filters, props.scope],
  );
  const mayLoad = sessionHasPermission(
    props.session,
    Permission.HrEmployeeRead,
  );
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, effectiveFilters, mayLoad]),
    (signal) =>
      mayLoad
        ? loadEmployees(props.locale, effectiveFilters, signal)
        : Promise.resolve(null),
  );
  const hasFilters =
    effectiveFilters.legalEntityId !== null ||
    effectiveFilters.departmentId !== null ||
    effectiveFilters.brandId !== null ||
    effectiveFilters.outletId !== null ||
    effectiveFilters.status !== null ||
    effectiveFilters.documentExpiry !== null ||
    effectiveFilters.query !== null;
  const state: EmployeeListState = !mayLoad
    ? { kind: "permission-limited" }
    : result.kind === "success" && result.value !== null
      ? result.value.employees.length === 0
        ? { kind: hasFilters ? "filtered-empty" : "empty" }
        : { kind: "success", page: result.value }
      : result.kind === "success"
        ? { kind: "permission-limited" }
        : result;
  return (
    <EmployeeListPage
      {...props}
      canCreate={sessionHasPermission(
        props.session,
        Permission.HrEmployeeManage,
      )}
      canViewDetail={sessionHasPermission(
        props.session,
        Permission.HrEmployeeSensitiveRead,
      )}
      filters={effectiveFilters}
      lockedFilters={{
        legalEntity: props.scope.legalEntity !== null,
        department: props.scope.department != null,
        brand: props.scope.brand !== null,
        outlet: props.scope.outlet !== null,
      }}
      onFiltersChange={(next) => {
        setFilters({ ...next, page: 0 });
      }}
      onPageChange={(page) => {
        setFilters((current) => ({ ...current, page }));
      }}
      state={state}
    />
  );
}

export default EmployeeListRuntimePage;
