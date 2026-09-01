import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { InlineAlert, Toast } from "@shared/ui/data-display";
import { FileStateIndicator } from "@shared/files/FileStateIndicator";
import { useUnsavedChangesGuard } from "@shared/forms/unsaved-changes";
import { useState, type ReactNode } from "react";
import type { PriceEditorRowViewModel } from "../price-editor/model";
import {
  itemEditorQueryKey,
  type ItemEditorState,
  type ItemKitchenChoice,
  type ItemOutletAvailability,
  type ItemOutletChoice,
  type ItemPreviewState,
  type SelectableCategory,
  type SelectableMenu,
} from "./model";

const kitchenStations = [
  "GRILL",
  "FRYER",
  "PREP",
  "BEVERAGE",
  "DESSERT",
  "PACKING",
] as const;

function formValue(data: FormData, key: string, fallback = ""): string {
  const value = data.get(key);
  return typeof value === "string" ? value : fallback;
}

type ItemPriceMutationState =
  | "idle"
  | "submitting"
  | "success"
  | "permission-limited"
  | "rate-limited"
  | "offline"
  | "validation"
  | "conflict"
  | "integration-error";

function ItemPriceFields({
  ar,
  currentPrice,
  defaults,
  mutationState,
  onSave,
}: {
  readonly ar: boolean;
  readonly currentPrice: PriceEditorRowViewModel | null;
  readonly defaults?:
    | {
        readonly currency: string;
        readonly businessDate: string;
      }
    | undefined;
  readonly mutationState: ItemPriceMutationState;
  readonly onSave?:
    | ((price: {
        readonly amount: string;
        readonly currency: string;
        readonly taxIncluded: boolean;
        readonly validFrom: string;
      }) => void)
    | undefined;
}) {
  const [amount, setAmount] = useState(currentPrice?.amount ?? "");
  const [currency, setCurrency] = useState(
    currentPrice?.currency ?? defaults?.currency ?? "SAR",
  );
  const taxIncluded = false;
  const [validFrom, setValidFrom] = useState(
    currentPrice?.validFrom ?? defaults?.businessDate ?? "",
  );
  return (
    <>
      {currentPrice !== null ? (
        <p>
          {ar
            ? "سيتم تحديث سجل السعر الحالي مع الحفاظ على نطاق الفرع وقناة البيع وفترة الانتهاء."
            : "This updates the existing price record while preserving its outlet, sales-channel, and end-date scope."}
        </p>
      ) : null}
      <div className="item-price-fields">
        <label>
          {ar ? "السعر" : "Price"}
          <input
            inputMode="decimal"
            min="0"
            onChange={(event) => {
              setAmount(event.currentTarget.value);
            }}
            placeholder="0.00"
            step="0.01"
            type="number"
            value={amount}
          />
        </label>
        <label>
          {ar ? "العملة" : "Currency"}
          <input
            maxLength={3}
            onChange={(event) => {
              setCurrency(event.currentTarget.value.toUpperCase());
            }}
            pattern="[A-Z]{3}"
            value={currency}
          />
        </label>
        <label>
          {ar ? "ساري من" : "Valid from"}
          <input
            onChange={(event) => {
              setValidFrom(event.currentTarget.value);
            }}
            type="date"
            value={validFrom}
          />
        </label>
        <p className="item-price-tax-field">
          {ar
            ? "السعر غير شامل ضريبة القيمة المضافة؛ يحتسب الخادم الضريبة عند إتمام الطلب."
            : "Price excludes VAT; the backend calculates VAT during checkout."}
        </p>
      </div>
      <button
        disabled={
          onSave === undefined ||
          mutationState === "submitting" ||
          amount === "" ||
          Number(amount) < 0 ||
          !/^[A-Z]{3}$/u.test(currency) ||
          validFrom === ""
        }
        onClick={() => onSave?.({ amount, currency, taxIncluded, validFrom })}
        type="button"
      >
        {mutationState === "submitting"
          ? currentPrice === null
            ? ar
              ? "جارٍ إضافة السعر…"
              : "Adding price…"
            : ar
              ? "جارٍ تحديث السعر…"
              : "Updating price…"
          : currentPrice === null
            ? ar
              ? "إضافة السعر"
              : "Add price"
            : ar
              ? "تحديث السعر"
              : "Update price"}
      </button>
      {mutationState === "success" ? (
        <p role="status">
          {currentPrice === null
            ? ar
              ? "تمت إضافة السعر."
              : "Price added."
            : ar
              ? "تم تحديث السعر."
              : "Price updated."}
        </p>
      ) : null}
      {mutationState === "conflict" ? (
        <p role="alert">
          {ar
            ? "تم تغيير هذا السعر على الخادم أو يتداخل جدوله مع سعر آخر. أعد تحميل الصفحة وراجع الجدول الزمني."
            : "This price changed on the server or its schedule overlaps another price. Reload the page and review the schedule."}
        </p>
      ) : null}
      {mutationState === "validation" ? (
        <p role="alert">
          {ar
            ? "بيانات السعر غير صالحة. تحقق من المبلغ والعملة والتاريخ."
            : "The price details are invalid. Check the amount, currency, and date."}
        </p>
      ) : null}
      {mutationState === "permission-limited" ? (
        <p role="alert">
          {ar
            ? "لم يعد لديك إذن لتعديل الأسعار."
            : "You no longer have permission to manage prices."}
        </p>
      ) : null}
      {mutationState === "rate-limited" ? (
        <p role="alert">
          {ar
            ? "تم إرسال طلبات كثيرة. انتظر قليلًا ثم حاول مرة أخرى."
            : "Too many requests were sent. Wait briefly and try again."}
        </p>
      ) : null}
      {mutationState === "offline" ? (
        <p role="alert">
          {ar
            ? "تعذر الوصول إلى خدمة الأسعار عبر الشبكة. تحقق من الاتصال وحاول مرة أخرى."
            : "The pricing service could not be reached over the network. Check the connection and try again."}
        </p>
      ) : null}
      {mutationState === "integration-error" ? (
        <p role="alert">
          {ar
            ? "تعذر حفظ السعر بأمان بسبب استجابة غير صالحة من الخدمة. حاول مرة أخرى."
            : "The price could not be saved safely because the service returned an invalid response. Try again."}
        </p>
      ) : null}
    </>
  );
}

