import { useState, type SyntheticEvent } from "react";

export interface ModifierGroupDraft {
  readonly nameEn: string;
  readonly nameAr: string;
  readonly required: boolean;
  readonly minSelections: number;
  readonly maxSelections: number;
  readonly options?: readonly ModifierOptionDraft[];
}

export interface ModifierOptionDraft {
  readonly nameEn: string;
  readonly nameAr: string;
  readonly priceDelta: string;
  readonly sortOrder?: number;
  readonly defaultOption?: boolean;
}

function validDecimal(value: string): boolean {
  if (value.length === 0 || value.length > 24) return false;
  const unsigned = value.startsWith("-") ? value.slice(1) : value;
  const [integer, fraction, extra] = unsigned.split(".");
  const digits = (part: string) =>
    part.length > 0 &&
    Array.from(part).every((character) => character >= "0" && character <= "9");
  return (
    extra === undefined &&
    integer !== undefined &&
    digits(integer) &&
    (integer === "0" || !integer.startsWith("0")) &&
    (fraction === undefined || (digits(fraction) && fraction.length <= 4))
  );
}

export function ModifierGroupForm(props: {
  readonly locale: "ar" | "en";
  readonly title: string;
  readonly initial?: ModifierGroupDraft | undefined;
  readonly submitting: boolean;
  readonly includeOptionList?: boolean;
  readonly onCancel: () => void;
  readonly onSubmit: (draft: ModifierGroupDraft) => Promise<boolean>;
}) {
  const ar = props.locale === "ar";
  const [nameEn, setNameEn] = useState(props.initial?.nameEn ?? "");
  const [nameAr, setNameAr] = useState(props.initial?.nameAr ?? "");
  const [required, setRequired] = useState(props.initial?.required ?? false);
  const [minimum, setMinimum] = useState(props.initial?.minSelections ?? 0);
  const [maximum, setMaximum] = useState(props.initial?.maxSelections ?? 1);
  const [error, setError] = useState("");
  const [options, setOptions] = useState<readonly ModifierOptionDraft[]>([]);

  const updateOption = (
    index: number,
    field: "nameEn" | "nameAr" | "priceDelta",
    value: string,
  ) => {
    setOptions((current) =>
      current.map((option, optionIndex) =>
        optionIndex === index ? { ...option, [field]: value } : option,
      ),
    );
  };

  const submit = async (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!nameEn.trim() || !nameAr.trim()) {
      setError(
        ar ? "أدخل الاسم باللغتين." : "Enter both English and Arabic names.",
      );
      return;
    }
    if (
      !Number.isInteger(minimum) ||
      !Number.isInteger(maximum) ||
      minimum < 0 ||
      maximum < 1 ||
      minimum > maximum
    ) {
      setError(
        ar
          ? "تحقق من الحدين الأدنى والأقصى."
          : "Check the minimum and maximum selection limits.",
      );
      return;
    }
    if (required && minimum < 1) {
      setError(
        ar
          ? "يجب أن يكون الحد الأدنى 1 على الأقل للمجموعة المطلوبة."
          : "A required group must have a minimum of at least 1.",
      );
      return;
    }
    if (
      options.some(
        (option) =>
          !option.nameEn.trim() ||
          !option.nameAr.trim() ||
          !validDecimal(option.priceDelta.trim()),
      )
    ) {
      setError(
        ar
          ? "أدخل اسم كل خيار باللغتين وفرق سعر صالحاً."
          : "Enter every option in both languages with a valid price delta.",
      );
      return;
    }
    if (options.length > 0 && maximum > options.length) {
      setError(
        ar
          ? "لا يمكن أن يتجاوز الحد الأقصى عدد الخيارات النصية."
          : "Maximum selections cannot exceed the number of text options.",
      );
      return;
    }
    setError("");
    if (
      await props.onSubmit({
        nameEn: nameEn.trim(),
        nameAr: nameAr.trim(),
        required,
        minSelections: minimum,
        maxSelections: maximum,
        ...(props.includeOptionList
          ? {
              options: options.map((option) => ({
                nameEn: option.nameEn.trim(),
                nameAr: option.nameAr.trim(),
                priceDelta: option.priceDelta.trim(),
              })),
            }
          : {}),
      })
    )
      props.onCancel();
  };

  return (
    <section
      className="modifier-editor-panel"
      aria-labelledby="modifier-form-title"
    >
      <header>
        <div>
          <span className="modifier-eyebrow">
            {ar ? "إعداد المجموعة" : "GROUP SETUP"}
          </span>
          <h2 id="modifier-form-title">{props.title}</h2>
        </div>
        <button
          className="modifier-icon-button"
          type="button"
          onClick={props.onCancel}
          aria-label={ar ? "إغلاق" : "Close"}
        >
          ×
        </button>
      </header>
      <form
        className="modifier-editor-form"
        onSubmit={(event) => void submit(event)}
      >
        <label>
          {ar ? "الاسم بالإنجليزية" : "English name"}
          <input
            value={nameEn}
            onChange={(event) => {
              setNameEn(event.currentTarget.value);
            }}
          />
        </label>
        <label>
          {ar ? "الاسم بالعربية" : "Arabic name"}
          <input
            dir="rtl"
            value={nameAr}
            onChange={(event) => {
              setNameAr(event.currentTarget.value);
            }}
          />
        </label>
        <label>
          {ar ? "الحد الأدنى للاختيارات" : "Minimum selections"}
          <input
            min="0"
            step="1"
            type="number"
            value={minimum}
            onChange={(event) => {
              setMinimum(
                Number.isNaN(event.currentTarget.valueAsNumber)
                  ? 0
                  : event.currentTarget.valueAsNumber,
              );
            }}
          />
        </label>
        <label>
          {ar ? "الحد الأقصى للاختيارات" : "Maximum selections"}
          <input
            min="1"
            step="1"
            type="number"
            value={maximum}
            onChange={(event) => {
              setMaximum(
                Number.isNaN(event.currentTarget.valueAsNumber)
                  ? 1
                  : event.currentTarget.valueAsNumber,
              );
            }}
          />
        </label>
        <label className="modifier-check">
          <input
            checked={required}
            type="checkbox"
            onChange={(event) => {
              setRequired(event.currentTarget.checked);
            }}
          />
          <span>{ar ? "هذه المجموعة مطلوبة" : "This group is required"}</span>
        </label>
        {props.includeOptionList ? (
          <fieldset className="modifier-option-list">
            <legend>
              {ar ? "الخيارات النصية" : "Selectable text options"}
            </legend>
            <p>
              {ar
                ? "أنشئ تسميات واضحة يختار منها العميل، مثل قليل، متوسط، كثير. الأرقام أعلاه تحدد عدد الخيارات المسموح بها فقط."
                : "Create clear labels customers can select, such as Little, Medium, and A lot. The numbers above only control how many choices are allowed."}
            </p>
            {options.map((option, index) => (
              <div className="modifier-option-row" key={index}>
                <label>
                  {ar
                    ? `الخيار ${String(index + 1)} بالإنجليزية`
                    : `Option ${String(index + 1)} English`}
                  <input
                    value={option.nameEn}
                    onChange={(event) => {
                      updateOption(index, "nameEn", event.currentTarget.value);
                    }}
                  />
                </label>
                <label>
                  {ar
                    ? `الخيار ${String(index + 1)} بالعربية`
                    : `Option ${String(index + 1)} Arabic`}
                  <input
                    dir="rtl"
                    value={option.nameAr}
                    onChange={(event) => {
                      updateOption(index, "nameAr", event.currentTarget.value);
                    }}
                  />
                </label>
                <label>
                  {ar ? "فرق السعر" : "Price adjustment"}
                  <input
                    dir="ltr"
                    inputMode="decimal"
                    value={option.priceDelta}
                    onChange={(event) => {
                      updateOption(
                        index,
                        "priceDelta",
                        event.currentTarget.value,
                      );
                    }}
                  />
                </label>
                <button
                  type="button"
                  onClick={() => {
                    setOptions((current) =>
                      current.filter((_, optionIndex) => optionIndex !== index),
                    );
                  }}
                >
                  {ar ? "إزالة" : "Remove"}
                </button>
              </div>
            ))}
            <button
              type="button"
              onClick={() => {
                setOptions((current) => [
                  ...current,
                  { nameEn: "", nameAr: "", priceDelta: "0.0000" },
                ]);
              }}
            >
              {ar ? "إضافة خيار نصي" : "Add text option"}
            </button>
          </fieldset>
        ) : null}
        {error ? (
          <p className="modifier-form-error" role="alert">
            {error}
          </p>
        ) : null}
        <footer>
          <button type="button" onClick={props.onCancel}>
            {ar ? "إلغاء" : "Cancel"}
          </button>
          <button
            className="modifier-primary-action"
            disabled={props.submitting}
            type="submit"
          >
            {props.submitting
              ? ar
                ? "جارٍ الحفظ…"
                : "Saving…"
              : ar
                ? "حفظ المجموعة"
                : "Save group"}
          </button>
        </footer>
      </form>
    </section>
  );
}

