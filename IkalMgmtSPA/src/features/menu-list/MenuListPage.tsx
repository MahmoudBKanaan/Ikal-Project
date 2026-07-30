import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { menuListQueryKey, stableSortMenus, type MenuListState } from "./model";

export function MenuListPage({
  locale,
  scope,
  state = { kind: "disabled" },
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: MenuListState;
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
          <button type="button">{ar ? "إنشاء قائمة" : "Create menu"}</button>
        ) : null}
      </header>
      {state.kind === "success" ? (
        <>
          <div className="menu-filter-bar">
            <label>
              {ar ? "بحث" : "Search"}
              <input
                type="search"
                value={search}
                onChange={(event) => {
                  setSearch(event.currentTarget.value);
                }}
              />
            </label>
            <label>
              {ar ? "الحالة" : "Status"}
              <select
                value={status}
                onChange={(event) => {
                  setStatus(event.currentTarget.value);
                }}
              >
                <option value="ALL">{ar ? "الكل" : "All"}</option>
                <option value="ACTIVE">ACTIVE</option>
                <option value="INACTIVE">INACTIVE</option>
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
                    <h2>{menu.name[locale]}</h2>
                    <span>{menu.status}</span>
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
                    <a href={`/menus/${menu.id}`}>
                      {ar ? "عرض التفاصيل" : "View detail"}
                    </a>
                    {state.canManage ? (
                      <div>
                        <button type="button">{ar ? "تعديل" : "Edit"}</button>
                        <button type="button">
                          {ar ? "تفعيل" : "Activate"}
                        </button>
                        <button
                          disabled={menu.deactivationImpactWarning === null}
                          type="button"
                        >
                          {ar ? "إلغاء التفعيل" : "Deactivate"}
                        </button>
                        <button type="button">
                          {ar ? "الفئات" : "Categories"}
                        </button>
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
import { useState } from "react";
