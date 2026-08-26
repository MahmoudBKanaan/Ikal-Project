import {
  requestConfirmation,
  requestTextInput,
} from "@shared/ui/confirmation-flow";
import { assertServerAllowsAction } from "@shared/actions/server-actions";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { useState } from "react";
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
      <p>
        <SpaLink href="/delivery/zones">{ar ? "المناطق" : "Zones"}</SpaLink>
        {" · "}
        <SpaLink href="/delivery/couriers">
          {ar ? "المندوبون" : "Couriers"}
        </SpaLink>
      </p>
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
        <>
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
        </>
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
    <section>
      <h2>{title}</h2>
      {deliveries.length === 0 ? (
        <p>{ar ? "لا توجد عمليات" : "No deliveries"}</p>
      ) : (
        <ul>
          {deliveries.map((delivery) => {
            const options = assignableCouriers(couriers, delivery);
            const selectedCourierId =
              courierSelections[delivery.id] ?? options[0]?.id;
            return (
              <li key={delivery.id}>
                <article>
                  <h3>
                    <SpaLink href={`/delivery/${delivery.id}`}>
                      <bdi>{delivery.orderNumber}</bdi>
                    </SpaLink>
                  </h3>
                  <dl>
                    <div>
                      <dt>{ar ? "الحالة" : "Status"}</dt>
                      <dd>{delivery.status}</dd>
                    </div>
                    <div>
                      <dt>{ar ? "المندوب" : "Courier"}</dt>
                      <dd>
                        <bdi>{delivery.courierId ?? "—"}</bdi>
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
                    <label>
                      {ar ? "المندوب" : "Courier"}
                      <select
                        aria-label={
                          delivery.status === "ASSIGNED"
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
                        value={
                          courierSelections[delivery.id] ?? options[0]?.id ?? ""
                        }
                      >
                        {options.length === 0 ? (
                          <option value="">
                            {ar ? "لا يوجد مندوب متاح" : "No available courier"}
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
                  {canManage
                    ? delivery.validActions.map((action) => (
                        <button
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
                          {action === "ASSIGN" && delivery.status === "ASSIGNED"
                            ? ar
                              ? "إعادة التعيين"
                              : "Reassign courier"
                            : label(action, ar)}
                        </button>
                      ))
                    : null}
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
        delivery.status === "ASSIGNED"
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
