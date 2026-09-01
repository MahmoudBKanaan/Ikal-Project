import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { loadComplaints } from "./api";
import { ComplaintsPage } from "./ComplaintsPage";
import {
  defaultComplaintQueueFilters,
  type ComplaintQueueFilters,
  type ComplaintsState,
} from "./model";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";

export function ComplaintsRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [state, setState] = useState<ComplaintsState>({ kind: "loading" });
  const [filters, setFilters] = useState<ComplaintQueueFilters>({
    ...defaultComplaintQueueFilters,
    brandId: props.scope.brand?.id ?? null,
  });
  const refreshGeneration = useBackendRefresh();
  const navigate = useNavigate();

  useEffect(() => {
    const controller = new AbortController();
    const scopedFilters = {
      ...filters,
      brandId: props.scope.brand?.id ?? null,
    };
    void loadComplaints(props.locale, scopedFilters, controller.signal)
      .then((page) => {
        if (!controller.signal.aborted) {
          setState(
            page.complaints.length === 0
              ? {
                  kind:
                    activeFilterCount(scopedFilters) > 0
                      ? "filtered-empty"
                      : "empty",
                }
              : { kind: "success", complaints: page.complaints },
          );
        }
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted) setState({ kind: failureKind(error) });
      });
    return () => {
      controller.abort();
    };
  }, [props.locale, props.scope.brand?.id, filters, refreshGeneration]);

  return (
    <ComplaintsPage
      {...props}
      filters={filters}
      onApplyFilters={(nextFilters) => {
        setState({ kind: "loading" });
        setFilters({
          ...nextFilters,
          brandId: props.scope.brand?.id ?? null,
          page: 0,
        });
      }}
      onSelect={(complaintId) => {
        void navigate(`/complaints/${complaintId}`);
      }}
      state={state}
    />
  );
}

function activeFilterCount(filters: ComplaintQueueFilters): number {
  return [
    filters.customerId,
    filters.status,
    filters.category,
    filters.assignedTo,
    filters.createdFrom,
    filters.createdTo,
  ].filter(Boolean).length;
}

function failureKind(
  error: unknown,
): Exclude<ComplaintsState["kind"], "success"> {
  return runtimeFailureKind(error);
}

export default ComplaintsRuntimePage;