export function ModifierOptionForm(props: {
  readonly locale: "ar" | "en";
  readonly title: string;
  readonly specification: boolean;
  readonly initial?: ModifierOptionDraft | undefined;
  readonly submitting: boolean;
  readonly onCancel: () => void;
  readonly onSubmit: (draft: ModifierOptionDraft) => Promise<boolean>;
}) {
  const ar = props.locale === "ar";
  const [nameEn, setNameEn] = useState(props.initial?.nameEn ?? "");
  const [nameAr, setNameAr] = useState(props.initial?.nameAr ?? "");
  const [priceDelta, setPriceDelta] = useState(
    props.initial?.priceDelta ?? "0.0000",
  );
  const [sortOrder, setSortOrder] = useState(props.initial?.sortOrder ?? 0);
  const [defaultOption, setDefaultOption] = useState(
    props.initial?.defaultOption ?? false,
  );
  const [error, setError] = useState("");

  const submit = async (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!nameEn.trim() || !nameAr.trim()) {
      setError(
        ar ? "أدخل الاسم باللغتين." : "Enter both English and Arabic names.",
      );
      return;
    }
    if (!validDecimal(priceDelta.trim())) {
      setError(
        ar
          ? "أدخل فرق سعر صالحاً حتى 4 منازل عشرية."
          : "Enter a valid price delta with up to 4 decimal places.",
      );
      return;
    }
    if (
      props.specification &&
      (!Number.isInteger(sortOrder) || sortOrder < 0)
    ) {
      setError(
        ar
          ? "يجب أن يكون الترتيب عدداً صحيحاً غير سالب."
          : "Sort order must be a non-negative whole number.",
      );
      return;
    }
    setError("");
    const draft: ModifierOptionDraft = {
      nameEn: nameEn.trim(),
      nameAr: nameAr.trim(),
      priceDelta: priceDelta.trim(),
      ...(props.specification ? { sortOrder, defaultOption } : {}),
    };
    if (await props.onSubmit(draft)) props.onCancel();
  };

  return (
    <section
      className="modifier-editor-panel"
      aria-labelledby="modifier-option-form-title"
    >
      <header>
        <div>
          <span className="modifier-eyebrow">
            {props.specification
              ? ar
                ? "خيار مواصفة"
                : "SPECIFICATION OPTION"
              : ar
                ? "خيار إضافة"
                : "MODIFIER OPTION"}
          </span>
          <h2 id="modifier-option-form-title">{props.title}</h2>
        </div>
        <button
          className="modifier-icon-button"
          type="button"
          onClick={props.onCancel}
          aria-label={ar ? "إغلاق" : "Close"}
        >
          ×
        </button>
      </header>
      <form
        className="modifier-editor-form"
        onSubmit={(event) => void submit(event)}
      >
        <label>
          {ar ? "الاسم بالإنجليزية" : "English name"}
          <input
            value={nameEn}
            onChange={(event) => {
              setNameEn(event.currentTarget.value);
            }}
          />
        </label>
        <label>
          {ar ? "الاسم بالعربية" : "Arabic name"}
          <input
            dir="rtl"
            value={nameAr}
            onChange={(event) => {
              setNameAr(event.currentTarget.value);
            }}
          />
        </label>
        <label>
          {ar ? "فرق السعر" : "Price delta"}
          <input
            dir="ltr"
            inputMode="decimal"
            placeholder="0.0000"
            value={priceDelta}
            onChange={(event) => {
              setPriceDelta(event.currentTarget.value);
            }}
          />
        </label>
        {props.specification ? (
          <label>
            {ar ? "ترتيب العرض" : "Display order"}
            <input
              min="0"
              step="1"
              type="number"
              value={sortOrder}
              onChange={(event) => {
                setSortOrder(event.currentTarget.valueAsNumber);
              }}
            />
          </label>
        ) : null}
        {props.specification ? (
          <label className="modifier-check">
            <input
              checked={defaultOption}
              type="checkbox"
              onChange={(event) => {
                setDefaultOption(event.currentTarget.checked);
              }}
            />
            <span>{ar ? "الخيار الافتراضي" : "Default option"}</span>
          </label>
        ) : null}
        {error ? (
          <p className="modifier-form-error" role="alert">
            {error}
          </p>
        ) : null}
        <footer>
          <button type="button" onClick={props.onCancel}>
            {ar ? "إلغاء" : "Cancel"}
          </button>
          <button
            className="modifier-primary-action"
            disabled={props.submitting}
            type="submit"
          >
            {props.submitting
              ? ar
                ? "جارٍ الحفظ…"
                : "Saving…"
              : ar
                ? "حفظ الخيار"
                : "Save option"}
          </button>
        </footer>
      </form>
    </section>
  );
}
