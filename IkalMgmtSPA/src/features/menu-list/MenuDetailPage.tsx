import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import type { MenuDetailState } from "./model";
import type { MenuCategoryViewModel, MenuItemSummaryViewModel } from "./api";
import { SpaLink } from "@shared/ui/SpaLink";

export function MenuDetailPage({
  menuId,
  locale,
  state,
  categories = [],
  items = [],
  canManage = false,
  onCreateCategory,
  onUpdateCategory,
  onToggleCategory,
  onMoveCategory,
  onCreateItem,
}: {
  readonly menuId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state: MenuDetailState;
  readonly categories?: readonly MenuCategoryViewModel[];
  readonly items?: readonly MenuItemSummaryViewModel[];
  readonly canManage?: boolean;
  readonly onCreateCategory?: () => void;
  readonly onUpdateCategory?: (category: MenuCategoryViewModel) => void;
  readonly onToggleCategory?: (category: MenuCategoryViewModel) => void;
  readonly onMoveCategory?: (
    category: MenuCategoryViewModel,
    direction: -1 | 1,
  ) => void;
  readonly onCreateItem?: () => void;
}) {
  const ar = locale === "ar";
  return (
    <section aria-labelledby="menu-detail-title">
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "القوائم", "التفاصيل"] : ["Home", "Menus", "Detail"]
        }
        title={ar ? "تفاصيل القائمة" : "Menu detail"}
      />
      <h1 id="menu-detail-title">{ar ? "تفاصيل القائمة" : "Menu detail"}</h1>
      {state.kind === "success" ? (
        <article>
          <h2>{state.menu.name[locale]}</h2>
          <dl>
            <div>
              <dt>{ar ? "الحالة" : "Status"}</dt>
              <dd>{state.menu.status}</dd>
            </div>
            <div>
              <dt>{ar ? "المعرّف" : "Identifier"}</dt>
              <dd>
                <bdi>{menuId}</bdi>
              </dd>
            </div>
          </dl>
          <section aria-labelledby="menu-categories-title">
            <header>
              <h2 id="menu-categories-title">{ar ? "الفئات" : "Categories"}</h2>
              {canManage ? (
                <button onClick={onCreateCategory} type="button">
                  {ar ? "إنشاء فئة" : "Create category"}
                </button>
              ) : null}
            </header>
            {categories.length === 0 ? (
              <p>{ar ? "لا توجد فئات" : "No categories"}</p>
            ) : (
              <ul>
                {categories.map((category) => (
                  <li key={category.id}>
                    <strong>
                      {locale === "ar" ? category.nameAr : category.nameEn}
                    </strong>{" "}
                    <span>{category.status}</span>
                    {canManage ? (
                      <span>
                        <button
                          onClick={() => onUpdateCategory?.(category)}
                          type="button"
                        >
                          {ar ? "تعديل" : "Edit"}
                        </button>
                        <button
                          onClick={() => onMoveCategory?.(category, -1)}
                          type="button"
                        >
                          ↑
                        </button>
                        <button
                          onClick={() => onMoveCategory?.(category, 1)}
                          type="button"
                        >
                          ↓
                        </button>
                        <button
                          onClick={() => onToggleCategory?.(category)}
                          type="button"
                        >
                          {category.status === "ACTIVE"
                            ? ar
                              ? "إلغاء التفعيل"
                              : "Deactivate"
                            : ar
                              ? "تفعيل"
                              : "Activate"}
                        </button>
                      </span>
                    ) : null}
                  </li>
                ))}
              </ul>
            )}
          </section>
          <section aria-labelledby="menu-items-title">
            <header>
              <h2 id="menu-items-title">{ar ? "العناصر" : "Items"}</h2>
              {canManage ? (
                <button onClick={onCreateItem} type="button">
                  {ar ? "إنشاء عنصر" : "Create item"}
                </button>
              ) : null}
            </header>
            {items.length === 0 ? (
              <p>{ar ? "لا توجد عناصر" : "No items"}</p>
            ) : (
              <ul>
                {items.map((item) => (
                  <li key={item.id}>
                    <SpaLink href={`/menu/items/${item.id}/edit`}>
                      {locale === "ar"
                        ? item.displayNameAr
                        : item.displayNameEn}
                    </SpaLink>{" "}
                    <span>{item.status}</span>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </article>
      ) : (
        <p aria-busy={state.kind === "loading"} role="status">
          {detailMessage(state.kind, ar)}
        </p>
      )}
    </section>
  );
}

function detailMessage(
  kind: Exclude<MenuDetailState["kind"], "success">,
  ar: boolean,
) {
  const messages = {
    loading: ["جارٍ تحميل القائمة", "Loading menu"],
    "permission-limited": ["الوصول محدود", "Menu access is limited"],
    "rate-limited": [
      "طلبات كثيرة، حاول لاحقًا",
      "Too many requests; try later",
    ],
    "integration-error": ["تعذر تحميل القائمة", "Menu could not be loaded"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    "not-found": ["القائمة غير موجودة", "Menu not found"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

export default MenuDetailPage;
