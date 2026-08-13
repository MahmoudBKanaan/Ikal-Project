import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { FileStateIndicator } from "@shared/files/FileStateIndicator";
import { useUnsavedChangesGuard } from "@shared/forms/unsaved-changes";
import { itemEditorQueryKey, type ItemEditorState } from "./model";

function formValue(data: FormData, key: string, fallback = ""): string {
  const value = data.get(key);
  return typeof value === "string" ? value : fallback;
}

export function ItemEditorPage({
  locale,
  scope,
  state = { kind: "disabled" },
  onActivate,
  onDeactivate,
  onSave,
  onSetAvailability,
  isDirty = false,
  onReloadLatest,
  onReapplySelected,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: ItemEditorState;
  readonly onActivate?: () => void;
  readonly onDeactivate?: () => void;
  readonly onSave?: (values: Readonly<Record<string, string>>) => void;
  readonly onSetAvailability?: () => void;
  readonly isDirty?: boolean;
  readonly onReloadLatest?: () => void;
  readonly onReapplySelected?: () => void;
}) {
  const ar = locale === "ar";
  useUnsavedChangesGuard(isDirty);
  const itemId = window.location.pathname.split("/")[3] ?? "";
  return (
    <section
      aria-labelledby="item-editor-title"
      data-query-scope={itemEditorQueryKey(scope, itemId).slice(2).join(":")}
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "القوائم", "العناصر", "تعديل"]
            : ["Home", "Menus", "Items", "Edit"]
        }
        title={ar ? "تعديل عنصر القائمة" : "Edit menu item"}
      />
      <h1 id="item-editor-title">
        {ar ? "تعديل عنصر القائمة" : "Edit menu item"}
      </h1>
      {state.kind === "success" ? (
        <form
          className="item-editor-form"
          onSubmit={(event) => {
            event.preventDefault();
            if (onSave === undefined) return;
            const data = new FormData(event.currentTarget);
            onSave(
              Object.freeze({
                displayNameAr: formValue(data, "displayNameAr"),
                descriptionAr: formValue(data, "descriptionAr"),
                displayNameEn: formValue(data, "displayNameEn"),
                descriptionEn: formValue(data, "descriptionEn"),
                estimatedPrepMinutes: formValue(
                  data,
                  "estimatedPrepMinutes",
                  "0",
                ),
                preparationStation: formValue(data, "preparationStation"),
              }),
            );
          }}
        >
          <fieldset className="bilingual-field-group">
            <legend>{ar ? "المحتوى ثنائي اللغة" : "Bilingual content"}</legend>
            <div className="bilingual-field">
              <label htmlFor="item-name-ar">الاسم بالعربية</label>
              <input
                defaultValue={state.item.name.ar}
                dir="rtl"
                id="item-name-ar"
                name="displayNameAr"
                readOnly={!state.canSave}
                required
              />
              <label htmlFor="item-description-ar">الوصف بالعربية</label>
              <textarea
                defaultValue={state.item.description.ar}
                dir="rtl"
                id="item-description-ar"
                name="descriptionAr"
                readOnly={!state.canSave}
                required
              />
            </div>
            <div className="bilingual-field">
              <label htmlFor="item-name-en">English name</label>
              <input
                defaultValue={state.item.name.en}
                dir="ltr"
                id="item-name-en"
                name="displayNameEn"
                readOnly={!state.canSave}
                required
              />
              <label htmlFor="item-description-en">English description</label>
              <textarea
                defaultValue={state.item.description.en}
                dir="ltr"
                id="item-description-en"
                name="descriptionEn"
                readOnly={!state.canSave}
                required
              />
            </div>
          </fieldset>
          <div className="item-editor-fields">
            <label>
              {ar ? "الفئة" : "Category"}
              <button disabled type="button">
                {ar ? "محرر الفئة غير متاح" : "Category editor unavailable"}
              </button>
            </label>
            <label>
              {ar ? "المنتج المرتبط" : "Linked product"}
              <button disabled type="button">
                {ar ? "محرر المنتج غير متاح" : "Product editor unavailable"}
              </button>
            </label>
            <label>
              {ar ? "وقت التحضير بالدقائق" : "Preparation time in minutes"}
              <input
                defaultValue={state.item.estimatedPrepMinutes}
                min="0"
                name="estimatedPrepMinutes"
                readOnly={!state.canSave}
                required
                type="number"
              />
            </label>
            <label>
              {ar ? "محطة التحضير" : "Preparation station"}
              <input
                defaultValue={state.item.preparationStation ?? ""}
                dir="ltr"
                name="preparationStation"
                readOnly={!state.canSave}
              />
            </label>
            <label>
              {ar ? "الحالة" : "Status"}
              <output dir="ltr">{state.item.status}</output>
            </label>
          </div>
          {state.canManageFiles ? (
            <section aria-labelledby="item-image-title">
              <h2 id="item-image-title">{ar ? "صورة العنصر" : "Item image"}</h2>
              {state.related?.imageState ? (
                <FileStateIndicator state={state.related.imageState} />
              ) : null}
              <button type="button">
                {ar
                  ? "رفع صورة خاصة أو استبدالها"
                  : "Upload or replace private image"}
              </button>
              <button disabled={state.item.imageFileId === null} type="button">
                {ar ? "إلغاء تفعيل الصورة" : "Deactivate image"}
              </button>
            </section>
          ) : null}
          <section aria-labelledby="assignment-summary-title">
            <h2 id="assignment-summary-title">
              {ar ? "التعديلات والمواصفات" : "Modifiers and specifications"}
            </h2>
            <p>
              {ar
                ? "عقود محرر الإسناد غير متاحة بعد."
                : "Assignment editor contracts are not available."}
            </p>
            <dl>
              <div>
                <dt>{ar ? "مجموعات التعديل" : "Modifier groups"}</dt>
                <dd>{state.related?.modifierCount ?? "—"}</dd>
              </div>
              <div>
                <dt>{ar ? "المواصفات" : "Specifications"}</dt>
                <dd>{state.related?.specificationCount ?? "—"}</dd>
              </div>
            </dl>
          </section>
          <section aria-labelledby="availability-title">
            <h2 id="availability-title">
              {ar ? "التوفر حسب الفرع" : "Availability by outlet"}
            </h2>
            <p>
              {state.related?.outletAvailabilityCount ?? 0}{" "}
              {ar ? "فرع مضبوط" : "configured outlets"}
            </p>
            <button
              disabled={!state.canSave || onSetAvailability === undefined}
              onClick={onSetAvailability}
              type="button"
            >
              {ar ? "ضبط توفر الفرع" : "Set outlet availability"}
            </button>
            <button disabled={!state.canSave} type="button">
              {ar ? "توضيح العنصر" : "Clarify item"}
            </button>
          </section>
          <section aria-labelledby="lifecycle-title">
            <h2 id="lifecycle-title">{ar ? "دورة الحياة" : "Lifecycle"}</h2>
            {state.item.status === "ACTIVE" ? (
              <button
                disabled={!state.canSave || onDeactivate === undefined}
                onClick={onDeactivate}
                type="button"
              >
                {ar ? "إلغاء تفعيل العنصر" : "Deactivate item"}
              </button>
            ) : (
              <button
                disabled={!state.canSave || onActivate === undefined}
                onClick={onActivate}
                type="button"
              >
                {ar ? "تفعيل العنصر" : "Activate item"}
              </button>
            )}
          </section>
          <section aria-labelledby="preview-title">
            <h2 id="preview-title">{ar ? "المعاينة" : "Preview"}</h2>
            <p role="note">
              {ar
                ? "معاينة محمية بقواعد عرض العميل غير متاحة حتى توفير عقد مخصص."
                : "A protected customer-projection preview is unavailable until a dedicated contract exists."}
            </p>
            <button disabled type="button">
              {ar ? "المعاينة غير متاحة" : "Preview unavailable"}
            </button>
          </section>
          {state.canSave ? (
            <button disabled={onSave === undefined} type="submit">
              {ar ? "حفظ التغييرات" : "Save changes"}
            </button>
          ) : (
            <p role="note">
              {ar ? "لديك صلاحية العرض فقط." : "You have read-only access."}
            </p>
          )}
        </form>
      ) : (
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          role={state.kind === "validation" ? "alert" : "status"}
        >
          <h2>{itemEditorStateMessage(state.kind, ar)}</h2>
          {state.kind === "conflict" ? (
            <>
              {state.differences && state.differences.length > 0 ? (
                <ul>
                  {state.differences.map((difference) => (
                    <li key={difference.field}>
                      <bdi>{difference.field}</bdi>
                    </li>
                  ))}
                </ul>
              ) : null}
              <button
                disabled={onReloadLatest === undefined}
                onClick={onReloadLatest}
                type="button"
              >
                {ar ? "تحميل أحدث نسخة" : "Load latest version"}
              </button>
              <button
                disabled={onReapplySelected === undefined}
                onClick={onReapplySelected}
                type="button"
              >
                {ar ? "إعادة تطبيق الحقول المحددة" : "Reapply selected fields"}
              </button>
            </>
          ) : null}
          {state.kind === "validation" ? (
            <p>
              {ar
                ? "راجع الحقول المعلّمة ثم أعد المحاولة."
                : "Review the marked fields and try again."}
            </p>
          ) : null}
        </section>
      )}
    </section>
  );
}

function itemEditorStateMessage(
  kind: Exclude<ItemEditorState["kind"], "success">,
  ar: boolean,
): string {
  const messages = {
    loading: ["جارٍ تحميل العنصر", "Loading item"],
    empty: ["العنصر غير موجود", "Item was not found"],
    "filtered-empty": ["لا توجد نتيجة مطابقة", "No matching item"],
    "permission-limited": ["الوصول إلى العنصر محدود", "Item access is limited"],
    validation: ["تعذر حفظ البيانات", "The data could not be saved"],
    conflict: [
      "تم تحديث العنصر على الخادم. راجع أحدث نسخة.",
      "The item changed on the server. Review the latest version.",
    ],
    "rate-limited": [
      "طلبات كثيرة، حاول لاحقًا",
      "Too many requests; try again later",
    ],
    "integration-error": ["تعذر تحميل العنصر", "The item could not be loaded"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["محرر العنصر غير متاح", "Item Editor is unavailable"],
    submitting: ["جارٍ حفظ العنصر", "Saving item"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

export default ItemEditorPage;
