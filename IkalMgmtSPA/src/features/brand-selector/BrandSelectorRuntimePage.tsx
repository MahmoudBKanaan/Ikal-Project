import { useEffect, useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { BrandSelectorPage } from "./BrandSelectorPage";
import { loadBrandChoices } from "./api";
import { selectionRemainsAuthorized, type BrandSelectorState } from "./model";
import { selectAuthorizedBrand } from "./scope-selection";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";
import { Scope } from "@shared/scope/scope-catalogue";
import { runtimeFailureKind } from "@shared/api/runtime-failure";

export function BrandSelectorRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly onChangeScope: (scope: CurrentScope) => Promise<void>;
}) {
  const { locale, scope, session, onChangeScope } = props;
  const [state, setState] = useState<BrandSelectorState>(
    props.scope.company === null ? { kind: "validation" } : { kind: "loading" },
  );
  const refreshGeneration = useBackendRefresh();
  useEffect(() => {
    const companyId = scope.company?.id;
    if (companyId === undefined) return;
    const allBrandsAllowed =
      session?.resolvedScopes.some(
        (resolvedScope) => resolvedScope.type === Scope.IkalCompany,
      ) ?? false;
    const controller = new AbortController();
    void loadBrandChoices(
      locale,
      companyId,
      allBrandsAllowed ? null : (scope.legalEntity?.id ?? null),
      controller.signal,
    )
      .then(async (brands) => {
        if (controller.signal.aborted) return;
        if (!selectionRemainsAuthorized(brands, scope.brand?.id ?? null)) {
          const replacement = allBrandsAllowed
            ? undefined
            : brands.find((brand) => brand.status === "ACTIVE");
          if (
            replacement === undefined &&
            !allBrandsAllowed &&
            brands.length > 0
          ) {
            setState({ kind: "permission-limited" });
            return;
          }
          if (replacement === undefined) {
            await onChangeScope({
              ...scope,
              brand: null,
              outlet: null,
              kitchen: null,
              department: null,
              salesChannel: null,
            });
          } else {
            await selectAuthorizedBrand({
              brand: replacement,
              currentScope: scope,
              changeScope: onChangeScope,
            });
          }
        }
        setState(
          brands.length === 0
            ? { kind: "empty" }
            : {
                kind: "success",
                brands,
                selectedBrandId: selectionRemainsAuthorized(
                  brands,
                  scope.brand?.id ?? null,
                )
                  ? (scope.brand?.id ?? null)
                  : null,
                allBrandsAllowed,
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

  const select = (brandId: string | null) => {
    const brand =
      state.kind === "success"
        ? state.brands.find((candidate) => candidate.id === brandId)
        : undefined;
    if (brand !== undefined && brand.status !== "ACTIVE") return;
    if (brand === undefined) {
      if (brandId !== null) return;
      void props.onChangeScope({
        ...props.scope,
        brand: null,
        outlet: null,
        kitchen: null,
        department: null,
        salesChannel: null,
      });
      return;
    }
    void selectAuthorizedBrand({
      brand,
      currentScope: props.scope,
      changeScope: props.onChangeScope,
    });
  };
  return (
    <BrandSelectorPage
      locale={props.locale}
      onSelect={select}
      scope={props.scope}
      state={state}
    />
  );
}

export default BrandSelectorRuntimePage;
