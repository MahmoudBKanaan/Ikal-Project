import {
  requestConfirmation,
  requestTextInput,
} from "@shared/ui/confirmation-flow";
import { assertServerAllowsAction } from "@shared/actions/server-actions";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { useState } from "react";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import {
  assignableCouriers,
  assignmentConflict,
  type CourierViewModel,
  type DeliveryAction,
  type DeliveryBoardState,
  type DeliveryViewModel,
} from "./model";
import {
  formatRiyadhInstant,
  parseUtcInstant,
} from "@shared/api/adapters/date-time";

export function DeliveryBoardPage({
  locale,
  scope,
  state = { kind: "loading" },
  canManage = false,
  onAction,
  onRetry,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: DeliveryBoardState;
  readonly canManage?: boolean;
  readonly onAction?: (
    id: string,
    action: DeliveryAction,
    input?: string,
  ) => Promise<void>;
  readonly onRetry?: () => void;
}) {
  const ar = locale === "ar";
  const [courierSelections, setCourierSelections] = useState<
    Readonly<Record<string, string>>
  >({});
  const unassigned =
    state.kind === "success"
      ? state.board.deliveries.filter((item) => item.status === "UNASSIGNED")
      : [];
  const active =
    state.kind === "success"
      ? state.board.deliveries.filter(
          (item) =>
            item.status !== "UNASSIGNED" &&
            item.status !== "DELIVERED" &&
            item.status !== "FAILED",
        )
      : [];
  const couriers = state.kind === "success" ? state.board.couriers : [];
  return (
    <section
      aria-labelledby="delivery-board-title"
      className="delivery-board-page"
    >
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "التوصيل"] : ["Home", "Delivery"]}
        title={ar ? "لوحة التوصيل" : "Delivery Board"}
      />
      <h1 id="delivery-board-title">
        {ar ? "لوحة التوصيل" : "Delivery Board"}
      </h1>
      <nav
        aria-label={ar ? "روابط التوصيل" : "Delivery links"}
        className="delivery-board-links"
      >
        <SpaLink href="/delivery/zones">{ar ? "المناطق" : "Zones"}</SpaLink>
        <SpaLink href="/delivery/carriers">
          {ar ? "إدارة الناقلين" : "Carrier management"}
        </SpaLink>
      </nav>
      {state.kind !== "success" ? (
        <div aria-live="polite">
          <p
            role={
              state.kind === "loading" || state.kind === "submitting"
                ? "status"
                : "alert"
            }
          >
            {message(state.kind, ar)}
          </p>
          {isRetryable(state.kind) && onRetry !== undefined ? (
            <button onClick={onRetry} type="button">
              {ar ? "إعادة المحاولة" : "Try again"}
            </button>
          ) : null}
        </div>
      ) : (
        <div className="delivery-board-lanes">
          <DeliveryLane
            ar={ar}
            canManage={canManage}
            couriers={couriers}
            courierSelections={courierSelections}
            deliveries={unassigned}
            locale={locale}
            {...(onAction === undefined ? {} : { onAction })}
            setCourierSelections={setCourierSelections}
            title={ar ? "غير معيّنة" : "Unassigned"}
          />
          <DeliveryLane
            ar={ar}
            canManage={canManage}
            couriers={couriers}
            courierSelections={courierSelections}
            deliveries={active}
            locale={locale}
            {...(onAction === undefined ? {} : { onAction })}
            setCourierSelections={setCourierSelections}
            title={ar ? "نشطة" : "Active"}
          />
        </div>
      )}
      <p className="visually-hidden">
        {scope.outlet?.id ?? scope.company?.id ?? ""}
      </p>
    </section>
  );
}

