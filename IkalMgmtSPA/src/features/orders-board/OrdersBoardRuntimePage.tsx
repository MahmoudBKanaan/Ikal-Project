import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { loadOrdersBoard, transitionOrder } from "./api";
import { OrdersBoardPage } from "./OrdersBoardPage";
import { defaultOrdersBoardFilters, type OrdersBoardFilters, type OrdersBoardState } from "./model";
import { useState } from "react";

export function OrdersBoardRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [filters, setFilters] = useState<OrdersBoardFilters>(defaultOrdersBoardFilters);
  const [refreshGeneration, setRefreshGeneration] = useState(0);
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, filters, refreshGeneration]),
    (signal) =>
      loadOrdersBoard(
        props.locale,
        props.scope,
        filters,
        signal,
      ),
  );
  const state: OrdersBoardState =
    result.kind === "success"
      ? result.value.orders.length === 0
        ? { kind: "empty" }
        : { kind: "success", page: result.value }
      : {
          kind: result.kind === "not-found" ? "integration-error" : result.kind,
        };
  return (
    <OrdersBoardPage
      {...props}
      effectivePermissions={new Set(props.session?.effectivePermissions ?? [])}
      filters={filters}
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
      onAction={async (orderId, action) => {
        await transitionOrder(props.locale, orderId, action);
        setRefreshGeneration((value) => value + 1);
      }}
      state={state}
    />
  );
}

export default OrdersBoardRuntimePage;
