import type { CurrentScope } from "@shared/scope/current-scope";
import { environment } from "@shared/config/environment";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { PageMeta } from "@shared/ui/PageMeta";
import type { MenuDetailState } from "./model";
import {
  type MenuCategoryViewModel,
  type MenuItemSummaryViewModel,
} from "./api";
import { SpaLink } from "@shared/ui/SpaLink";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import { useEffect, useRef, useState } from "react";

export interface CategoryUpdateDraft {
  readonly category: MenuCategoryViewModel;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly iconFileId: string;
  readonly addItemIds: readonly string[];
  readonly removeItemIds: readonly string[];
}

export interface CategoryCreateDraft {
  readonly parentCategoryId: string | null;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly iconFileId: string;
}

export function MenuDetailPage({
  menuId,
  locale,
  state,
  categories = [],
  items = [],
  canManage = false,
  onCreateCategory,
  onUpdateCategory,
  onToggleCategory,
  onMoveCategory,
  onCreateItem,
  onUploadCategoryIcon,
}: {
  readonly menuId?: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state: MenuDetailState;
  readonly categories?: readonly MenuCategoryViewModel[];
  readonly items?: readonly MenuItemSummaryViewModel[];
  readonly canManage?: boolean;
  readonly onCreateCategory?: (draft: CategoryCreateDraft) => Promise<void>;
  readonly onUpdateCategory?: (draft: CategoryUpdateDraft) => Promise<void>;
  readonly onToggleCategory?: (category: MenuCategoryViewModel) => void;
  readonly onMoveCategory?: (
    category: MenuCategoryViewModel,
    direction: -1 | 1,
  ) => void;
  readonly onCreateItem?: (categoryId?: string) => void;
  readonly onUploadCategoryIcon?: (
    file: File,
    onProgress: (percentage: number) => void,
  ) => Promise<string>;
}) {
  const ar = locale === "ar";
  const [editingCategory, setEditingCategory] =
    useState<MenuCategoryViewModel | null>(null);
  const [creatingParentCategoryId, setCreatingParentCategoryId] = useState<
    string | null | undefined
  >(undefined);
  return (
    <section aria-labelledby="menu-detail-title">
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "القوائم", "التفاصيل"] : ["Home", "Menus", "Detail"]
        }
        title={ar ? "تفاصيل القائمة" : "Menu detail"}
      />
      <h1 id="menu-detail-title">{ar ? "تفاصيل القائمة" : "Menu detail"}</h1>
      {state.kind === "success" ? (
        <article>
          <h2>{state.menu.name[locale]}</h2>
          <dl>
            <div>
              <dt>{ar ? "الحالة" : "Status"}</dt>
              <dd>{operationalValueLabel(state.menu.status, ar)}</dd>
            </div>
            <div>
              <dt>{ar ? "المعرّف" : "Identifier"}</dt>
              <dd>
                <bdi>{menuId ?? state.menu.id}</bdi>
              </dd>
            </div>
          </dl>
          <section
            aria-labelledby="menu-categories-title"
            className="menu-detail-section"
          >
            <header className="menu-detail-section__header">
              <h2 id="menu-categories-title">{ar ? "الفئات" : "Categories"}</h2>
              {canManage ? (
                <button
                  className="menu-detail-section__create-action"
                  onClick={() => {
                    setCreatingParentCategoryId(null);
                  }}
                  type="button"
                >
                  {ar ? "إنشاء فئة" : "Create category"}
                </button>
              ) : null}
            </header>
            {categories.length === 0 ? (
              <p>{ar ? "لا توجد فئات" : "No categories"}</p>
            ) : (
              <ul className="menu-category-list">
                {renderCategoryLevel(null)}
              </ul>
            )}
          </section>
          <section
            aria-labelledby="menu-items-title"
            className="menu-detail-section"
          >
            <header className="menu-detail-section__header">
              <h2 id="menu-items-title">{ar ? "العناصر" : "Items"}</h2>
              {canManage ? (
                <button
                  className="menu-detail-section__create-action"
                  onClick={() => onCreateItem?.()}
                  type="button"
                >
                  {ar ? "إنشاء عنصر" : "Create item"}
                </button>
              ) : null}
            </header>
            {items.length === 0 ? (
              <p>{ar ? "لا توجد عناصر" : "No items"}</p>
            ) : (
              <ul className="menu-item-list">
                {items.map((item) => (
                  <li key={item.id}>
                    <SpaLink href={`/menu/items/${item.id}/edit`}>
                      {locale === "ar"
                        ? item.displayNameAr
                        : item.displayNameEn}
                    </SpaLink>{" "}
                    <span>{operationalValueLabel(item.status, ar)}</span>
                  </li>
                ))}
              </ul>
            )}
          </section>
          {editingCategory !== null && onUpdateCategory !== undefined ? (
            <CategoryEditorDialog
              key={editingCategory.id}
              category={editingCategory}
              items={items}
              locale={locale}
              onUploadIcon={onUploadCategoryIcon}
              onClose={() => {
                setEditingCategory(null);
              }}
              onSave={async (draft) => {
                await onUpdateCategory(draft);
                setEditingCategory(null);
              }}
            />
          ) : null}
          {creatingParentCategoryId !== undefined &&
          onCreateCategory !== undefined ? (
            <CategoryCreateDialog
              key={creatingParentCategoryId ?? "root"}
              locale={locale}
              parentCategoryId={creatingParentCategoryId}
              onUploadIcon={onUploadCategoryIcon}
              onClose={() => {
                setCreatingParentCategoryId(undefined);
              }}
              onSave={async (draft) => {
                await onCreateCategory(draft);
                setCreatingParentCategoryId(undefined);
              }}
            />
          ) : null}
        </article>
      ) : (
        <p aria-busy={state.kind === "loading"} role="status">
          {detailMessage(state.kind, ar)}
        </p>
      )}
    </section>
  );

  function renderCategoryLevel(parentCategoryId: string | null) {
    return categories
      .filter((category) => category.parentCategoryId === parentCategoryId)
      .sort((left, right) => left.sortOrder - right.sortOrder)
      .map((category) => (
        <li className="menu-category" key={category.id}>
          <article className="menu-category-card">
            <div className="menu-category__heading">
              <span className="menu-category__identity">
                <span aria-hidden="true" className="menu-category__icon">
                  {category.iconFileId === null ? (
                    "🗂️"
                  ) : (
                    <img alt="" src={categoryIconUrl(category)} />
                  )}
                </span>
                <strong>
                  {locale === "ar" ? category.nameAr : category.nameEn}
                </strong>
              </span>
              <span className="status-badge">
                {operationalValueLabel(category.status, ar)}
              </span>
            </div>
            {canManage ? (
              <div className="menu-category__actions">
                <button
                  onClick={() => {
                    setCreatingParentCategoryId(category.id);
                  }}
                  type="button"
                >
                  {ar ? "إضافة فئة فرعية" : "Add child"}
                </button>
                <button
                  onClick={() => {
                    setEditingCategory(category);
                  }}
                  type="button"
                >
                  {ar ? "تعديل" : "Edit"}
                </button>
                <button
                  onClick={() => onMoveCategory?.(category, -1)}
                  type="button"
                >
                  ↑
                </button>
                <button
                  onClick={() => onMoveCategory?.(category, 1)}
                  type="button"
                >
                  ↓
                </button>
                <button
                  onClick={() => onToggleCategory?.(category)}
                  type="button"
                >
                  {category.status === "ACTIVE"
                    ? ar
                      ? "إلغاء التفعيل"
                      : "Deactivate"
                    : ar
                      ? "تفعيل"
                      : "Activate"}
                </button>
              </div>
            ) : null}
          </article>
          {categories.some(
            (child) => child.parentCategoryId === category.id,
          ) ? (
            <ul className="menu-category-list menu-category-list--nested">
              {renderCategoryLevel(category.id)}
            </ul>
          ) : null}
        </li>
      ));
  }
}

