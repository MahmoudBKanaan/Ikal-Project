import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { useState } from "react";
import { loadOrderDetail, transitionOrderDetail } from "./api";
import { OrderDetailPage } from "./OrderDetailPage";
import type { OrderDetailState } from "./model";

export function OrderDetailRuntimePage(props: {
  readonly orderId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [refreshGeneration, setRefreshGeneration] = useState(0);
  const result = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      props.orderId,
      refreshGeneration,
    ]),
    (signal) => loadOrderDetail(props.locale, props.orderId, signal),
  );
  const state: OrderDetailState =
    result.kind === "success"
      ? { kind: "success", order: result.value }
      : result.kind === "validation"
        ? { kind: "integration-error" }
        : result;
  return (
    <OrderDetailPage
      {...props}
      effectivePermissions={new Set(props.session?.effectivePermissions ?? [])}
      onAction={async (action) => {
        await transitionOrderDetail(props.locale, props.orderId, action);
        setRefreshGeneration((generation) => generation + 1);
      }}
      reloadLatest={() => {
        setRefreshGeneration((generation) => generation + 1);
        return Promise.resolve();
      }}
      requestActionConfirmation={(action) => {
        const reason =
          action === "CANCEL"
            ? window.prompt(
                props.locale === "ar" ? "سبب الإلغاء" : "Cancellation reason",
              )
            : null;
        if (action === "CANCEL" && (reason === null || reason.trim() === "")) {
          return Promise.resolve({ confirmed: false, reason: null });
        }
        return Promise.resolve({
          confirmed: window.confirm(
            props.locale === "ar"
              ? `تأكيد الإجراء: ${action}`
              : `Confirm action: ${action}`,
          ),
          reason,
        });
      }}
      state={state}
    />
  );
}

export default OrderDetailRuntimePage;
