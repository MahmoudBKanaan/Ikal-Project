import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import { menuListQueryKey, stableSortMenus, type MenuListState } from "./model";

export function MenuListPage({
  locale,
  scope,
  state = { kind: "disabled" },
  onCreate,
  onUpdate,
  onActivate,
  onDeactivate,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: MenuListState;
  readonly onCreate?: () => void;
  readonly onUpdate?: (menuId: string) => void;
  readonly onActivate?: (menuId: string) => void;
  readonly onDeactivate?: (menuId: string) => void;
}) {
  const ar = locale === "ar";
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState("ALL");
  const visibleMenus =
    state.kind === "success"
      ? stableSortMenus(state.menus).filter(
          (menu) =>
            (status === "ALL" || menu.status === status) &&
            menu.name[locale]
              .toLocaleLowerCase(locale)
              .includes(search.trim().toLocaleLowerCase(locale)),
        )
      : [];
  return (
    <section
      aria-labelledby="menu-list-title"
      className="menu-list-page"
      data-query-scope={menuListQueryKey(scope).slice(2).join(":")}
    >
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "القوائم"] : ["Home", "Menus"]}
        title={ar ? "القوائم" : "Menus"}
      />
      <header>
        <h1 id="menu-list-title">{ar ? "القوائم" : "Menus"}</h1>
        {state.kind === "success" && state.canManage ? (
          <button onClick={onCreate} type="button">
            {ar ? "إنشاء قائمة" : "Create menu"}
          </button>
        ) : null}
      </header>
      {state.kind === "success" ? (
        <>
          <div className="menu-filter-bar">
            <label className="md-search-control">
              <span className="visually-hidden">{ar ? "بحث" : "Search"}</span>
              <input
                aria-label={ar ? "بحث" : "Search"}
                placeholder={ar ? "بحث" : "Search"}
                type="search"
                value={search}
                onChange={(event) => {
                  setSearch(event.currentTarget.value);
                }}
              />
            </label>
            <label className="md-select-control">
              <span className="visually-hidden">
                {ar ? "الحالة" : "Status"}
              </span>
              <select
                aria-label={ar ? "الحالة" : "Status"}
                value={status}
                onChange={(event) => {
                  setStatus(event.currentTarget.value);
                }}
              >
                <option value="ALL">
                  {ar ? "الحالة: الكل" : "Status: All"}
                </option>
                <option value="ACTIVE">
                  {operationalValueLabel("ACTIVE", ar)}
                </option>
                <option value="INACTIVE">
                  {operationalValueLabel("INACTIVE", ar)}
                </option>
              </select>
            </label>
          </div>
          {visibleMenus.length === 0 ? (
            <p role="status">
              {ar ? "لا توجد قوائم مطابقة" : "No menus match the filters"}
            </p>
          ) : (
            <ul className="menu-card-grid">
              {visibleMenus.map((menu) => (
                <li key={menu.id}>
                  <article className="menu-card">
                    <div className="menu-card__heading">
                      <h2>{menu.name[locale]}</h2>
                      <span className="menu-card__status status-badge">
                        {operationalValueLabel(menu.status, ar)}
                      </span>
                    </div>
                    <div className="menu-card__metadata">
                      {menu.categoryCount === null ? null : (
                        <span>
                          {ar ? "الفئات:" : "Categories:"} {menu.categoryCount}
                        </span>
                      )}
                      {menu.itemCount === null ? null : (
                        <span>
                          {ar ? "العناصر:" : "Items:"} {menu.itemCount}
                        </span>
                      )}
                    </div>
                    <SpaLink href={`/menus/${menu.id}`}>
                      {ar ? "عرض التفاصيل" : "View detail"}
                    </SpaLink>
                    {state.canManage ? (
                      <div className="menu-card__actions">
                        <button
                          onClick={() => onUpdate?.(menu.id)}
                          type="button"
                        >
                          {ar ? "تعديل" : "Edit"}
                        </button>
                        <button
                          disabled={
                            menu.status === "ACTIVE" || onActivate === undefined
                          }
                          onClick={() => onActivate?.(menu.id)}
                          type="button"
                        >
                          {ar ? "تفعيل" : "Activate"}
                        </button>
                        <button
                          disabled={
                            menu.status !== "ACTIVE" ||
                            onDeactivate === undefined
                          }
                          onClick={() => onDeactivate?.(menu.id)}
                          type="button"
                        >
                          {ar ? "إلغاء التفعيل" : "Deactivate"}
                        </button>
                        <SpaLink href={`/menus/${menu.id}`}>
                          {ar ? "الفئات" : "Categories"}
                        </SpaLink>
                      </div>
                    ) : null}
                  </article>
                </li>
              ))}
            </ul>
          )}
        </>
      ) : (
        <section aria-busy={state.kind === "loading"} role="status">
          <h2>{menuStateMessage(state.kind, ar)}</h2>
        </section>
      )}
    </section>
  );
}

function menuStateMessage(
  kind: Exclude<MenuListState["kind"], "success">,
  ar: boolean,
): string {
  const messages = {
    loading: ["جارٍ تحميل القوائم", "Loading menus"],
    empty: ["لا توجد قوائم لهذه العلامة", "No menus exist for this brand"],
    "filtered-empty": ["لا توجد قوائم مطابقة", "No menus match the filters"],
    "permission-limited": [
      "الوصول إلى القوائم محدود",
      "Menu access is limited",
    ],
    validation: ["تعذر تطبيق الفلاتر", "Filters could not be applied"],
    conflict: [
      "تم تحديث القائمة على الخادم",
      "Menu data changed on the server",
    ],
    "rate-limited": [
      "طلبات كثيرة، حاول لاحقًا",
      "Too many requests; try again later",
    ],
    "integration-error": ["تعذر تحميل القوائم", "Menus could not be loaded"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["القوائم غير متاحة", "Menus are unavailable"],
    submitting: ["جارٍ حفظ القائمة", "Saving menu"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}