function categoryIconUrl(category: MenuCategoryViewModel): string {
  const path = generatedOperationPath("getPublicMenuCategoryIcon", {
    path: { id: category.id },
    query: { v: category.iconFileId },
  });
  return new URL(path, environment.apiBaseUrl).toString();
}

function CategoryIconField({
  id,
  locale,
  value,
  onChange,
  existingUrl,
  onUpload,
}: {
  readonly id: string;
  readonly locale: "ar" | "en";
  readonly value: string | null;
  readonly onChange: (fileId: string) => void;
  readonly existingUrl?: string | undefined;
  readonly onUpload?:
    | ((
        file: File,
        onProgress: (percentage: number) => void,
      ) => Promise<string>)
    | undefined;
}) {
  const ar = locale === "ar";
  const [previewUrl, setPreviewUrl] = useState<string | null>(
    existingUrl ?? null,
  );
  const [uploading, setUploading] = useState(false);
  const [progress, setProgress] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const objectUrlRef = useRef<string | null>(null);

  useEffect(
    () => () => {
      if (objectUrlRef.current !== null)
        URL.revokeObjectURL(objectUrlRef.current);
    },
    [],
  );

  return (
    <div className="menu-category-icon-field">
      <label htmlFor={id}>{ar ? "الأيقونة" : "Icon"}</label>
      <p>
        {ar
          ? "ملف WebP فقط، بحد أقصى 1 ميجابايت."
          : "WebP file only, up to 1 MB."}
      </p>
      {previewUrl !== null ? (
        <img
          alt={ar ? "معاينة أيقونة الفئة" : "Category icon preview"}
          className="menu-category-icon-field__preview"
          src={previewUrl}
        />
      ) : null}
      <input
        accept=".webp,image/webp"
        disabled={uploading || onUpload === undefined}
        id={id}
        onChange={(event) => {
          const file = event.currentTarget.files?.[0];
          if (file === undefined || onUpload === undefined) return;
          if (objectUrlRef.current !== null)
            URL.revokeObjectURL(objectUrlRef.current);
          if (typeof URL.createObjectURL === "function") {
            const objectUrl = URL.createObjectURL(file);
            objectUrlRef.current = objectUrl;
            setPreviewUrl(objectUrl);
          }
          setUploading(true);
          setProgress(0);
          setError(null);
          void onUpload(file, setProgress)
            .then(onChange)
            .catch((uploadError: unknown) => {
              setPreviewUrl(existingUrl ?? null);
              setError(
                uploadError instanceof Error
                  ? uploadError.message
                  : ar
                    ? "تعذر رفع الأيقونة."
                    : "The icon could not be uploaded.",
              );
            })
            .finally(() => {
              setUploading(false);
            });
        }}
        required={value === null}
        type="file"
      />
      {uploading ? (
        <p aria-live="polite" role="status">
          {ar
            ? `جارٍ الرفع… ${String(progress)}%`
            : `Uploading… ${String(progress)}%`}
        </p>
      ) : value !== null ? (
        <p className="menu-category-icon-field__success" role="status">
          {ar ? "تم رفع الأيقونة وفحصها." : "Icon uploaded and scanned."}
        </p>
      ) : null}
      {error !== null ? <p role="alert">{error}</p> : null}
    </div>
  );
}

