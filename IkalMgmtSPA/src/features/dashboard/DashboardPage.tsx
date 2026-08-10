import type { CurrentScope } from "@shared/scope/current-scope";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { formatMoney } from "@shared/api/adapters/money";
import { PageMeta } from "@shared/ui/PageMeta";
import {
  createDashboardUnavailableViewModel,
  dashboardProjectionQueryKey,
  type DashboardViewState,
} from "./dashboard-model";

export function DashboardPage({
  locale,
  scope,
  viewState = createDashboardUnavailableViewModel(),
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly viewState?: DashboardViewState;
}) {
  const scopeKey = dashboardProjectionQueryKey(scope);
  const isArabic = locale === "ar";

  return (
    <section
      aria-labelledby="dashboard-title"
      className="dashboard-page"
      data-scope-key={scopeKey.slice(2).join(":")}
    >
      <PageMeta
        breadcrumbs={
          isArabic ? ["الرئيسية", "لوحة التحكم"] : ["Home", "Dashboard"]
        }
        title={isArabic ? "لوحة التحكم" : "Dashboard"}
      />
      <header>
        <h1 id="dashboard-title">{isArabic ? "لوحة التحكم" : "Dashboard"}</h1>
        <p>
          {isArabic
            ? "ملخص تشغيلي للنطاق المحدد حاليًا."
            : "Operational summary for the currently selected scope."}
        </p>
      </header>
      <div className="dashboard-layout">
        <DashboardState locale={locale} viewState={viewState} />
        <aside aria-labelledby="dashboard-contract">
          <h2 id="dashboard-contract">
            {isArabic ? "حالة العقد" : "Contract status"}
          </h2>
          <p>
            {isArabic
              ? "لم يتم تنفيذ أي طلب أو تجميع للبيانات في المتصفح."
              : "No request or client-side data aggregation is performed."}
          </p>
        </aside>
      </div>
    </section>
  );
}

const stateMessages: Record<
  Exclude<DashboardViewState["state"], "success" | "backend-dependency">,
  readonly [string, string]
> = {
  loading: ["جارٍ تحميل لوحة التحكم", "Loading dashboard"],
  empty: ["لا توجد بيانات لهذا النطاق", "No data for this scope"],
  "filtered-empty": [
    "لا توجد نتائج للفلاتر المحددة",
    "No results match the filters",
  ],
  "permission-limited": ["الوصول إلى البيانات محدود", "Data access is limited"],
  validation: ["تعذر تطبيق الفلاتر", "Filters could not be applied"],
  conflict: [
    "تم تحديث البيانات على الخادم",
    "Dashboard data changed on the server",
  ],
  "rate-limited": [
    "طلبات كثيرة، حاول لاحقًا",
    "Too many requests; try again later",
  ],
  "integration-error": [
    "تعذر تحميل لوحة التحكم",
    "Dashboard could not be loaded",
  ],
  offline: ["أنت غير متصل بالإنترنت", "You are offline"],
  disabled: ["لوحة التحكم معطلة مؤقتًا", "Dashboard is temporarily disabled"],
};

function DashboardState({
  locale,
  viewState,
}: {
  readonly locale: "ar" | "en";
  readonly viewState: DashboardViewState;
}) {
  const isArabic = locale === "ar";
  if (viewState.state === "success") {
    return (
      <section aria-labelledby="dashboard-summary">
        <h2 id="dashboard-summary">
          {isArabic ? "الملخص التشغيلي" : "Operational summary"}
        </h2>
        <p>
          {isArabic ? "آخر تحديث:" : "Updated:"}{" "}
          <time dateTime={viewState.generatedAt}>
            {formatRiyadhInstant(viewState.generatedAt, locale)}
          </time>
        </p>
        <dl className="dashboard-kpi-grid">
          {viewState.orderKpis === null ? null : (
            <>
              <div>
                <dt>{isArabic ? "الطلبات" : "Orders"}</dt>
                <dd>{viewState.orderKpis.orderCount}</dd>
              </div>
              {viewState.orderKpis.total === null ? null : (
                <div>
                  <dt>{isArabic ? "إجمالي الطلبات" : "Order total"}</dt>
                  <dd>{formatMoney(viewState.orderKpis.total, locale)}</dd>
                </div>
              )}
            </>
          )}
          <OptionalKpi
            label={isArabic ? "الشكاوى غير المحلولة" : "Unresolved complaints"}
            value={viewState.unresolvedComplaints}
          />
          <OptionalKpi
            label={isArabic ? "طلبات التوظيف المفتوحة" : "Open applications"}
            value={viewState.openApplications}
          />
          <OptionalKpi
            label={
              isArabic ? "طلبات الموارد البشرية المعلقة" : "Pending HR requests"
            }
            value={viewState.pendingHrRequests}
          />
          <OptionalKpi
            label={isArabic ? "تنبيهات الأمان" : "Security alerts"}
            value={viewState.securityAlerts}
          />
        </dl>
        {viewState.orderKpis === null ? null : (
          <section
            aria-labelledby="order-stage-chart"
            className="dashboard-panel"
          >
            <h3 id="order-stage-chart">
              {isArabic ? "مراحل الطلبات" : "Order stages"}
            </h3>
            <ul className="dashboard-compact-chart">
              {viewState.orderKpis.stages.map((stage) => (
                <li key={stage.code}>
                  <bdi dir="auto">{stage.code}</bdi>: {stage.count}
                </li>
              ))}
            </ul>
          </section>
        )}
        <h3>{isArabic ? "إجراءات سريعة" : "Quick actions"}</h3>
        {viewState.quickActions.map((action) => (
          <button disabled={!action.enabled} key={action.code} type="button">
            {action.label}
          </button>
        ))}
      </section>
    );
  }
  if (viewState.state === "backend-dependency") {
    return (
      <section aria-labelledby="dashboard-availability" role="status">
        <h2 id="dashboard-availability">
          {isArabic
            ? "بيانات لوحة التحكم غير متاحة"
            : "Dashboard data unavailable"}
        </h2>
        <p>
          {isArabic
            ? "لن تُعرض المقاييس حتى يوفّر الخادم عرضًا مجمعًا ومصفّى حسب الصلاحيات والنطاق."
            : "Metrics remain hidden until the backend provides a permission- and scope-filtered aggregate projection."}
        </p>
        <small>
          {isArabic ? "مرجع الاعتماد:" : "Dependency:"}{" "}
          <bdi>{viewState.dependencyId}</bdi>
        </small>
      </section>
    );
  }
  const message = stateMessages[viewState.state][isArabic ? 0 : 1];
  return (
    <section aria-busy={viewState.state === "loading"} role="status">
      <h2>{message}</h2>
    </section>
  );
}

function OptionalKpi({
  label,
  value,
}: {
  readonly label: string;
  readonly value: number | null;
}) {
  return value === null ? null : (
    <div>
      <dt>{label}</dt>
      <dd>{value}</dd>
    </div>
  );
}
