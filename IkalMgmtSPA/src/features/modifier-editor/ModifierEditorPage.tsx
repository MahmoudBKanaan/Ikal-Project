import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import {
  modifierEditorQueryKey,
  type ModifierDraftPreview,
  type ModifierEditorState,
  type ModifierGroupViewModel,
  type ModifierViewModel,
} from "./model";

export function ModifierEditorPage({
  locale,
  scope,
  state = { kind: "disabled" },
  draftPreview,
  onCreateGroup,
  onEditGroup,
  onToggleGroup,
  onCreateOption,
  onEditOption,
  onToggleOption,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: ModifierEditorState;
  readonly draftPreview?: ModifierDraftPreview;
  readonly onCreateGroup?: () => void;
  readonly onEditGroup?: (group: ModifierGroupViewModel) => void;
  readonly onToggleGroup?: (group: ModifierGroupViewModel) => void;
  readonly onCreateOption?: (group: ModifierGroupViewModel) => void;
  readonly onEditOption?: (option: ModifierViewModel) => void;
  readonly onToggleOption?: (option: ModifierViewModel) => void;
}) {
  const ar = locale === "ar";
  return (
    <section
      aria-labelledby="modifier-editor-title"
      className="modifier-editor-page"
      data-query-scope={modifierEditorQueryKey(scope).slice(2).join(":")}
    >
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
      {state.kind === "success" ? (
        <>
          <header>
            <p>
              {ar
                ? "بيانات الإضافات معتمدة من الخادم."
                : "Modifier data is server-authoritative."}
            </p>
            {state.canManage ? (
              <button onClick={onCreateGroup} type="button">
                {ar ? "إنشاء مجموعة" : "Create group"}
              </button>
            ) : null}
          </header>
          <form aria-hidden="true" className="modifier-editor-form" hidden>
            <fieldset>
              <legend>{ar ? "مجموعة الإضافات" : "Modifier group"}</legend>
              <div className="bilingual-field-group">
                <label>
                  {ar ? "الاسم بالعربية" : "Arabic name"}
                  <input dir="rtl" name="groupNameAr" readOnly />
                </label>
                <label>
                  {ar ? "الاسم بالإنجليزية" : "English name"}
                  <input dir="ltr" name="groupNameEn" readOnly />
                </label>
              </div>
              <label>
                <input disabled name="required" type="checkbox" />
                {ar ? "مطلوبة" : "Required"}
              </label>
              <label>
                {ar ? "الحد الأدنى للاختيارات" : "Minimum selections"}
                <input min="0" name="minSelections" readOnly type="number" />
              </label>
              <label>
                {ar ? "الحد الأقصى للاختيارات" : "Maximum selections"}
                <input min="0" name="maxSelections" readOnly type="number" />
              </label>
              <label>
                {ar ? "الحالة" : "Status"}
                <input dir="ltr" readOnly value="CONTRACT_UNAVAILABLE" />
              </label>
            </fieldset>
            <fieldset>
              <legend>{ar ? "خيار الإضافة" : "Modifier option"}</legend>
              <div className="bilingual-field-group">
                <label>
                  {ar ? "اسم الخيار بالعربية" : "Arabic option name"}
                  <input dir="rtl" name="optionNameAr" readOnly />
                </label>
                <label>
                  {ar ? "اسم الخيار بالإنجليزية" : "English option name"}
                  <input dir="ltr" name="optionNameEn" readOnly />
                </label>
              </div>
              <label>
                {ar ? "فرق السعر الدقيق" : "Exact price delta"}
                <input
                  dir="ltr"
                  inputMode="decimal"
                  name="priceDelta"
                  readOnly
                />
              </label>
              <p role="note">
                {ar
                  ? "رمز العملة غير موجود في عقد الإضافات."
                  : "Currency code is absent from the modifier contract."}
              </p>
            </fieldset>
            <fieldset>
              <legend>
                {ar ? "المواصفة وخياراتها" : "Specification and options"}
              </legend>
              <label>
                {ar ? "نوع المواصفة" : "Specification type"}
                <input dir="ltr" name="specificationType" readOnly />
              </label>
              <label>
                {ar ? "ترتيب الخيار" : "Option sort order"}
                <input min="0" name="sortOrder" readOnly type="number" />
              </label>
              <label>
                <input disabled name="defaultOption" type="checkbox" />
                {ar ? "الخيار الافتراضي" : "Default option"}
              </label>
            </fieldset>
            <fieldset>
              <legend>{ar ? "إسناد العنصر" : "Item assignment"}</legend>
              <label>
                {ar ? "مجموعة الإضافات" : "Modifier group"}
                <select disabled name="modifierGroupId">
                  <option>
                    {ar ? "العقد غير متاح" : "Contract unavailable"}
                  </option>
                </select>
              </label>
              <label>
                {ar ? "ترتيب الإسناد" : "Assignment sort order"}
                <input
                  min="0"
                  name="assignmentSortOrder"
                  readOnly
                  type="number"
                />
              </label>
            </fieldset>
            <button disabled type="submit">
              {ar ? "حفظ التغييرات" : "Save changes"}
            </button>
          </form>
          <ul className="modifier-card-grid">
            {state.groups.map((group) => (
              <li key={group.id}>
                <article className="modifier-card">
                  <h2>{group.name[locale]}</h2>
                  <span dir="ltr">{group.status}</span>
                  <span>
                    {ar ? "الاختيارات:" : "Selections:"}{" "}
                    {group.minimumSelections ?? "—"}–
                    {group.maximumSelections ?? "—"}
                  </span>
                  {state.canManage ? (
                    <div>
                      <button
                        onClick={() => onEditGroup?.(group)}
                        type="button"
                      >
                        {ar ? "تعديل" : "Edit"}
                      </button>
                      <button
                        onClick={() => onToggleGroup?.(group)}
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
                        onClick={() => onCreateOption?.(group)}
                        type="button"
                      >
                        {ar ? "إضافة خيار" : "Add option"}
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
                            {option.status}
                          </span>
                          {state.canManage ? (
                            <span>
                              <button
                                onClick={() => onEditOption?.(option)}
                                type="button"
                              >
                                {ar ? "تعديل" : "Edit"}
                              </button>
                              <button
                                onClick={() => onToggleOption?.(option)}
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
              </li>
            ))}
          </ul>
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

export default ModifierEditorPage;
