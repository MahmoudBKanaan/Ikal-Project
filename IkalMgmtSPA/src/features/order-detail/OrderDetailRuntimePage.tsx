import { requestConfirmation } from "@shared/ui/confirmation-flow";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { useCallback, useState } from "react";
import { useBoundedPolling } from "@shared/api/use-bounded-polling";
import { assertServerAllowsAction } from "@shared/actions/server-actions";
import {
  approveOrderRefund,
  assignOrderDelivery,
  loadOrderAuditEvents,
  loadOrderDelivery,
  loadOrderDetail,
  loadOrderHistory,
  loadOrderPaymentAggregate,
  loadOrderPaymentEvents,
  rejectOrderRefund,
  requestOrderRefund,
  retryOrderPayment,
  transitionOrderDetail,
  verifyOrderPayment,
} from "./api";
import { OrderDetailPage } from "./OrderDetailPage";
import type { OrderDetailState } from "./model";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";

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
    async (signal) => {
      const canReadPayments = sessionHasPermission(
        props.session,
        Permission.PaymentRead,
      );
      const canReadDelivery = sessionHasPermission(
        props.session,
        Permission.DeliveryRead,
      );
      const canReadAudit = sessionHasPermission(
        props.session,
        Permission.AuditRead,
      );
      const [
        order,
        history,
        paymentAggregate,
        paymentEvents,
        delivery,
        auditEvents,
      ] = await Promise.all([
        loadOrderDetail(props.locale, props.orderId, signal),
        loadOrderHistory(props.locale, props.orderId, signal).catch(() => []),
        canReadPayments
          ? loadOrderPaymentAggregate(
              props.locale,
              props.orderId,
              signal,
            ).catch(() => null)
          : Promise.resolve(undefined),
        canReadPayments
          ? loadOrderPaymentEvents(props.locale, props.orderId, signal).catch(
              () => [],
            )
          : Promise.resolve([]),
        canReadDelivery
          ? loadOrderDelivery(props.locale, props.orderId, signal).catch(
              () => null,
            )
          : Promise.resolve(null),
        canReadAudit
          ? loadOrderAuditEvents(props.locale, props.orderId, signal).catch(
              () => [],
            )
          : Promise.resolve([]),
      ]);
      return {
        order,
        history,
        paymentAggregate,
        paymentEvents,
        delivery,
        auditEvents,
      };
    },
  );
  const state: OrderDetailState =
    result.kind === "success"
      ? { kind: "success", order: result.value.order }
      : result.kind === "validation"
        ? { kind: "integration-error" }
        : result;
  const refresh = useCallback(() => {
    setRefreshGeneration((generation) => generation + 1);
  }, []);
  useBoundedPolling({
    key: `order-detail:${props.orderId}`,
    enabled: result.kind === "success",
    terminal:
      result.kind === "success" &&
      result.value.order.serverValidActions.length === 0,
    intervalMs: 10_000,
    maximumAttempts: 120,
    poll: refresh,
  });
  return (
    <OrderDetailPage
      {...props}
      effectivePermissions={new Set(props.session?.effectivePermissions ?? [])}
      history={result.kind === "success" ? result.value.history : []}
      paymentEvents={
        result.kind === "success" ? result.value.paymentEvents : []
      }
      delivery={result.kind === "success" ? result.value.delivery : null}
      auditEvents={result.kind === "success" ? result.value.auditEvents : []}
      {...(result.kind === "success" &&
      result.value.paymentAggregate !== undefined
        ? { paymentAggregate: result.value.paymentAggregate }
        : {})}
      {...(sessionHasPermission(props.session, Permission.OrdersOrderRefund)
        ? {
            onRefund: async () => {
              await requestOrderRefund(props.locale, props.orderId);
              setRefreshGeneration((generation) => generation + 1);
            },
          }
        : {})}
      {...(sessionHasPermission(props.session, Permission.OrdersRefundApprove)
        ? {
            onRejectRefund: async (reason: string) => {
              await rejectOrderRefund(props.locale, props.orderId, reason);
              setRefreshGeneration((generation) => generation + 1);
            },
          }
        : {})}
      {...(sessionHasPermission(props.session, Permission.PaymentManage) ||
      sessionHasPermission(props.session, Permission.PaymentRefund)
        ? {
            onApproveRefund: async (reason: string) => {
              const paymentId =
                result.kind === "success"
                  ? (result.value.paymentEvents.find((event) =>
                      event.validActions.includes("REFUND"),
                    )?.id ?? result.value.paymentEvents[0]?.id)
                  : undefined;
              if (paymentId === undefined || result.kind !== "success") return;
              await approveOrderRefund(
                props.locale,
                paymentId,
                result.value.order.grandTotal.amount,
                reason,
              );
              setRefreshGeneration((generation) => generation + 1);
            },
          }
        : {})}
      {...(sessionHasPermission(props.session, Permission.PaymentManage)
        ? {
            onVerifyPayment: async (paymentId: string) => {
              await verifyOrderPayment(props.locale, paymentId);
              setRefreshGeneration((generation) => generation + 1);
            },
            onRetryPayment: async (paymentId: string) => {
              await retryOrderPayment(props.locale, paymentId);
              setRefreshGeneration((generation) => generation + 1);
            },
          }
        : {})}
      {...(sessionHasPermission(props.session, Permission.DeliveryManage)
        ? {
            onAssignDelivery: async (courierId: string) => {
              const deliveryId =
                result.kind === "success"
                  ? result.value.delivery?.id
                  : undefined;
              if (deliveryId === undefined) return;
              await assignOrderDelivery(props.locale, deliveryId, courierId);
              setRefreshGeneration((generation) => generation + 1);
            },
          }
        : {})}
      onAction={async (action, reason) => {
        if (result.kind !== "success") return;
        assertServerAllowsAction(result.value.order.serverValidActions, action);
        await transitionOrderDetail(
          props.locale,
          props.orderId,
          action,
          reason,
        );
        setRefreshGeneration((generation) => generation + 1);
      }}
      reloadLatest={() => {
        setRefreshGeneration((generation) => generation + 1);
        return Promise.resolve();
      }}
      requestActionConfirmation={async (action) => {
        let reason: string | null = null;
        const confirmed = await requestConfirmation({
          title:
            props.locale === "ar"
              ? `تأكيد الإجراء: ${action}`
              : `Confirm action: ${action}`,
          consequence:
            props.locale === "ar"
              ? "سيغيّر هذا الإجراء حالة الطلب فوراً."
              : "This action will immediately change the order state.",
          ...(action === "CANCEL"
            ? {
                reason: {
                  label:
                    props.locale === "ar"
                      ? "سبب الإلغاء"
                      : "Cancellation reason",
                  required: true,
                  minimumLength: 3,
                },
              }
            : {}),
          execute: (value) => {
            reason = value.length === 0 ? null : value;
            return Promise.resolve();
          },
        });
        return { confirmed, reason };
      }}
      state={state}
    />
  );
}

export default OrderDetailRuntimePage;
