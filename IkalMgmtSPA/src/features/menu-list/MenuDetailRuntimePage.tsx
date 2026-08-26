import { requestTextInput } from "@shared/ui/confirmation-flow";
import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import type { CurrentScope } from "@shared/scope/current-scope";
import {
  categoryMutation,
  deactivateMenuItem,
  loadMenu,
  loadMenuCategories,
  loadMenuCategory,
  loadMenuItems,
  moveMenuItemToCategory,
  uploadCategoryIcon,
  type MenuCategoryViewModel,
  type MenuItemSummaryViewModel,
} from "./api";
import { describeCategoryIconUploadFailure } from "./category-icon-upload";
import { MenuDetailPage } from "./MenuDetailPage";
import type { MenuDetailState } from "./model";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";

export function MenuDetailRuntimePage(props: {
  readonly menuId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const navigate = useNavigate();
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
  return (
    <MenuDetailPage
      {...props}
      state={state}
      categories={categories}
      items={items}
      canManage={sessionHasPermission(props.session, Permission.MenuManage)}
      onUploadCategoryIcon={async (file, onProgress) => {
        try {
          return await uploadCategoryIcon(props.locale, file, onProgress);
        } catch (error: unknown) {
          throw new Error(
            describeCategoryIconUploadFailure(error, props.locale),
            { cause: error },
          );
        }
      }}
      onCreateCategory={async (draft) => {
        await refreshAfter(() =>
          categoryMutation(props.locale, "create", {
            menuId: props.menuId,
            body: {
              menuId: props.menuId,
              parentCategoryId: draft.parentCategoryId,
              nameEn: draft.nameEn,
              nameAr: draft.nameAr,
              iconFileId: draft.iconFileId,
              sortOrder: categories.filter(
                (category) =>
                  category.parentCategoryId === draft.parentCategoryId,
              ).length,
            },
          }),
        );
      }}
      onUpdateCategory={async (draft) => {
        try {
          const latest = await loadMenuCategory(
            props.locale,
            props.menuId,
            draft.category.id,
          );
          await categoryMutation(props.locale, "update", {
            menuId: props.menuId,
            categoryId: latest.id,
            body: {
              parentCategoryId: latest.parentCategoryId,
              nameEn: draft.nameEn,
              nameAr: draft.nameAr,
              iconFileId: draft.iconFileId,
              sortOrder: latest.sortOrder,
              version: latest.version,
            },
          });
          await Promise.all([
            ...draft.addItemIds.map((itemId) =>
              moveMenuItemToCategory(props.locale, itemId, latest.id),
            ),
            ...draft.removeItemIds.map((itemId) =>
              deactivateMenuItem(
                props.locale,
                itemId,
                `Removed from category ${latest.id}`,
              ),
            ),
          ]);
          setMutationGeneration((value) => value + 1);
        } catch (error: unknown) {
          setState({ kind: failureKind(error) });
          throw error;
        }
      }}
      onToggleCategory={(category) => {
        void (async () => {
          const active = category.status !== "ACTIVE";
          const reason = active
            ? undefined
            : await requestTextInput("Deactivation reason");
          if (!active && !reason?.trim()) return;
          await refreshAfter(() =>
            categoryMutation(props.locale, active ? "activate" : "deactivate", {
              menuId: props.menuId,
              categoryId: category.id,
              body: active
                ? { version: category.version }
                : { reason: reason?.trim(), version: category.version },
            }),
          );
        })();
      }}
      onMoveCategory={(category, direction) => {
        const ordered = categories
          .filter(
            (entry) => entry.parentCategoryId === category.parentCategoryId,
          )
          .sort((a, b) => a.sortOrder - b.sortOrder);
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
      onCreateItem={(categoryId) => {
        const query = new URLSearchParams({ menuId: props.menuId });
        if (categoryId !== undefined) query.set("categoryId", categoryId);
        void navigate(`/menu/items/new?${query.toString()}`);
      }}
    />
  );
}

function failureKind(
  error: unknown,
): Exclude<MenuDetailState["kind"], "success"> {
  const kind = runtimeFailureKind(error);
  return kind === "validation" ? "integration-error" : kind;
}

export default MenuDetailRuntimePage;
