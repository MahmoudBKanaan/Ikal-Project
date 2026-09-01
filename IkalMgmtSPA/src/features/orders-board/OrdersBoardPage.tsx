import { useCallback, useEffect, useRef, useState } from "react";
import { useBoundedPolling } from "@shared/api/use-bounded-polling";
import { assertServerAllowsAction } from "@shared/actions/server-actions";
import {
  formatRiyadhInstant,
  parseRiyadhLocalDateTime,
  riyadhLocalDateTimeForInput,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import { formatMoney } from "@shared/api/adapters/money";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { useFocusLayer } from "@shared/ui/use-focus-layer";
import { navigateTo } from "@routes/navigation";
import { Permission } from "@shared/permissions/permission-catalogue";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import type {
  KitchenOptionViewModel,
  OutletOptionViewModel,
} from "@features/branch-selector/model";
import {
  defaultOrdersBoardFilters,
  orderStatusFilters,
  orderStatuses,
  orderTypes,
  OrderActionSubmissionGuard,
  ordersBoardPollingInterval,
  ordersBoardQueryKey,
  visibleOrderActions,
  type OrderBoardAction,
  type OrdersBoardFilters,
  type OrdersBoardState,
} from "./model";

export function OrdersBoardPage({
  locale,
  scope,
  state = { kind: "loading" },
  filters = defaultOrdersBoardFilters,
  now,
  onFiltersChange,
  onPageChange,
  effectivePermissions = new Set<string>(),
  pollingEnabled = false,
  onRefresh,
  onAction,
  onActionRejected,
  outletOptions = [],
  kitchenOptions = [],
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: OrdersBoardState;
  readonly filters?: OrdersBoardFilters;
  readonly now?: Date;
  readonly onFiltersChange?: (filters: OrdersBoardFilters) => void;
  readonly onPageChange?: (page: number) => void;
  readonly effectivePermissions?: ReadonlySet<string>;
  readonly pollingEnabled?: boolean;
  readonly onRefresh?: () => void | Promise<void>;
  readonly onAction?: (
    orderId: string,
    action: OrderBoardAction,
    expectedVersion: number,
    reason?: string,
  ) => Promise<void>;
  readonly onActionRejected?: (error: unknown) => void;
  readonly outletOptions?: readonly OutletOptionViewModel[];
  readonly kitchenOptions?: readonly KitchenOptionViewModel[];
}) {
  const ar = locale === "ar";
  const [filtersExpanded, setFiltersExpanded] = useState(true);
  const [clockNow, setClockNow] = useState(() => new Date());
  const liveNow = now ?? clockNow;
  useEffect(() => {
    if (now !== undefined) return;
    const timer = window.setInterval(() => {
      setClockNow(new Date());
    }, 1_000);
    return () => {
      window.clearInterval(timer);
    };
  }, [now]);
  const submissionGuard = useRef(new OrderActionSubmissionGuard());
  const [submittingActions, setSubmittingActions] = useState<
    ReadonlySet<string>
  >(new Set());
  const [pendingCancellation, setPendingCancellation] = useState<{
    readonly orderId: string;
    readonly orderNumber: string;
    readonly serverValidActions: readonly OrderBoardAction[];
    readonly expectedVersion: number;
  } | null>(null);
  const visibleKitchens = kitchenOptions.filter(
    (kitchen) =>
      kitchen.status === "ACTIVE" &&
      (filters.outletId === null || kitchen.outletId === filters.outletId),
  );
  const refresh = useCallback(
    () => Promise.resolve(onRefresh?.()),
    [onRefresh],
  );
  useBoundedPolling({
    key: ordersBoardQueryKey(scope, filters).join(":"),
    enabled: pollingEnabled && onRefresh !== undefined,
    terminal:
      state.kind === "disabled" ||
      state.kind === "permission-limited" ||
      state.kind === "offline",
    intervalMs: ordersBoardPollingInterval(pollingEnabled, "visible") ?? 15_000,
    maximumAttempts: 120,
    poll: refresh,
  });
  const allOrders = state.kind === "success" ? state.page.orders : [];
  const activePreparation = allOrders.filter(
    (order) =>
      order.status === "PREPARING" &&
      order.preparationDueAt !== null &&
      new Date(order.preparationDueAt).getTime() > liveNow.getTime(),
  );
  const nextPreparationDueAt = activePreparation.reduce<string | null>(
    (nearest, order) => {
      const candidate = order.preparationDueAt;
      if (candidate === null) return nearest;
      return nearest === null ||
        new Date(candidate).getTime() < new Date(nearest).getTime()
        ? candidate
        : nearest;
    },
    null,
  );
  useEffect(() => {
    if (nextPreparationDueAt === null || onRefresh === undefined) return;
    const delay = Math.max(
      0,
      new Date(nextPreparationDueAt).getTime() - liveNow.getTime(),
    );
    const timer = window.setTimeout(
      () => void Promise.resolve(onRefresh()),
      Math.min(delay, 2_147_483_647),
    );
    return () => {
      window.clearTimeout(timer);
    };
  }, [liveNow, nextPreparationDueAt, onRefresh]);
  const visibleOrders = allOrders.filter(
    (order) =>
      filters.status === "PREPARING" ||
      order.status !== "PREPARING" ||
      order.preparationDueAt === null ||
      new Date(order.preparationDueAt).getTime() <= liveNow.getTime(),
  );
  const visibleOrderGroups =
    filters.status === "OPERATIONAL"
      ? [
          {
            key: "OPERATIONAL",
            label: ar ? "تشغيلي" : "Operational",
            orders: visibleOrders,
          },
        ]
      : orderStatuses
          .map((status) => ({
            key: status,
            label: operationalValueLabel(status, ar),
            orders: visibleOrders.filter((order) => order.status === status),
          }))
          .filter((group) => group.orders.length > 0);

  const submitAction = async (
    orderId: string,
    serverValidActions: readonly OrderBoardAction[],
    action: OrderBoardAction,
    expectedVersion: number,
    reason?: string,
  ) => {
    assertServerAllowsAction(serverValidActions, action);
    if (
      onAction === undefined ||
      !submissionGuard.current.begin(orderId, action)
    ) {
      return false;
    }
    const submissionKey = orderId;
    setSubmittingActions((current) => new Set([...current, submissionKey]));
    try {
      if (action === "CANCEL") {
        if (!reason?.trim()) return false;
        await onAction(orderId, action, expectedVersion, reason.trim());
      } else {
        await onAction(orderId, action, expectedVersion);
      }
      return true;
    } catch (error: unknown) {
      onActionRejected?.(error);
      return false;
    } finally {
      submissionGuard.current.finish(orderId, action);
      setSubmittingActions((current) => {
        const next = new Set(current);
        next.delete(submissionKey);
        return next;
      });
    }
  };
  return (
    <section
      aria-labelledby="orders-board-title"
      className="orders-board-page"
      data-query-scope={ordersBoardQueryKey(scope, filters)
        .slice(2, 7)
        .join(":")}
    >
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "الطلبات"] : ["Home", "Orders"]}
        title={ar ? "لوحة الطلبات" : "Orders Board"}
      />
      <div className="orders-board-header">
        <h1 id="orders-board-title">{ar ? "لوحة الطلبات" : "Orders Board"}</h1>
        <div className="orders-board-header-actions">
          {effectivePermissions.has(Permission.OrdersOrderManage) ? (
            <button
              className="orders-create-button"
              type="button"
              onClick={() => {
                navigateTo("/orders/new");
              }}
            >
              <span aria-hidden="true">＋</span>
              {ar ? "إنشاء طلب جديد" : "Create New Order"}
            </button>
          ) : null}
          {state.kind === "success" ? (
            <button
              aria-controls="orders-board-filters"
              aria-expanded={filtersExpanded}
              className="orders-filter-toggle"
              type="button"
              onClick={() => {
                setFiltersExpanded((expanded) => !expanded);
              }}
            >
              {filtersExpanded
                ? ar
                  ? "إخفاء المرشحات"
                  : "Hide filters"
                : ar
                  ? "إظهار المرشحات"
                  : "Show filters"}
            </button>
          ) : null}
        </div>
      </div>
      {state.kind === "success" ? (
        <>
          {filtersExpanded ? (
            <div
              aria-label={ar ? "مرشحات الطلبات" : "Order filters"}
              className="orders-filter-bar"
              id="orders-board-filters"
              role="group"
            >
              <label className="md-select-control">
                <span className="visually-hidden">
                  {ar ? "الحالة" : "Status"}
                </span>
                <select
                  aria-label={ar ? "الحالة" : "Status"}
                  disabled={onFiltersChange === undefined}
                  value={filters.status ?? ""}
                  onChange={(event) =>
                    onFiltersChange?.({
                      ...filters,
                      page: 0,
                      status:
                        event.currentTarget.value === ""
                          ? null
                          : (event.currentTarget
                              .value as OrdersBoardFilters["status"]),
                    })
                  }
                >
                  <option value="">
                    {ar ? "الحالة: الكل" : "Status: All"}
                  </option>
                  {orderStatusFilters.map((status) => (
                    <option key={status} value={status}>
                      {status === "OPERATIONAL"
                        ? ar
                          ? "تشغيلي"
                          : "Operational"
                        : operationalValueLabel(status, ar)}
                    </option>
                  ))}
                </select>
              </label>
              <label className="md-select-control">
                <span className="visually-hidden">
                  {ar ? "الفرع" : "Outlet"}
                </span>
                <select
                  aria-label={ar ? "الفرع" : "Outlet"}
                  disabled={onFiltersChange === undefined}
                  value={filters.outletId ?? ""}
                  onChange={(event) => {
                    const outletId = optionalFilterValue(
                      event.currentTarget.value,
                    );
                    const kitchenStillMatches = kitchenOptions.some(
                      (kitchen) =>
                        kitchen.id === filters.kitchenId &&
                        (outletId === null || kitchen.outletId === outletId),
                    );
                    onFiltersChange?.({
                      ...filters,
                      outletId,
                      kitchenId: kitchenStillMatches ? filters.kitchenId : null,
                      page: 0,
                    });
                  }}
                >
                  <option value="">{ar ? "الفرع: الكل" : "Outlet: All"}</option>
                  {outletOptions
                    .filter((outlet) => outlet.status === "ACTIVE")
                    .map((outlet) => (
                      <option key={outlet.id} value={outlet.id}>
                        {outlet.name[locale]}
                      </option>
                    ))}
                </select>
              </label>
              <label className="md-select-control">
                <span className="visually-hidden">
                  {ar ? "المطبخ" : "Kitchen"}
                </span>
                <select
                  aria-label={ar ? "المطبخ" : "Kitchen"}
                  disabled={onFiltersChange === undefined}
                  value={filters.kitchenId ?? ""}
                  onChange={(event) =>
                    onFiltersChange?.({
                      ...filters,
                      kitchenId: optionalFilterValue(event.currentTarget.value),
                      page: 0,
                    })
                  }
                >
                  <option value="">
                    {ar ? "المطبخ: الكل" : "Kitchen: All"}
                  </option>
                  {visibleKitchens.map((kitchen) => (
                    <option key={kitchen.id} value={kitchen.id}>
                      {kitchen.name[locale]}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                {ar ? "معرّف قناة البيع" : "Sales channel"}
                <input
                  disabled={onFiltersChange === undefined}
                  inputMode="text"
                  value={filters.salesChannelId ?? ""}
                  onChange={(event) =>
                    onFiltersChange?.({
                      ...filters,
                      page: 0,
                      salesChannelId: optionalFilterValue(
                        event.currentTarget.value,
                      ),
                    })
                  }
                />
              </label>
              <label className="md-select-control">
                <span className="visually-hidden">
                  {ar ? "نوع التنفيذ" : "Fulfillment type"}
                </span>
                <select
                  aria-label={ar ? "نوع التنفيذ" : "Fulfillment type"}
                  disabled={onFiltersChange === undefined}
                  value={filters.orderType ?? ""}
                  onChange={(event) =>
                    onFiltersChange?.({
                      ...filters,
                      page: 0,
                      orderType:
                        event.currentTarget.value === ""
                          ? null
                          : (event.currentTarget
                              .value as OrdersBoardFilters["orderType"]),
                    })
                  }
                >
                  <option value="">
                    {ar ? "نوع التنفيذ: الكل" : "Fulfillment type: All"}
                  </option>
                  {orderTypes.map((type) => (
                    <option key={type} value={type}>
                      {operationalValueLabel(type, ar)}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                {ar ? "من تاريخ" : "Placed from"}
                <input
                  disabled={onFiltersChange === undefined}
                  type="datetime-local"
                  value={riyadhInputValue(filters.placedFrom)}
                  onChange={(event) =>
                    onFiltersChange?.({
                      ...filters,
                      page: 0,
                      placedFrom: riyadhInputInstant(event.currentTarget.value),
                    })
                  }
                />
              </label>
              <label>
                {ar ? "إلى تاريخ" : "Placed to"}
                <input
                  disabled={onFiltersChange === undefined}
                  type="datetime-local"
                  value={riyadhInputValue(filters.placedTo)}
                  onChange={(event) =>
                    onFiltersChange?.({
                      ...filters,
                      page: 0,
                      placedTo: riyadhInputInstant(event.currentTarget.value),
                    })
                  }
                />
              </label>
            </div>
          ) : null}
          {activePreparation.length > 0 ? (
            <p aria-live="polite" role="status">
              {ar
                ? `${String(activePreparation.length)} طلب قيد التحضير · أقرب اكتمال ${preparationCountdown(nextPreparationDueAt, liveNow, true)}`
                : `${String(activePreparation.length)} order(s) preparing · next completion ${preparationCountdown(nextPreparationDueAt, liveNow, false)}`}
            </p>
          ) : null}
          {visibleOrders.length === 0 && activePreparation.length === 0 ? (
            <p role="status">{ar ? "لا توجد طلبات" : "No orders found"}</p>
          ) : visibleOrders.length > 0 ? (
            <div className="order-board-columns">
              {visibleOrderGroups.map((group) => (
                <section
                  aria-labelledby={`orders-${group.key}`}
                  key={group.key}
                >
                  <h2 id={`orders-${group.key}`}>{group.label}</h2>
                  <ul className="order-card-grid">
                    {group.orders.map((order) => {
                      const actions = visibleOrderActions(
                        order.serverValidActions,
                        effectivePermissions,
                      );
                      return (
                        <li key={order.id}>
                          <article className="order-card">
                            <h3>
                              <bdi>{order.displayOrderNumber}</bdi>
                            </h3>
                            <span className="order-status-chip">
                              {operationalValueLabel(order.status, ar)}
                            </span>
                            <span>
                              {operationalValueLabel(order.orderType, ar)}
                            </span>
                            <span>
                              {ar ? "العلامة: " : "Brand: "}
                              <bdi>{order.brandName[locale]}</bdi>
                            </span>
                            <span>
                              {ar ? "الفرع: " : "Outlet: "}
                              <bdi>{order.outletName[locale]}</bdi>
                            </span>
                            <span>
                              {ar ? "المطبخ: " : "Kitchen: "}
                              <bdi>
                                {order.kitchenName?.[locale] ??
                                  (ar ? "غير معيّن" : "Unassigned")}
                              </bdi>
                            </span>
                            <span>
                              {ar ? "قناة البيع: " : "Sales channel: "}
                              <bdi>{order.salesChannelName[locale]}</bdi>
                            </span>
                            <span>
                              {order.paymentMethod === null ? (
                                ar ? (
                                  "الدفع: غير متاح"
                                ) : (
                                  "Payment: unavailable"
                                )
                              ) : (
                                <>
                                  {ar ? "الدفع" : "Payment"}:{" "}
                                  {operationalValueLabel(
                                    order.paymentMethod,
                                    ar,
                                  )}
                                  {order.paymentStatus === null
                                    ? null
                                    : ` · ${operationalValueLabel(
                                        order.paymentStatus,
                                        ar,
                                      )}`}
                                </>
                              )}
                            </span>
                            <span>
                              {ar
                                ? "الاستثناءات: غير متاحة"
                                : "Exceptions: unavailable"}
                            </span>
                            <strong>
                              {formatMoney(order.grandTotal, locale)}
                            </strong>
                            <time dateTime={order.placedAt ?? order.createdAt}>
                              {formatRiyadhInstant(
                                order.placedAt ?? order.createdAt,
                                locale,
                              )}
                            </time>
                            <span>
                              {elapsedLabel(
                                order.placedAt ?? order.createdAt,
                                liveNow,
                                ar,
                              )}
                            </span>
                            {order.status === "PREPARING" ? (
                              <strong aria-live="polite">
                                {preparationCountdown(
                                  order.preparationDueAt,
                                  liveNow,
                                  ar,
                                )}
                              </strong>
                            ) : null}
                            <span>
                              {ar ? "الإصدار: " : "Version: "}
                              {order.optimisticVersion}
                            </span>
                            <div
                              aria-label={
                                ar ? "إجراءات الطلب" : "Order actions"
                              }
                              className="order-actions"
                              role="group"
                            >
                              <button
                                onClick={() => {
                                  navigateTo(`/orders/${order.id}`);
                                }}
                                type="button"
                              >
                                {ar ? "التفاصيل" : "Details"}
                              </button>
                              {actions.length > 0
                                ? actions.map((action) => (
                                    <button
                                      disabled={submittingActions.has(order.id)}
                                      key={action}
                                      onClick={() => {
                                        if (action === "CANCEL") {
                                          setPendingCancellation({
                                            orderId: order.id,
                                            orderNumber:
                                              order.displayOrderNumber,
                                            serverValidActions:
                                              order.serverValidActions,
                                            expectedVersion:
                                              order.optimisticVersion,
                                          });
                                          return;
                                        }
                                        void submitAction(
                                          order.id,
                                          order.serverValidActions,
                                          action,
                                          order.optimisticVersion,
                                        );
                                      }}
                                      type="button"
                                    >
                                      {orderActionLabel(
                                        action,
                                        order.orderType,
                                        ar,
                                      )}
                                    </button>
                                  ))
                                : null}
                            </div>
                          </article>
                        </li>
                      );
                    })}
                  </ul>
                </section>
              ))}
            </div>
          ) : null}
          <nav aria-label={ar ? "صفحات الطلبات" : "Order pages"}>
            <span>
              {ar ? "الصفحة" : "Page"} {state.page.page + 1} /{" "}
              {Math.max(state.page.totalPages, 1)}
            </span>
            <button
              disabled={onPageChange === undefined || state.page.page === 0}
              onClick={() => onPageChange?.(state.page.page - 1)}
              type="button"
            >
              {ar ? "السابق" : "Previous"}
            </button>
            <button
              disabled={
                onPageChange === undefined ||
                state.page.page + 1 >= state.page.totalPages
              }
              onClick={() => onPageChange?.(state.page.page + 1)}
              type="button"
            >
              {ar ? "التالي" : "Next"}
            </button>
          </nav>
          {pendingCancellation ? (
            <OrderCancellationDialog
              locale={locale}
              orderNumber={pendingCancellation.orderNumber}
              submitting={submittingActions.has(pendingCancellation.orderId)}
              onCancel={() => {
                setPendingCancellation(null);
              }}
              onConfirm={async (reason) => {
                const succeeded = await submitAction(
                  pendingCancellation.orderId,
                  pendingCancellation.serverValidActions,
                  "CANCEL",
                  pendingCancellation.expectedVersion,
                  reason,
                );
                if (succeeded) setPendingCancellation(null);
              }}
            />
          ) : null}
        </>
      ) : (
        <section
          aria-busy={state.kind === "loading"}
          role={
            state.kind === "validation" ||
            state.kind === "conflict" ||
            state.kind === "integration-error"
              ? "alert"
              : "status"
          }
        >
          {ordersStateMessage(state.kind, ar)}
        </section>
      )}
    </section>
  );
}

const commonCancellationReasons = Object.freeze([
  ["Customer requested cancellation", "طلب العميل إلغاء الطلب"],
  ["Customer placed a duplicate order", "أنشأ العميل طلباً مكرراً"],
  ["Ordered item is unavailable", "الصنف المطلوب غير متوفر"],
  ["Outlet is unable to fulfill the order", "الفرع غير قادر على تنفيذ الطلب"],
  ["Kitchen is unable to prepare the order", "المطبخ غير قادر على إعداد الطلب"],
  ["Delivery address or service-area issue", "مشكلة في عنوان أو نطاق التوصيل"],
  ["Payment failed or was not completed", "فشل الدفع أو لم يكتمل"],
  ["Order details are incorrect", "تفاصيل الطلب غير صحيحة"],
  [
    "Excessive preparation or delivery delay",
    "تأخر مفرط في الإعداد أو التوصيل",
  ],
  ["Suspected fraudulent order", "اشتباه في طلب احتيالي"],
] as const);

function OrderCancellationDialog({
  locale,
  orderNumber,
  submitting,
  onCancel,
  onConfirm,
}: {
  readonly locale: "ar" | "en";
  readonly orderNumber: string;
  readonly submitting: boolean;
  readonly onCancel: () => void;
  readonly onConfirm: (reason: string) => Promise<void>;
}) {
  const ar = locale === "ar";
  const dialogRef = useFocusLayer<HTMLDialogElement>(onCancel);
  const [selectedReason, setSelectedReason] = useState("");
  const [otherReason, setOtherReason] = useState("");
  const effectiveReason =
    selectedReason === "OTHER" ? otherReason.trim() : selectedReason;

  return (
    <dialog
      aria-labelledby="order-cancel-dialog-title"
      aria-modal="true"
      className="order-cancel-dialog"
      onCancel={(event) => {
        event.preventDefault();
        onCancel();
      }}
      open
      ref={dialogRef}
    >
      <h2 id="order-cancel-dialog-title">
        {ar ? "تأكيد إلغاء الطلب" : "Confirm order cancellation"}
      </h2>
      <p>
        {ar ? "أنت على وشك إلغاء الطلب" : "You are about to cancel order"}{" "}
        <bdi>{orderNumber}</bdi>.{" "}
        {ar
          ? "اختر سبباً قبل المتابعة. لا يمكن التراجع عن هذا الإجراء."
          : "Select a reason before continuing. This action cannot be undone."}
      </p>
      <label>
        {ar ? "سبب الإلغاء" : "Cancellation reason"}
        <select
          value={selectedReason}
          onChange={(event) => {
            setSelectedReason(event.currentTarget.value);
          }}
        >
          <option value="">{ar ? "اختر سبباً" : "Select a reason"}</option>
          {commonCancellationReasons.map(([en, arLabel]) => (
            <option key={en} value={en}>
              {ar ? arLabel : en}
            </option>
          ))}
          <option value="OTHER">{ar ? "سبب آخر" : "Other reason"}</option>
        </select>
      </label>
      {selectedReason === "OTHER" ? (
        <label>
          {ar ? "اكتب السبب" : "Enter the reason"}
          <textarea
            maxLength={500}
            minLength={3}
            value={otherReason}
            onChange={(event) => {
              setOtherReason(event.currentTarget.value);
            }}
          />
        </label>
      ) : null}
      <footer>
        <button disabled={submitting} onClick={onCancel} type="button">
          {ar ? "العودة" : "Keep order"}
        </button>
        <button
          className="order-cancel-confirm"
          disabled={submitting || effectiveReason.length < 3}
          onClick={() => void onConfirm(effectiveReason)}
          type="button"
        >
          {submitting
            ? ar
              ? "جارٍ الإلغاء…"
              : "Cancelling…"
            : ar
              ? "تأكيد الإلغاء"
              : "Confirm cancellation"}
        </button>
      </footer>
    </dialog>
  );
}

function riyadhInputInstant(value: string): UtcInstant | null {
  if (value === "") return null;
  return parseRiyadhLocalDateTime(value);
}

function optionalFilterValue(value: string): string | null {
  const normalized = value.trim();
  return normalized === "" ? null : normalized;
}

function orderActionLabel(
  action: OrderBoardAction,
  orderType: string,
  ar: boolean,
): string {
  const delivery =
    orderType === "DELIVERY" || orderType === "PLATFORM_DELIVERY";
  const labels: Record<OrderBoardAction, readonly [string, string]> = {
    ACCEPT: ["قبول الطلب", "Accept order"],
    SEND_TO_KITCHEN: ["إرسال إلى المطبخ", "Send to kitchen"],
    MARK_PREPARING: ["بدء التحضير", "Start preparing"],
    MARK_READY: ["تأكيد اكتمال الطلب", "Confirm order completion"],
    OUT_FOR_DELIVERY: ["خرج للتوصيل", "Out for delivery"],
    COMPLETE: delivery
      ? ["تم التوصيل", "Mark delivered"]
      : ["تم الاستلام", "Mark collected"],
    CANCEL: ["إلغاء الطلب", "Cancel order"],
  };
  return labels[action][ar ? 0 : 1];
}

function preparationCountdown(
  dueAt: string | null,
  now: Date,
  ar: boolean,
): string {
  if (dueAt === null)
    return ar ? "وقت التحضير غير متاح" : "Preparation time unavailable";
  const remaining = Math.max(0, new Date(dueAt).getTime() - now.getTime());
  if (remaining === 0) return ar ? "اكتمل التحضير" : "Preparation complete";
  const totalSeconds = Math.ceil(remaining / 1_000);
  const minutes = Math.floor(totalSeconds / 60);
  const seconds = totalSeconds % 60;
  const value = `${String(minutes).padStart(2, "0")}:${String(seconds).padStart(2, "0")}`;
  return ar ? `متبقي ${value}` : `${value} remaining`;
}

function riyadhInputValue(value: UtcInstant | null): string {
  if (value === null) return "";
  return riyadhLocalDateTimeForInput(value);
}

function elapsedLabel(instant: string, now: Date, ar: boolean): string {
  const minutes = Math.max(
    0,
    Math.floor((now.getTime() - new Date(instant).getTime()) / 60_000),
  );
  return ar ? `منذ ${String(minutes)} دقيقة` : `${String(minutes)} min elapsed`;
}

function ordersStateMessage(
  kind: Exclude<OrdersBoardState["kind"], "success">,
  ar: boolean,
): string {
  const messages = {
    loading: ["جارٍ تحميل الطلبات", "Loading orders"],
    empty: ["لا توجد طلبات", "No orders found"],
    "filtered-empty": ["لا توجد طلبات مطابقة", "No orders match the filters"],
    "permission-limited": [
      "الوصول إلى الطلبات محدود",
      "Order access is limited",
    ],
    validation: ["تعذر تطبيق الفلاتر", "Filters could not be applied"],
    conflict: ["تم تحديث الطلب على الخادم", "Order changed on the server"],
    "rate-limited": [
      "طلبات كثيرة، حاول لاحقًا",
      "Too many requests; try again later",
    ],
    "integration-error": ["تعذر تحميل الطلبات", "Orders could not be loaded"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["لوحة الطلبات غير متاحة", "Orders Board is unavailable"],
    submitting: ["جارٍ تنفيذ الإجراء", "Submitting order action"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

export default OrdersBoardPage;
