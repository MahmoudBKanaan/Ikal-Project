import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import {
  activateItem,
  deactivateItem,
  loadItemEditor,
  setItemAvailability,
  updateItem,
} from "./api";
import { useState } from "react";
import { environment } from "@shared/config/environment";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import { ItemEditorPage } from "./ItemEditorPage";
import type { ItemEditorState } from "./model";

export function ItemEditorRuntimePage(props: {
  readonly itemId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const selectedOutlet = props.scope.outlet;
  const [mutationGeneration, setMutationGeneration] = useState(0);
  const [mutationState, setMutationState] = useState<ItemEditorState | null>(
    null,
  );
  const result = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      props.itemId,
      mutationGeneration,
    ]),
    (signal) => loadItemEditor(props.locale, props.itemId, signal),
  );
  const loadedState: ItemEditorState =
    result.kind === "success"
      ? {
          kind: "success",
          item: result.value,
          canSave:
            props.session?.effectivePermissions.includes("menu.manage") ??
            false,
          canManageFiles:
            (environment.appEnvironment === "staging" ||
              environment.appEnvironment === "production") &&
            (props.session?.effectivePermissions.includes("file.manage") ??
              false),
        }
      : {
          kind: result.kind === "not-found" ? "integration-error" : result.kind,
        };
  const state = mutationState ?? loadedState;
  const mutate = async (action: () => Promise<unknown>) => {
    if (mutationState?.kind === "submitting") return;
    setMutationState({ kind: "submitting" });
    try {
      await action();
      setMutationState(null);
      setMutationGeneration((value) => value + 1);
    } catch (error: unknown) {
      const kind = runtimeFailureKind(error);
      setMutationState({
        kind: kind === "not-found" ? "integration-error" : kind,
      });
    }
  };
  return (
    <ItemEditorPage
      {...props}
      state={state}
      onSave={(values) => {
        if (loadedState.kind !== "success") return;
        void mutate(() =>
          updateItem(props.locale, props.itemId, {
            menuCategoryId: loadedState.item.menuCategoryId,
            productId: loadedState.item.productId,
            clearProduct: loadedState.item.productId === null,
            displayNameEn: values["displayNameEn"],
            displayNameAr: values["displayNameAr"],
            descriptionEn: values["descriptionEn"],
            descriptionAr: values["descriptionAr"],
            imageFileId: loadedState.item.imageFileId,
            estimatedPrepMinutes: Number(values["estimatedPrepMinutes"]),
            preparationStation:
              values["preparationStation"] === undefined ||
              values["preparationStation"] === ""
                ? null
                : values["preparationStation"],
          }),
        );
      }}
      onActivate={() =>
        void mutate(() => activateItem(props.locale, props.itemId))
      }
      onDeactivate={() => {
        const reason = window.prompt("Deactivation reason");
        if (reason?.trim())
          void mutate(() =>
            deactivateItem(props.locale, props.itemId, reason.trim()),
          );
      }}
      {...(selectedOutlet
        ? {
            onSetAvailability: () => {
              const available = window.confirm(
                "Make this item available at the selected outlet?",
              );
              void mutate(() =>
                setItemAvailability(props.locale, props.itemId, {
                  outletId: selectedOutlet.id,
                  available,
                  unavailableReasonEn: available
                    ? null
                    : "Unavailable by management",
                  unavailableReasonAr: available
                    ? null
                    : "غير متاح بواسطة الإدارة",
                }),
              );
            },
          }
        : {})}
    />
  );
}

export default ItemEditorRuntimePage;
