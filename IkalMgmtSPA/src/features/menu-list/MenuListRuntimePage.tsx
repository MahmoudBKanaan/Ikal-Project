import { requestTextInput } from "@shared/ui/confirmation-flow";
import { useEffect, useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import { MenuListPage } from "./MenuListPage";
import { changeMenuStatus, createMenu, loadMenus, updateMenu } from "./api";
import type { MenuListState } from "./model";
import { useBackendRefresh } from "@shared/api/use-backend-refresh";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";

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
                canManage: sessionHasPermission(
                  props.session,
                  Permission.MenuManage,
                ),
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
  const promptNames = async (menuId?: string) => {
    const current =
      state.kind === "success"
        ? state.menus.find((menu) => menu.id === menuId)
        : undefined;
    const nameEn = await requestTextInput(
      "English name",
      current?.name.en ?? "",
    );
    if (nameEn === null || nameEn.trim() === "") return null;
    const nameAr = await requestTextInput(
      "الاسم بالعربية",
      current?.name.ar ?? "",
    );
    if (nameAr === null || nameAr.trim() === "") return null;
    return { nameEn: nameEn.trim(), nameAr: nameAr.trim() };
  };
  return (
    <MenuListPage
      locale={props.locale}
      scope={props.scope}
      state={state}
      onCreate={() => {
        void (async () => {
          const names = await promptNames();
          const brandId = props.scope.brand?.id;
          if (names && brandId)
            await mutate(() => createMenu(props.locale, { brandId, ...names }));
        })();
      }}
      onUpdate={(menuId) => {
        void (async () => {
          const names = await promptNames(menuId);
          const menu =
            state.kind === "success"
              ? state.menus.find((candidate) => candidate.id === menuId)
              : undefined;
          if (names && menu !== undefined)
            await mutate(() =>
              updateMenu(props.locale, menuId, {
                ...names,
                version: menu.version,
              }),
            );
        })();
      }}
      onActivate={(menuId) => {
        const menu =
          state.kind === "success"
            ? state.menus.find((candidate) => candidate.id === menuId)
            : undefined;
        if (menu !== undefined)
          void mutate(() =>
            changeMenuStatus(props.locale, menuId, true, menu.version),
          );
      }}
      onDeactivate={(menuId) => {
        void (async () => {
          const reason = await requestTextInput("Deactivation reason");
          const menu =
            state.kind === "success"
              ? state.menus.find((candidate) => candidate.id === menuId)
              : undefined;
          if (reason?.trim() && menu !== undefined)
            await mutate(() =>
              changeMenuStatus(
                props.locale,
                menuId,
                false,
                menu.version,
                reason.trim(),
              ),
            );
        })();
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
