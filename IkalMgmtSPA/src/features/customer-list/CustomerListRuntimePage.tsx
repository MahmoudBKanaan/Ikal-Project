import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { loadCustomers } from "./api";
import { CustomerListPage } from "./CustomerListPage";
import type { CustomerListState } from "./model";
import { useState } from "react";

export function CustomerListRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [filters, setFilters] = useState({
    query: "",
    status: null as string | null,
    page: 0,
    size: 20,
  });
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, filters]),
    (signal) => loadCustomers(props.locale, filters, signal),
  );
  const state: CustomerListState =
    result.kind === "success"
      ? result.value.customers.length === 0
        ? {
            kind:
              filters.query.trim() !== "" || filters.status !== null
                ? "filtered-empty"
                : "empty",
          }
        : {
            kind: "success",
            page: result.value,
            canExport:
              props.session?.effectivePermissions.includes(
                "crm.customer.export",
              ) ?? false,
          }
      : {
          kind: result.kind === "not-found" ? "integration-error" : result.kind,
        };
  return (
    <CustomerListPage
      {...props}
      filters={filters}
      onFiltersChange={(next) => {
        setFilters((current) => ({ ...current, ...next, page: 0 }));
      }}
      onPageChange={(page) => {
        setFilters((current) => ({ ...current, page }));
      }}
      state={state}
    />
  );
}

export default CustomerListRuntimePage;
