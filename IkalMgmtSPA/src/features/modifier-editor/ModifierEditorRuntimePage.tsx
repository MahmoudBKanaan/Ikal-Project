import { useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import { requestTextInput } from "@shared/ui/confirmation-flow";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import {
  loadModifierGroups,
  loadModifierEditorItemChoices,
  loadItemModifierAssignments,
  loadItemSpecificationAssignments,
  loadModifierOptions,
  loadSpecificationGroupOptions,
  loadSpecificationGroups,
  modifierMutations,
  specificationMutations,
} from "./api";
import { ModifierEditorPage } from "./ModifierEditorPage";
import type { ModifierOptionDraft } from "./ModifierEditorForm";
import type { ModifierEditorState } from "./model";

export function ModifierEditorRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly itemId?: string | null;
  readonly embedded?: boolean;
}) {
  const [generation, setGeneration] = useState(0);
  const [operationState, setOperationState] =
    useState<ModifierEditorState | null>(null);
  const brandId = props.scope.brand?.id ?? "";
  const result = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      props.itemId,
      props.embedded,
      generation,
    ]),
    async (signal) => {
      if (!brandId)
        return {
          groups: [],
          modifiers: [],
          specificationGroups: [],
          specificationGroupOptions: [],
          itemChoices: [],
          assignments: [],
          specificationAssignments: [],
        };
      const [
        groups,
        specificationGroups,
        itemChoices,
        assignments,
        specificationAssignments,
      ] = await Promise.all([
        loadModifierGroups(props.locale, brandId, signal),
        loadSpecificationGroups(props.locale, brandId, signal),
        props.embedded
          ? Promise.resolve([])
          : loadModifierEditorItemChoices(props.locale, brandId, signal),
        props.itemId
          ? loadItemModifierAssignments(props.locale, props.itemId, signal)
          : Promise.resolve([]),
        props.itemId
          ? loadItemSpecificationAssignments(props.locale, props.itemId, signal)
          : Promise.resolve([]),
      ]);
      const [modifierOptions, specificationOptions] = await Promise.all([
        Promise.all(
          groups.map((group) =>
            loadModifierOptions(props.locale, group.id, signal),
          ),
        ),
        Promise.all(
          specificationGroups.map((group) =>
            loadSpecificationGroupOptions(props.locale, group.id, signal),
          ),
        ),
      ]);
      return {
        groups,
        modifiers: modifierOptions.flat(),
        specificationGroups,
        specificationGroupOptions: specificationOptions.flat(),
        itemChoices,
        assignments,
        specificationAssignments,
      };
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
          assignments: result.value.assignments,
          specificationAssignments: result.value.specificationAssignments,
          specificationGroups: result.value.specificationGroups,
          specificationGroupOptions: result.value.specificationGroupOptions,
          itemChoices: result.value.itemChoices,
          canManage: sessionHasPermission(
            props.session,
            Permission.MenuModifierManage,
          ),
        }
      : {
          kind: result.kind === "not-found" ? "integration-error" : result.kind,
        };

  const refresh = async (action: () => Promise<unknown>): Promise<boolean> => {
    if (operationState?.kind === "submitting") return false;
    setOperationState({ kind: "submitting" });
    try {
      await action();
      setOperationState(null);
      setGeneration((value) => value + 1);
      return true;
    } catch (error: unknown) {
      const kind = runtimeFailureKind(error);
      setOperationState({
        kind: kind === "not-found" ? "integration-error" : kind,
      });
      return false;
    }
  };
  const deactivationReason = async () => {
    const value = await requestTextInput(
      props.locale === "ar" ? "سبب إلغاء التفعيل" : "Deactivation reason",
    );
    const trimmed = value?.trim();
    return trimmed && trimmed.length > 0 ? trimmed : null;
  };

  return (
    <ModifierEditorPage
      key={props.itemId ?? "new"}
      {...props}
      fixedItemId={props.itemId ?? ""}
      state={loadedState}
      operationState={operationState}
      onCreateGroup={(draft) =>
        brandId
          ? refresh(() =>
              modifierMutations.createGroup(props.locale, {
                brandId,
                nameEn: draft.nameEn,
                nameAr: draft.nameAr,
                required: draft.required,
                minSelections: draft.minSelections,
                maxSelections: draft.maxSelections,
                options: (draft.options ?? []).map(optionBody),
              }),
            )
          : Promise.resolve(false)
      }
      onEditGroup={(group, draft) =>
        refresh(() =>
          modifierMutations.updateGroup(props.locale, group.id, {
            ...draft,
            version: group.version,
          }),
        )
      }
      onToggleGroup={async (group) => {
        const active = group.status !== "ACTIVE";
        const reason = active ? undefined : await deactivationReason();
        if (!active && !reason) return;
        await refresh(() =>
          modifierMutations.groupStatus(
            props.locale,
            group.id,
            active,
            reason ?? undefined,
          ),
        );
      }}
      onCreateOption={(group, draft) =>
        refresh(() =>
          modifierMutations.createOption(
            props.locale,
            group.id,
            optionBody(draft),
          ),
        )
      }
      onEditOption={(option, draft) =>
        refresh(() =>
          modifierMutations.updateOption(props.locale, option.id, {
            ...optionBody(draft),
            version: option.version,
          }),
        )
      }
      onToggleOption={async (option) => {
        const active = option.status !== "ACTIVE";
        const reason = active ? undefined : await deactivationReason();
        if (!active && !reason) return;
        await refresh(() =>
          modifierMutations.optionStatus(
            props.locale,
            option.id,
            active,
            reason ?? undefined,
          ),
        );
      }}
      onAssignModifierGroup={(itemId, groupId, sortOrder) =>
        refresh(() =>
          modifierMutations.assignToItem(
            props.locale,
            itemId,
            groupId,
            sortOrder,
          ),
        )
      }
      onUnassignModifierGroup={(itemId, groupId) =>
        refresh(() =>
          modifierMutations.unassignFromItem(props.locale, itemId, groupId),
        )
      }
      onCreateSpecificationGroup={(draft) =>
        brandId
          ? refresh(() =>
              specificationMutations.createGroup(props.locale, {
                brandId,
                ...draft,
              }),
            )
          : Promise.resolve(false)
      }
      onEditSpecificationGroup={(group, draft) =>
        refresh(() =>
          specificationMutations.updateGroup(props.locale, group.id, {
            ...draft,
            version: group.version,
          }),
        )
      }
      onToggleSpecificationGroup={async (group) => {
        const active = group.status !== "ACTIVE";
        const reason = active ? undefined : await deactivationReason();
        if (!active && !reason) return;
        await refresh(() =>
          specificationMutations.groupStatus(
            props.locale,
            group.id,
            active,
            reason ?? undefined,
          ),
        );
      }}
      onCreateSpecificationOption={(group, draft) =>
        refresh(() =>
          specificationMutations.createOption(
            props.locale,
            group.id,
            specificationOptionBody(draft),
          ),
        )
      }
      onEditSpecificationOption={(option, draft) =>
        refresh(() =>
          specificationMutations.updateOption(props.locale, option.id, {
            ...specificationOptionBody(draft),
            version: option.version,
          }),
        )
      }
      onToggleSpecificationOption={async (option) => {
        const active = option.status !== "ACTIVE";
        const reason = active ? undefined : await deactivationReason();
        if (!active && !reason) return;
        await refresh(() =>
          specificationMutations.optionStatus(
            props.locale,
            option.id,
            active,
            reason ?? undefined,
          ),
        );
      }}
      onAssignSpecificationGroup={(itemId, groupId, sortOrder) =>
        refresh(() =>
          specificationMutations.assignToItem(
            props.locale,
            itemId,
            groupId,
            sortOrder,
          ),
        )
      }
      onUnassignSpecificationGroup={(itemId, groupId) =>
        refresh(() =>
          specificationMutations.unassignFromItem(
            props.locale,
            itemId,
            groupId,
          ),
        )
      }
    />
  );
}

function optionBody(draft: ModifierOptionDraft) {
  return {
    nameEn: draft.nameEn,
    nameAr: draft.nameAr,
    priceDelta: draft.priceDelta,
  };
}
function specificationOptionBody(draft: ModifierOptionDraft) {
  return {
    ...optionBody(draft),
    sortOrder: draft.sortOrder ?? 0,
    defaultOption: draft.defaultOption ?? false,
  };
}

export default ModifierEditorRuntimePage;
