import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import {
  loadAllowedOrderActions,
  loadOrdersBoard,
  transitionOrder,
} from "./api";
import { assertServerAllowsAction } from "@shared/actions/server-actions";
import { OrdersBoardPage } from "./OrdersBoardPage";
import {
  ordersBoardFiltersForRiyadhDay,
  assertCurrentOrderVersion,
  type OrdersBoardFilters,
  type OrdersBoardState,
} from "./model";
import { useState } from "react";
import { loadBranchChoices } from "@features/branch-selector/api";

export function OrdersBoardRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [filters, setFilters] = useState<OrdersBoardFilters>(
    ordersBoardFiltersForRiyadhDay,
  );
  const [refreshGeneration, setRefreshGeneration] = useState(0);
  const companyId = props.scope.company?.id ?? "";
  const branchChoices = useBackendResource(
    JSON.stringify([
      "orders-branch-filters",
      props.locale,
      companyId,
      props.scope.legalEntity?.id,
      props.scope.brand?.id,
    ]),
    (signal) =>
      companyId
        ? loadBranchChoices(
            props.locale,
            companyId,
            props.scope.brand?.id ?? null,
            signal,
          )
        : Promise.resolve({ outlets: [], kitchens: [] }),
  );
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, filters, refreshGeneration]),
    (signal) => loadOrdersBoard(props.locale, props.scope, filters, signal),
  );
  const state: OrdersBoardState =
    result.kind === "success"
      ? { kind: "success", page: result.value }
      : {
          kind: result.kind === "not-found" ? "integration-error" : result.kind,
        };
  return (
    <OrdersBoardPage
      {...props}
      effectivePermissions={new Set(props.session?.effectivePermissions ?? [])}
      filters={filters}
      outletOptions={
        branchChoices.kind === "success"
          ? branchChoices.value.outlets.filter(
              (outlet) =>
                !props.scope.legalEntity ||
                outlet.legalEntityId === props.scope.legalEntity.id,
            )
          : []
      }
      kitchenOptions={
        branchChoices.kind === "success" ? branchChoices.value.kitchens : []
      }
      onFiltersChange={(nextFilters) => {
        setFilters(nextFilters);
      }}
      onPageChange={(page) => {
        setFilters((current) => ({ ...current, page }));
      }}
      pollingEnabled
      onRefresh={() => {
        setRefreshGeneration((value) => value + 1);
      }}
      onAction={async (orderId, action, expectedVersion, reason) => {
        const allowedActions = await loadAllowedOrderActions(
          props.locale,
          orderId,
        );
        assertCurrentOrderVersion(expectedVersion, allowedActions.version);
        assertServerAllowsAction(allowedActions.validActions, action);
        await transitionOrder(props.locale, orderId, action, reason);
        setRefreshGeneration((value) => value + 1);
      }}
      state={state}
    />
  );
}

export default OrdersBoardRuntimePage;
