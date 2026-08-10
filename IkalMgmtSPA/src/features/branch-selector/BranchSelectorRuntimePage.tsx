import { useEffect, useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { BranchSelectorPage } from "./BranchSelectorPage";
import { loadBranchChoices } from "./api";
import type { BranchSelectorState } from "./model";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";

export function BranchSelectorRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly onChangeScope: (scope: CurrentScope) => Promise<void>;
}) {
  const [state, setState] = useState<BranchSelectorState>(
    props.scope.company === null ? { kind: "validation" } : { kind: "loading" },
  );
  const refreshGeneration = useBackendRefresh();
  useEffect(() => {
    const companyId = props.scope.company?.id;
    if (companyId === undefined) return;
    const controller = new AbortController();
    void loadBranchChoices(
      props.locale,
      companyId,
      props.scope.brand?.id ?? null,
      controller.signal,
    )
      .then(({ outlets, kitchens }) => {
        if (controller.signal.aborted) return;
        setState(
          outlets.length === 0
            ? { kind: "empty" }
            : {
                kind: "success",
                outlets,
                kitchens,
                selectedOutletId: props.scope.outlet?.id ?? null,
                selectedKitchenId: props.scope.kitchen?.id ?? null,
              },
        );
      })
      .catch(() => {
        if (!controller.signal.aborted) setState({ kind: "integration-error" });
      });
    return () => {
      controller.abort();
    };
  }, [
    props.locale,
    props.scope.brand?.id,
    props.scope.company?.id,
    props.scope.kitchen?.id,
    props.scope.outlet?.id,
    refreshGeneration,
  ]);
  const selectOutlet = (id: string) => {
    if (state.kind !== "success") return;
    const outlet = state.outlets.find((candidate) => candidate.id === id);
    if (outlet?.status !== "ACTIVE") return;
    void props.onChangeScope({
      ...props.scope,
      outlet: { id: outlet.id, label: outlet.name[props.locale] },
      kitchen: null,
      department: null,
      salesChannel: null,
    });
  };
  const selectKitchen = (id: string) => {
    if (state.kind !== "success") return;
    const kitchen = state.kitchens.find((candidate) => candidate.id === id);
    if (
      kitchen?.status !== "ACTIVE" ||
      kitchen.outletId !== props.scope.outlet?.id
    )
      return;
    void props.onChangeScope({
      ...props.scope,
      kitchen: { id: kitchen.id, label: kitchen.name[props.locale] },
      department: null,
    });
  };
  return (
    <BranchSelectorPage
      locale={props.locale}
      onSelectKitchen={selectKitchen}
      onSelectOutlet={selectOutlet}
      scope={props.scope}
      state={state}
    />
  );
}

export default BranchSelectorRuntimePage;
