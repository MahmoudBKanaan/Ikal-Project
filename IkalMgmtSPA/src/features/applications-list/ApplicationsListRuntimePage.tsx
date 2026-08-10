import { useEffect, useState } from "react";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import type { CurrentScope } from "@shared/scope/current-scope";
import { loadApplications } from "./api";
import { ApplicationsListPage } from "./ApplicationsListPage";
import type { ApplicationsListState } from "./model";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";

export function ApplicationsListRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
}) {
  const [state, setState] = useState<ApplicationsListState>({
    kind: "loading",
  });
  const refreshGeneration = useBackendRefresh();

  useEffect(() => {
    const controller = new AbortController();
    void loadApplications(
      props.locale,
      { jobPostId: null, status: null },
      controller.signal,
    )
      .then((applications) => {
        if (!controller.signal.aborted) {
          setState(
            applications.length === 0
              ? { kind: "empty" }
              : { kind: "success", applications },
          );
        }
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted) setState({ kind: failureKind(error) });
      });
    return () => {
      controller.abort();
    };
  }, [props.locale, props.scope, refreshGeneration]);

  return <ApplicationsListPage {...props} state={state} />;
}

function failureKind(
  error: unknown,
): Exclude<ApplicationsListState["kind"], "success"> {
  return runtimeFailureKind(error);
}

export default ApplicationsListRuntimePage;
