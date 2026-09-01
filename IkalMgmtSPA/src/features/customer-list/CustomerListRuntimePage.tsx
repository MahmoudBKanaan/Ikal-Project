import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import {
  exportCustomers,
  loadCustomers,
  type CustomerSearchParameters,
} from "./api";
import { CustomerListPage } from "./CustomerListPage";
import { mayLinkCustomerDetail, type CustomerListState } from "./model";
import { useState } from "react";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import { requestConfirmation } from "@shared/ui/confirmation-flow";

export function CustomerListRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly customerDetailEnabled?: boolean;
}) {
  const [filters, setFilters] = useState<CustomerSearchParameters>({
    query: "",
    status: null as string | null,
    page: 0,
    size: 20,
    sortBy: "createdAt",
    sortDirection: "DESC",
  });
  const [exportStatus, setExportStatus] = useState<string | null>(null);
  const mayRead = sessionHasPermission(props.session, Permission.CustomerRead);
  const mayExport = sessionHasPermission(
    props.session,
    Permission.CustomerExport,
  );
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, filters, mayRead]),
    (signal) =>
      mayRead
        ? loadCustomers(props.locale, filters, signal)
        : Promise.reject(new Error("permission-limited")),
  );
  const state: CustomerListState = !mayRead
    ? { kind: "permission-limited" }
    : result.kind === "success"
      ? {
          kind: "success",
          page: result.value,
          canExport:
            mayExport &&
            (filters.query.trim() !== "" || filters.status !== null),
        }
      : {
          kind: result.kind === "not-found" ? "integration-error" : result.kind,
        };
  return (
    <CustomerListPage
      canOpenDetail={mayLinkCustomerDetail({
        effectivePermissions: new Set(
          props.session?.effectivePermissions ?? [],
        ),
        detailRouteAvailable: props.customerDetailEnabled === true,
      })}
      locale={props.locale}
      scope={props.scope}
      filters={filters}
      onFiltersChange={(next) => {
        setFilters((current) => ({ ...current, ...next, page: 0 }));
      }}
      onPageChange={(page) => {
        setFilters((current) => ({ ...current, page }));
      }}
      state={state}
      exportStatus={exportStatus}
      onExport={async () => {
        const confirmed = await requestConfirmation({
          title: "Export filtered customers",
          consequence:
            "A bounded, masked customer file will be generated and the download will be audited.",
          scope:
            props.scope.brand?.label ??
            props.scope.company?.label ??
            "Company scope",
        });
        if (!confirmed) return;
        try {
          await exportCustomers(props.locale, filters, (next) => {
            setExportStatus(next.phase);
          });
        } finally {
          setExportStatus(null);
        }
      }}
    />
  );
}

export default CustomerListRuntimePage;