export function ItemEditorPage({
  locale,
  scope,
  state = { kind: "disabled" },
  onActivate,
  onDeactivate,
  onSave,
  onSetOutletAvailability,
  onPreview,
  previewState = { kind: "idle" },
  currentPrice = null,
  priceDefaults,
  priceLoadState = "ready",
  priceState = "idle",
  saving = false,
  saveFeedback = null,
  isDirty = false,
  onReloadLatest,
  onReapplySelected,
  creating = false,
  menus = [],
  categories = [],
  outlets = [],
  kitchens = [],
  outletAvailability = [],
  canManageAvailability = false,
  canManagePrices = false,
  pendingImageFileId,
  imageFilename,
  imageError,
  imageSuccess,
  imageUploading = false,
  onUploadImage,
  onRemoveImage,
  onSavePrice,
  optionsEditor,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: ItemEditorState;
  readonly onActivate?: () => void;
  readonly onDeactivate?: () => void;
  readonly onSave?: (
    values: Readonly<Record<string, string>>,
    destination: "item" | "prices",
  ) => void;
  readonly onSetOutletAvailability?: (
    outletId: string,
    available: boolean,
    kitchenId: string | null,
  ) => void;
  readonly onPreview?: () => void;
  readonly previewState?: ItemPreviewState;
  readonly currentPrice?: PriceEditorRowViewModel | null;
  readonly priceDefaults?:
    | {
        readonly currency: string;
        readonly businessDate: string;
      }
    | undefined;
  readonly priceLoadState?: "loading" | "ready" | "multiple" | "error";
  readonly priceState?: ItemPriceMutationState;
  readonly saving?: boolean;
  readonly saveFeedback?: {
    readonly kind: "success" | "error";
    readonly message: string;
  } | null;
  readonly isDirty?: boolean;
  readonly onReloadLatest?: () => void;
  readonly onReapplySelected?: () => void;
  readonly creating?: boolean;
  readonly menus?: readonly SelectableMenu[];
  readonly categories?: readonly SelectableCategory[];
  readonly outlets?: readonly ItemOutletChoice[];
  readonly kitchens?: readonly ItemKitchenChoice[];
  readonly outletAvailability?: readonly ItemOutletAvailability[];
  readonly canManageAvailability?: boolean;
  readonly canManagePrices?: boolean;
  readonly pendingImageFileId?: string | null;
  readonly imageFilename?: string | null;
  readonly imageError?: string | null;
  readonly imageSuccess?: string | null;
  readonly imageUploading?: boolean;
  readonly onUploadImage?: (file: File) => void;
  readonly onRemoveImage?: () => void;
  readonly onSavePrice?: (price: {
    readonly amount: string;
    readonly currency: string;
    readonly taxIncluded: boolean;
    readonly validFrom: string;
  }) => void;
  readonly optionsEditor?: ReactNode | undefined;
}) {
  const ar = locale === "ar";
  useUnsavedChangesGuard(isDirty);
  const [selectedMenuId, setSelectedMenuId] = useState(
    state.kind === "success"
      ? state.item.menuId !== ""
        ? state.item.menuId
        : (menus[0]?.id ?? "")
      : "",
  );
  const [selectedCategoryId, setSelectedCategoryId] = useState(
    state.kind === "success" ? state.item.menuCategoryId : "",
  );
  const [selectedOutletKitchens, setSelectedOutletKitchens] = useState<
    Readonly<Record<string, string>>
  >(() =>
    Object.fromEntries(
      outletAvailability
        .filter((entry) => entry.available && entry.kitchenId !== null)
        .map((entry) => [entry.outletId, entry.kitchenId ?? ""]),
    ),
  );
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
        title={
          creating
            ? ar
              ? "إنشاء عنصر قائمة"
              : "Create menu item"
            : ar
              ? "تعديل عنصر القائمة"
              : "Edit menu item"
        }
      />
      <h1 id="item-editor-title">
        {creating
          ? ar
            ? "إنشاء عنصر قائمة"
            : "Create menu item"
          : ar
            ? "تعديل عنصر القائمة"
            : "Edit menu item"}
      </h1>
      {state.kind === "success" ? (
        <>
          <form
            className="item-editor-form"
            id="item-editor-form"
            onSubmit={(event) => {
              event.preventDefault();
              if (onSave === undefined) return;
              const submitter = event.nativeEvent.submitter;
              const data = new FormData(event.currentTarget);
              if (
                submitter instanceof HTMLButtonElement &&
                submitter.name !== ""
              ) {
                data.set(submitter.name, submitter.value);
              }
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
                  caloriesKcal: formValue(data, "caloriesKcal"),
                  preparationStation: formValue(data, "preparationStation"),
                  menuId: formValue(data, "menuId"),
                  menuCategoryId: formValue(data, "menuCategoryId"),
                  ...Object.fromEntries(
                    outlets.map((outlet) => [
                      `outletKitchen:${outlet.id}`,
                      formValue(data, `outletKitchen:${outlet.id}`),
                    ]),
                  ),
                }),
                formValue(data, "saveDestination") === "prices"
                  ? "prices"
                  : "item",
              );
            }}
          >
            <fieldset className="bilingual-field-group">
              <legend className="visually-hidden">
                {ar ? "المحتوى ثنائي اللغة" : "Bilingual content"}
              </legend>
              <h2 className="bilingual-field-heading">
                {ar ? "المحتوى ثنائي اللغة" : "Bilingual content"}
              </h2>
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
              {creating ? (
                <label>
                  {ar ? "القائمة" : "Menu"}
                  <select
                    name="menuId"
                    required
                    value={selectedMenuId}
                    onChange={(event) => {
                      setSelectedMenuId(event.currentTarget.value);
                      setSelectedCategoryId("");
                    }}
                  >
                    <option value="">
                      {ar ? "اختر قائمة" : "Select a menu"}
                    </option>
                    {menus.map((menu) => (
                      <option key={menu.id} value={menu.id}>
                        {ar ? menu.name.ar : menu.name.en}
                      </option>
                    ))}
                  </select>
                </label>
              ) : (
                <input name="menuId" type="hidden" value={state.item.menuId} />
              )}
              <label>
                {ar ? "الفئة" : "Category"}
                <select
                  disabled={!state.canSave}
                  name="menuCategoryId"
                  onChange={(event) => {
                    setSelectedCategoryId(event.currentTarget.value);
                  }}
                  required
                  value={selectedCategoryId}
                >
                  <option value="">
                    {ar ? "اختر فئة" : "Select a category"}
                  </option>
                  {categories
                    .filter((category) =>
                      creating
                        ? category.menuId === selectedMenuId
                        : category.menuId === state.item.menuId,
                    )
                    .filter(
                      (category) =>
                        category.status === "ACTIVE" ||
                        (!creating &&
                          category.id === state.item.menuCategoryId),
                    )
                    .map((category) => (
                      <option key={category.id} value={category.id}>
                        {ar ? category.name.ar : category.name.en}
                        {category.status === "ACTIVE"
                          ? ""
                          : ar
                            ? " (الفئة الحالية غير نشطة)"
                            : " (current category is inactive)"}
                      </option>
                    ))}
                </select>
              </label>
              <label>
                {ar ? "السعرات الحرارية (كيلوكالوري)" : "Calories (kcal)"}
                <input
                  defaultValue={state.item.caloriesKcal ?? ""}
                  min="0"
                  name="caloriesKcal"
                  placeholder={ar ? "اختياري" : "Optional"}
                  readOnly={!state.canSave}
                  step="1"
                  type="number"
                />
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
                {ar
                  ? "محطة سير عمل التحضير (اختياري)"
                  : "Preparation workflow station (optional)"}
                <select
                  defaultValue={state.item.preparationStation ?? ""}
                  name="preparationStation"
                  disabled={!state.canSave}
                >
                  <option value="">{ar ? "بدون محطة" : "No station"}</option>
                  {kitchenStations.map((station) => (
                    <option key={station} value={station}>
                      {station}
                    </option>
                  ))}
                </select>
                <small>
                  {ar
                    ? "هذا دور لتوجيه سير العمل مثل الشواية أو القلاية أو التجهيز، وليس اختيار مطبخ أو فرع."
                    : "This is a workflow routing role such as grill, fryer, or prep—not a kitchen or outlet selection."}
                </small>
              </label>
              <label>
                {ar ? "الحالة" : "Status"}
                <output dir="ltr">{state.item.status}</output>
              </label>
            </div>
            {state.canManageFiles ? (
              <section
                aria-labelledby="item-image-title"
                className="item-image-section"
              >
                <h2 id="item-image-title">
                  {ar ? "صورة العنصر" : "Item image"}
                </h2>
                {state.related?.imageState ? (
                  <FileStateIndicator state={state.related.imageState} />
                ) : null}
                {imageFilename ? (
                  <p>
                    <strong>{ar ? "الملف المحدد: " : "Selected file: "}</strong>
                    <span dir="auto">{imageFilename}</span>
                  </p>
                ) : null}
                {imageError ? (
                  <InlineAlert title={ar ? "تم رفض الصورة" : "Image rejected"}>
                    {imageError}
                  </InlineAlert>
                ) : null}
                {imageSuccess ? <Toast message={imageSuccess} /> : null}
                <label>
                  {ar
                    ? "رفع صورة خاصة أو استبدالها"
                    : "Upload or replace private image"}
                  <input
                    accept="image/png,image/jpeg,image/webp"
                    aria-describedby="item-image-requirements"
                    disabled={onUploadImage === undefined || imageUploading}
                    onChange={(event) => {
                      const file = event.currentTarget.files?.[0];
                      event.currentTarget.value = "";
                      if (file !== undefined) onUploadImage?.(file);
                    }}
                    type="file"
                  />
                </label>
                <small id="item-image-requirements">
                  {ar
                    ? "PNG أو JPEG أو WebP، بحد أقصى 1 ميجابايت. تظهر نتيجة الرفع والفحص هنا."
                    : "PNG, JPEG, or WebP, up to 1 MB. Upload and security-scan results appear here."}
                </small>
                <button
                  disabled={
                    (pendingImageFileId ?? state.item.imageFileId) === null
                  }
                  onClick={onRemoveImage}
                  type="button"
                >
                  {ar ? "إلغاء تفعيل الصورة" : "Deactivate image"}
                </button>
              </section>
            ) : null}
            {!creating && canManagePrices ? (
              <section
                aria-labelledby="item-price-title"
                className="item-price-section"
              >
                <h2 id="item-price-title">
                  {currentPrice === null
                    ? ar
                      ? "إضافة سعر"
                      : "Add price"
                    : ar
                      ? "تعديل السعر"
                      : "Edit price"}
                </h2>
                {priceLoadState === "loading" ? (
                  <p role="status">
                    {ar ? "جارٍ تحميل السعر…" : "Loading price…"}
                  </p>
                ) : null}
                {priceLoadState === "error" ? (
                  <p role="alert">
                    {ar
                      ? "تعذر تحميل السعر الحالي بأمان. أعد تحميل الصفحة وحاول مرة أخرى."
                      : "The current price could not be loaded safely. Reload the page and try again."}
                  </p>
                ) : null}
                {priceLoadState === "multiple" ? (
                  <p role="alert">
                    {ar
                      ? "لهذا العنصر عدة أسعار حسب الفرع أو قناة البيع. استخدم «حفظ وتعديل الأسعار» لاختيار السعر الصحيح."
                      : "This item has multiple outlet or sales-channel prices. Use Save and edit prices to choose the correct price."}
                  </p>
                ) : null}
                {priceLoadState === "ready" ? (
                  <ItemPriceFields
                    key={
                      currentPrice === null
                        ? `new:${priceDefaults?.businessDate ?? ""}:${priceDefaults?.currency ?? ""}`
                        : `${currentPrice.id}:${String(currentPrice.version)}`
                    }
                    ar={ar}
                    currentPrice={currentPrice}
                    defaults={priceDefaults}
                    mutationState={priceState}
                    onSave={onSavePrice}
                  />
                ) : null}
              </section>
            ) : null}
            <section aria-labelledby="availability-title">
              <h2 id="availability-title">
                {ar ? "التوفر حسب الفرع" : "Availability by outlet"}
              </h2>
              <p>
                {state.related?.outletAvailabilityCount ?? 0} / {outlets.length}{" "}
                {ar ? "فروع متاحة" : "outlets available"}
              </p>
              {outlets.length === 0 ? (
                <p role="status">
                  {ar
                    ? "لا توجد فروع لهذه العلامة التجارية."
                    : "No outlets exist for this brand."}
                </p>
              ) : (
                <ul className="item-outlet-availability-list">
                  {outlets.map((outlet) => {
                    const availability = outletAvailability.find(
                      (entry) => entry.outletId === outlet.id,
                    );
                    const available = availability?.available === true;
                    const inactive = outlet.status !== "ACTIVE";
                    const outletKitchens = kitchens.filter(
                      (kitchen) =>
                        kitchen.outletId === outlet.id &&
                        kitchen.status === "ACTIVE",
                    );
                    const selectedKitchenId =
                      selectedOutletKitchens[outlet.id] ?? "";
                    return (
                      <li key={outlet.id}>
                        <div>
                          <strong>{outlet.name[locale]}</strong>
                          <span className="status-badge">
                            {available
                              ? ar
                                ? "متاح"
                                : "Available"
                              : ar
                                ? "غير متاح"
                                : "Unavailable"}
                          </span>
                          {inactive ? (
                            <span>
                              {ar ? "فرع غير نشط" : "Inactive outlet"}
                            </span>
                          ) : null}
                        </div>
                        <label>
                          {ar ? "المطبخ" : "Kitchen"}
                          <select
                            disabled={
                              !canManageAvailability ||
                              inactive ||
                              outletKitchens.length === 0
                            }
                            name={`outletKitchen:${outlet.id}`}
                            onChange={(event) => {
                              const kitchenId = event.currentTarget.value;
                              setSelectedOutletKitchens((current) => ({
                                ...current,
                                [outlet.id]: kitchenId,
                              }));
                            }}
                            value={selectedKitchenId}
                          >
                            <option value="">
                              {outletKitchens.length === 0
                                ? ar
                                  ? "لا يوجد مطبخ نشط"
                                  : "No active kitchen"
                                : ar
                                  ? "اختر المطبخ"
                                  : "Select a kitchen"}
                            </option>
                            {outletKitchens.map((kitchen) => (
                              <option key={kitchen.id} value={kitchen.id}>
                                {kitchen.name[locale]} ({kitchen.routingKey})
                              </option>
                            ))}
                          </select>
                        </label>
                        <button
                          disabled={
                            !canManageAvailability ||
                            onSetOutletAvailability === undefined ||
                            inactive ||
                            (!available && selectedKitchenId === "")
                          }
                          onClick={() => {
                            if (available) {
                              setSelectedOutletKitchens((current) => ({
                                ...current,
                                [outlet.id]: "",
                              }));
                              onSetOutletAvailability?.(outlet.id, false, null);
                              return;
                            }
                            onSetOutletAvailability?.(
                              outlet.id,
                              true,
                              selectedKitchenId,
                            );
                          }}
                          type="button"
                        >
                          {available
                            ? ar
                              ? "إزالة التوفر"
                              : "Remove availability"
                            : ar
                              ? "إضافة التوفر"
                              : "Add availability"}
                        </button>
                      </li>
                    );
                  })}
                </ul>
              )}
              <button
                className="item-clarify-action"
                disabled={!state.canSave}
                type="button"
              >
                {ar ? "توضيح العنصر" : "Clarify item"}
              </button>
            </section>
            <section aria-labelledby="lifecycle-title">
              <h2 id="lifecycle-title">{ar ? "دورة الحياة" : "Lifecycle"}</h2>
              {creating ? null : state.item.status === "ACTIVE" ? (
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
                  ? "تعرض هذه المعاينة الإسقاط الآمن الذي أنشأه الخادم، ولا تنشر العنصر."
                  : "This preview displays the server-built safe projection and does not publish the item."}
              </p>
              <button
                disabled={
                  creating ||
                  !state.canSave ||
                  onPreview === undefined ||
                  previewState.kind === "loading"
                }
                onClick={onPreview}
                type="button"
              >
                {previewState.kind === "loading"
                  ? ar
                    ? "جارٍ تحميل المعاينة"
                    : "Loading preview"
                  : ar
                    ? "معاينة إسقاط الخادم"
                    : "Preview server projection"}
              </button>
              {previewState.kind === "error" ? (
                <p role="alert">
                  {ar
                    ? "تعذر تحميل المعاينة الآمنة."
                    : "The safe preview could not be loaded."}
                </p>
              ) : null}
              {previewState.kind === "success" ? (
                <article data-testid="server-item-preview">
                  <h3>{previewState.preview.name}</h3>
                  <p>{previewState.preview.description}</p>
                  {previewState.preview.imageUrl ? (
                    <img alt="" src={previewState.preview.imageUrl} />
                  ) : null}
                  <dl>
                    <div>
                      <dt>{ar ? "الأسعار" : "Prices"}</dt>
                      <dd>{previewState.preview.priceCount}</dd>
                    </div>
                    <div>
                      <dt>{ar ? "مجموعات التعديل" : "Modifier groups"}</dt>
                      <dd>{previewState.preview.modifierGroupCount}</dd>
                    </div>
                    <div>
                      <dt>{ar ? "المواصفات" : "Specifications"}</dt>
                      <dd>{previewState.preview.specificationCount}</dd>
                    </div>
                    <div>
                      <dt>{ar ? "التوفر" : "Availability"}</dt>
                      <dd>{previewState.preview.availabilityCount}</dd>
                    </div>
                  </dl>
                </article>
              ) : null}
            </section>
          </form>
          {optionsEditor}
          {state.canSave ? (
            <div className="item-editor-save-actions">
              <button
                disabled={onSave === undefined || saving}
                form="item-editor-form"
                type="submit"
              >
                {saving
                  ? ar
                    ? "جارٍ الحفظ…"
                    : "Saving…"
                  : creating
                    ? ar
                      ? "إنشاء العنصر"
                      : "Create item"
                    : ar
                      ? "حفظ التغييرات"
                      : "Save changes"}
              </button>
              <button
                disabled={onSave === undefined || !canManagePrices || saving}
                form="item-editor-form"
                name="saveDestination"
                type="submit"
                value="prices"
              >
                {creating
                  ? ar
                    ? "إنشاء العنصر وتعديل الأسعار"
                    : "Create item and edit prices"
                  : ar
                    ? "حفظ وتعديل الأسعار"
                    : "Save and edit prices"}
              </button>
              {!canManagePrices ? (
                <small role="note">
                  {ar
                    ? "يتطلب تعديل الأسعار صلاحية إدارة أسعار القائمة."
                    : "Editing prices requires the menu price management permission."}
                </small>
              ) : null}
              {saveFeedback?.kind === "success" ? (
                <Toast message={saveFeedback.message} />
              ) : saveFeedback?.kind === "error" ? (
                <InlineAlert title={ar ? "فشل الحفظ" : "Save failed"}>
                  {saveFeedback.message}
                </InlineAlert>
              ) : null}
            </div>
          ) : (
            <p role="note">
              {ar ? "لديك صلاحية العرض فقط." : "You have read-only access."}
            </p>
          )}
        </>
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
