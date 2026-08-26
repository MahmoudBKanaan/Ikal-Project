import { useEffect, useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import { DashboardPage } from "./DashboardPage";
import { loadDashboard } from "./api";
import type { DashboardViewState } from "./dashboard-model";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";

export function DashboardRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
}) {
  const [viewState, setViewState] = useState<DashboardViewState>({
    state: "loading",
  });
  const refreshGeneration = useBackendRefresh();
  useEffect(() => {
    const controller = new AbortController();
    queueMicrotask(() => {
      if (!controller.signal.aborted) setViewState({ state: "loading" });
    });
    void loadDashboard(props.locale, props.scope, controller.signal)
      .then((nextState) => {
        if (controller.signal.aborted) return;
        setViewState(nextState);
      })
      .catch((error: unknown) => {
        if (controller.signal.aborted) return;
        const kind = runtimeFailureKind(error);
        setViewState({
          state: kind === "not-found" ? "integration-error" : kind,
        });
      });
    return () => {
      controller.abort();
    };
  }, [props.locale, props.scope, refreshGeneration]);
  return <DashboardPage {...props} viewState={viewState} />;
}

export default DashboardRuntimePage;
