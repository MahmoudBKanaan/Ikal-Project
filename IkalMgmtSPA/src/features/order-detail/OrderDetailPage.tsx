import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { formatMoney } from "@shared/api/adapters/money";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import {
  maskOrderCustomerId,
  orderDetailQueryKey,
  permittedOrderDetailActions,
  type OrderDetailAction,
  type OrderDetailState,
} from "./model";
import {
  resolveOrderTransitionFailure,
  type OrderTransitionFailure,
} from "./transition-failure";

export function OrderDetailPage({
  orderId,
  locale,
  scope,
  state = { kind: "loading" },
  effectivePermissions = new Set<string>(),
  requestActionConfirmation,
  onAction,
  onActionRejected,
  reloadLatest = () => Promise.resolve(),
}: {
  readonly orderId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: OrderDetailState;
  readonly effectivePermissions?: ReadonlySet<string>;
  readonly requestActionConfirmation?: (
    action: OrderDetailAction,
  ) => Promise<{ readonly confirmed: boolean; readonly reason: string | null }>;
  readonly onAction?: (
    action: OrderDetailAction,
    reason: string | null,
  ) => Promise<void>;
  readonly onActionRejected?: (error: unknown) => void;
  readonly reloadLatest?: () => Promise<void>;
}) {
  const ar = locale === "ar";
  const [submitting, setSubmitting] = useState(false);
  const [transitionFailure, setTransitionFailure] =
    useState<OrderTransitionFailure | null>(null);
  const submit = async (action: OrderDetailAction) => {
    if (
      submitting ||
      onAction === undefined ||
      requestActionConfirmation === undefined
    ) {
      return;
    }
    const confirmation = await requestActionConfirmation(action);
    if (!confirmation.confirmed) return;
    if (
      action === "CANCEL" &&
      (confirmation.reason === null || confirmation.reason.trim() === "")
    ) {
      return;
    }
    setSubmitting(true);
    setTransitionFailure(null);
    try {
      await onAction(action, confirmation.reason);
    } catch (error: unknown) {
      setTransitionFailure(
        await resolveOrderTransitionFailure(error, reloadLatest),
      );
      onActionRejected?.(error);
    } finally {
      setSubmitting(false);
    }
  };
  return (
    <section
      aria-labelledby="order-detail-title"
      className="order-detail-page"
      data-query-scope={orderDetailQueryKey(scope, orderId)
        .slice(2, 7)
        .join(":")}
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "الطلبات", "التفاصيل"]
            : ["Home", "Orders", "Detail"]
        }
        title={ar ? "تفاصيل الطلب" : "Order Detail"}
      />
      <h1 id="order-detail-title">{ar ? "تفاصيل الطلب" : "Order Detail"}</h1>
      {state.kind === "success" ? (
        <div className="order-detail-layout">
          <article className="order-detail-summary">
            <h2>
              <bdi>{state.order.id}</bdi>
            </h2>
            <span className="order-status-chip">{state.order.status}</span>
            <dl>
              <div>
                <dt>{ar ? "نوع التنفيذ" : "Fulfillment"}</dt>
                <dd>{state.order.orderType}</dd>
              </div>
              <div>
                <dt>{ar ? "العلامة" : "Brand"}</dt>
                <dd>
                  <bdi>{state.order.brandId}</bdi>
                </dd>
              </div>
              <div>
                <dt>{ar ? "الفرع" : "Outlet"}</dt>
                <dd>
                  <bdi>{state.order.outletId}</bdi>
                </dd>
              </div>
              <div>
                <dt>{ar ? "العميل" : "Customer"}</dt>
                <dd>
                  <bdi>{maskOrderCustomerId(state.order.customerId)}</bdi>
                </dd>
              </div>
              <div>
                <dt>{ar ? "وقت الطلب" : "Placed"}</dt>
                <dd>
                  <time
                    dateTime={state.order.placedAt ?? state.order.createdAt}
                  >
                    {formatRiyadhInstant(
                      state.order.placedAt ?? state.order.createdAt,
                      locale,
                    )}
                  </time>
                </dd>
              </div>
            </dl>
            <h3>{ar ? "ملاحظة العميل" : "Customer note"}</h3>
            <p>
              {state.order.customerNote ??
                (ar ? "لا توجد ملاحظة" : "No customer note")}
            </p>
            <h3>{ar ? "حالة الدفع" : "Payment state"}</h3>
            <p>{ar ? "غير متاحة من الخادم" : "Unavailable from server"}</p>
          </article>
          <section aria-labelledby="order-items-title">
            <h2 id="order-items-title">{ar ? "العناصر" : "Items"}</h2>
            {state.order.items.length === 0 ? (
              <p role="status">
                {ar ? "لا توجد عناصر في الطلب" : "No order items"}
              </p>
            ) : (
              <ul className="order-detail-items">
                {state.order.items.map((item) => (
                  <li key={item.id}>
                    <h3>{ar ? item.nameAr : item.nameEn}</h3>
                    <span>
                      {ar ? "الكمية" : "Quantity"}: {item.quantity}
                    </span>
                    <strong>{formatMoney(item.totalPrice, locale)}</strong>
                    {item.modifiers.length > 0 ? (
                      <ul>
                        {item.modifiers.map((modifier) => (
                          <li key={modifier.id}>
                            {ar ? modifier.nameAr : modifier.nameEn} —{" "}
                            {formatMoney(modifier.priceDelta, locale)}
                          </li>
                        ))}
                      </ul>
                    ) : null}
                  </li>
                ))}
              </ul>
            )}
          </section>
          <aside aria-labelledby="order-totals-title">
            <h2 id="order-totals-title">{ar ? "الإجماليات" : "Totals"}</h2>
            <dl>
              <div>
                <dt>{ar ? "المجموع الفرعي" : "Subtotal"}</dt>
                <dd>{formatMoney(state.order.subtotal, locale)}</dd>
              </div>
              <div>
                <dt>{ar ? "الخصم" : "Discount"}</dt>
                <dd>{formatMoney(state.order.discountTotal, locale)}</dd>
              </div>
              <div>
                <dt>{ar ? "التوصيل" : "Delivery"}</dt>
                <dd>{formatMoney(state.order.deliveryFee, locale)}</dd>
              </div>
              <div>
                <dt>{ar ? "الضريبة" : "Tax"}</dt>
                <dd>{formatMoney(state.order.taxTotal, locale)}</dd>
              </div>
              <div>
                <dt>{ar ? "الإجمالي" : "Grand total"}</dt>
                <dd>
                  <strong>{formatMoney(state.order.grandTotal, locale)}</strong>
                </dd>
              </div>
            </dl>
            <h3>{ar ? "الخط الزمني للحالة" : "Status timeline"}</h3>
            <p>{ar ? "غير متاح من الخادم" : "Unavailable from server"}</p>
            <h3>{ar ? "مراجع التدقيق" : "Audit references"}</h3>
            <p>{ar ? "غير متاحة من الخادم" : "Unavailable from server"}</p>
          </aside>
          {(() => {
            const actions = permittedOrderDetailActions(
              state.order.serverValidActions,
              effectivePermissions,
            ).filter((action) => action !== "CANCEL");
            return actions.length === 0 ? null : (
              <div
                aria-label={ar ? "إجراءات الطلب" : "Order actions"}
                className="order-detail-actions"
                role="group"
              >
                {actions.map((action) => (
                  <button
                    disabled={submitting}
                    key={action}
                    onClick={() => {
                      void submit(action);
                    }}
                    type="button"
                  >
                    {action}
                  </button>
                ))}
              </div>
            );
          })()}
          {transitionFailure === null ? null : (
            <aside className="order-transition-failure" role="alert">
              <p>
                {transitionFailure.kind === "conflict"
                  ? ar
                    ? "تم تحديث الطلب. راجع أحدث حالة ثم أعد المحاولة صراحةً."
                    : "The order changed. Review the latest state, then retry explicitly."
                  : ar
                    ? "رفض الخادم الإجراء. لم تتم إعادة المحاولة تلقائيًا."
                    : "The server rejected the action. It was not retried automatically."}
              </p>
              {transitionFailure.requestId === null ? null : (
                <p>
                  {ar ? "مرجع الطلب: " : "Request reference: "}
                  <bdi>{transitionFailure.requestId}</bdi>
                </p>
              )}
              {transitionFailure.correlationId === null ? null : (
                <p>
                  {ar ? "مرجع الارتباط: " : "Correlation reference: "}
                  <bdi>{transitionFailure.correlationId}</bdi>
                </p>
              )}
            </aside>
          )}
        </div>
      ) : (
        <p
          aria-busy={state.kind === "loading"}
          role={
            state.kind === "validation" ||
            state.kind === "conflict" ||
            state.kind === "integration-error"
              ? "alert"
              : "status"
          }
        >
          {message(state.kind, ar)}
        </p>
      )}
    </section>
  );
}

function message(
  kind: Exclude<OrderDetailState["kind"], "success">,
  ar: boolean,
): string {
  const messages = {
    loading: ["جارٍ تحميل الطلب", "Loading order"],
    empty: ["الطلب فارغ", "Order is empty"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching order data"],
    "permission-limited": ["الوصول إلى الطلب محدود", "Order access is limited"],
    validation: ["بيانات الطلب غير صالحة", "Order data is invalid"],
    conflict: ["تم تحديث الطلب على الخادم", "Order changed on the server"],
    "rate-limited": [
      "طلبات كثيرة، حاول لاحقًا",
      "Too many requests; try again later",
    ],
    "integration-error": ["تعذر تحميل الطلب", "Order could not be loaded"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["تفاصيل الطلب غير متاحة", "Order Detail is unavailable"],
    submitting: ["جارٍ تنفيذ الإجراء", "Submitting order action"],
    "not-found": ["الطلب غير متاح", "Order is unavailable"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

export default OrderDetailPage;
import { useState } from "react";
