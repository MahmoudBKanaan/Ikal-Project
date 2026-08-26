import { useEffect, useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { BranchSelectorPage } from "./BranchSelectorPage";
import { loadBranchChoices } from "./api";
import {
  branchSelectionRemainsAuthorized,
  type BranchSelectorState,
} from "./model";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";
import { selectBranchScope } from "./scope-selection";
import { runtimeFailureKind } from "@shared/api/runtime-failure";

export function BranchSelectorRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly onChangeScope: (scope: CurrentScope) => Promise<void>;
}) {
  const { locale, scope, onChangeScope } = props;
  const [state, setState] = useState<BranchSelectorState>(
    scope.company === null ? { kind: "validation" } : { kind: "loading" },
  );
  const refreshGeneration = useBackendRefresh();
  useEffect(() => {
    const companyId = scope.company?.id;
    if (companyId === undefined) return;
    const controller = new AbortController();
    void loadBranchChoices(
      locale,
      companyId,
      scope.brand?.id ?? null,
      controller.signal,
    )
      .then(async ({ outlets, kitchens }) => {
        if (controller.signal.aborted) return;
        const outletSelectionIsAuthorized = branchSelectionRemainsAuthorized(
          outlets,
          scope.outlet?.id ?? null,
        );
        if (!outletSelectionIsAuthorized || scope.kitchen !== null) {
          await onChangeScope({
            ...scope,
            outlet: outletSelectionIsAuthorized ? scope.outlet : null,
            kitchen: null,
            department: null,
            salesChannel: null,
          });
        }
        setState(
          outlets.length === 0
            ? { kind: "empty" }
            : {
                kind: "success",
                outlets,
                kitchens,
                selectedOutletId: outletSelectionIsAuthorized
                  ? (scope.outlet?.id ?? null)
                  : null,
              },
        );
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted) {
          const kind = runtimeFailureKind(error);
          setState({ kind: kind === "not-found" ? "integration-error" : kind });
        }
      });
    return () => {
      controller.abort();
    };
  }, [locale, onChangeScope, scope, refreshGeneration]);
  const selectOutlet = (id: string) => {
    if (state.kind !== "success") return;
    const outlet = state.outlets.find((candidate) => candidate.id === id);
    if (outlet?.status !== "ACTIVE") return;
    void selectBranchScope({
      outlet,
      currentScope: scope,
      changeScope: onChangeScope,
    });
  };
  return (
    <BranchSelectorPage
      locale={locale}
      onSelectOutlet={selectOutlet}
      scope={scope}
      state={state}
    />
  );
}

export default BranchSelectorRuntimePage;
