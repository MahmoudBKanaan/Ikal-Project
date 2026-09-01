import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { formatMoney } from "@shared/api/adapters/money";
import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { requestTextInput } from "@shared/ui/confirmation-flow";
import { navigateTo } from "@routes/navigation";
import {
  maskOrderCustomerId,
  orderDetailAccess,
  orderDetailQueryKey,
  permittedOrderDetailActions,
  type OrderAuditEventViewModel,
  type OrderDeliveryViewModel,
  type OrderDetailAction,
  type OrderPaymentAggregateViewModel,
  type OrderPaymentEventViewModel,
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
  history = [],
  onRefund,
  onRejectRefund,
  onApproveRefund,
  onVerifyPayment,
  onRetryPayment,
  onAssignDelivery,
  paymentAggregate,
  paymentEvents = [],
  delivery = null,
  auditEvents = [],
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
  readonly history?: readonly Record<string, unknown>[];
  readonly onRefund?: () => Promise<void>;
  readonly onRejectRefund?: (reason: string) => Promise<void>;
  readonly onApproveRefund?: (reason: string) => Promise<void>;
  readonly onVerifyPayment?: (paymentId: string) => Promise<void>;
  readonly onRetryPayment?: (paymentId: string) => Promise<void>;
  readonly onAssignDelivery?: (courierId: string) => Promise<void>;
  readonly paymentAggregate?: OrderPaymentAggregateViewModel | null;
  readonly paymentEvents?: readonly OrderPaymentEventViewModel[];
  readonly delivery?: OrderDeliveryViewModel | null;
  readonly auditEvents?: readonly OrderAuditEventViewModel[];
}) {
  const ar = locale === "ar";
  const access = orderDetailAccess(effectivePermissions);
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
      <header className="order-detail-header">
        <h1 id="order-detail-title">{ar ? "تفاصيل الطلب" : "Order Detail"}</h1>
        <button
          className="order-detail-return"
          onClick={() => {
            navigateTo("/orders");
          }}
          type="button"
        >
          <span aria-hidden="true">{ar ? "→" : "←"}</span>
          {ar ? "العودة" : "Return"}
        </button>
      </header>
      {state.kind === "success" ? (
        <div className="order-detail-layout">
          <article className="order-detail-summary">
            <h2>
              <bdi>{state.order.displayOrderNumber}</bdi>
            </h2>
            <span className="order-status-chip">
              {readableCode(state.order.status, ar)}
            </span>
            <dl>
              <div>
                <dt>{ar ? "نوع التنفيذ" : "Fulfillment"}</dt>
                <dd>{readableCode(state.order.orderType, ar)}</dd>
              </div>
              <div>
                <dt>{ar ? "الكيان القانوني" : "Legal entity"}</dt>
                <dd>{state.order.legalEntityName[locale]}</dd>
              </div>
              <div>
                <dt>{ar ? "العلامة" : "Brand"}</dt>
                <dd>{state.order.brandName[locale]}</dd>
              </div>
              <div>
                <dt>{ar ? "الفرع" : "Outlet"}</dt>
                <dd>{state.order.outletName[locale]}</dd>
              </div>
              <div>
                <dt>{ar ? "المطبخ" : "Kitchen"}</dt>
                <dd>
                  {state.order.kitchenName?.[locale] ??
                    (ar ? "غير معيّن" : "Unassigned")}
                </dd>
              </div>
              <div>
                <dt>{ar ? "قناة البيع" : "Sales channel"}</dt>
                <dd>{state.order.salesChannelName[locale]}</dd>
              </div>
              <div>
                <dt>{ar ? "طريقة الدفع" : "Payment method"}</dt>
                <dd>
                  {state.order.paymentMethod === null
                    ? ar
                      ? "غير مسجلة"
                      : "Not recorded"
                    : readableCode(state.order.paymentMethod, ar)}
                </dd>
              </div>
              <div>
                <dt>{ar ? "حالة الدفع" : "Payment status"}</dt>
                <dd>
                  {state.order.paymentStatus === null
                    ? ar
                      ? "غير مسجلة"
                      : "Not recorded"
                    : readableCode(state.order.paymentStatus, ar)}
                </dd>
              </div>
              <div>
                <dt>{ar ? "مرجع العميل" : "Customer reference"}</dt>
                <dd>
                  <bdi>
                    {state.order.customerId === null
                      ? ar
                        ? "ضيف"
                        : "Guest"
                      : maskOrderCustomerId(state.order.customerId)}
                  </bdi>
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
            {state.order.orderType === "DELIVERY" ? (
              <>
                <h3>{ar ? "عنوان التوصيل" : "Delivery address"}</h3>
                <address>
                  {[
                    state.order.deliveryAddressLabel,
                    state.order.deliveryCity,
                    state.order.deliveryDistrict,
                    state.order.deliveryAddressLine,
                  ]
                    .filter(Boolean)
                    .join(" · ") || (ar ? "غير متاح" : "Unavailable")}
                </address>
              </>
            ) : null}
            <h3>{ar ? "حالة الدفع" : "Payment state"}</h3>
            {paymentAggregate === undefined ? (
              <p>
                {ar ? "الوصول إلى الدفع محدود" : "Payment access is limited"}
              </p>
            ) : paymentAggregate === null ? (
              <p>{ar ? "لا توجد محاولات دفع" : "No payment attempts"}</p>
            ) : (
              <dl>
                <div>
                  <dt>{ar ? "أحدث حالة" : "Latest status"}</dt>
                  <dd>
                    {paymentAggregate.latestStatus === null
                      ? "—"
                      : readableCode(paymentAggregate.latestStatus, ar)}
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "المحاولات" : "Attempts"}</dt>
                  <dd>{paymentAggregate.attemptCount}</dd>
                </div>
                <div>
                  <dt>{ar ? "المبلغ المحصل" : "Captured"}</dt>
                  <dd>
                    {formatMoney(paymentAggregate.capturedAmount, locale)}
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "المسترد بالكامل" : "Fully refunded"}</dt>
                  <dd>
                    {formatMoney(paymentAggregate.fullyRefundedAmount, locale)}
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "المطابقة" : "Reconciliation"}</dt>
                  <dd>
                    {paymentAggregate.reconciliationRequired
                      ? ar
                        ? "تتطلب مراجعة"
                        : "Review required"
                      : ar
                        ? "متطابقة"
                        : "Reconciled"}
                  </dd>
                </div>
              </dl>
            )}
            <h3>{ar ? "سياق التسعير" : "Quote context"}</h3>
            <dl>
              <div>
                <dt>{ar ? "المجموع الفرعي المحفوظ" : "Quoted subtotal"}</dt>
                <dd>{formatMoney(state.order.quote.subtotal, locale)}</dd>
              </div>
              <div>
                <dt>{ar ? "خصم العرض" : "Quoted discount"}</dt>
                <dd>{formatMoney(state.order.quote.discountTotal, locale)}</dd>
              </div>
              <div>
                <dt>{ar ? "الضريبة المحفوظة" : "Quoted tax"}</dt>
                <dd>{formatMoney(state.order.quote.taxTotal, locale)}</dd>
              </div>
            </dl>
            {state.order.quote.appliedOffers.length === 0 ? (
              <p>{ar ? "لا عروض مطبقة" : "No applied offers"}</p>
            ) : (
              <ul>
                {state.order.quote.appliedOffers.map((offer) => (
                  <li key={offer.offerId}>
                    <bdi>{offer.code}</bdi> —{" "}
                    {formatMoney(offer.discountAmount, locale)}
                  </li>
                ))}
              </ul>
            )}
            <h3>{ar ? "أحداث الدفع" : "Payment events"}</h3>
            {paymentEvents.length === 0 ? (
              <p>{ar ? "لا توجد أحداث دفع" : "No payment events"}</p>
            ) : (
              <ol>
                {paymentEvents.map((event) => (
                  <li key={event.id}>
                    <bdi>{readableCode(event.status, ar)}</bdi> —{" "}
                    {formatMoney(event.amount, locale)}
                    {event.provider === null
                      ? null
                      : ` · ${humanizeCode(event.provider)}`}
                  </li>
                ))}
              </ol>
            )}
            <h3>{ar ? "التوصيل" : "Delivery"}</h3>
            {delivery === null ? (
              <p>{ar ? "لا يوجد سجل توصيل" : "No delivery record"}</p>
            ) : (
              <p>
                {readableCode(delivery.status, ar)}
                {delivery.courierId === null
                  ? ""
                  : ` · ${ar ? "مرجع المندوب" : "Courier reference"} ${maskOrderCustomerId(delivery.courierId)}`}
              </p>
            )}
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
                    {item.kitchenId === null ? null : (
                      <span>
                        {ar ? "المطبخ" : "Kitchen"}:{" "}
                        {item.kitchenName?.[locale] ??
                          (ar ? "غير متاح" : "Unavailable")}
                      </span>
                    )}
                    <strong>{formatMoney(item.totalPrice, locale)}</strong>
                    <p>
                      {ar ? "الضريبة المحفوظة" : "Tax snapshot"}:{" "}
                      {formatMoney(item.taxSnapshot, locale)}
                    </p>
                    <p>
                      {ar ? "الخصم المحفوظ" : "Discount snapshot"}:{" "}
                      {formatMoney(item.discountSnapshot, locale)}
                    </p>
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
                    {item.specifications.length > 0 ? (
                      <ul>
                        {item.specifications.map((specification) => (
                          <li key={specification.id}>
                            {ar
                              ? specification.specificationNameAr
                              : specification.specificationNameEn}
                            :{" "}
                            {ar
                              ? specification.optionNameAr
                              : specification.optionNameEn}{" "}
                            — {formatMoney(specification.priceDelta, locale)}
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
            {history.length === 0 ? (
              <p>{ar ? "لا يوجد سجل انتقالات" : "No status history"}</p>
            ) : (
              <ol>
                {history.map((entry, index) => (
                  <li key={safeHistoryText(entry["id"], String(index))}>
                    {readableCode(safeHistoryText(entry["fromStatus"]), ar)} →{" "}
                    {readableCode(safeHistoryText(entry["toStatus"]), ar)}
                    {safeHistoryText(entry["reason"])
                      ? ` — ${safeHistoryText(entry["reason"])}`
                      : ""}
                  </li>
                ))}
              </ol>
            )}
            <h3>{ar ? "مراجع التدقيق" : "Audit references"}</h3>
            {auditEvents.length === 0 ? (
              <p>
                {ar ? "لا توجد أحداث تدقيق ظاهرة" : "No visible audit events"}
              </p>
            ) : (
              <ol>
                {auditEvents.map((event) => (
                  <li key={event.id}>
                    <bdi>{readableCode(event.action, ar)}</bdi>
                  </li>
                ))}
              </ol>
            )}
          </aside>
          {(() => {
            const actions = permittedOrderDetailActions(
              state.order.serverValidActions,
              effectivePermissions,
            );
            const latestPayment = paymentEvents[0];
            const showFinancial =
              onRefund !== undefined ||
              (access.mayApproveRefund &&
                state.order.status === "REFUND_REQUESTED") ||
              (access.mayVerifyPayment && latestPayment !== undefined) ||
              (access.mayAssignDelivery && delivery !== null);
            if (actions.length === 0 && !showFinancial) return null;
            return (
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
                    {orderDetailActionLabel(action, state.order.orderType, ar)}
                  </button>
                ))}
                {onRefund !== undefined ? (
                  <button
                    disabled={submitting}
                    onClick={() => {
                      void onRefund();
                    }}
                    type="button"
                  >
                    {ar ? "طلب استرداد" : "Request refund"}
                  </button>
                ) : null}
                {access.mayApproveRefund &&
                state.order.status === "REFUND_REQUESTED" &&
                onApproveRefund !== undefined ? (
                  <button
                    disabled={submitting}
                    onClick={() => {
                      void onApproveRefund("Approved management refund");
                    }}
                    type="button"
                  >
                    {ar ? "اعتماد الاسترداد" : "Approve refund"}
                  </button>
                ) : null}
                {access.mayApproveRefund &&
                state.order.status === "REFUND_REQUESTED" &&
                onRejectRefund !== undefined ? (
                  <button
                    disabled={submitting}
                    onClick={() => {
                      void onRejectRefund("Refund request rejected");
                    }}
                    type="button"
                  >
                    {ar ? "رفض الاسترداد" : "Reject refund"}
                  </button>
                ) : null}
                {access.mayVerifyPayment &&
                latestPayment?.validActions.includes("VERIFY") &&
                onVerifyPayment !== undefined ? (
                  <button
                    disabled={submitting}
                    onClick={() => {
                      void onVerifyPayment(latestPayment.id);
                    }}
                    type="button"
                  >
                    {ar ? "تحقق من الدفع" : "Verify payment"}
                  </button>
                ) : null}
                {access.mayVerifyPayment &&
                latestPayment?.validActions.includes("RETRY") &&
                onRetryPayment !== undefined ? (
                  <button
                    disabled={submitting}
                    onClick={() => {
                      void onRetryPayment(latestPayment.id);
                    }}
                    type="button"
                  >
                    {ar ? "إعادة محاولة الدفع" : "Retry payment"}
                  </button>
                ) : null}
                {access.mayAssignDelivery &&
                delivery !== null &&
                delivery.validActions.includes("ASSIGN") &&
                onAssignDelivery !== undefined ? (
                  <button
                    disabled={submitting}
                    onClick={() => {
                      void (async () => {
                        const courierId = await requestTextInput(
                          ar ? "معرّف المندوب" : "Courier id",
                          "",
                        );
                        if (courierId) await onAssignDelivery(courierId);
                      })();
                    }}
                    type="button"
                  >
                    {ar ? "تعيين مندوب" : "Assign courier"}
                  </button>
                ) : null}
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

function orderDetailActionLabel(
  action: OrderDetailAction,
  orderType: string,
  ar: boolean,
): string {
  const delivery =
    orderType === "DELIVERY" || orderType === "PLATFORM_DELIVERY";
  const labels: Record<OrderDetailAction, readonly [string, string]> = {
    ACCEPT: ["قبول الطلب", "Accept order"],
    SEND_TO_KITCHEN: ["إرسال إلى المطبخ", "Send to kitchen"],
    MARK_PREPARING: ["بدء التحضير", "Start preparing"],
    MARK_READY: delivery
      ? ["جاهز للتوصيل", "Ready for delivery"]
      : ["جاهز للاستلام", "Ready for pickup"],
    OUT_FOR_DELIVERY: ["خرج للتوصيل", "Out for delivery"],
    COMPLETE: delivery
      ? ["تم التوصيل", "Mark delivered"]
      : ["تم الاستلام", "Mark collected"],
    CANCEL: ["إلغاء الطلب", "Cancel order"],
  };
  return labels[action][ar ? 0 : 1];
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

const readableCodes: Readonly<Record<string, readonly [string, string]>> = {
  CASH: ["نقداً", "Cash"],
  CARD: ["بطاقة", "Card"],
  MADA: ["مدى", "Mada"],
  APPLE_PAY: ["آبل باي", "Apple Pay"],
  STC_PAY: ["إس تي سي باي", "STC Pay"],
  BANK_TRANSFER: ["تحويل بنكي", "Bank transfer"],
  PLATFORM: ["دفع المنصة", "Platform payment"],
  PICKUP: ["استلام من الفرع", "Pickup"],
  DELIVERY: ["توصيل", "Delivery"],
  DINE_IN: ["تناول في الفرع", "Dine in"],
  DRIVE_THROUGH: ["استلام من السيارة", "Drive-through"],
  PLATFORM_DELIVERY: ["توصيل عبر منصة", "Platform delivery"],
  DRAFT: ["مسودة", "Draft"],
  PLACED: ["تم إنشاء الطلب", "Placed"],
  ACCEPTED: ["مقبول", "Accepted"],
  SENT_TO_KITCHEN: ["أُرسل إلى المطبخ", "Sent to kitchen"],
  PREPARING: ["قيد التحضير", "Preparing"],
  READY: ["جاهز", "Ready"],
  OUT_FOR_DELIVERY: ["خرج للتوصيل", "Out for delivery"],
  COMPLETED: ["مكتمل", "Completed"],
  CANCELLED: ["ملغي", "Cancelled"],
  REFUND_REQUESTED: ["طُلب الاسترداد", "Refund requested"],
  REFUNDED: ["مسترد", "Refunded"],
  INITIATED: ["بدأت عملية الدفع", "Initiated"],
  AUTHORIZED: ["تم التفويض", "Authorized"],
  CAPTURED: ["تم التحصيل", "Captured"],
  FAILED: ["فشل", "Failed"],
  PARTIALLY_REFUNDED: ["مسترد جزئيًا", "Partially refunded"],
  UNASSIGNED: ["غير معيّن", "Unassigned"],
  PENDING: ["قيد الانتظار", "Pending"],
  ASSIGNED: ["تم التعيين", "Assigned"],
  "order.status.changed": ["تغيّرت حالة الطلب", "Order status changed"],
} as const;

function readableCode(value: string, ar: boolean): string {
  const localized = readableCodes[value];
  return localized?.[ar ? 0 : 1] ?? humanizeCode(value);
}

function humanizeCode(value: string): string {
  const text = value
    .replace(/[._-]+/gu, " ")
    .trim()
    .toLocaleLowerCase();
  const firstCharacter = text.at(0);
  return firstCharacter === undefined
    ? "—"
    : firstCharacter.toLocaleUpperCase() + text.slice(1);
}

export default OrderDetailPage;

function safeHistoryText(value: unknown, fallback = ""): string {
  return typeof value === "string" || typeof value === "number"
    ? String(value)
    : fallback;
}
