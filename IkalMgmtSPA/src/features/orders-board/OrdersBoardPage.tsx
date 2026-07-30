import { useEffect, useRef, useState } from "react";
import {
  formatRiyadhInstant,
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import { formatMoney } from "@shared/api/adapters/money";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import {
  defaultOrdersBoardFilters,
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
  now = new Date(),
  onFiltersChange,
  onPageChange,
  effectivePermissions = new Set<string>(),
  pollingEnabled = false,
  onRefresh,
  onAction,
  onActionRejected,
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
  ) => Promise<void>;
  readonly onActionRejected?: (error: unknown) => void;
}) {
  const ar = locale === "ar";
  const submissionGuard = useRef(new OrderActionSubmissionGuard());
  const [submittingActions, setSubmittingActions] = useState<
    ReadonlySet<string>
  >(new Set());
  useEffect(() => {
    if (!pollingEnabled || onRefresh === undefined) return;
    let interval: ReturnType<typeof setInterval> | null = null;
    const schedule = () => {
      if (interval !== null) clearInterval(interval);
      const delay = ordersBoardPollingInterval(
        pollingEnabled,
        document.visibilityState,
      );
      interval =
        delay === null
          ? null
          : setInterval(() => {
              void onRefresh();
            }, delay);
    };
    schedule();
    document.addEventListener("visibilitychange", schedule);
    return () => {
      document.removeEventListener("visibilitychange", schedule);
      if (interval !== null) clearInterval(interval);
    };
  }, [onRefresh, pollingEnabled]);

  const submitAction = async (orderId: string, action: OrderBoardAction) => {
    if (
      onAction === undefined ||
      !submissionGuard.current.begin(orderId, action)
    ) {
      return;
    }
    const submissionKey = orderId;
    setSubmittingActions((current) => new Set([...current, submissionKey]));
    try {
      await onAction(orderId, action);
    } catch (error: unknown) {
      onActionRejected?.(error);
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
      <h1 id="orders-board-title">{ar ? "لوحة الطلبات" : "Orders Board"}</h1>
      {state.kind === "success" ? (
        <>
          <div className="orders-filter-bar">
            <label>
              {ar ? "الحالة" : "Status"}
              <select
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
                <option value="">{ar ? "كل الحالات" : "All statuses"}</option>
                {orderStatuses.map((status) => (
                  <option key={status} value={status}>
                    {status}
                  </option>
                ))}
              </select>
            </label>
            <label>
              {ar ? "نوع التنفيذ" : "Fulfillment type"}
              <select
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
                <option value="">{ar ? "كل الأنواع" : "All types"}</option>
                {orderTypes.map((type) => (
                  <option key={type} value={type}>
                    {type}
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
          {state.page.orders.length === 0 ? (
            <p role="status">{ar ? "لا توجد طلبات" : "No orders found"}</p>
          ) : (
            <div className="order-board-columns">
              {orderStatuses
                .filter((status) =>
                  state.page.orders.some((order) => order.status === status),
                )
                .map((status) => (
                  <section aria-labelledby={`orders-${status}`} key={status}>
                    <h2 id={`orders-${status}`}>{status}</h2>
                    <ul className="order-card-grid">
                      {state.page.orders
                        .filter((order) => order.status === status)
                        .map((order) => {
                          const actions = visibleOrderActions(
                            order.serverValidActions,
                            effectivePermissions,
                          );
                          return (
                            <li key={order.id}>
                              <article className="order-card">
                                <h3>
                                  <bdi>{order.id}</bdi>
                                </h3>
                                <span className="order-status-chip">
                                  {order.status}
                                </span>
                                <span>{order.orderType}</span>
                                <span>
                                  {ar ? "العلامة: " : "Brand: "}
                                  <bdi>{order.brandId}</bdi>
                                </span>
                                <span>
                                  {ar ? "الفرع: " : "Outlet: "}
                                  <bdi>{order.outletId}</bdi>
                                </span>
                                <span>
                                  {ar
                                    ? "الدفع: غير متاح"
                                    : "Payment: unavailable"}
                                </span>
                                <span>
                                  {ar
                                    ? "الاستثناءات: غير متاحة"
                                    : "Exceptions: unavailable"}
                                </span>
                                <strong>
                                  {formatMoney(order.grandTotal, locale)}
                                </strong>
                                <time
                                  dateTime={order.placedAt ?? order.createdAt}
                                >
                                  {formatRiyadhInstant(
                                    order.placedAt ?? order.createdAt,
                                    locale,
                                  )}
                                </time>
                                <span>
                                  {elapsedLabel(
                                    order.placedAt ?? order.createdAt,
                                    now,
                                    ar,
                                  )}
                                </span>
                                {actions.length > 0 ? (
                                  <div
                                    aria-label={
                                      ar ? "إجراءات الطلب" : "Order actions"
                                    }
                                    className="order-actions"
                                    role="group"
                                  >
                                    {actions.map((action) => (
                                      <button
                                        disabled={submittingActions.has(
                                          order.id,
                                        )}
                                        key={action}
                                        onClick={() => {
                                          void submitAction(order.id, action);
                                        }}
                                        type="button"
                                      >
                                        {action}
                                      </button>
                                    ))}
                                  </div>
                                ) : null}
                              </article>
                            </li>
                          );
                        })}
                    </ul>
                  </section>
                ))}
            </div>
          )}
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

function riyadhInputInstant(value: string): UtcInstant | null {
  if (value === "") return null;
  return parseUtcInstant(
    new Date(`${value}:00+03:00`).toISOString().replace(".000Z", "Z"),
  );
}

function riyadhInputValue(value: UtcInstant | null): string {
  if (value === null) return "";
  const riyadhTime = new Date(new Date(value).getTime() + 3 * 60 * 60 * 1_000);
  return riyadhTime.toISOString().slice(0, 16);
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
