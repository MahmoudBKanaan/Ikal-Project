import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { scopeSelectionLabel } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import {
  LifecycleConfirmDialog,
  ManagementFormDialog,
} from "@shared/ui/management-workspace";
import {
  optionalText,
  textValue,
  useSearchQuery,
} from "@shared/ui/management-workspace-utils";
import type { BrandWriteRequest } from "./api";
import { BrandContactManager } from "./BrandContactManager";
import { BrandDestinationsManager } from "./BrandDestinationsManager";
import { BrandsAdministrationNav } from "./BrandsAdministrationNav";
import type { BrandsManagementState, ManagedBrand } from "./model";

type StatusFilter = "ALL" | ManagedBrand["status"];

export function BrandsManagementPage({
  locale,
  scope,
  state = { kind: "disabled" },
  canRead = false,
  canManage = false,
  submitting = false,
  mutationError = false,
  onCreate,
  onUpdate,
  onActivate,
  onDeactivate,
  onRetry,
  onDismissMutationError,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: BrandsManagementState;
  readonly canRead?: boolean;
  readonly canManage?: boolean;
  readonly submitting?: boolean;
  readonly mutationError?: boolean;
  readonly onCreate?: (request: BrandWriteRequest) => Promise<void>;
  readonly onUpdate?: (id: string, request: BrandWriteRequest) => Promise<void>;
  readonly onActivate?: (id: string) => Promise<void>;
  readonly onDeactivate?: (id: string, reason: string) => Promise<void>;
  readonly onRetry?: () => void;
  readonly onDismissMutationError?: () => void;
}) {
  const ar = locale === "ar";
  const search = useSearchQuery();
  const [statusFilter, setStatusFilter] = useState<StatusFilter>("ALL");
  const [editor, setEditor] = useState<"create" | { id: string } | null>(null);
  const [deactivating, setDeactivating] = useState<string | null>(null);
  const allBrands = state.kind === "success" ? state.brands : [];
  const brands = allBrands.filter(
    (brand) =>
      (statusFilter === "ALL" || brand.status === statusFilter) &&
      search.matches([
        brand.name.en,
        brand.name.ar,
        brand.code,
        brand.type,
        brand.positioning,
      ]),
  );
  const visibleKind =
    state.kind === "success" && allBrands.length > 0 && brands.length === 0
      ? "filtered-empty"
      : state.kind;
  const editingBrand =
    editor !== null && editor !== "create" && state.kind === "success"
      ? state.brands.find((brand) => brand.id === editor.id)
      : undefined;
  const activeCount = allBrands.filter(
    (brand) => brand.status === "ACTIVE",
  ).length;
  const companyName = scope.company
    ? scopeSelectionLabel(scope.company, locale, "company")
    : ar
      ? "نطاق الشركة"
      : "Company scope";

  return (
    <section
      aria-labelledby="brands-management-title"
      className="brands-management-page"
    >
      <div className="brands-management-page__admin-nav">
        <BrandsAdministrationNav locale={locale} />
      </div>
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "إدارة العلامات"] : ["Home", "Brands management"]
        }
        title={ar ? "إدارة العلامات التجارية" : "Brands Management"}
      />

      <header className="brands-management-hero">
        <div className="brands-management-hero__copy">
          <span className="brands-management-hero__icon" aria-hidden="true">
            <svg viewBox="0 0 24 24">
              <path d="M4 4h16v4H4V4Zm1 6h14l1 4v6H4v-6l1-4Zm2 2-.5 2H10l.5-2H7Zm6.5 0 .5 2h3.5l-.5-2h-3.5ZM7 16v2h4v-2H7Z" />
            </svg>
          </span>
          <div>
            <span className="brands-management-hero__eyebrow">
              {companyName}
            </span>
            <h1 id="brands-management-title">
              {ar ? "إدارة العلامات التجارية" : "Brands Management"}
            </h1>
            <p>
              {ar
                ? "أنشئ هوية كل علامة، واضبط حالتها وبيانات التواصل والوجهات الرقمية من مساحة واحدة."
                : "Create each brand identity and manage its lifecycle, contact profile, and digital destinations in one place."}
            </p>
          </div>
        </div>
        <div
          aria-label={ar ? "ملخص العلامات" : "Brand summary"}
          className="brands-management-hero__metrics"
        >
          <Metric label={ar ? "الإجمالي" : "Total"} value={allBrands.length} />
          <Metric label={ar ? "نشطة" : "Active"} value={activeCount} />
          <Metric
            label={ar ? "غير نشطة" : "Inactive"}
            value={allBrands.length - activeCount}
          />
        </div>
      </header>

      {mutationError ? (
        <div className="brands-management-mutation-error" role="alert">
          <div>
            <strong>
              {ar ? "تعذر حفظ التغيير" : "The change could not be saved"}
            </strong>
            <p>
              {ar
                ? "لم تتغير البيانات. تحقق من الحقول والصلاحيات ثم حاول مرة أخرى."
                : "No data was changed. Check the fields and your access, then try again."}
            </p>
          </div>
          <button onClick={onDismissMutationError} type="button">
            {ar ? "إغلاق" : "Dismiss"}
          </button>
        </div>
      ) : null}

      {visibleKind === "success" ? null : (
        <section
          aria-busy={visibleKind === "loading" || visibleKind === "submitting"}
          className={`brands-management-state brands-management-state--${visibleKind}`}
          role={isErrorState(visibleKind) ? "alert" : "status"}
        >
          <span aria-hidden="true" className="brands-management-state__icon">
            {isErrorState(visibleKind)
              ? "!"
              : visibleKind === "loading"
                ? "…"
                : "i"}
          </span>
          <div>
            <h2>{stateMessage(visibleKind, ar)}</h2>
            <p>{stateSupportingMessage(visibleKind, ar)}</p>
          </div>
          {onRetry !== undefined && isRetryableState(visibleKind) ? (
            <button onClick={onRetry} type="button">
              {ar ? "إعادة المحاولة" : "Try again"}
            </button>
          ) : null}
        </section>
      )}

      {canRead || canManage ? (
        <section
          aria-label={ar ? "أدوات العلامات التجارية" : "Brand tools"}
          className="brands-management-toolbar"
        >
          <label className="brands-management-search">
            <span aria-hidden="true" className="brands-management-search__icon">
              <svg viewBox="0 0 24 24">
                <path d="m19.6 21-6.3-6.3a7.5 7.5 0 1 1 1.4-1.4l6.3 6.3-1.4 1.4ZM8.5 14A5.5 5.5 0 1 0 8.5 3a5.5 5.5 0 0 0 0 11Z" />
              </svg>
            </span>
            <span className="visually-hidden">{ar ? "بحث" : "Search"}</span>
            <input
              aria-label={ar ? "البحث في العلامات" : "Search brands"}
              onChange={(event) => {
                search.setQuery(event.target.value);
              }}
              placeholder={
                ar
                  ? "ابحث بالاسم أو الرمز أو النوع"
                  : "Search by name, code, or type"
              }
              type="search"
              value={search.query}
            />
          </label>
          <label className="brands-management-status-filter">
            <span>{ar ? "الحالة" : "Status"}</span>
            <select
              onChange={(event) => {
                setStatusFilter(event.target.value as StatusFilter);
              }}
              value={statusFilter}
            >
              <option value="ALL">{ar ? "الكل" : "All statuses"}</option>
              <option value="ACTIVE">{ar ? "نشطة" : "Active"}</option>
              <option value="INACTIVE">{ar ? "غير نشطة" : "Inactive"}</option>
            </select>
          </label>
          {canManage && onCreate !== undefined ? (
            <button
              className="brands-management-create-button"
              disabled={submitting}
              onClick={() => {
                setEditor("create");
              }}
              type="button"
            >
              <span aria-hidden="true">+</span>
              {ar ? "إنشاء علامة" : "Create brand"}
            </button>
          ) : null}
        </section>
      ) : null}

      {state.kind === "success" && brands.length > 0 ? (
        <ul className="brands-management-grid">
          {brands.map((brand) => (
            <li key={brand.id}>
              <article className="brand-management-card">
                <header className="brand-management-card__header">
                  <div className="brand-management-card__identity">
                    <span
                      aria-hidden="true"
                      className="brand-management-card__monogram"
                    >
                      {(ar ? brand.name.ar : brand.name.en)
                        .trim()
                        .slice(0, 1)
                        .toUpperCase() || "I"}
                    </span>
                    <div>
                      <span className="brand-management-card__label">
                        {ar ? "علامة تجارية" : "Brand"}
                      </span>
                      <h2>{ar ? brand.name.ar : brand.name.en}</h2>
                      <p lang={ar ? "en" : "ar"}>
                        {ar ? brand.name.en : brand.name.ar}
                      </p>
                    </div>
                  </div>
                  <StatusBadge ar={ar} status={brand.status} />
                </header>

                <p className="brand-management-card__description">
                  {(ar ? brand.description.ar : brand.description.en) ??
                    (ar
                      ? "لم تتم إضافة وصف لهذه العلامة بعد."
                      : "No description has been added for this brand yet.")}
                </p>

                <dl className="brand-management-card__facts">
                  <DataField
                    bidi
                    label={ar ? "رمز العلامة" : "Brand code"}
                    value={brand.code}
                  />
                  <DataField
                    label={ar ? "النوع" : "Type"}
                    value={formatEnum(brand.type)}
                  />
                  <DataField
                    label={ar ? "التموضع" : "Positioning"}
                    value={
                      brand.positioning ? formatEnum(brand.positioning) : "—"
                    }
                  />
                  <DataField
                    bidi
                    label={ar ? "الكيان القانوني" : "Legal entity"}
                    value={
                      brand.legalEntityId ?? (ar ? "غير مرتبط" : "Not linked")
                    }
                  />
                </dl>

                {canManage ? (
                  <div className="brand-management-card__actions">
                    <button
                      className="brand-management-card__edit-button"
                      disabled={submitting || onUpdate === undefined}
                      onClick={() => {
                        setEditor({ id: brand.id });
                      }}
                      type="button"
                    >
                      {ar ? "تعديل العلامة" : "Edit brand"}
                    </button>
                    {brand.status === "ACTIVE" ? (
                      <button
                        className="brand-management-card__lifecycle-button"
                        disabled={submitting || onDeactivate === undefined}
                        onClick={() => {
                          setDeactivating(brand.id);
                        }}
                        type="button"
                      >
                        {ar ? "تعطيل" : "Deactivate"}
                      </button>
                    ) : (
                      <button
                        className="brand-management-card__activate-button"
                        disabled={submitting || onActivate === undefined}
                        onClick={() => void onActivate?.(brand.id)}
                        type="button"
                      >
                        {ar ? "تفعيل" : "Activate"}
                      </button>
                    )}
                  </div>
                ) : null}

                {canRead || canManage ? (
                  <details className="brand-management-card__details">
                    <summary>
                      <span>
                        <strong>
                          {ar ? "التواصل والروابط" : "Contact and links"}
                        </strong>
                        <small>
                          {ar
                            ? "إدارة صورة العلامة ووجهاتها الرقمية"
                            : "Manage the brand image and digital destinations"}
                        </small>
                      </span>
                    </summary>
                    <div className="brand-management-card__details-content">
                      <BrandDestinationsManager
                        brandId={brand.id}
                        canManage={canManage}
                        locale={locale}
                      />
                      <BrandContactManager
                        brandId={brand.id}
                        canManage={canManage}
                        canRead={canRead || canManage}
                        locale={locale}
                      />
                    </div>
                  </details>
                ) : null}
              </article>
            </li>
          ))}
        </ul>
      ) : null}

      {editor === null ? null : (
        <ManagementFormDialog
          locale={locale}
          onCancel={() => {
            setEditor(null);
          }}
          onSubmit={(data) => {
            const request: BrandWriteRequest = {
              nameEn: textValue(data, "nameEn"),
              nameAr: textValue(data, "nameAr"),
              ...(editor === "create"
                ? { brandCode: textValue(data, "brandCode") }
                : editingBrand
                  ? { brandCode: editingBrand.code }
                  : {}),
              brandType: textValue(data, "brandType") || "RESTAURANT",
              positioning: optionalText(data, "positioning"),
              descriptionEn: optionalText(data, "descriptionEn"),
              descriptionAr: optionalText(data, "descriptionAr"),
              legalEntityId: optionalText(data, "legalEntityId"),
            };
            if (editor === "create") void onCreate?.(request);
            else void onUpdate?.(editor.id, request);
            setEditor(null);
          }}
          submitting={submitting}
          title={
            editor === "create"
              ? ar
                ? "إنشاء علامة"
                : "Create brand"
              : ar
                ? "تعديل العلامة"
                : "Edit brand"
          }
        >
          <label>
            English name
            <input
              defaultValue={editingBrand?.name.en}
              name="nameEn"
              required
            />
          </label>
          <label>
            الاسم العربي
            <input
              defaultValue={editingBrand?.name.ar}
              name="nameAr"
              required
            />
          </label>
          <label>
            {ar ? "رمز العلامة" : "Brand code"}
            <input
              defaultValue={editingBrand?.code}
              disabled={editor !== "create"}
              name="brandCode"
              required={editor === "create"}
            />
          </label>
          <label>
            {ar ? "النوع" : "Type"}
            <select
              defaultValue={editingBrand?.type ?? "RESTAURANT"}
              name="brandType"
            >
              <option value="RESTAURANT">RESTAURANT</option>
              <option value="GENERAL_RESTAURANT">GENERAL_RESTAURANT</option>
              <option value="DRIVE_THROUGH_CAFE">DRIVE_THROUGH_CAFE</option>
              <option value="TRADITIONAL_KITCHEN">TRADITIONAL_KITCHEN</option>
              <option value="CASUAL_FAST_FOOD">CASUAL_FAST_FOOD</option>
              <option value="ONLINE_ORDERING_RESTAURANT">
                ONLINE_ORDERING_RESTAURANT
              </option>
              <option value="CLOUD">CLOUD</option>
            </select>
          </label>
          <label>
            {ar ? "التموضع" : "Positioning"}
            <select
              defaultValue={editingBrand?.positioning ?? "CORE"}
              name="positioning"
            >
              <option value="CORE">CORE</option>
              <option value="VALUE">VALUE</option>
              <option value="PREMIUM">PREMIUM</option>
            </select>
          </label>
          <label>
            {ar
              ? "معرّف الكيان القانوني (اختياري)"
              : "Legal entity ID (optional)"}
            <input
              defaultValue={editingBrand?.legalEntityId ?? ""}
              name="legalEntityId"
            />
          </label>
          <label>
            Description EN
            <textarea
              defaultValue={editingBrand?.description.en ?? ""}
              name="descriptionEn"
            />
          </label>
          <label>
            الوصف العربي
            <textarea
              defaultValue={editingBrand?.description.ar ?? ""}
              name="descriptionAr"
            />
          </label>
        </ManagementFormDialog>
      )}

      {deactivating === null ? null : (
        <LifecycleConfirmDialog
          consequence={
            ar
              ? "تعطيل العلامة يخفيها من القنوات العامة ويحفظ السجلات التاريخية."
              : "Deactivating a brand hides it from public channels and preserves historical records."
          }
          locale={locale}
          onCancel={() => {
            setDeactivating(null);
          }}
          onConfirm={(reason) => {
            void onDeactivate?.(deactivating, reason);
            setDeactivating(null);
          }}
          requireReason
          title={ar ? "تعطيل العلامة" : "Deactivate brand"}
        />
      )}
    </section>
  );
}