function CategoryCreateDialog({
  parentCategoryId,
  locale,
  onClose,
  onSave,
  onUploadIcon,
}: {
  readonly parentCategoryId: string | null;
  readonly locale: "ar" | "en";
  readonly onClose: () => void;
  readonly onSave: (draft: CategoryCreateDraft) => Promise<void>;
  readonly onUploadIcon?:
    | ((
        file: File,
        onProgress: (percentage: number) => void,
      ) => Promise<string>)
    | undefined;
}) {
  const ar = locale === "ar";
  const [nameAr, setNameAr] = useState("");
  const [nameEn, setNameEn] = useState("");
  const [iconFileId, setIconFileId] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(false);
  const dialogRef = useRef<HTMLDialogElement>(null);
  const titleId = `category-create-${parentCategoryId ?? "root"}`;

  useEffect(() => {
    const dialog = dialogRef.current;
    if (dialog === null) return;
    if (typeof dialog.showModal === "function") dialog.showModal();
    else dialog.setAttribute("open", "");
    return () => {
      if (typeof dialog.close === "function" && dialog.open) dialog.close();
      else dialog.removeAttribute("open");
    };
  }, []);

  return (
    <dialog
      aria-labelledby={titleId}
      aria-modal="true"
      className="menu-category-editor menu-category-create"
      onCancel={(event) => {
        event.preventDefault();
        if (!submitting) onClose();
      }}
      ref={dialogRef}
    >
      <form
        onSubmit={(event) => {
          event.preventDefault();
          if (
            submitting ||
            !nameAr.trim() ||
            !nameEn.trim() ||
            iconFileId === null
          )
            return;
          setSubmitting(true);
          setError(false);
          void onSave({
            parentCategoryId,
            nameAr: nameAr.trim(),
            nameEn: nameEn.trim(),
            iconFileId,
          })
            .catch(() => {
              setError(true);
            })
            .finally(() => {
              setSubmitting(false);
            });
        }}
      >
        <header>
          <h2 id={titleId}>
            {parentCategoryId === null
              ? ar
                ? "إنشاء فئة"
                : "Create category"
              : ar
                ? "إنشاء فئة فرعية"
                : "Create child category"}
          </h2>
          <p>
            {ar
              ? "أدخل الاسمين واختر الأيقونة في بطاقة واحدة."
              : "Enter both names and choose the icon in this single card."}
          </p>
        </header>
        <div className="bilingual-field">
          <label htmlFor={`${titleId}-name-ar`}>الاسم بالعربية</label>
          <input
            dir="rtl"
            id={`${titleId}-name-ar`}
            maxLength={255}
            onChange={(event) => {
              setNameAr(event.currentTarget.value);
            }}
            required
            value={nameAr}
          />
        </div>
        <div className="bilingual-field">
          <label htmlFor={`${titleId}-name-en`}>English name</label>
          <input
            dir="ltr"
            id={`${titleId}-name-en`}
            maxLength={255}
            onChange={(event) => {
              setNameEn(event.currentTarget.value);
            }}
            required
            value={nameEn}
          />
        </div>
        <CategoryIconField
          id={`${titleId}-icon`}
          locale={locale}
          onChange={setIconFileId}
          onUpload={onUploadIcon}
          value={iconFileId}
        />
        {error ? (
          <p role="alert">
            {ar
              ? "تعذر إنشاء الفئة. أعد تحميل البيانات وحاول مرة أخرى."
              : "The category could not be created. Reload and try again."}
          </p>
        ) : null}
        <footer className="menu-category-editor__actions">
          <button disabled={submitting} type="submit">
            {submitting
              ? ar
                ? "جارٍ الإنشاء…"
                : "Creating…"
              : ar
                ? "إنشاء الفئة"
                : "Create category"}
          </button>
          <button disabled={submitting} onClick={onClose} type="button">
            {ar ? "إلغاء" : "Cancel"}
          </button>
        </footer>
      </form>
    </dialog>
  );
}

