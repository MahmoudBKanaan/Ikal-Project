import { useEffect, useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import type { CurrentScope } from "@shared/scope/current-scope";
import {
  categoryMutation,
  createMenuItem,
  loadMenu,
  loadMenuCategories,
  loadMenuCategory,
  loadMenuItems,
  type MenuCategoryViewModel,
  type MenuItemSummaryViewModel,
} from "./api";
import { MenuDetailPage } from "./MenuDetailPage";
import type { MenuDetailState } from "./model";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";

export function MenuDetailRuntimePage(props: {
  readonly menuId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [state, setState] = useState<MenuDetailState>({ kind: "loading" });
  const [categories, setCategories] = useState<
    readonly MenuCategoryViewModel[]
  >([]);
  const [items, setItems] = useState<readonly MenuItemSummaryViewModel[]>([]);
  const [mutationGeneration, setMutationGeneration] = useState(0);
  const refreshGeneration = useBackendRefresh();
  useEffect(() => {
    const controller = new AbortController();
    void Promise.all([
      loadMenu(props.locale, props.menuId, controller.signal),
      loadMenuCategories(props.locale, props.menuId, controller.signal),
    ])
      .then(async ([menu, loadedCategories]) => {
        const loadedItems = await loadMenuItems(
          props.locale,
          menu.brandId,
          props.menuId,
          controller.signal,
        );
        if (!controller.signal.aborted) {
          setCategories(loadedCategories);
          setItems(loadedItems);
          setState({ kind: "success", menu });
        }
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted) setState({ kind: failureKind(error) });
      });
    return () => {
      controller.abort();
    };
  }, [
    props.locale,
    props.menuId,
    props.scope,
    refreshGeneration,
    mutationGeneration,
  ]);
  const refreshAfter = async (action: () => Promise<unknown>) => {
    try {
      await action();
      setMutationGeneration((value) => value + 1);
    } catch (error: unknown) {
      setState({ kind: failureKind(error) });
    }
  };
  const names = (category?: MenuCategoryViewModel) => {
    const nameEn = window.prompt("English name", category?.nameEn ?? "");
    if (!nameEn?.trim()) return null;
    const nameAr = window.prompt("الاسم بالعربية", category?.nameAr ?? "");
    if (!nameAr?.trim()) return null;
    return { nameEn: nameEn.trim(), nameAr: nameAr.trim() };
  };
  return (
    <MenuDetailPage
      {...props}
      state={state}
      categories={categories}
      items={items}
      canManage={
        props.session?.effectivePermissions.includes("menu.manage") ?? false
      }
      onCreateCategory={() => {
        const value = names();
        if (value)
          void refreshAfter(() =>
            categoryMutation(props.locale, "create", {
              body: {
                menuId: props.menuId,
                parentCategoryId: null,
                ...value,
                sortOrder: categories.length,
              },
            }),
          );
      }}
      onUpdateCategory={(category) => {
        void loadMenuCategory(props.locale, category.id)
          .then((latest) => {
            const value = names(latest);
            if (value)
              void refreshAfter(() =>
                categoryMutation(props.locale, "update", {
                  categoryId: latest.id,
                  body: {
                    parentCategoryId: latest.parentCategoryId,
                    ...value,
                    sortOrder: latest.sortOrder,
                    version: latest.version,
                  },
                }),
              );
          })
          .catch((error: unknown) => {
            setState({ kind: failureKind(error) });
          });
      }}
      onToggleCategory={(category) => {
        const active = category.status !== "ACTIVE";
        const reason = active
          ? undefined
          : window.prompt("Deactivation reason");
        if (!active && !reason?.trim()) return;
        void refreshAfter(() =>
          categoryMutation(props.locale, active ? "activate" : "deactivate", {
            categoryId: category.id,
            body: active ? {} : { reason: reason?.trim() },
          }),
        );
      }}
      onMoveCategory={(category, direction) => {
        const ordered = [...categories].sort(
          (a, b) => a.sortOrder - b.sortOrder,
        );
        const index = ordered.findIndex((entry) => entry.id === category.id);
        const target = index + direction;
        if (index < 0 || target < 0 || target >= ordered.length) return;
        const currentEntry = ordered[index];
        const targetEntry = ordered[target];
        if (currentEntry === undefined || targetEntry === undefined) return;
        ordered[index] = targetEntry;
        ordered[target] = currentEntry;
        void refreshAfter(() =>
          categoryMutation(props.locale, "reorder", {
            menuId: props.menuId,
            body: {
              categories: ordered.map((entry, sortOrder) => ({
                categoryId: entry.id,
                parentCategoryId: entry.parentCategoryId,
                sortOrder,
                version: entry.version,
              })),
            },
          }),
        );
      }}
      onCreateItem={() => {
        const category = categories.find((entry) => entry.status === "ACTIVE");
        if (!category || state.kind !== "success") return;
        const displayNameEn = window.prompt("English item name");
        if (!displayNameEn?.trim()) return;
        const displayNameAr = window.prompt("اسم العنصر بالعربية");
        if (!displayNameAr?.trim()) return;
        void refreshAfter(() =>
          createMenuItem(props.locale, {
            brandId: state.menu.brandId,
            menuId: props.menuId,
            menuCategoryId: category.id,
            productId: null,
            displayNameEn: displayNameEn.trim(),
            displayNameAr: displayNameAr.trim(),
            descriptionEn: displayNameEn.trim(),
            descriptionAr: displayNameAr.trim(),
            imageFileId: null,
            estimatedPrepMinutes: 0,
            preparationStation: null,
          }),
        );
      }}
    />
  );
}

function failureKind(
  error: unknown,
): Exclude<MenuDetailState["kind"], "success"> {
  const kind = runtimeFailureKind(error);
  return kind === "validation" || kind === "conflict"
    ? "integration-error"
    : kind;
}

export default MenuDetailRuntimePage;
