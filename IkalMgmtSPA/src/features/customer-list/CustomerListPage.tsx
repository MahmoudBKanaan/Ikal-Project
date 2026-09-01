import { useState } from "react";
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
  readonly onExport?: () => Promise<void>;
  readonly canOpenDetail?: boolean;
  readonly exportStatus?: string | null;
}) {
  const ar = locale === "ar";
  const [filtersExpanded, setFiltersExpanded] = useState(false);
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
      <header className="customer-list-header">
        <div className="customer-list-heading">
          <span aria-hidden="true" className="customer-list-heading__icon">
            <CustomerGroupIcon />
          </span>
          <div>
            <h1 id="customer-list-title">{ar ? "العملاء" : "Customers"}</h1>
            <p>
              {ar
                ? "اعثر على العملاء واستعرض بيانات التواصل وحالة الحساب."
                : "Find customers and review their contact and account status."}
            </p>
          </div>
        </div>
        {state.kind === "success" ? (
          <div className="customer-list-header__actions">
            <button
              aria-controls="customer-search-filters"
              aria-expanded={filtersExpanded}
              className="customer-filter-toggle"
              onClick={() => {
                setFiltersExpanded((expanded) => !expanded);
              }}
              type="button"
            >
              <FilterIcon />
              {ar ? "تصفية" : "Filters"}
            </button>
            {state.canExport ? (
              <button
                className="customer-export-button"
                onClick={() => {
                  void onExport?.();
                }}
                type="button"
              >
                <ExportIcon />
                {ar ? "تصدير" : "Export"}
              </button>
            ) : null}
          </div>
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
          <div
            className="customer-filter-bar"
            hidden={!filtersExpanded}
            id="customer-search-filters"
          >
            <div className="customer-filter-bar__heading">
              <span aria-hidden="true" className="customer-filter-bar__icon">
                <FilterIcon />
              </span>
              <div>
                <strong>{ar ? "البحث والتصفية" : "Search and filters"}</strong>
                <span>
                  {ar
                    ? "خصص القائمة للوصول إلى العميل بسرعة."
                    : "Refine the directory to find a customer quickly."}
                </span>
              </div>
            </div>
            <div className="customer-filter-controls">
              <label className="customer-filter-field customer-search-control">
                <span>{ar ? "بحث" : "Search"}</span>
                <span className="customer-control-shell">
                  <SearchIcon />
                  <input
                    aria-label={ar ? "بحث" : "Search"}
                    disabled={onFiltersChange === undefined}
                    onChange={(event) => {
                      onFiltersChange?.({
                        ...filters,
                        query: event.currentTarget.value,
                      });
                    }}
                    placeholder={
                      ar ? "الاسم أو الهاتف أو البريد" : "Name, phone, or email"
                    }
                    type="search"
                    value={filters.query}
                  />
                </span>
              </label>
              <label className="customer-filter-field">
                <span>{ar ? "الترتيب" : "Sort by"}</span>
                <select
                  aria-label={ar ? "الترتيب" : "Sort by"}
                  disabled={onFiltersChange === undefined}
                  value={filters.sortBy}
                  onChange={(event) =>
                    onFiltersChange?.({
                      ...filters,
                      sortBy: event.currentTarget
                        .value as typeof filters.sortBy,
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
              <label className="customer-filter-field">
                <span>{ar ? "اتجاه الترتيب" : "Sort direction"}</span>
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
              <label className="customer-filter-field">
                <span>{ar ? "الحالة" : "Status"}</span>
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
                  <option value="">
                    {ar ? "الحالة: الكل" : "Status: All"}
                  </option>
                  <option value="PENDING_VERIFICATION">
                    {ar ? "بانتظار التحقق" : "Pending verification"}
                  </option>
                  <option value="ACTIVE">{ar ? "نشط" : "Active"}</option>
                  <option value="INACTIVE">
                    {ar ? "غير نشط" : "Inactive"}
                  </option>
                  <option value="BLOCKED">{ar ? "محظور" : "Blocked"}</option>
                </select>
              </label>
            </div>
          </div>
          {state.page.customers.length === 0 ? (
            <div className="customer-empty-state" role="status">
              <CustomerGroupIcon />
              <strong>{ar ? "لا يوجد عملاء" : "No customers found"}</strong>
              <span>
                {ar
                  ? "جرب تعديل البحث أو خيارات التصفية."
                  : "Try changing the search or filter options."}
              </span>
            </div>
          ) : (
            <>
              <ul className="customer-card-grid">
                {state.page.customers.map((customer) => (
                  <li key={customer.id}>
                    <article className="customer-card">
                      <header className="customer-card__header">
                        <span aria-hidden="true" className="customer-avatar">
                          {customerInitial(customer.fullName)}
                        </span>
                        <div className="customer-card__identity">
                          <h2>
                            {canOpenDetail ? (
                              <SpaLink href={`/customers/${customer.id}`}>
                                {customer.fullName}
                              </SpaLink>
                            ) : (
                              customer.fullName
                            )}
                          </h2>
                          <span
                            className="customer-status-chip"
                            data-status={customer.status}
                          >
                            <span aria-hidden="true" />
                            {customerStatusLabel(customer.status, ar)}
                          </span>
                        </div>
                      </header>
                      <dl className="customer-card__details">
                        <div>
                          <dt>{ar ? "الهاتف" : "Phone"}</dt>
                          <dd>
                            <bdi>{customer.maskedPhone}</bdi>
                          </dd>
                        </div>
                        {customer.maskedEmail === null ? null : (
                          <div>
                            <dt>{ar ? "البريد الإلكتروني" : "Email"}</dt>
                            <dd>
                              <bdi>{customer.maskedEmail}</bdi>
                            </dd>
                          </div>
                        )}
                      </dl>
                      <footer className="customer-card__footer">
                        <time dateTime={customer.createdAt}>
                          <CalendarIcon />
                          {ar ? "تاريخ التسجيل: " : "Registered: "}
                          {formatRiyadhInstant(customer.createdAt, locale)}
                        </time>
                      </footer>
                    </article>
                  </li>
                ))}
              </ul>
              <nav
                aria-label={ar ? "صفحات العملاء" : "Customer pages"}
                className="customer-pagination"
              >
                <span className="customer-pagination__count">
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

function customerInitial(name: string): string {
  return name.trim().charAt(0).toLocaleUpperCase() || "•";
}

function customerStatusLabel(status: string, ar: boolean): string {
  const labels: Record<string, readonly [string, string]> = {
    ACTIVE: ["نشط", "Active"],
    INACTIVE: ["غير نشط", "Inactive"],
    BLOCKED: ["محظور", "Blocked"],
    PENDING_VERIFICATION: ["بانتظار التحقق", "Pending verification"],
  };
  const label = labels[status];
  return label?.[ar ? 0 : 1] ?? status.replaceAll("_", " ").toLowerCase();
}

function CustomerGroupIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24">
      <path d="M16 11c1.66 0 3-1.34 3-3s-1.34-3-3-3-3 1.34-3 3 1.34 3 3 3ZM8 11c1.66 0 3-1.34 3-3S9.66 5 8 5 5 6.34 5 8s1.34 3 3 3Zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5C15 14.17 10.33 13 8 13Zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5Z" />
    </svg>
  );
}

function SearchIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24">
      <path d="m15.5 14 5 5-1.5 1.5-5-5v-.79l-.27-.28A6.47 6.47 0 0 1 9.5 16 6.5 6.5 0 1 1 16 9.5a6.47 6.47 0 0 1-1.57 4.23l.28.27h.79ZM9.5 14A4.5 4.5 0 1 0 9.5 5a4.5 4.5 0 0 0 0 9Z" />
    </svg>
  );
}

function FilterIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24">
      <path d="M4 7h10a2 2 0 1 0 0-2H4v2Zm0 6h4a2 2 0 1 0 0-2H4v2Zm0 6h10a2 2 0 1 0 0-2H4v2Zm14-8a2 2 0 1 0 0 4 2 2 0 0 0 0-4Zm0-8a2 2 0 1 0 0 4 2 2 0 0 0 0-4Zm0 14a2 2 0 1 0 0 4 2 2 0 0 0 0-4Z" />
    </svg>
  );
}

function ExportIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24">
      <path d="M11 3h2v9l3.5-3.5 1.42 1.42L12 15.84l-5.92-5.92L7.5 8.5 11 12V3ZM5 19v-4h2v4h10v-4h2v4a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2Z" />
    </svg>
  );
}

function CalendarIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24">
      <path d="M7 2h2v2h6V2h2v2h1a2 2 0 0 1 2 2v14H4V6a2 2 0 0 1 2-2h1V2Zm11 8H6v8h12v-8ZM6 8h12V6H6v2Z" />
    </svg>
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
