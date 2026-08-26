import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { branchSelectorQueryKey, type BranchSelectorState } from "./model";

export function BranchSelectorPage({
  locale,
  scope,
  state = { kind: "disabled" },
  onSelectOutlet,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: BranchSelectorState;
  readonly onSelectOutlet?: (outletId: string) => void;
}) {
  const ar = locale === "ar";
  const [search, setSearch] = useState("");
  const normalizedSearch = search.trim().toLocaleLowerCase(locale);
  const visibleOutlets =
    state.kind === "success"
      ? state.outlets.filter((outlet) =>
          [
            outlet.name.ar,
            outlet.name.en,
            outlet.brandName.ar,
            outlet.brandName.en,
            outlet.city,
            outlet.type,
            outlet.status,
          ].some((value) =>
            value.toLocaleLowerCase(locale).includes(normalizedSearch),
          ),
        )
      : [];
  return (
    <section
      aria-labelledby="branch-selector-title"
      className="branch-selector-page"
      data-query-scope={branchSelectorQueryKey(scope).slice(2).join(":")}
    >
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "اختيار الفرع"] : ["Home", "Branch selector"]
        }
        title={ar ? "اختيار الفرع" : "Branch selector"}
      />
      <h1 id="branch-selector-title">
        {ar ? "اختيار الفرع" : "Branch selector"}
      </h1>
      <section aria-labelledby="current-branch-scope">
        <h2 id="current-branch-scope">
          {ar ? "النطاق الحالي" : "Current scope"}
        </h2>
        <p>
          {[
            scope.company?.label,
            scope.legalEntity?.label,
            scope.brand?.label,
            scope.outlet?.label,
            scope.kitchen?.label,
          ]
            .filter((label): label is string => label !== undefined)
            .join(" / ") || (ar ? "لم يُحدد نطاق" : "No scope selected")}
        </p>
      </section>
      {state.kind === "success" ? (
        <>
          <div className="branch-search" role="search">
            <span aria-hidden="true" className="branch-search__icon">
              ⌕
            </span>
            <input
              aria-label={ar ? "البحث في الفروع" : "Search branches"}
              onChange={(event) => {
                setSearch(event.currentTarget.value);
              }}
              placeholder={ar ? "البحث في الفروع" : "Search branches"}
              type="search"
              value={search}
            />
          </div>
          {visibleOutlets.length === 0 ? (
            <p role="status">
              {ar ? "لا توجد فروع مطابقة" : "No branches match the search"}
            </p>
          ) : (
            <ul className="branch-card-grid">
              {visibleOutlets.map((outlet) => (
                <li key={outlet.id}>
                  <article
                    className="branch-card"
                    data-selected={outlet.id === state.selectedOutletId}
                  >
                    <header className="branch-card__header">
                      <div>
                        <p className="branch-card__eyebrow">
                          {outlet.brandName[locale]}
                        </p>
                        <h2>{outlet.name[locale]}</h2>
                      </div>
                      <span className="status-badge">
                        {localizeStatus(outlet.status, ar)}
                      </span>
                    </header>
                    <dl className="branch-card__details">
                      <div>
                        <dt>{ar ? "المدينة" : "City"}</dt>
                        <dd>{outlet.city}</dd>
                      </div>
                      <div>
                        <dt>{ar ? "نوع الفرع" : "Branch type"}</dt>
                        <dd>
                          <bdi dir="auto">{outlet.type}</bdi>
                        </dd>
                      </div>
                    </dl>
                    <details className="branch-card__hours">
                      <summary>{ar ? "ساعات العمل" : "Opening hours"}</summary>
                      <p>{formatHours(outlet.weeklyHours, ar)}</p>
                    </details>
                    <p className="branch-card__scope-help">
                      {ar
                        ? "اختر هذا الفرع كنطاق العمل الحالي. تظهر المطابخ المرتبطة أدناه للعرض فقط."
                        : "Select this branch as the current working scope. Its associated kitchens are shown below for reference."}
                    </p>
                    <button
                      aria-pressed={outlet.id === state.selectedOutletId}
                      className="branch-card__outlet-action"
                      disabled={outlet.status !== "ACTIVE"}
                      onClick={() => onSelectOutlet?.(outlet.id)}
                      type="button"
                    >
                      {outlet.id === state.selectedOutletId
                        ? ar
                          ? "نطاق الفرع محدد"
                          : "Branch selected"
                        : ar
                          ? "استخدام نطاق الفرع"
                          : "Select branch"}
                    </button>
                    <section
                      aria-labelledby={`outlet-${outlet.id}-kitchens`}
                      className="branch-card__kitchens"
                    >
                      <div className="branch-card__section-heading">
                        <h3 id={`outlet-${outlet.id}-kitchens`}>
                          {ar ? "المطابخ" : "Kitchens"}
                        </h3>
                        <span>
                          {
                            state.kitchens.filter(
                              (kitchen) => kitchen.outletId === outlet.id,
                            ).length
                          }
                        </span>
                      </div>
                      <ul>
                        {state.kitchens.some(
                          (kitchen) => kitchen.outletId === outlet.id,
                        ) ? null : (
                          <li className="branch-card__kitchen-empty">
                            {ar
                              ? "لا توجد مطابخ مرتبطة بهذا الفرع"
                              : "No kitchens are associated with this branch"}
                          </li>
                        )}
                        {state.kitchens
                          .filter((kitchen) => kitchen.outletId === outlet.id)
                          .map((kitchen) => (
                            <li key={kitchen.id}>
                              <div className="branch-card__kitchen-card">
                                <span>
                                  <strong>{kitchen.name[locale]}</strong>
                                  <small>
                                    {ar ? "معرّف المطبخ" : "Kitchen ID"}:{" "}
                                    <bdi dir="ltr">{kitchen.id}</bdi>
                                  </small>
                                </span>
                                <span className="branch-card__capacity">
                                  <bdi dir="auto">{kitchen.type}</bdi> ·{" "}
                                  {localizeStatus(kitchen.status, ar)}
                                </span>
                              </div>
                            </li>
                          ))}
                      </ul>
                    </section>
                  </article>
                </li>
              ))}
            </ul>
          )}
        </>
      ) : (
        <section aria-busy={state.kind === "loading"} role="status">
          <h2>{stateMessage(state.kind, ar)}</h2>
        </section>
      )}
    </section>
  );
}

