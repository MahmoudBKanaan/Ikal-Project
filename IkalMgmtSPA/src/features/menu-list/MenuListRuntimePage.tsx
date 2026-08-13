import { useEffect, useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import { MenuListPage } from "./MenuListPage";
import { changeMenuStatus, createMenu, loadMenus, updateMenu } from "./api";
import type { MenuListState } from "./model";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";

export function MenuListRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [state, setState] = useState<MenuListState>(
    props.scope.brand === null ? { kind: "validation" } : { kind: "loading" },
  );
  const refreshGeneration = useBackendRefresh();
  const [mutationGeneration, setMutationGeneration] = useState(0);
  useEffect(() => {
    const brandId = props.scope.brand?.id;
    if (brandId === undefined) return;
    const controller = new AbortController();
    void loadMenus(props.locale, brandId, controller.signal)
      .then((menus) => {
        if (controller.signal.aborted) return;
        setState(
          menus.length === 0
            ? { kind: "empty" }
            : {
                kind: "success",
                menus,
                canManage:
                  props.session?.effectivePermissions.includes("menu.manage") ??
                  false,
              },
        );
      })
      .catch((error: unknown) => {
        if (controller.signal.aborted) return;
        const kind = runtimeFailureKind(error);
        setState({
          kind: kind === "not-found" ? "integration-error" : kind,
        });
      });
    return () => {
      controller.abort();
    };
  }, [
    props.locale,
    props.scope.brand?.id,
    props.session,
    refreshGeneration,
    mutationGeneration,
  ]);
  const mutate = async (action: () => Promise<unknown>) => {
    setState({ kind: "submitting" });
    try {
      await action();
      setMutationGeneration((value) => value + 1);
    } catch (error: unknown) {
      setState({ kind: mutationFailure(error) });
    }
  };
  const promptNames = (menuId?: string) => {
    const current =
      state.kind === "success"
        ? state.menus.find((menu) => menu.id === menuId)
        : undefined;
    const nameEn = window.prompt("English name", current?.name.en ?? "");
    if (nameEn === null || nameEn.trim() === "") return null;
    const nameAr = window.prompt("الاسم بالعربية", current?.name.ar ?? "");
    if (nameAr === null || nameAr.trim() === "") return null;
    return { nameEn: nameEn.trim(), nameAr: nameAr.trim() };
  };
  return (
    <MenuListPage
      locale={props.locale}
      scope={props.scope}
      state={state}
      onCreate={() => {
        const names = promptNames();
        const brandId = props.scope.brand?.id;
        if (names && brandId)
          void mutate(() => createMenu(props.locale, { brandId, ...names }));
      }}
      onUpdate={(menuId) => {
        const names = promptNames(menuId);
        if (names) void mutate(() => updateMenu(props.locale, menuId, names));
      }}
      onActivate={(menuId) =>
        void mutate(() => changeMenuStatus(props.locale, menuId, true))
      }
      onDeactivate={(menuId) => {
        const reason = window.prompt("Deactivation reason");
        if (reason?.trim())
          void mutate(() =>
            changeMenuStatus(props.locale, menuId, false, reason.trim()),
          );
      }}
    />
  );
}

function mutationFailure(
  error: unknown,
): Exclude<MenuListState["kind"], "success"> {
  const kind = runtimeFailureKind(error);
  return kind === "not-found" ? "integration-error" : kind;
}

export default MenuListRuntimePage;
