import { useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import {
  loadItemModifierAssignments,
  loadItemSpecificationAssignments,
  loadModifierGroups,
  loadSpecificationGroups,
  modifierMutations,
  specificationMutations,
} from "../modifier-editor/api";
import type {
  ModifierGroupViewModel,
  SpecificationGroupViewModel,
} from "../modifier-editor/model";

type AssignmentGroup = ModifierGroupViewModel | SpecificationGroupViewModel;

export function ItemGroupAssignmentLists({
  locale,
  modifierGroups,
  specificationGroups,
  assignedModifierGroupIds,
  assignedSpecificationGroupIds,
  canManage,
  pendingKey = null,
  errorMessage = null,
  onToggleModifierGroup,
  onToggleSpecificationGroup,
}: {
  readonly locale: "ar" | "en";
  readonly modifierGroups: readonly ModifierGroupViewModel[];
  readonly specificationGroups: readonly SpecificationGroupViewModel[];
  readonly assignedModifierGroupIds: ReadonlySet<string>;
  readonly assignedSpecificationGroupIds: ReadonlySet<string>;
  readonly canManage: boolean;
  readonly pendingKey?: string | null;
  readonly errorMessage?: string | null;
  readonly onToggleModifierGroup: (groupId: string, assigned: boolean) => void;
  readonly onToggleSpecificationGroup: (
    groupId: string,
    assigned: boolean,
  ) => void;
}) {
  const ar = locale === "ar";
  return (
    <section
      aria-labelledby="item-group-assignments-title"
      className="item-group-assignments"
    >
      <header>
        <h2 id="item-group-assignments-title">
          {ar ? "إسناد المجموعات" : "Group assignments"}
        </h2>
        <p>
          {ar
            ? "اختر مجموعات الإضافات والمواصفات التي تنطبق على هذا العنصر. تتم إدارة محتوى المجموعات في صفحة الإضافات."
            : "Choose the modifier and specification groups that apply to this item. Group content is managed on the Modifiers page."}
        </p>
      </header>
      {errorMessage ? <p role="alert">{errorMessage}</p> : null}
      <div className="item-group-assignment-columns">
        <AssignmentList
          assignedIds={assignedModifierGroupIds}
          canManage={canManage}
          groups={modifierGroups}
          kind="modifier"
          locale={locale}
          onToggle={onToggleModifierGroup}
          pendingKey={pendingKey}
          title={ar ? "مجموعات الإضافات" : "Modifier groups"}
        />
        <AssignmentList
          assignedIds={assignedSpecificationGroupIds}
          canManage={canManage}
          groups={specificationGroups}
          kind="specification"
          locale={locale}
          onToggle={onToggleSpecificationGroup}
          pendingKey={pendingKey}
          title={ar ? "مجموعات المواصفات" : "Specification groups"}
        />
      </div>
    </section>
  );
}

function AssignmentList({
  assignedIds,
  canManage,
  groups,
  kind,
  locale,
  onToggle,
  pendingKey,
  title,
}: {
  readonly assignedIds: ReadonlySet<string>;
  readonly canManage: boolean;
  readonly groups: readonly AssignmentGroup[];
  readonly kind: "modifier" | "specification";
  readonly locale: "ar" | "en";
  readonly onToggle: (groupId: string, assigned: boolean) => void;
  readonly pendingKey: string | null;
  readonly title: string;
}) {
  const ar = locale === "ar";
  return (
    <fieldset>
      <legend>{title}</legend>
      {groups.length === 0 ? (
        <p role="status">
          {ar ? "لا توجد مجموعات متاحة." : "No groups are available."}
        </p>
      ) : (
        <ul>
          {groups.map((group) => {
            const key = `${kind}:${group.id}`;
            const assigned = assignedIds.has(group.id);
            const pending = pendingKey === key;
            return (
              <li key={group.id}>
                <label>
                  <input
                    className="item-assignment-checkbox-input"
                    checked={assigned}
                    disabled={
                      !canManage ||
                      pendingKey !== null ||
                      (group.status !== "ACTIVE" && !assigned)
                    }
                    onChange={() => {
                      onToggle(group.id, assigned);
                    }}
                    type="checkbox"
                  />
                  <span
                    aria-hidden="true"
                    className="item-assignment-checkbox-indicator"
                  />
                  <span>{group.name[locale]}</span>
                  {group.status !== "ACTIVE" ? (
                    <small>{ar ? "غير نشطة" : "Inactive"}</small>
                  ) : null}
                  {pending ? (
                    <small role="status">
                      {ar ? "جارٍ الحفظ…" : "Saving…"}
                    </small>
                  ) : null}
                </label>
              </li>
            );
          })}
        </ul>
      )}
    </fieldset>
  );
}

export function ItemGroupAssignmentListsRuntime(props: {
  readonly itemId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [pendingKey, setPendingKey] = useState<string | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const brandId = props.scope.brand?.id ?? "";
  const result = useBackendResource(
    JSON.stringify([
      "item-group-assignments",
      props.locale,
      props.itemId,
      brandId,
      generation,
    ]),
    async (signal) => {
      if (!brandId) throw new Error("A brand scope is required");
      const [
        modifierGroups,
        specificationGroups,
        modifierAssignments,
        specificationAssignments,
      ] = await Promise.all([
        loadModifierGroups(props.locale, brandId, signal),
        loadSpecificationGroups(props.locale, brandId, signal),
        loadItemModifierAssignments(props.locale, props.itemId, signal),
        loadItemSpecificationAssignments(props.locale, props.itemId, signal),
      ]);
      return {
        modifierGroups,
        specificationGroups,
        modifierAssignments,
        specificationAssignments,
      };
    },
  );
  const ar = props.locale === "ar";
  if (result.kind !== "success") {
    return (
      <section aria-busy={result.kind === "loading"} role="status">
        {result.kind === "loading"
          ? ar
            ? "جارٍ تحميل إسنادات المجموعات…"
            : "Loading group assignments…"
          : ar
            ? "تعذر تحميل إسنادات المجموعات."
            : "Group assignments could not be loaded."}
      </section>
    );
  }
  const assignedModifierGroupIds = new Set(
    result.value.modifierAssignments.map((assignment) => assignment.groupId),
  );
  const assignedSpecificationGroupIds = new Set(
    result.value.specificationAssignments.map(
      (assignment) => assignment.groupId,
    ),
  );
  const canManage = sessionHasPermission(
    props.session,
    Permission.MenuModifierManage,
  );
  const mutate = (key: string, action: () => Promise<unknown>) => {
    if (pendingKey !== null) return;
    setPendingKey(key);
    setErrorMessage(null);
    void action()
      .then(() => {
        setGeneration((value) => value + 1);
      })
      .catch((error: unknown) => {
        const kind = runtimeFailureKind(error);
        setErrorMessage(
          kind === "permission-limited"
            ? ar
              ? "ليست لديك صلاحية لتغيير إسنادات المجموعات."
              : "You do not have permission to change group assignments."
            : ar
              ? "تعذر حفظ إسناد المجموعة. حاول مرة أخرى."
              : "The group assignment could not be saved. Try again.",
        );
      })
      .finally(() => {
        setPendingKey(null);
      });
  };
  return (
    <ItemGroupAssignmentLists
      assignedModifierGroupIds={assignedModifierGroupIds}
      assignedSpecificationGroupIds={assignedSpecificationGroupIds}
      canManage={canManage}
      errorMessage={errorMessage}
      locale={props.locale}
      modifierGroups={result.value.modifierGroups}
      onToggleModifierGroup={(groupId, assigned) => {
        const index = result.value.modifierGroups.findIndex(
          (group) => group.id === groupId,
        );
        mutate(
          `modifier:${groupId}`,
          assigned
            ? () =>
                modifierMutations.unassignFromItem(
                  props.locale,
                  props.itemId,
                  groupId,
                )
            : () =>
                modifierMutations.assignToItem(
                  props.locale,
                  props.itemId,
                  groupId,
                  Math.max(0, index),
                ),
        );
      }}
      onToggleSpecificationGroup={(groupId, assigned) => {
        const index = result.value.specificationGroups.findIndex(
          (group) => group.id === groupId,
        );
        mutate(
          `specification:${groupId}`,
          assigned
            ? () =>
                specificationMutations.unassignFromItem(
                  props.locale,
                  props.itemId,
                  groupId,
                )
            : () =>
                specificationMutations.assignToItem(
                  props.locale,
                  props.itemId,
                  groupId,
                  Math.max(0, index),
                ),
        );
      }}
      pendingKey={pendingKey}
      specificationGroups={result.value.specificationGroups}
    />
  );
}
