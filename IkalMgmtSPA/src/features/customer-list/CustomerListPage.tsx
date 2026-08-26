import type { CurrentScope } from "@shared/scope/current-scope";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { customerListQueryKey, type CustomerListState } from "./model";

export function CustomerListPage({
  locale,
  scope,
  state = { kind: "loading" },
  onPageChange,
  filters = {
    query: "",
    status: null,
    sortBy: "createdAt",
    sortDirection: "DESC",
  },
  onFiltersChange,
  onExport,
  canOpenDetail = false,
  exportStatus = null,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: CustomerListState;
  readonly onPageChange?: (page: number) => void;
  readonly filters?: {
    readonly query: string;
    readonly status: string | null;
    readonly sortBy: "createdAt" | "fullName" | "status";
    readonly sortDirection: "ASC" | "DESC";
  };
  readonly onFiltersChange?: (filters: {
    readonly query: string;
    readonly status: string | null;
    readonly sortBy: "createdAt" | "fullName" | "status";
    readonly sortDirection: "ASC" | "DESC";
  }) => void;
  readonly onExport?: () => void;
  readonly canOpenDetail?: boolean;
  readonly exportStatus?: string | null;
}) {
  const ar = locale === "ar";
  return (
    <section
      aria-labelledby="customer-list-title"
      className="customer-list-page"
      data-query-scope={Object.values(
        customerListQueryKey(
          scope,
          {
            query: "",
            status: null,
            page: 0,
            size: 20,
            sortBy: "createdAt",
            sortDirection: "DESC",
          },
          locale,
        )[2],
      ).join(":")}
    >
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "العملاء"] : ["Home", "Customers"]}
        title={ar ? "العملاء" : "Customers"}
      />
      <header>
        <h1 id="customer-list-title">{ar ? "العملاء" : "Customers"}</h1>
        {state.kind === "success" && state.canExport ? (
          <button onClick={() => onExport?.()} type="button">
            {ar ? "تصدير" : "Export"}
          </button>
        ) : null}
      </header>
      {exportStatus !== null ? (
        <p role="status">
          {ar
            ? `حالة التصدير: ${exportStatus}`
            : `Export status: ${exportStatus}`}
        </p>
      ) : null}
      {state.kind === "success" ? (
        <>
          <div className="customer-filter-bar">
            <label className="md-search-control">
              <span className="visually-hidden">{ar ? "بحث" : "Search"}</span>
              <input
                aria-label={ar ? "بحث" : "Search"}
                disabled={onFiltersChange === undefined}
                onChange={(event) => {
                  onFiltersChange?.({
                    ...filters,
                    query: event.currentTarget.value,
                  });
                }}
                placeholder={ar ? "بحث" : "Search"}
                type="search"
                value={filters.query}
              />
            </label>
            <label className="md-select-control">
              <span className="visually-hidden">
                {ar ? "الترتيب" : "Sort by"}
              </span>
              <select
                aria-label={ar ? "الترتيب" : "Sort by"}
                disabled={onFiltersChange === undefined}
                value={filters.sortBy}
                onChange={(event) =>
                  onFiltersChange?.({
                    ...filters,
                    sortBy: event.currentTarget.value as typeof filters.sortBy,
                  })
                }
              >
                <option value="createdAt">
                  {ar ? "تاريخ التسجيل" : "Registered date"}
                </option>
                <option value="fullName">{ar ? "الاسم" : "Name"}</option>
                <option value="status">{ar ? "الحالة" : "Status"}</option>
              </select>
            </label>
            <label className="md-select-control">
              <span className="visually-hidden">
                {ar ? "اتجاه الترتيب" : "Sort direction"}
              </span>
              <select
                aria-label={ar ? "اتجاه الترتيب" : "Sort direction"}
                disabled={onFiltersChange === undefined}
                value={filters.sortDirection}
                onChange={(event) =>
                  onFiltersChange?.({
                    ...filters,
                    sortDirection: event.currentTarget
                      .value as typeof filters.sortDirection,
                  })
                }
              >
                <option value="DESC">{ar ? "تنازلي" : "Descending"}</option>
                <option value="ASC">{ar ? "تصاعدي" : "Ascending"}</option>
              </select>
            </label>
            <label className="md-select-control">
              <span className="visually-hidden">
                {ar ? "الحالة" : "Status"}
              </span>
              <select
                aria-label={ar ? "الحالة" : "Status"}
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
                <option value="">{ar ? "الحالة: الكل" : "Status: All"}</option>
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
                      <h2>
                        {canOpenDetail ? (
                          <SpaLink href={`/customers/${customer.id}`}>
                            {customer.fullName}
                          </SpaLink>
                        ) : (
                          customer.fullName
                        )}
                      </h2>
                      <bdi>{customer.maskedPhone}</bdi>
                      {customer.maskedEmail === null ? null : (
                        <bdi>{customer.maskedEmail}</bdi>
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
