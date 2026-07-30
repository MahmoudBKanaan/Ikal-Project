import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { formatMoney } from "@shared/api/adapters/money";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { orderDetailQueryKey, type OrderDetailState } from "./model";

export function OrderDetailPage({
  orderId,
  locale,
  scope,
  state = { kind: "loading" },
}: {
  readonly orderId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: OrderDetailState;
}) {
  const ar = locale === "ar";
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
          </aside>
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