function localizeStatus(status: string, ar: boolean): string {
  if (status === "ACTIVE") return ar ? "نشط" : "Active";
  if (status === "INACTIVE") return ar ? "غير نشط" : "Inactive";
  return status;
}

function formatHours(
  hours: readonly {
    readonly dayOfWeek: string;
    readonly closed: boolean;
    readonly openTime: string | null;
    readonly closeTime: string | null;
  }[],
  ar: boolean,
): string {
  if (hours.length === 0) return ar ? "غير محددة" : "Not configured";
  return hours
    .map((hour) =>
      hour.closed
        ? `${hour.dayOfWeek}: ${ar ? "مغلق" : "Closed"}`
        : `${hour.dayOfWeek}: ${hour.openTime ?? "—"}–${hour.closeTime ?? "—"}`,
    )
    .join(", ");
}

function stateMessage(
  kind: Exclude<BranchSelectorState["kind"], "success">,
  ar: boolean,
): string {
  const messages = {
    loading: ["جارٍ تحميل الفروع", "Loading branches"],
    empty: ["لا توجد فروع متاحة", "No branches are available"],
    "filtered-empty": [
      "لا توجد نتائج للفلاتر",
      "No branches match the filters",
    ],
    "permission-limited": [
      "الوصول إلى الفروع محدود",
      "Branch access is limited",
    ],
    validation: ["تعذر تطبيق البحث", "Search could not be applied"],
    conflict: ["تم تغيير النطاق، حاول مجددًا", "Scope changed; try again"],
    "rate-limited": [
      "طلبات كثيرة، حاول لاحقًا",
      "Too many requests; try again later",
    ],
    "integration-error": ["تعذر تحميل الفروع", "Branches could not be loaded"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["اختيار الفرع غير متاح", "Branch selection is unavailable"],
    submitting: ["جارٍ تغيير الفرع", "Changing branch"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}
