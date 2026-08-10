import { useEffect, useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { BrandSelectorPage } from "./BrandSelectorPage";
import { loadBrandChoices } from "./api";
import type { BrandSelectorState } from "./model";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";

export function BrandSelectorRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly onChangeScope: (scope: CurrentScope) => Promise<void>;
}) {
  const [state, setState] = useState<BrandSelectorState>(
    props.scope.company === null ? { kind: "validation" } : { kind: "loading" },
  );
  const refreshGeneration = useBackendRefresh();
  useEffect(() => {
    const companyId = props.scope.company?.id;
    if (companyId === undefined) return;
    const controller = new AbortController();
    void loadBrandChoices(
      props.locale,
      companyId,
      props.scope.legalEntity?.id ?? null,
      controller.signal,
    )
      .then((brands) => {
        if (controller.signal.aborted) return;
        setState(
          brands.length === 0
            ? { kind: "empty" }
            : {
                kind: "success",
                brands,
                selectedBrandId: props.scope.brand?.id ?? null,
                allBrandsAllowed:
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
    props.scope.brand?.id,
    props.scope.company?.id,
    props.scope.legalEntity?.id,
    props.session,
    refreshGeneration,
  ]);

  const select = (brandId: string | null) => {
    const brand =
      state.kind === "success"
        ? state.brands.find((candidate) => candidate.id === brandId)
        : undefined;
    if (brand !== undefined && brand.status !== "ACTIVE") return;
    void props.onChangeScope({
      ...props.scope,
      brand:
        brand === undefined
          ? null
          : { id: brand.id, label: brand.name[props.locale] },
      outlet: null,
      kitchen: null,
      department: null,
      salesChannel: null,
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