function DeliveryLane({
  ar,
  locale,
  title,
  deliveries,
  couriers,
  canManage,
  courierSelections,
  setCourierSelections,
  onAction,
}: {
  readonly ar: boolean;
  readonly locale: "ar" | "en";
  readonly title: string;
  readonly deliveries: readonly DeliveryViewModel[];
  readonly couriers: readonly CourierViewModel[];
  readonly canManage: boolean;
  readonly courierSelections: Readonly<Record<string, string>>;
  readonly setCourierSelections: (
    update: (
      current: Readonly<Record<string, string>>,
    ) => Readonly<Record<string, string>>,
  ) => void;
  readonly onAction?: (
    id: string,
    action: DeliveryAction,
    input?: string,
  ) => Promise<void>;
}) {
  return (
    <section className="delivery-lane">
      <header className="delivery-lane-header">
        <h2>{title}</h2>
        <span aria-label={ar ? "عدد الطلبات" : "Order count"}>
          {deliveries.length}
        </span>
      </header>
      {deliveries.length === 0 ? (
        <p className="delivery-lane-empty">
          {ar ? "لا توجد عمليات" : "No deliveries"}
        </p>
      ) : (
        <ul className="delivery-order-list">
          {deliveries.map((delivery) => {
            const isReassignment = delivery.courierId !== null;
            const options = assignableCouriers(couriers, delivery).filter(
              (courier) => !isReassignment || courier.id !== delivery.courierId,
            );
            const assignedCourierName =
              delivery.courierId === null
                ? null
                : (couriers.find((courier) => courier.id === delivery.courierId)
                    ?.displayName ?? null);
            const requestedCourierId = courierSelections[delivery.id];
            const selectedCourierId = options.some(
              (courier) => courier.id === requestedCourierId,
            )
              ? requestedCourierId
              : options[0]?.id;
            return (
              <li key={delivery.id}>
                <article
                  aria-labelledby={`delivery-order-${delivery.id}`}
                  className="delivery-order-card"
                >
                  <header className="delivery-order-card-header">
                    <div>
                      <span>{ar ? "رقم الطلب" : "Order"}</span>
                      <h3 id={`delivery-order-${delivery.id}`}>
                        <SpaLink href={`/delivery/${delivery.id}`}>
                          <bdi>{delivery.orderNumber}</bdi>
                        </SpaLink>
                      </h3>
                    </div>
                    <span
                      className="delivery-status-chip"
                      data-status={delivery.status}
                    >
                      {operationalValueLabel(delivery.status, ar)}
                    </span>
                  </header>
                  <dl className="delivery-order-meta">
                    <div>
                      <dt>{ar ? "المندوب" : "Courier"}</dt>
                      <dd>
                        <bdi>{assignedCourierName ?? "—"}</bdi>
                      </dd>
                    </div>
                    <div>
                      <dt>{ar ? "الوقت المتوقع" : "Estimate"}</dt>
                      <dd>
                        {delivery.estimatedDeliveryAt === null
                          ? "—"
                          : formatRiyadhInstant(
                              parseUtcInstant(delivery.estimatedDeliveryAt),
                              locale,
                            )}
                      </dd>
                    </div>
                  </dl>
                  {canManage && delivery.validActions.includes("ASSIGN") ? (
                    <label className="delivery-courier-field">
                      <span>{ar ? "اختيار المندوب" : "Select courier"}</span>
                      <select
                        aria-label={
                          isReassignment
                            ? ar
                              ? "إعادة التعيين"
                              : "Reassign courier"
                            : ar
                              ? "المندوب"
                              : "Courier"
                        }
                        onChange={(event) => {
                          const selected = event.currentTarget.value;
                          setCourierSelections((current) => ({
                            ...current,
                            [delivery.id]: selected,
                          }));
                        }}
                        value={selectedCourierId ?? ""}
                      >
                        {options.length === 0 ? (
                          <option value="">
                            {delivery.zoneId === null
                              ? ar
                                ? "العنوان خارج مناطق التوصيل"
                                : "Address outside delivery zones"
                              : ar
                                ? "لا يوجد مندوب مؤهل لهذه المنطقة"
                                : "No eligible courier for this zone"}
                          </option>
                        ) : (
                          options.map((courier) => (
                            <option key={courier.id} value={courier.id}>
                              {courier.displayName}
                            </option>
                          ))
                        )}
                      </select>
                    </label>
                  ) : null}
                  {canManage && delivery.validActions.length > 0 ? (
                    <div
                      aria-label={ar ? "إجراءات الطلب" : "Order actions"}
                      className="delivery-order-actions"
                    >
                      {delivery.validActions.includes("DELIVERED") ? (
                        <button
                          className="delivery-order-action delivery-order-action--delivered"
                          data-action="DELIVERED"
                          onClick={() => {
                            void confirmDeliveryAction({
                              action: "DELIVERED",
                              ar,
                              delivery,
                              options,
                              ...(onAction === undefined ? {} : { onAction }),
                            });
                          }}
                          type="button"
                        >
                          <span aria-hidden="true">✓</span>
                          {ar ? "تحديد كمُسلّم" : "Mark as delivered"}
                        </button>
                      ) : null}
                      {delivery.validActions
                        .filter((action) => action !== "DELIVERED")
                        .map((action) => (
                          <button
                            className="delivery-order-action"
                            data-action={action}
                            disabled={
                              action === "ASSIGN" &&
                              selectedCourierId === undefined
                            }
                            key={action}
                            onClick={() => {
                              void confirmDeliveryAction({
                                action,
                                ar,
                                delivery,
                                options,
                                ...(action === "ASSIGN" &&
                                selectedCourierId !== undefined
                                  ? { input: selectedCourierId }
                                  : {}),
                                ...(onAction === undefined ? {} : { onAction }),
                              });
                            }}
                            type="button"
                          >
                            {action === "ASSIGN" && isReassignment
                              ? ar
                                ? "إعادة التعيين"
                                : "Reassign courier"
                              : label(action, ar)}
                          </button>
                        ))}
                    </div>
                  ) : null}
                </article>
              </li>
            );
          })}
        </ul>
      )}
    </section>
  );
}

