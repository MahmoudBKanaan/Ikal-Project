import type { CurrentScope } from "@shared/scope/current-scope";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { PageMeta } from "@shared/ui/PageMeta";
import { customerListQueryKey, type CustomerListState } from "./model";

export function CustomerListPage({
  locale,
  scope,
  state = { kind: "loading" },
  onPageChange,
  filters = { query: "", status: null },
  onFiltersChange,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: CustomerListState;
  readonly onPageChange?: (page: number) => void;
  readonly filters?: { readonly query: string; readonly status: string | null };
  readonly onFiltersChange?: (filters: {
    readonly query: string;
    readonly status: string | null;
  }) => void;
}) {
  const ar = locale === "ar";
  return (
    <section
      aria-labelledby="customer-list-title"
      className="customer-list-page"
      data-query-scope={customerListQueryKey(scope, {
        query: "",
        status: null,
        page: 0,
        size: 20,
      })
        .slice(2, 7)
        .join(":")}
    >
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "العملاء"] : ["Home", "Customers"]}
        title={ar ? "العملاء" : "Customers"}
      />
      <header>
        <h1 id="customer-list-title">{ar ? "العملاء" : "Customers"}</h1>
        {state.kind === "success" && state.canExport ? (
          <button type="button">{ar ? "تصدير" : "Export"}</button>
        ) : null}
      </header>
      {state.kind === "success" ? (
        <>
          <div className="customer-filter-bar">
            <label>
              {ar ? "بحث" : "Search"}
              <input
                disabled={onFiltersChange === undefined}
                onChange={(event) => {
                  onFiltersChange?.({
                    ...filters,
                    query: event.currentTarget.value,
                  });
                }}
                type="search"
                value={filters.query}
              />
            </label>
            <label>
              {ar ? "الحالة" : "Status"}
              <select
                disabled={onFiltersChange === undefined}
                onChange={(event) => {
                  onFiltersChange?.({
                    ...filters,
                    status:
                      event.currentTarget.value === ""
                        ? null
                        : event.currentTarget.value,
                  });
                }}
                value={filters.status ?? ""}
              >
                <option value="">{ar ? "الكل" : "All"}</option>
                <option value="PENDING_VERIFICATION">
                  PENDING_VERIFICATION
                </option>
                <option value="ACTIVE">ACTIVE</option>
                <option value="INACTIVE">INACTIVE</option>
                <option value="BLOCKED">BLOCKED</option>
              </select>
            </label>
          </div>
          {state.page.customers.length === 0 ? (
            <p role="status">{ar ? "لا يوجد عملاء" : "No customers found"}</p>
          ) : (
            <>
              <ul className="customer-card-grid">
                {state.page.customers.map((customer) => (
                  <li key={customer.id}>
                    <article className="customer-card">
                      <h2>{customer.fullName}</h2>
                      <bdi>{customer.maskedPhone}</bdi>
                      {customer.email === null ? null : (
                        <bdi>{customer.email}</bdi>
                      )}
                      <span>{customer.status}</span>
                      <time dateTime={customer.createdAt}>
                        {ar ? "تاريخ التسجيل: " : "Registered: "}
                        {formatRiyadhInstant(customer.createdAt, locale)}
                      </time>
                    </article>
                  </li>
                ))}
              </ul>
              <nav aria-label={ar ? "صفحات العملاء" : "Customer pages"}>
                <span>
                  {ar ? "الصفحة" : "Page"} {state.page.page + 1} /{" "}
                  {Math.max(state.page.totalPages, 1)}
                </span>
                <button
                  disabled={onPageChange === undefined || state.page.page === 0}
                  onClick={() => {
                    onPageChange?.(state.page.page - 1);
                  }}
                  type="button"
                >
                  {ar ? "السابق" : "Previous"}
                </button>
                <button
                  disabled={
                    onPageChange === undefined ||
                    state.page.page + 1 >= state.page.totalPages
                  }
                  onClick={() => {
                    onPageChange?.(state.page.page + 1);
                  }}
                  type="button"
                >
                  {ar ? "التالي" : "Next"}
                </button>
              </nav>
            </>
          )}
        </>
      ) : (
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          role={
            state.kind === "validation" || state.kind === "integration-error"
              ? "alert"
              : "status"
          }
        >
          {customerStateMessage(state.kind, ar)}
        </section>
      )}
    </section>
  );
}

function customerStateMessage(
  kind: Exclude<CustomerListState["kind"], "success">,
  ar: boolean,
): string {
  const messages = {
    loading: ["جارٍ تحميل العملاء", "Loading customers"],
    empty: ["لا يوجد عملاء", "No customers found"],
    "filtered-empty": ["لا يوجد عملاء مطابقون", "No customers match"],
    "permission-limited": [
      "الوصول إلى العملاء محدود",
      "Customer access is limited",
    ],
    validation: ["تعذر تطبيق الفلاتر", "Filters could not be applied"],
    conflict: [
      "تم تحديث بيانات العملاء على الخادم",
      "Customer data changed on the server",
    ],
    "rate-limited": [
      "طلبات كثيرة، حاول لاحقًا",
      "Too many requests; try again later",
    ],
    "integration-error": [
      "تعذر تحميل العملاء",
      "Customers could not be loaded",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["قائمة العملاء غير متاحة", "Customer List is unavailable"],
    submitting: ["جارٍ تجهيز الطلب", "Preparing request"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

export default CustomerListPage;
