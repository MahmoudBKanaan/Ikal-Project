import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import { useState } from "react";
import {
  ModifierGroupForm,
  ModifierOptionForm,
  type ModifierGroupDraft,
  type ModifierOptionDraft,
} from "./ModifierEditorForm";
import {
  modifierEditorQueryKey,
  type ModifierDraftPreview,
  type ModifierEditorState,
  type ModifierGroupViewModel,
  type ModifierViewModel,
  type SpecificationGroupOptionViewModel,
  type SpecificationGroupViewModel,
} from "./model";

export function ModifierEditorPage({
  locale,
  scope,
  state = { kind: "disabled" },
  operationState,
  draftPreview,
  onCreateGroup,
  onEditGroup,
  onToggleGroup,
  onCreateOption,
  onEditOption,
  onToggleOption,
  onCreateSpecificationGroup,
  onEditSpecificationGroup,
  onToggleSpecificationGroup,
  onCreateSpecificationOption,
  onEditSpecificationOption,
  onToggleSpecificationOption,
  onAssignModifierGroup,
  onUnassignModifierGroup,
  onAssignSpecificationGroup,
  onUnassignSpecificationGroup,
  embedded = false,
  fixedItemId = "",
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: ModifierEditorState;
  readonly draftPreview?: ModifierDraftPreview;
  readonly operationState?: ModifierEditorState | null;
  readonly onCreateGroup?: (draft: ModifierGroupDraft) => Promise<boolean>;
  readonly onEditGroup?: (
    group: ModifierGroupViewModel,
    draft: ModifierGroupDraft,
  ) => Promise<boolean>;
  readonly onToggleGroup?: (
    group: ModifierGroupViewModel,
  ) => void | Promise<void>;
  readonly onCreateOption?: (
    group: ModifierGroupViewModel,
    draft: ModifierOptionDraft,
  ) => Promise<boolean>;
  readonly onEditOption?: (
    option: ModifierViewModel,
    draft: ModifierOptionDraft,
  ) => Promise<boolean>;
  readonly onToggleOption?: (option: ModifierViewModel) => void | Promise<void>;
  readonly onCreateSpecificationGroup?: (
    draft: ModifierGroupDraft,
  ) => Promise<boolean>;
  readonly onEditSpecificationGroup?: (
    group: SpecificationGroupViewModel,
    draft: ModifierGroupDraft,
  ) => Promise<boolean>;
  readonly onToggleSpecificationGroup?: (
    group: SpecificationGroupViewModel,
  ) => void | Promise<void>;
  readonly onCreateSpecificationOption?: (
    group: SpecificationGroupViewModel,
    draft: ModifierOptionDraft,
  ) => Promise<boolean>;
  readonly onEditSpecificationOption?: (
    option: SpecificationGroupOptionViewModel,
    draft: ModifierOptionDraft,
  ) => Promise<boolean>;
  readonly onToggleSpecificationOption?: (
    option: SpecificationGroupOptionViewModel,
  ) => void | Promise<void>;
  readonly onAssignModifierGroup?: (
    itemId: string,
    groupId: string,
    sortOrder: number,
  ) => Promise<boolean>;
  readonly onUnassignModifierGroup?: (
    itemId: string,
    groupId: string,
  ) => Promise<boolean>;
  readonly onAssignSpecificationGroup?: (
    itemId: string,
    groupId: string,
    sortOrder: number,
  ) => Promise<boolean>;
  readonly onUnassignSpecificationGroup?: (
    itemId: string,
    groupId: string,
  ) => Promise<boolean>;
  readonly embedded?: boolean;
  readonly fixedItemId?: string;
}) {
  const ar = locale === "ar";
  const [selectedItemId, setSelectedItemId] = useState(fixedItemId);
  const [assignmentOrder, setAssignmentOrder] = useState(0);
  const [confirmedAssignments, setConfirmedAssignments] = useState<
    ReadonlySet<string>
  >(() => new Set());
  const [
    confirmedSpecificationAssignments,
    setConfirmedSpecificationAssignments,
  ] = useState<ReadonlySet<string>>(() => new Set());
  const [editor, setEditor] = useState<
    | { kind: "modifier-group"; group?: ModifierGroupViewModel }
    | {
        kind: "modifier-option";
        group: ModifierGroupViewModel;
        option?: ModifierViewModel;
      }
    | { kind: "specification-group"; group?: SpecificationGroupViewModel }
    | {
        kind: "specification-option";
        group: SpecificationGroupViewModel;
        option?: SpecificationGroupOptionViewModel;
      }
    | null
  >(null);
  const submitting = operationState?.kind === "submitting";
  const isModifierAssigned = (itemId: string, groupId: string) =>
    state.kind === "success" &&
    (state.assignments.some(
      (assignment) =>
        assignment.itemId === itemId && assignment.groupId === groupId,
    ) ||
      confirmedAssignments.has(`${itemId}:${groupId}`));
  const isSpecificationAssigned = (itemId: string, groupId: string) =>
    state.kind === "success" &&
    (state.specificationAssignments.some(
      (assignment) =>
        assignment.itemId === itemId && assignment.groupId === groupId,
    ) ||
      confirmedSpecificationAssignments.has(`${itemId}:${groupId}`));
  const editorForm = editor ? (
    <div
      className="modifier-inline-editor"
      data-testid="modifier-inline-editor"
    >
      {editor.kind === "modifier-group" ? (
        <ModifierGroupForm
          key={`modifier-group-${editor.group?.id ?? "new"}`}
          includeOptionList={!editor.group}
          locale={locale}
          submitting={submitting}
          title={
            editor.group
              ? ar
                ? "تعديل مجموعة الإضافات"
                : "Edit modifier group"
              : ar
                ? "مجموعة إضافات جديدة"
                : "New modifier group"
          }
          initial={editor.group ? groupDraft(editor.group) : undefined}
          onCancel={() => {
            setEditor(null);
          }}
          onSubmit={(draft) =>
            editor.group
              ? (onEditGroup?.(editor.group, draft) ?? Promise.resolve(false))
              : (onCreateGroup?.(draft) ?? Promise.resolve(false))
          }
        />
      ) : editor.kind === "specification-group" ? (
        <ModifierGroupForm
          key={`specification-group-${editor.group?.id ?? "new"}`}
          locale={locale}
          submitting={submitting}
          title={
            editor.group
              ? ar
                ? "تعديل مجموعة المواصفات"
                : "Edit specification group"
              : ar
                ? "مجموعة مواصفات جديدة"
                : "New specification group"
          }
          initial={editor.group ? groupDraft(editor.group) : undefined}
          onCancel={() => {
            setEditor(null);
          }}
          onSubmit={(draft) =>
            editor.group
              ? (onEditSpecificationGroup?.(editor.group, draft) ??
                Promise.resolve(false))
              : (onCreateSpecificationGroup?.(draft) ?? Promise.resolve(false))
          }
        />
      ) : editor.kind === "modifier-option" ? (
        <ModifierOptionForm
          key={`modifier-option-${editor.option?.id ?? `new-${editor.group.id}`}`}
          locale={locale}
          specification={false}
          submitting={submitting}
          title={
            editor.option
              ? ar
                ? "تعديل خيار الإضافة"
                : "Edit modifier option"
              : ar
                ? "خيار إضافة جديد"
                : "New modifier option"
          }
          initial={editor.option ? optionDraft(editor.option) : undefined}
          onCancel={() => {
            setEditor(null);
          }}
          onSubmit={(draft) =>
            editor.option
              ? (onEditOption?.(editor.option, draft) ?? Promise.resolve(false))
              : (onCreateOption?.(editor.group, draft) ??
                Promise.resolve(false))
          }
        />
      ) : (
        <ModifierOptionForm
          key={`specification-option-${editor.option?.id ?? `new-${editor.group.id}`}`}
          locale={locale}
          specification
          submitting={submitting}
          title={
            editor.option
              ? ar
                ? "تعديل خيار المواصفة"
                : "Edit specification option"
              : ar
                ? "خيار مواصفة جديد"
                : "New specification option"
          }
          initial={editor.option ? optionDraft(editor.option) : undefined}
          onCancel={() => {
            setEditor(null);
          }}
          onSubmit={(draft) =>
            editor.option
              ? (onEditSpecificationOption?.(editor.option, draft) ??
                Promise.resolve(false))
              : (onCreateSpecificationOption?.(editor.group, draft) ??
                Promise.resolve(false))
          }
        />
      )}
    </div>
  ) : null;
  return (
    <section
      aria-labelledby="modifier-editor-title"
      className={`modifier-editor-page${embedded ? " modifier-editor-page--embedded" : ""}`}
      data-query-scope={modifierEditorQueryKey(scope).slice(2).join(":")}
    >
      {embedded ? (
        <header className="modifier-page-header">
          <div>
            <span className="modifier-eyebrow">
              {ar ? "خيارات عنصر القائمة" : "MENU ITEM OPTIONS"}
            </span>
            <h2 id="modifier-editor-title">
              {ar ? "الإضافات والمواصفات" : "Modifiers and specifications"}
            </h2>
            <p>
              {ar
                ? "أنشئ المجموعات والخيارات القابلة لإعادة الاستخدام، ثم اربطها بعنصر القائمة هذا."
                : "Create reusable groups and choices, then assign them to this menu item."}
            </p>
          </div>
        </header>
      ) : (
        <>
          <PageMeta
            breadcrumbs={
              ar
                ? ["الرئيسية", "القوائم", "الإضافات"]
                : ["Home", "Menus", "Modifiers"]
            }
            title={ar ? "محرر الإضافات" : "Modifier Editor"}
          />
          <h1 id="modifier-editor-title">
            {ar ? "محرر الإضافات" : "Modifier Editor"}
          </h1>
        </>
      )}
      {operationState && operationState.kind !== "success" ? (
        <div
          className={`modifier-operation-message modifier-operation-message--${operationState.kind}`}
          role={operationState.kind === "submitting" ? "status" : "alert"}
        >
          {modifierStateMessage(operationState.kind, ar)}
        </div>
      ) : null}
      {editor?.kind === "modifier-group" && !editor.group
        ? editorForm
        : editor?.kind === "specification-group" && !editor.group
          ? editorForm
          : null}
      {state.kind === "success" ? (
        <>
          <header className="modifier-page-header">
            <div>
              <span className="modifier-eyebrow">
                {ar ? "إدارة القائمة" : "MENU CONFIGURATION"}
              </span>
              <p>
                {ar
                  ? "أنشئ مجموعات الإضافات واضبط قواعد الاختيار وفروق الأسعار."
                  : "Build modifier groups, selection rules, and price adjustments."}
              </p>
            </div>
            {state.canManage ? (
              <button
                className="modifier-primary-action"
                onClick={() => {
                  setEditor({ kind: "modifier-group" });
                }}
                type="button"
              >
                {ar ? "إنشاء مجموعة" : "Create group"}
              </button>
            ) : null}
          </header>
          <section
            className="modifier-section"
            aria-labelledby="modifier-groups-heading"
          >
            <h2 id="modifier-groups-heading">
              {ar ? "مجموعات وخيارات الإضافات" : "Modifier groups and options"}
            </h2>
            <p>
              {ar
                ? "تحكم في قواعد الحد الأدنى والأقصى والإتاحة وفروق الأسعار."
                : "Manage min/max rules, availability, and exact price deltas."}
            </p>
            <div className="modifier-assignment-controls">
              {fixedItemId ? (
                <p role="note">
                  {ar
                    ? "تنطبق عمليات الإسناد أدناه على عنصر القائمة الذي تعدّله الآن."
                    : "Assignments below apply to the menu item you are editing."}
                </p>
              ) : embedded ? (
                <p role="note">
                  {ar
                    ? "احفظ عنصر القائمة أولاً؛ سيُفتح في وضع التعديل لتمكين الإسناد."
                    : "Save the menu item first; it will reopen in edit mode so assignments can be added."}
                </p>
              ) : (
                <label>
                  {ar ? "عنصر القائمة" : "Menu item"}
                  <select
                    value={selectedItemId}
                    onChange={(event) => {
                      setSelectedItemId(event.currentTarget.value);
                    }}
                  >
                    <option value="">
                      {ar ? "اختر عنصراً" : "Select an item"}
                    </option>
                    {(state.itemChoices ?? []).map((item) => (
                      <option key={item.id} value={item.id}>
                        {item.name[locale]}
                      </option>
                    ))}
                  </select>
                </label>
              )}
              <label>
                {ar ? "ترتيب الإسناد" : "Assignment order"}
                <input
                  min="0"
                  type="number"
                  value={assignmentOrder}
                  onChange={(event) => {
                    setAssignmentOrder(
                      Math.max(0, event.currentTarget.valueAsNumber || 0),
                    );
                  }}
                />
              </label>
            </div>
          </section>
          <ul className="modifier-card-grid">
            {state.groups.map((group) => (
              <li key={group.id}>
                <article className="modifier-card">
                  <h2>{group.name[locale]}</h2>
                  <span>{operationalValueLabel(group.status, ar)}</span>
                  <span>
                    {ar ? "الاختيارات:" : "Selections:"}{" "}
                    {group.minimumSelections ?? "—"}–
                    {group.maximumSelections ?? "—"}
                  </span>
                  {state.canManage ? (
                    <div>
                      <button
                        onClick={() => {
                          setEditor({ kind: "modifier-group", group });
                        }}
                        type="button"
                      >
                        {ar ? "تعديل" : "Edit"}
                      </button>
                      <button
                        onClick={() => void onToggleGroup?.(group)}
                        type="button"
                      >
                        {group.status === "ACTIVE"
                          ? ar
                            ? "إلغاء التفعيل"
                            : "Deactivate"
                          : ar
                            ? "تفعيل"
                            : "Activate"}
                      </button>
                      <button
                        onClick={() => {
                          setEditor({ kind: "modifier-option", group });
                        }}
                        type="button"
                      >
                        {ar ? "إضافة خيار" : "Add option"}
                      </button>
                      <button
                        disabled={!selectedItemId || submitting}
                        onClick={() => {
                          const assignmentKey = `${selectedItemId}:${group.id}`;
                          const assigned = isModifierAssigned(
                            selectedItemId,
                            group.id,
                          );
                          const result = assigned
                            ? onUnassignModifierGroup?.(
                                selectedItemId,
                                group.id,
                              )
                            : onAssignModifierGroup?.(
                                selectedItemId,
                                group.id,
                                assignmentOrder,
                              );
                          if (result) {
                            void result.then((succeeded) => {
                              if (succeeded) {
                                setConfirmedAssignments((current) => {
                                  const next = new Set(current);
                                  if (assigned) next.delete(assignmentKey);
                                  else next.add(assignmentKey);
                                  return next;
                                });
                              }
                            });
                          }
                        }}
                        type="button"
                      >
                        {isModifierAssigned(selectedItemId, group.id)
                          ? ar
                            ? "إزالة من العنصر"
                            : "Remove from item"
                          : ar
                            ? "إسناد إلى العنصر"
                            : "Assign to item"}
                      </button>
                    </div>
                  ) : null}
                  <ul>
                    {state.modifiers
                      .filter((option) => option.groupId === group.id)
                      .map((option) => (
                        <li key={option.id}>
                          <span>
                            {option.name[locale]} ({option.priceDelta}) —{" "}
                            {operationalValueLabel(option.status, ar)}
                          </span>
                          {state.canManage ? (
                            <span>
                              <button
                                onClick={() => {
                                  setEditor({
                                    kind: "modifier-option",
                                    group,
                                    option,
                                  });
                                }}
                                type="button"
                              >
                                {ar ? "تعديل" : "Edit"}
                              </button>
                              <button
                                onClick={() => void onToggleOption?.(option)}
                                type="button"
                              >
                                {option.status === "ACTIVE"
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
                </article>
                {(editor?.kind === "modifier-group" &&
                  editor.group?.id === group.id) ||
                (editor?.kind === "modifier-option" &&
                  editor.group.id === group.id)
                  ? editorForm
                  : null}
              </li>
            ))}
          </ul>
          {state.groups.length === 0 ? (
            <div className="modifier-empty-state">
              <strong>
                {ar ? "لا توجد مجموعات إضافات بعد" : "No modifier groups yet"}
              </strong>
              <span>
                {ar
                  ? "أنشئ المجموعة الأولى للبدء."
                  : "Create the first group to get started."}
              </span>
            </div>
          ) : null}
          <section
            className="modifier-section"
            aria-labelledby="specification-groups-heading"
          >
            <header>
              <h2 id="specification-groups-heading">
                {ar
                  ? "مجموعات وخيارات المواصفات"
                  : "Specification groups and options"}
              </h2>
              {state.canManage ? (
                <button
                  className="modifier-primary-action"
                  onClick={() => {
                    setEditor({ kind: "specification-group" });
                  }}
                  type="button"
                >
                  {ar ? "إنشاء مجموعة مواصفات" : "Create specification group"}
                </button>
              ) : null}
            </header>
            <p>
              {ar
                ? "الخيار الافتراضي والترتيب والإتاحة محفوظة في الخادم."
                : "Default choice, ordering, and availability are persisted by the server."}
            </p>
            <ul className="modifier-card-grid">
              {(state.specificationGroups ?? []).map((group) => (
                <li key={group.id}>
                  <article className="modifier-card">
                    <h3>{group.name[locale]}</h3>
                    <span>{operationalValueLabel(group.status, ar)}</span>
                    <span>
                      {group.required
                        ? ar
                          ? "مطلوبة"
                          : "Required"
                        : ar
                          ? "اختيارية"
                          : "Optional"}
                      {" · "}
                      {group.minimumSelections}–{group.maximumSelections}
                    </span>
                    {state.canManage ? (
                      <div>
                        <button
                          onClick={() => {
                            setEditor({ kind: "specification-group", group });
                          }}
                          type="button"
                        >
                          {ar ? "تعديل" : "Edit"}
                        </button>
                        <button
                          onClick={() =>
                            void onToggleSpecificationGroup?.(group)
                          }
                          type="button"
                        >
                          {group.status === "ACTIVE"
                            ? ar
                              ? "إلغاء التفعيل"
                              : "Deactivate"
                            : ar
                              ? "تفعيل"
                              : "Activate"}
                        </button>
                        <button
                          onClick={() => {
                            setEditor({ kind: "specification-option", group });
                          }}
                          type="button"
                        >
                          {ar
                            ? "إضافة خيار مواصفة"
                            : "Add specification option"}
                        </button>
                        <button
                          disabled={!selectedItemId || submitting}
                          onClick={() => {
                            const assignmentKey = `${selectedItemId}:${group.id}`;
                            const assigned = isSpecificationAssigned(
                              selectedItemId,
                              group.id,
                            );
                            const result = assigned
                              ? onUnassignSpecificationGroup?.(
                                  selectedItemId,
                                  group.id,
                                )
                              : onAssignSpecificationGroup?.(
                                  selectedItemId,
                                  group.id,
                                  assignmentOrder,
                                );
                            if (result) {
                              void result.then((succeeded) => {
                                if (succeeded) {
                                  setConfirmedSpecificationAssignments(
                                    (current) => {
                                      const next = new Set(current);
                                      if (assigned) next.delete(assignmentKey);
                                      else next.add(assignmentKey);
                                      return next;
                                    },
                                  );
                                }
                              });
                            }
                          }}
                          type="button"
                        >
                          {isSpecificationAssigned(selectedItemId, group.id)
                            ? ar
                              ? "إزالة من العنصر"
                              : "Remove from item"
                            : ar
                              ? "إسناد إلى العنصر"
                              : "Assign to item"}
                        </button>
                      </div>
                    ) : null}
                    <ol>
                      {(state.specificationGroupOptions ?? [])
                        .filter((option) => option.groupId === group.id)
                        .sort((left, right) => left.sortOrder - right.sortOrder)
                        .map((option) => (
                          <li key={option.id}>
                            <span>
                              {option.name[locale]} ({option.priceDelta}) —{" "}
                              {operationalValueLabel(option.status, ar)}
                              {option.defaultOption
                                ? ar
                                  ? " — افتراضي"
                                  : " — Default"
                                : ""}
                            </span>
                            {state.canManage ? (
                              <span>
                                <button
                                  onClick={() => {
                                    setEditor({
                                      kind: "specification-option",
                                      group,
                                      option,
                                    });
                                  }}
                                  type="button"
                                >
                                  {ar ? "تعديل" : "Edit"}
                                </button>
                                <button
                                  onClick={() =>
                                    void onToggleSpecificationOption?.(option)
                                  }
                                  type="button"
                                >
                                  {option.status === "ACTIVE"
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
                    </ol>
                  </article>
                  {(editor?.kind === "specification-group" &&
                    editor.group?.id === group.id) ||
                  (editor?.kind === "specification-option" &&
                    editor.group.id === group.id)
                    ? editorForm
                    : null}
                </li>
              ))}
            </ul>
            {(state.specificationGroups ?? []).length === 0 ? (
              <div className="modifier-empty-state">
                <strong>
                  {ar
                    ? "لا توجد مجموعات مواصفات بعد"
                    : "No specification groups yet"}
                </strong>
                <span>
                  {ar
                    ? "أنشئ مجموعة مواصفات لإضافة الخيارات الافتراضية والمرتبة."
                    : "Create one to define ordered and default choices."}
                </span>
              </div>
            ) : null}
          </section>
          {draftPreview === undefined ? null : (
            <section
              aria-labelledby="modifier-preview-title"
              className="modifier-draft-preview"
            >
              <header>
                <h2 id="modifier-preview-title">
                  {ar ? "معاينة تجربة العميل" : "Customer experience preview"}
                </h2>
                <strong>{ar ? "تغييرات غير محفوظة" : "Unsaved changes"}</strong>
              </header>
              <h3>{draftPreview.groupName[locale]}</h3>
              <p>
                {draftPreview.required
                  ? ar
                    ? "مطلوب"
                    : "Required"
                  : ar
                    ? "اختياري"
                    : "Optional"}{" "}
                · {draftPreview.minimumSelections}–
                {draftPreview.maximumSelections}
              </p>
              <ul>
                {draftPreview.options.map((option, index) => (
                  <li key={`${option.name.en}-${String(index)}`}>
                    <span>{option.name[locale]}</span>{" "}
                    <bdi dir="ltr">{option.exactPriceDelta}</bdi>
                  </li>
                ))}
              </ul>
              <p role="note">
                {ar
                  ? "هذه معاينة محلية غير معتمدة ولا تمثل حالة الخادم."
                  : "This local preview is non-authoritative and does not represent server state."}
              </p>
            </section>
          )}
        </>
      ) : (
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          role={state.kind === "validation" ? "alert" : "status"}
        >
          <h2>{modifierStateMessage(state.kind, ar)}</h2>
        </section>
      )}
    </section>
  );
}

function modifierStateMessage(
  kind: Exclude<ModifierEditorState["kind"], "success">,
  ar: boolean,
): string {
  const messages = {
    loading: ["جارٍ تحميل الإضافات", "Loading modifiers"],
    empty: ["لا توجد إضافات", "No modifiers exist"],
    "filtered-empty": ["لا توجد إضافات مطابقة", "No matching modifiers"],
    "permission-limited": [
      "الوصول إلى الإضافات محدود",
      "Modifier access is limited",
    ],
    validation: ["تعذر حفظ الإضافة", "The modifier could not be saved"],
    conflict: [
      "تم تحديث الإضافة على الخادم",
      "The modifier changed on the server",
    ],
    "rate-limited": [
      "طلبات كثيرة، حاول لاحقًا",
      "Too many requests; try again later",
    ],
    "integration-error": [
      "تعذر تحميل الإضافات",
      "Modifiers could not be loaded",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["محرر الإضافات غير متاح", "Modifier Editor is unavailable"],
    submitting: ["جارٍ حفظ الإضافة", "Saving modifier"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function groupDraft(
  group: ModifierGroupViewModel | SpecificationGroupViewModel,
): ModifierGroupDraft {
  return {
    nameEn: group.name.en,
    nameAr: group.name.ar,
    required: group.required,
    minSelections: group.minimumSelections ?? 0,
    maxSelections: group.maximumSelections ?? 1,
  };
}

function optionDraft(
  option: ModifierViewModel | SpecificationGroupOptionViewModel,
): ModifierOptionDraft {
  return {
    nameEn: option.name.en,
    nameAr: option.name.ar,
    priceDelta: option.priceDelta,
    ...(isSpecificationOption(option)
      ? {
          sortOrder: option.sortOrder,
          defaultOption: option.defaultOption,
        }
      : {}),
  };
}

function isSpecificationOption(
  option: ModifierViewModel | SpecificationGroupOptionViewModel,
): option is SpecificationGroupOptionViewModel {
  return "sortOrder" in option;
}

export default ModifierEditorPage;