async function confirmDeliveryAction({
  action,
  ar,
  delivery,
  input,
  onAction,
  options,
}: {
  readonly action: DeliveryAction;
  readonly ar: boolean;
  readonly delivery: DeliveryViewModel;
  readonly input?: string;
  readonly onAction?: (
    id: string,
    action: DeliveryAction,
    input?: string,
  ) => Promise<void>;
  readonly options: readonly CourierViewModel[];
}): Promise<void> {
  assertServerAllowsAction(delivery.validActions, action);
  let payload = input;
  if (action === "ASSIGN") {
    const courier = options.find((candidate) => candidate.id === payload);
    if (courier === undefined || payload === undefined) return;
    if (assignmentConflict(courier, delivery) !== null) return;
    await requestConfirmation({
      title:
        delivery.courierId !== null
          ? ar
            ? "إعادة تعيين المندوب"
            : "Reassign courier"
          : ar
            ? "تعيين مندوب"
            : "Assign courier",
      consequence: ar
        ? "سيُربط التوصيل بالمندوب المختار في هذا الفرع فقط."
        : "The delivery will be bound to the selected courier in this outlet only.",
      execute: async () => {
        await onAction?.(delivery.id, action, payload);
      },
    });
    return;
  }
  if (action === "FAILED") {
    payload =
      (await requestTextInput(ar ? "سبب التعذر" : "Failure reason")) ??
      undefined;
    if (payload === undefined) return;
  }
  if (action === "UPDATE_LOCATION") {
    payload =
      (await requestTextInput(
        ar ? "خط العرض، خط الطول" : "Latitude, longitude",
      )) ?? undefined;
    if (payload === undefined) return;
  }
  await requestConfirmation({
    title: label(action, ar),
    consequence: actionConsequence(action, ar),
    execute: async () => {
      await onAction?.(delivery.id, action, payload);
    },
  });
}

function actionConsequence(action: DeliveryAction, ar: boolean): string {
  if (action === "PICKED_UP")
    return ar
      ? "سيُعلَّم الطلب أنه استُلم من الفرع."
      : "The delivery will be marked picked up from the outlet.";
  if (action === "OUT_FOR_DELIVERY")
    return ar
      ? "سيظهر للعميل أن الطلب خرج للتوصيل."
      : "Customer tracking will show the order is out for delivery.";
  if (action === "DELIVERED")
    return ar
      ? "سيُغلق التوصيل ويُفرَّج عن المندوب."
      : "The delivery will complete and the courier will be released.";
  if (action === "FAILED")
    return ar
      ? "سيُنهى التوصيل بسبب الفشل ويُفرَّج عن المندوب."
      : "The delivery will fail and the courier will be released.";
  return ar
    ? "سيُحدَّث موقع التتبع الذي يراه العميل."
    : "The customer-visible tracking location will be updated.";
}

function message(
  kind: Exclude<DeliveryBoardState["kind"], "success">,
  ar: boolean,
): string {
  const messages = {
    loading: ["جارٍ تحميل التوصيل", "Loading deliveries"],
    empty: ["لا توجد بيانات توصيل", "No delivery data"],
    "permission-limited": [
      "لا تملك صلاحية عرض التوصيل",
      "Delivery permission is required",
    ],
    validation: ["نطاق التوصيل غير صالح", "The delivery scope is invalid"],
    conflict: ["تعارضت بيانات التوصيل", "Delivery data is in conflict"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة التوصيل غير متاحة",
      "Delivery service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    "not-found": ["بيانات التوصيل غير متاحة", "Delivery data is unavailable"],
    submitting: ["جارٍ تحديث التوصيل", "Updating delivery"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isRetryable(kind: DeliveryBoardState["kind"]): boolean {
  return ["integration-error", "offline", "rate-limited", "conflict"].includes(
    kind,
  );
}
function label(action: string, ar: boolean): string {
  const labels: Record<string, readonly [string, string]> = {
    ASSIGN: ["تعيين مندوب", "Assign courier"],
    PICKED_UP: ["تم الاستلام", "Picked up"],
    OUT_FOR_DELIVERY: ["خرج للتوصيل", "Out for delivery"],
    DELIVERED: ["تم التوصيل", "Delivered"],
    FAILED: ["تعذر التوصيل", "Failed"],
    UPDATE_LOCATION: ["تحديث الموقع", "Update location"],
  };
  return labels[action]?.[ar ? 0 : 1] ?? action;
}
export default DeliveryBoardPage;
