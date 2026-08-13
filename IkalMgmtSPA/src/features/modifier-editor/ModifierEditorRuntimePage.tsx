import { useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import {
  loadModifierGroups,
  loadModifierOptions,
  modifierMutations,
} from "./api";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import { ModifierEditorPage } from "./ModifierEditorPage";
import type {
  ModifierEditorState,
  ModifierGroupViewModel,
  ModifierViewModel,
} from "./model";

export function ModifierEditorRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [mutationState, setMutationState] =
    useState<ModifierEditorState | null>(null);
  const brandId = props.scope.brand?.id ?? "";
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, generation]),
    async (signal) => {
      if (!brandId) return { groups: [], modifiers: [] };
      const groups = await loadModifierGroups(props.locale, brandId, signal);
      const nested = await Promise.all(
        groups.map((group) =>
          loadModifierOptions(props.locale, group.id, signal),
        ),
      );
      return { groups, modifiers: nested.flat() };
    },
  );
  const loadedState: ModifierEditorState =
    result.kind === "success"
      ? {
          kind: "success",
          groups: result.value.groups,
          modifiers: result.value.modifiers,
          specifications: [],
          specificationOptions: [],
          assignments: [],
          canManage:
            props.session?.effectivePermissions.includes("menu.manage") ??
            false,
        }
      : {
          kind: result.kind === "not-found" ? "integration-error" : result.kind,
        };
  const state = mutationState ?? loadedState;
  const refresh = async (action: () => Promise<unknown>) => {
    if (mutationState?.kind === "submitting") return;
    setMutationState({ kind: "submitting" });
    try {
      await action();
      setMutationState(null);
      setGeneration((value) => value + 1);
    } catch (error: unknown) {
      const kind = runtimeFailureKind(error);
      setMutationState({
        kind: kind === "not-found" ? "integration-error" : kind,
      });
    }
  };
  return (
    <ModifierEditorPage
      {...props}
      state={state}
      onCreateGroup={() => {
        const nameEn = window.prompt("English group name");
        const nameAr = window.prompt("اسم المجموعة بالعربية");
        if (nameEn?.trim() && nameAr?.trim() && brandId)
          void refresh(() =>
            modifierMutations.createGroup(props.locale, {
              brandId,
              nameEn: nameEn.trim(),
              nameAr: nameAr.trim(),
              required: false,
              minSelections: 0,
              maxSelections: 1,
            }),
          );
      }}
      onEditGroup={(group: ModifierGroupViewModel) => {
        const nameEn = window.prompt("English group name", group.name.en);
        const nameAr = window.prompt("اسم المجموعة بالعربية", group.name.ar);
        if (nameEn?.trim() && nameAr?.trim())
          void refresh(() =>
            modifierMutations.updateGroup(props.locale, group.id, {
              nameEn: nameEn.trim(),
              nameAr: nameAr.trim(),
              required: group.required,
              minSelections: group.minimumSelections ?? 0,
              maxSelections: group.maximumSelections ?? 1,
              version: group.version,
            }),
          );
      }}
      onToggleGroup={(group: ModifierGroupViewModel) => {
        const active = group.status !== "ACTIVE";
        const reason = active
          ? undefined
          : window.prompt("Deactivation reason");
        if (active || reason?.trim())
          void refresh(() =>
            modifierMutations.groupStatus(
              props.locale,
              group.id,
              active,
              reason?.trim(),
            ),
          );
      }}
      onCreateOption={(group: ModifierGroupViewModel) => {
        const nameEn = window.prompt("English option name");
        const nameAr = window.prompt("اسم الخيار بالعربية");
        const priceDelta = window.prompt("Exact price delta", "0.0000");
        if (nameEn?.trim() && nameAr?.trim() && priceDelta?.trim())
          void refresh(() =>
            modifierMutations.createOption(props.locale, group.id, {
              nameEn: nameEn.trim(),
              nameAr: nameAr.trim(),
              priceDelta: priceDelta.trim(),
            }),
          );
      }}
      onEditOption={(option: ModifierViewModel) => {
        const nameEn = window.prompt("English option name", option.name.en);
        const nameAr = window.prompt("اسم الخيار بالعربية", option.name.ar);
        const priceDelta = window.prompt(
          "Exact price delta",
          option.priceDelta,
        );
        if (nameEn?.trim() && nameAr?.trim() && priceDelta?.trim())
          void refresh(() =>
            modifierMutations.updateOption(props.locale, option.id, {
              nameEn: nameEn.trim(),
              nameAr: nameAr.trim(),
              priceDelta: priceDelta.trim(),
              version: option.version,
            }),
          );
      }}
      onToggleOption={(option: ModifierViewModel) => {
        const active = option.status !== "ACTIVE";
        const reason = active
          ? undefined
          : window.prompt("Deactivation reason");
        if (active || reason?.trim())
          void refresh(() =>
            modifierMutations.optionStatus(
              props.locale,
              option.id,
              active,
              reason?.trim(),
            ),
          );
      }}
    />
  );
}

export default ModifierEditorRuntimePage;
