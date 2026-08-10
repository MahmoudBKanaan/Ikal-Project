import { useEffect, useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { LegalEntitySelectorPage } from "./LegalEntitySelectorPage";
import { loadLegalEntityChoices } from "./api";
import type { LegalEntitySelectorState } from "./model";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";

export function LegalEntitySelectorRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly onChangeScope: (scope: CurrentScope) => Promise<void>;
}) {
  const [state, setState] = useState<LegalEntitySelectorState>(
    props.scope.company === null ? { kind: "validation" } : { kind: "loading" },
  );
  const refreshGeneration = useBackendRefresh();
  useEffect(() => {
    const companyId = props.scope.company?.id;
    if (companyId === undefined) return;
    const controller = new AbortController();
    void loadLegalEntityChoices(props.locale, companyId, controller.signal)
      .then((entities) => {
        if (controller.signal.aborted) return;
        setState(
          entities.length === 0
            ? { kind: "empty" }
            : {
                kind: "success",
                entities,
                selectedId: props.scope.legalEntity?.id ?? null,
                companyWideAllowed:
                  props.session?.resolvedScopes.some(
                    (scope) => scope.type === "IKAL_COMPANY",
                  ) ?? false,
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
    props.scope.company?.id,
    props.scope.legalEntity?.id,
    props.session,
    refreshGeneration,
  ]);
  const select = (id: string | null) => {
    const entity =
      state.kind === "success"
        ? state.entities.find((candidate) => candidate.id === id)
        : undefined;
    if (entity !== undefined && entity.status !== "ACTIVE") return;
    void props.onChangeScope({
      ...props.scope,
      legalEntity:
        entity === undefined
          ? null
          : { id: entity.id, label: entity.name[props.locale] },
      brand: null,
      outlet: null,
      kitchen: null,
      department: null,
      salesChannel: null,
    });
  };
  return (
    <LegalEntitySelectorPage
      locale={props.locale}
      onSelect={select}
      scope={props.scope}
      state={state}
    />
  );
}

export default LegalEntitySelectorRuntimePage;
