import { useEffect, useState } from "react";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { normalizePermissionSet } from "@shared/permissions/permission-set";
import { loadApplications } from "./api";
import { ApplicationsListPage } from "./ApplicationsListPage";
import {
  applicationFiltersAreActive,
  defaultApplicationFilters,
  type ApplicationFilters,
  type ApplicationsListState,
} from "./model";
import {
  consumeApplicationReturnFilters,
  mayUseApplicationDetailRoute,
} from "./queue-policy";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";

export function ApplicationsListRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session?: CurrentUserSession | null;
  readonly detailRouteEnabled?: boolean;
}) {
  const [state, setState] = useState<ApplicationsListState>({
    kind: "loading",
  });
  const [filters, setFilters] = useState<ApplicationFilters>(() => {
    const restored = consumeApplicationReturnFilters();
    return restored === null
      ? defaultApplicationFilters
      : { ...defaultApplicationFilters, ...restored };
  });
  const refreshGeneration = useBackendRefresh();
  const permissions = normalizePermissionSet(
    props.session?.effectivePermissions ?? [],
  );

  useEffect(() => {
    const controller = new AbortController();
    const requestFilters: ApplicationFilters = {
      ...filters,
      jobPostId:
        filters.jobPostId !== null &&
        /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
          filters.jobPostId,
        )
          ? filters.jobPostId
          : null,
    };
    void loadApplications(props.locale, requestFilters, controller.signal)
      .then((page) => {
        if (controller.signal.aborted) return;
        if (page.totalElements === 0) {
          setState({
            kind: applicationFiltersAreActive(requestFilters)
              ? "filtered-empty"
              : "empty",
          });
          return;
        }
        setState({ kind: "success", page });
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted) setState({ kind: failureKind(error) });
      });
    return () => {
      controller.abort();
    };
  }, [props.locale, props.scope, refreshGeneration, filters]);

  return (
    <ApplicationsListPage
      locale={props.locale}
      scope={props.scope}
      filters={filters}
      onFiltersChange={setFilters}
      canOpenDetail={mayUseApplicationDetailRoute({
        effectivePermissions: permissions,
        detailRouteEnabled: props.detailRouteEnabled === true,
      })}
      state={state}
    />
  );
}

function failureKind(
  error: unknown,
): Exclude<ApplicationsListState["kind"], "success"> {
  return runtimeFailureKind(error);
}

export default ApplicationsListRuntimePage;