function Metric({
  label,
  value,
}: {
  readonly label: string;
  readonly value: number;
}) {
  return (
    <div className="brands-management-metric">
      <strong>{value}</strong>
      <span>{label}</span>
    </div>
  );
}

function StatusBadge({
  ar,
  status,
}: {
  readonly ar: boolean;
  readonly status: ManagedBrand["status"];
}) {
  return (
    <span
      className={`brand-management-status brand-management-status--${status.toLowerCase()}`}
    >
      <span aria-hidden="true" />
      {status === "ACTIVE"
        ? ar
          ? "نشطة"
          : "Active"
        : ar
          ? "غير نشطة"
          : "Inactive"}
    </span>
  );
}

function DataField({
  bidi = false,
  label,
  value,
}: {
  readonly bidi?: boolean;
  readonly label: string;
  readonly value: string;
}) {
  return (
    <div>
      <dt>{label}</dt>
      <dd>{bidi ? <bdi>{value}</bdi> : value}</dd>
    </div>
  );
}

function formatEnum(value: string): string {
  return value
    .toLocaleLowerCase()
    .split("_")
    .map((part) => `${part.slice(0, 1).toLocaleUpperCase()}${part.slice(1)}`)
    .join(" ");
}

function stateMessage(
  kind: BrandsManagementState["kind"],
  ar: boolean,
): string {
  const messages = {
    loading: ["جارٍ تحميل العلامات", "Loading brands"],
    empty: ["لا توجد علامات", "No brands"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching brands"],
    "permission-limited": ["الوصول غير متاح", "Brand access is unavailable"],
    validation: ["تعذر التحقق من البيانات", "Brand validation failed"],
    conflict: ["تغيرت العلامة على الخادم", "Brand changed on the server"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة العلامات غير متاحة",
      "Brand service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["إدارة العلامات غير متاحة", "Brands Management is unavailable"],
    submitting: ["جارٍ حفظ العلامة", "Saving brand"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    success: ["العلامات التجارية", "Brands"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function stateSupportingMessage(
  kind: BrandsManagementState["kind"],
  ar: boolean,
): string {
  if (kind === "integration-error") {
    return ar
      ? "تعذر إكمال تحميل بيانات العلامات. أعد المحاولة، وإذا استمرت المشكلة فتحقق من حالة الخادم."
      : "Brand data could not finish loading. Try again, and check the backend if the problem continues.";
  }
  if (kind === "permission-limited") {
    return ar
      ? "يحتاج هذا الحساب إلى صلاحية قراءة العلامات في نطاق الشركة الحالي."
      : "This account needs brand read access in the current company scope.";
  }
  if (kind === "empty") {
    return ar
      ? "أنشئ أول علامة تجارية لبدء إعداد الفروع والقوائم والقنوات."
      : "Create the first brand to begin configuring outlets, menus, and channels.";
  }
  if (kind === "filtered-empty") {
    return ar
      ? "غيّر عبارة البحث أو عامل تصفية الحالة."
      : "Change the search term or status filter.";
  }
  if (kind === "loading") {
    return ar
      ? "يتم تحميل ملفات العلامات الكاملة…"
      : "Loading complete brand profiles…";
  }
  return ar
    ? "راجع النطاق والصلاحيات ثم حاول مرة أخرى."
    : "Review the current scope and access, then try again.";
}

function isErrorState(kind: BrandsManagementState["kind"]): boolean {
  return [
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}

function isRetryableState(kind: BrandsManagementState["kind"]): boolean {
  return ["conflict", "rate-limited", "integration-error", "offline"].includes(
    kind,
  );
}

export default BrandsManagementPage;