function CategoryEditorDialog({
  category,
  items,
  locale,
  onClose,
  onSave,
  onUploadIcon,
}: {
  readonly category: MenuCategoryViewModel;
  readonly items: readonly MenuItemSummaryViewModel[];
  readonly locale: "ar" | "en";
  readonly onClose: () => void;
  readonly onSave: (draft: CategoryUpdateDraft) => Promise<void>;
  readonly onUploadIcon?:
    | ((
        file: File,
        onProgress: (percentage: number) => void,
      ) => Promise<string>)
    | undefined;
}) {
  const ar = locale === "ar";
  const [nameEn, setNameEn] = useState(category.nameEn);
  const [nameAr, setNameAr] = useState(category.nameAr);
  const [iconFileId, setIconFileId] = useState<string | null>(
    category.iconFileId,
  );
  const [addItemIds, setAddItemIds] = useState<readonly string[]>([]);
  const [removeItemIds, setRemoveItemIds] = useState<readonly string[]>([]);
  const [showAvailableItems, setShowAvailableItems] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(false);
  const titleId = `category-editor-${category.id}`;
  const dialogRef = useRef<HTMLDialogElement>(null);
  const categoryItems = items.filter(
    (item) => item.menuCategoryId === category.id,
  );
  const availableItems = items.filter(
    (item) => item.menuCategoryId !== category.id && item.status === "ACTIVE",
  );

  useEffect(() => {
    const dialog = dialogRef.current;
    if (dialog === null) return;
    if (typeof dialog.showModal === "function") dialog.showModal();
    else dialog.setAttribute("open", "");

    return () => {
      if (typeof dialog.close === "function" && dialog.open) dialog.close();
      else dialog.removeAttribute("open");
    };
  }, []);

  return (
    <dialog
      aria-labelledby={titleId}
      aria-modal="true"
      className="menu-category-editor"
      onCancel={(event) => {
        event.preventDefault();
        if (!submitting) onClose();
      }}
      ref={dialogRef}
    >
      <form
        onSubmit={(event) => {
          event.preventDefault();
          if (
            submitting ||
            !nameEn.trim() ||
            !nameAr.trim() ||
            iconFileId === null
          )
            return;
          setSubmitting(true);
          setError(false);
          void onSave({
            category,
            nameEn: nameEn.trim(),
            nameAr: nameAr.trim(),
            iconFileId,
            addItemIds,
            removeItemIds,
          })
            .catch(() => {
              setError(true);
            })
            .finally(() => {
              setSubmitting(false);
            });
        }}
      >
        <header>
          <h2 id={titleId}>{ar ? "تعديل الفئة" : "Edit category"}</h2>
          <p>
            {ar
              ? "عدّل الاسمين وأدر عناصر القائمة المرتبطة بهذه الفئة."
              : "Edit both names and manage the menu items assigned to this category."}
          </p>
        </header>
        <fieldset className="bilingual-field-group">
          <legend>{ar ? "اسم الفئة" : "Category name"}</legend>
          <div className="bilingual-field">
            <label htmlFor={`${titleId}-name-ar`}>الاسم بالعربية</label>
            <input
              dir="rtl"
              id={`${titleId}-name-ar`}
              maxLength={255}
              onChange={(event) => {
                setNameAr(event.currentTarget.value);
              }}
              required
              value={nameAr}
            />
          </div>
          <div className="bilingual-field">
            <label htmlFor={`${titleId}-name-en`}>English name</label>
            <input
              dir="ltr"
              id={`${titleId}-name-en`}
              maxLength={255}
              onChange={(event) => {
                setNameEn(event.currentTarget.value);
              }}
              required
              value={nameEn}
            />
          </div>
        </fieldset>
        <CategoryIconField
          id={`${titleId}-icon`}
          locale={locale}
          existingUrl={
            category.iconFileId === null ? undefined : categoryIconUrl(category)
          }
          onChange={setIconFileId}
          onUpload={onUploadIcon}
          value={iconFileId}
        />
        <section aria-labelledby={`${titleId}-items`}>
          <header className="menu-category-editor__items-heading">
            <div>
              <h3 id={`${titleId}-items`}>
                {ar ? "عناصر القائمة" : "Menu items"}
              </h3>
              <p>
                {ar
                  ? "العناصر المحددة للإزالة ستُلغى فعاليتها عند تأكيد التعديل."
                  : "Items marked for removal will be deactivated when you confirm."}
              </p>
            </div>
            <button
              aria-expanded={showAvailableItems}
              onClick={() => {
                setShowAvailableItems((current) => !current);
              }}
              type="button"
            >
              {showAvailableItems
                ? ar
                  ? "إخفاء العناصر المتاحة"
                  : "Hide available items"
                : ar
                  ? "إضافة عناصر موجودة"
                  : "Add existing items"}
            </button>
          </header>
          {showAvailableItems ? (
            <fieldset className="menu-category-editor__available-items">
              <legend>
                {ar ? "العناصر المتاحة في القائمة" : "Available menu items"}
              </legend>
              <p role="note">
                {ar
                  ? "ستُنقل العناصر المحددة من فئتها الحالية إلى هذه الفئة عند التأكيد."
                  : "Selected items will move from their current category to this category when confirmed."}
              </p>
              {availableItems.length === 0 ? (
                <p>
                  {ar
                    ? "لا توجد عناصر نشطة متاحة للإضافة."
                    : "No active items are available to add."}
                </p>
              ) : (
                <ul className="menu-category-editor__items">
                  {availableItems.map((item) => (
                    <li key={item.id}>
                      <div>
                        <strong>
                          {ar ? item.displayNameAr : item.displayNameEn}
                        </strong>
                        <small>{operationalValueLabel(item.status, ar)}</small>
                      </div>
                      <label>
                        <input
                          checked={addItemIds.includes(item.id)}
                          disabled={submitting}
                          onChange={(event) => {
                            const checked = event.currentTarget.checked;
                            setAddItemIds((current) =>
                              checked
                                ? [...current, item.id]
                                : current.filter((id) => id !== item.id),
                            );
                          }}
                          type="checkbox"
                        />
                        {ar ? "إضافة" : "Add"}
                      </label>
                    </li>
                  ))}
                </ul>
              )}
            </fieldset>
          ) : null}
          {categoryItems.length === 0 ? (
            <p>
              {ar ? "لا توجد عناصر في هذه الفئة" : "No items in this category"}
            </p>
          ) : (
            <ul className="menu-category-editor__items">
              {categoryItems.map((item) => {
                const active = item.status === "ACTIVE";
                const removing = removeItemIds.includes(item.id);
                return (
                  <li
                    className={
                      removing
                        ? "menu-category-editor__item--removing"
                        : undefined
                    }
                    key={item.id}
                  >
                    <div>
                      <strong>
                        {ar ? item.displayNameAr : item.displayNameEn}
                      </strong>
                      <small>{operationalValueLabel(item.status, ar)}</small>
                    </div>
                    <button
                      aria-pressed={removing}
                      disabled={!active || submitting}
                      onClick={() => {
                        setRemoveItemIds((current) =>
                          removing
                            ? current.filter((id) => id !== item.id)
                            : [...current, item.id],
                        );
                      }}
                      type="button"
                    >
                      {removing
                        ? ar
                          ? "التراجع عن الإزالة"
                          : "Undo removal"
                        : ar
                          ? "إزالة (إلغاء التفعيل)"
                          : "Remove (deactivate)"}
                    </button>
                  </li>
                );
              })}
            </ul>
          )}
        </section>
        {error ? (
          <p role="alert">
            {ar
              ? "تعذر حفظ التغييرات. أعد تحميل البيانات وحاول مرة أخرى."
              : "Changes could not be saved. Reload the latest data and try again."}
          </p>
        ) : null}
        <footer className="menu-category-editor__actions">
          <button disabled={submitting} type="submit">
            {submitting
              ? ar
                ? "جارٍ الحفظ…"
                : "Saving…"
              : ar
                ? "تأكيد التعديل"
                : "Confirm changes"}
          </button>
          <button disabled={submitting} onClick={onClose} type="button">
            {ar ? "إلغاء" : "Cancel"}
          </button>
        </footer>
      </form>
    </dialog>
  );
}

function detailMessage(
  kind: Exclude<MenuDetailState["kind"], "success">,
  ar: boolean,
) {
  const messages = {
    loading: ["جارٍ تحميل القائمة", "Loading menu"],
    conflict: [
      "تم تعديل البيانات على الخادم؛ أعد تطبيق تغييراتك",
      "Server data changed; review and reapply your draft",
    ],
    "permission-limited": ["الوصول محدود", "Menu access is limited"],
    "rate-limited": [
      "طلبات كثيرة، حاول لاحقًا",
      "Too many requests; try later",
    ],
    "integration-error": ["تعذر تحميل القائمة", "Menu could not be loaded"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    "not-found": ["القائمة غير موجودة", "Menu not found"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

export default MenuDetailPage;
