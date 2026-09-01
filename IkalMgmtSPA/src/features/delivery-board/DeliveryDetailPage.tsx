import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import {
  formatRiyadhInstant,
  parseUtcInstant,
} from "@shared/api/adapters/date-time";
import {
  customerTrackingFromDelivery,
  type DeliveryAction,
  type DeliveryDetailState,
} from "./model";

export function DeliveryDetailPage({
  locale,
  state,
  canManage = false,
  onAction,
  onRetry,
}: {
  readonly locale: "ar" | "en";
  readonly state: DeliveryDetailState;
  readonly canManage?: boolean;
  readonly onAction?: (
    id: string,
    action: DeliveryAction,
    input?: string,
  ) => Promise<void>;
  readonly onRetry?: () => void;
}) {
  const ar = locale === "ar";
  if (state.kind !== "success") {
    return (
      <section>
        <h1>{ar ? "تفاصيل التوصيل" : "Delivery detail"}</h1>
        <p role={state.kind === "loading" ? "status" : "alert"}>
          {deliveryDetailFailureMessage(state.kind, ar)}
        </p>
        {["integration-error", "offline", "rate-limited", "conflict"].includes(
          state.kind,
        ) && onRetry !== undefined ? (
          <button onClick={onRetry} type="button">
            {ar ? "إعادة المحاولة" : "Try again"}
          </button>
        ) : null}
      </section>
    );
  }
  const delivery = state.detail.delivery;
  const tracking = customerTrackingFromDelivery(delivery);
  return (
    <section aria-labelledby="delivery-detail-title">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "التوصيل", delivery.orderNumber]
            : ["Home", "Delivery", delivery.orderNumber]
        }
        title={delivery.orderNumber}
      />
      <h1 id="delivery-detail-title">
        <bdi>{delivery.orderNumber}</bdi>
      </h1>
      <p>
        <SpaLink href="/delivery">
          {ar ? "لوحة التوصيل" : "Delivery board"}
        </SpaLink>
      </p>
      <dl>
        <div>
          <dt>{ar ? "الحالة" : "Status"}</dt>
          <dd>{operationalValueLabel(delivery.status, ar)}</dd>
        </div>
        <div>
          <dt>{ar ? "المندوب" : "Courier"}</dt>
          <dd>
            <bdi>{delivery.courierId ?? "—"}</bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "تتبع العميل" : "Customer tracking"}</dt>
          <dd>
            {tracking.latitude === null || tracking.longitude === null
              ? ar
                ? "لا يوجد موقع مقبول بعد"
                : "No accepted location yet"
              : `${tracking.latitude}, ${tracking.longitude}`}
          </dd>
        </div>
        <div>
          <dt>{ar ? "آخر تحديث" : "Last update"}</dt>
          <dd>
            {tracking.recordedAt === null
              ? "—"
              : formatRiyadhInstant(
                  parseUtcInstant(tracking.recordedAt),
                  locale,
                )}
          </dd>
        </div>
      </dl>
      <section>
        <h2>{ar ? "السجل" : "History"}</h2>
        <ol>
          {state.detail.history.map((entry) => (
            <li key={entry.id}>
              {entry.fromStatus ?? "—"} → {entry.toStatus}
            </li>
          ))}
        </ol>
      </section>
      {canManage
        ? delivery.validActions.map((action) => (
            <button
              key={action}
              onClick={() => void onAction?.(delivery.id, action)}
              type="button"
            >
              {action}
            </button>
          ))
        : null}
    </section>
  );
}

function deliveryDetailFailureMessage(
  kind: Exclude<DeliveryDetailState["kind"], "success">,
  ar: boolean,
): string {
  const messages = {
    loading: ["جارٍ التحميل", "Loading"],
    empty: ["لا توجد بيانات توصيل", "No delivery data"],
    "permission-limited": ["الوصول غير متاح", "Access unavailable"],
    validation: ["نطاق التوصيل غير صالح", "The delivery scope is invalid"],
    conflict: ["تعارضت بيانات التوصيل", "Delivery data is in conflict"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة التوصيل غير متاحة",
      "Delivery service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    submitting: ["جارٍ تحديث التوصيل", "Updating delivery"],
    "not-found": ["التوصيل غير متاح", "The delivery is unavailable"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}
