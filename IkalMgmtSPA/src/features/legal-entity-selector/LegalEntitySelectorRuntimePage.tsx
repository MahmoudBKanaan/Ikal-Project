import { useEffect, useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { Scope } from "@shared/scope/scope-catalogue";
import { LegalEntitySelectorPage } from "./LegalEntitySelectorPage";
import { loadLegalEntityChoices } from "./api";
import type { LegalEntitySelectorState } from "./model";
import { legalEntitySelectionRemainsAuthorized } from "./model";
import { selectLegalEntityScope } from "./scope-selection";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";
import { runtimeFailureKind } from "@shared/api/runtime-failure";

export function LegalEntitySelectorRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly onChangeScope: (scope: CurrentScope) => Promise<void>;
}) {
  const { locale, scope, session, onChangeScope } = props;
  const [state, setState] = useState<LegalEntitySelectorState>(
    props.scope.company === null ? { kind: "validation" } : { kind: "loading" },
  );
  const refreshGeneration = useBackendRefresh();
  useEffect(() => {
    const companyId = scope.company?.id;
    if (companyId === undefined) return;
    const controller = new AbortController();
    void loadLegalEntityChoices(locale, companyId, controller.signal)
      .then(async (entities) => {
        if (controller.signal.aborted) return;
        const companyWideAllowed =
          session?.resolvedScopes.some(
            (scope) => scope.type === Scope.IkalCompany,
          ) ?? false;
        if (
          !legalEntitySelectionRemainsAuthorized(
            entities,
            scope.legalEntity?.id ?? null,
          )
        ) {
          const replacement = companyWideAllowed
            ? null
            : (entities.find((entity) => entity.status === "ACTIVE") ?? null);
          if (replacement === null && !companyWideAllowed) {
            setState({ kind: "permission-limited" });
            return;
          }
          await selectLegalEntityScope({
            entity: replacement,
            companyWideAllowed,
            currentScope: scope,
            changeScope: onChangeScope,
          });
        }
        setState(
          entities.length === 0
            ? { kind: "empty" }
            : {
                kind: "success",
                entities,
                selectedId: legalEntitySelectionRemainsAuthorized(
                  entities,
                  scope.legalEntity?.id ?? null,
                )
                  ? (scope.legalEntity?.id ?? null)
                  : companyWideAllowed
                    ? null
                    : (entities.find((entity) => entity.status === "ACTIVE")
                        ?.id ?? null),
                companyWideAllowed,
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
  }, [locale, onChangeScope, scope, session, refreshGeneration]);
  const select = (id: string | null) => {
    const entity =
      state.kind === "success"
        ? state.entities.find((candidate) => candidate.id === id)
        : undefined;
    if (entity !== undefined && entity.status !== "ACTIVE") return;
    if (id !== null && entity === undefined) return;
    void selectLegalEntityScope({
      entity: entity ?? null,
      companyWideAllowed: state.kind === "success" && state.companyWideAllowed,
      currentScope: props.scope,
      changeScope: props.onChangeScope,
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
