import { useState } from "react";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import type { CurrentScope } from "@shared/scope/current-scope";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import type { UtcInstant } from "@shared/api/adapters/date-time";
import { PageMeta } from "@shared/ui/PageMeta";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import type {
  HiringPostEditorState,
  HiringPostPreviewViewModel,
  JobQuestionInput,
  JobQuestionResponseType,
  JobQuestionViewModel,
} from "./model";
import { jobQuestionResponseTypes } from "./model";
import {
  normalizeJobQuestionInput,
  type JobQuestionValidationIssue,
} from "./question-validation";
import type { HiringJobType, HiringPostInput } from "./validation";
import { SpaLink } from "@shared/ui/SpaLink";
import { hiringJobTypeLabel } from "./job-type-label";

export function HiringPostEditorPage({
  locale,
  scope,
  jobId,
  state = { kind: "disabled" },
  onSave,
  onPublish,
  onClose,
  onArchive,
  onCreateQuestion,
  onUpdateQuestion,
  onReorderQuestions,
  onDeleteQuestion,
  questions = [],
  preview = null,
  brandOptions = [],
  saving = false,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly jobId: string;
  readonly state?: HiringPostEditorState;
  readonly onSave?: (input: HiringPostInput) => Promise<void>;
  readonly onPublish?: (() => Promise<unknown>) | undefined;
  readonly onClose?: (() => Promise<unknown>) | undefined;
  readonly onArchive?: (() => Promise<unknown>) | undefined;
  readonly onCreateQuestion?:
    ((input: JobQuestionInput) => void | Promise<void>) | undefined;
  readonly onUpdateQuestion?:
    ((question: JobQuestionViewModel) => void | Promise<void>) | undefined;
  readonly onReorderQuestions?:
    ((questionIds: readonly string[]) => void | Promise<void>) | undefined;
  readonly onDeleteQuestion?:
    ((questionId: string, version: number) => void | Promise<void>) | undefined;
  readonly questions?: readonly JobQuestionViewModel[] | undefined;
  readonly preview?: HiringPostPreviewViewModel | null;
  readonly brandOptions?: readonly Readonly<{
    id: string;
    name: Readonly<{ en: string; ar: string }>;
    status: string;
  }>[];
  readonly saving?: boolean;
}) {
  const ar = locale === "ar";
  const [editingQuestionId, setEditingQuestionId] = useState<string | null>(
    null,
  );
  void scope;
  return (
    <section aria-labelledby="hiring-post-title" className="hiring-post-page">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "التوظيف", "إعلانات الوظائف", "تعديل"]
            : ["Home", "Recruitment", "Job posts", "Edit"]
        }
        title={ar ? "تعديل إعلان وظيفي" : "Edit hiring post"}
      />
      <header className="hiring-post-header">
        <div className="hiring-post-header__copy">
          <span>{ar ? "مساحة التوظيف" : "Recruitment workspace"}</span>
          <h1 id="hiring-post-title">
            {ar ? "تعديل إعلان وظيفي" : "Edit hiring post"}
          </h1>
          <bdi className="hiring-post-id">{jobId}</bdi>
        </div>
        <div className="hiring-post-header__actions">
          <nav aria-label={ar ? "روابط إعلانات الوظائف" : "Job post links"}>
            <SpaLink href="/recruitment/jobs">
              {ar ? "كل الإعلانات" : "All job posts"}
            </SpaLink>
            <SpaLink href="/recruitment/jobs/new">
              {ar ? "إعلان جديد" : "New job post"}
            </SpaLink>
          </nav>
          <div className="hiring-post-lifecycle-actions">
            {onPublish !== undefined ? (
              <button
                onClick={() => {
                  void onPublish();
                }}
                type="button"
              >
                {ar ? "نشر" : "Publish"}
              </button>
            ) : null}
            {onClose !== undefined ? (
              <button
                onClick={() => {
                  void onClose();
                }}
                type="button"
              >
                {ar ? "إغلاق" : "Close"}
              </button>
            ) : null}
            {onArchive !== undefined ? (
              <button
                onClick={() => {
                  void onArchive();
                }}
                type="button"
              >
                {ar ? "أرشفة" : "Archive"}
              </button>
            ) : null}
          </div>
        </div>
      </header>
      <div
        className={`hiring-post-layout${preview === null ? " hiring-post-layout--single" : ""}`}
      >
        <section
          aria-busy={
            state.kind === "loading" || state.kind === "submitting" || saving
          }
          className="hiring-post-state"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <header className="hiring-post-content-header">
            <span
              aria-hidden="true"
              className="hiring-post-content-header__icon"
            >
              <svg focusable="false" viewBox="0 0 24 24">
                <path d="M7 3.75h7.25L18.5 8v12.25H7z" />
                <path d="M14 3.75V8h4.25M10 12h5.5M10 15.5h5.5" />
              </svg>
            </span>
            <div>
              <h2>{message(state.kind, ar)}</h2>
              {state.kind === "success" ? (
                <p>
                  {ar
                    ? "حرّر تفاصيل الإعلان ومواعيده ومحتواه باللغتين."
                    : "Edit the post details, application window, and bilingual content."}
                </p>
              ) : null}
            </div>
          </header>
          {state.kind === "success" ? (
            <form
              className="hiring-post-form"
              onSubmit={(event) => {
                event.preventDefault();
                const data = new FormData(event.currentTarget);
                const brandId = formNullableText(data, "brandId");
                const retainsNestedScope = brandId === state.job.brandId;
                void onSave?.({
                  titleEn: formText(data, "titleEn"),
                  titleAr: formText(data, "titleAr"),
                  descriptionEn: formText(data, "descriptionEn"),
                  descriptionAr: formText(data, "descriptionAr"),
                  requirementsEn: formText(data, "requirementsEn"),
                  requirementsAr: formText(data, "requirementsAr"),
                  jobType: formJobType(data, state.job.jobType),
                  brandId,
                  departmentId: retainsNestedScope
                    ? state.job.departmentId
                    : null,
                  outletId: retainsNestedScope ? state.job.outletId : null,
                  applicationsOpenAt: new Date(
                    formText(data, "applicationsOpenAt"),
                  ).toISOString(),
                  applicationsCloseAt: new Date(
                    formText(data, "applicationsCloseAt"),
                  ).toISOString(),
                  version: state.job.version,
                });
              }}
            >
              <section
                aria-labelledby="hiring-post-bilingual-title"
                className="bilingual-field-group"
              >
                <h3
                  className="bilingual-field-group__title"
                  id="hiring-post-bilingual-title"
                >
                  {ar ? "المحتوى ثنائي اللغة" : "Bilingual content"}
                </h3>
                <div className="bilingual-field">
                  <label htmlFor="job-title-ar">العنوان بالعربية</label>
                  <input
                    defaultValue={state.job.title.ar}
                    dir="rtl"
                    id="job-title-ar"
                    name="titleAr"
                    readOnly={!state.canSave}
                    required
                  />
                  <label htmlFor="job-description-ar">الوصف بالعربية</label>
                  <textarea
                    defaultValue={state.job.description.ar}
                    dir="rtl"
                    id="job-description-ar"
                    name="descriptionAr"
                    readOnly={!state.canSave}
                    required
                  />
                  <label htmlFor="job-requirements-ar">
                    المتطلبات بالعربية
                  </label>
                  <textarea
                    defaultValue={state.job.requirements.ar}
                    dir="rtl"
                    id="job-requirements-ar"
                    name="requirementsAr"
                    readOnly={!state.canSave}
                    required
                  />
                </div>
                <div className="bilingual-field">
                  <label htmlFor="job-title-en">English title</label>
                  <input
                    defaultValue={state.job.title.en}
                    dir="ltr"
                    id="job-title-en"
                    name="titleEn"
                    readOnly={!state.canSave}
                    required
                  />
                  <label htmlFor="job-description-en">
                    English description
                  </label>
                  <textarea
                    defaultValue={state.job.description.en}
                    dir="ltr"
                    id="job-description-en"
                    name="descriptionEn"
                    readOnly={!state.canSave}
                    required
                  />
                  <label htmlFor="job-requirements-en">
                    English requirements
                  </label>
                  <textarea
                    defaultValue={state.job.requirements.en}
                    dir="ltr"
                    id="job-requirements-en"
                    name="requirementsEn"
                    readOnly={!state.canSave}
                    required
                  />
                </div>
              </section>
              <div className="hiring-post-classification">
                <label className="hiring-post-field" htmlFor="job-brand">
                  <span>{ar ? "العلامة التجارية" : "Brand"}</span>
                  <select
                    defaultValue={state.job.brandId ?? ""}
                    disabled={!state.canSave}
                    id="job-brand"
                    name="brandId"
                  >
                    <option value="">
                      {ar ? "على مستوى الشركة" : "Company-wide"}
                    </option>
                    {brandOptions.map((brand) => (
                      <option
                        disabled={brand.status !== "ACTIVE"}
                        key={brand.id}
                        value={brand.id}
                      >
                        {brand.name[locale]}
                      </option>
                    ))}
                  </select>
                </label>
                <label className="hiring-post-field" htmlFor="job-type">
                  <span>{ar ? "نوع الوظيفة" : "Job type"}</span>
                  <select
                    defaultValue={state.job.jobType}
                    disabled={!state.canSave}
                    id="job-type"
                    name="jobType"
                  >
                    {(
                      [
                        "FULL_TIME",
                        "PART_TIME",
                        "CONTRACT",
                        "INTERNSHIP",
                        "TEMPORARY",
                      ] as const
                    ).map((jobType) => (
                      <option key={jobType} value={jobType}>
                        {hiringJobTypeLabel(jobType, locale)}
                      </option>
                    ))}
                  </select>
                </label>
              </div>
              <div className="hiring-post-dates">
                <label
                  className="hiring-post-field"
                  htmlFor="job-applications-open-at"
                >
                  <span>
                    {ar ? "بدء استقبال الطلبات" : "Applications open"}
                  </span>
                  <input
                    defaultValue={localDateTime(state.job.applicationsOpenAt)}
                    id="job-applications-open-at"
                    name="applicationsOpenAt"
                    type="datetime-local"
                    required
                  />
                </label>
                <label
                  className="hiring-post-field"
                  htmlFor="job-applications-close-at"
                >
                  <span>
                    {ar ? "انتهاء استقبال الطلبات" : "Applications close"}
                  </span>
                  <input
                    defaultValue={localDateTime(state.job.applicationsCloseAt)}
                    id="job-applications-close-at"
                    name="applicationsCloseAt"
                    type="datetime-local"
                    required
                  />
                </label>
              </div>
              <dl className="hiring-post-scope">
                <div>
                  <dt>{ar ? "العلامة" : "Brand"}</dt>
                  <dd>
                    <bdi>{state.job.brandId ?? "—"}</bdi>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "القسم" : "Department"}</dt>
                  <dd>
                    <bdi>{state.job.departmentId ?? "—"}</bdi>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "الفرع" : "Outlet"}</dt>
                  <dd>
                    <bdi>{state.job.outletId ?? "—"}</bdi>
                  </dd>
                </div>
              </dl>
              <dl className="hiring-post-lifecycle">
                <div>
                  <dt>{ar ? "نوع الوظيفة" : "Job type"}</dt>
                  <dd>
                    <bdi>{hiringJobTypeLabel(state.job.jobType, locale)}</bdi>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "الحالة" : "Status"}</dt>
                  <dd>
                    <bdi>{operationalValueLabel(state.job.status, ar)}</bdi>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "تاريخ النشر" : "Published"}</dt>
                  <dd>{displayInstant(state.job.publishedAt, locale)}</dd>
                </div>
                <div>
                  <dt>{ar ? "تاريخ الإغلاق" : "Closed"}</dt>
                  <dd>{displayInstant(state.job.closedAt, locale)}</dd>
                </div>
              </dl>
              <button
                disabled={!state.canSave || onSave === undefined || saving}
                type="submit"
              >
                {saving
                  ? ar
                    ? "جارٍ حفظ الإعلان"
                    : "Saving hiring post"
                  : ar
                    ? "حفظ المحتوى"
                    : "Save content"}
              </button>
            </form>
          ) : null}
          {state.kind === "success" ? (
            <section
              aria-labelledby="job-questions-title"
              className="hiring-post-questions"
            >
              <h3 id="job-questions-title">
                {ar ? "أسئلة التقديم" : "Application questions"}
              </h3>
              {questions.length === 0 ? (
                <p>{ar ? "لا توجد أسئلة" : "No questions"}</p>
              ) : (
                <ul>
                  {questions.map((question, index) => (
                    <li key={question.id}>
                      {editingQuestionId === question.id &&
                      onUpdateQuestion !== undefined ? (
                        <JobQuestionForm
                          initial={question}
                          locale={locale}
                          onCancel={() => {
                            setEditingQuestionId(null);
                          }}
                          onSubmit={async (input) => {
                            await onUpdateQuestion({ ...question, ...input });
                            setEditingQuestionId(null);
                          }}
                          submitLabel={ar ? "حفظ السؤال" : "Save question"}
                        />
                      ) : (
                        <>
                          <div className="hiring-post-question-summary">
                            <strong>
                              {display(
                                ar ? question.promptAr : question.promptEn,
                              )}
                            </strong>
                            <span>{question.responseType}</span>
                            <span>
                              {question.required
                                ? ar
                                  ? "إلزامي"
                                  : "Required"
                                : ar
                                  ? "اختياري"
                                  : "Optional"}
                            </span>
                            {question.options.length > 0 ? (
                              <span>
                                {ar
                                  ? `${String(question.options.length)} خيارات`
                                  : `${String(question.options.length)} options`}
                              </span>
                            ) : null}
                          </div>
                          <div className="hiring-post-question-actions">
                            {onUpdateQuestion ? (
                              <button
                                onClick={() => {
                                  setEditingQuestionId(question.id);
                                }}
                                type="button"
                              >
                                {ar ? "تعديل" : "Edit"}
                              </button>
                            ) : null}
                            {onReorderQuestions && index > 0 ? (
                              <button
                                onClick={() => {
                                  const ids = questions.map((item) => item.id);
                                  const prior = ids[index - 1];
                                  const current = ids[index];
                                  if (
                                    prior !== undefined &&
                                    current !== undefined
                                  ) {
                                    ids[index - 1] = current;
                                    ids[index] = prior;
                                    void onReorderQuestions(ids);
                                  }
                                }}
                                type="button"
                              >
                                {ar ? "لأعلى" : "Move up"}
                              </button>
                            ) : null}
                            {onDeleteQuestion ? (
                              <button
                                onClick={() => {
                                  void (async () => {
                                    if (
                                      await requestConfirmation(
                                        ar ? "حذف السؤال؟" : "Delete question?",
                                      )
                                    )
                                      await onDeleteQuestion(
                                        question.id,
                                        question.version,
                                      );
                                  })();
                                }}
                                type="button"
                              >
                                {ar ? "حذف" : "Delete"}
                              </button>
                            ) : null}
                          </div>
                        </>
                      )}
                    </li>
                  ))}
                </ul>
              )}
              {onCreateQuestion ? (
                <JobQuestionForm
                  locale={locale}
                  onSubmit={onCreateQuestion}
                  resetAfterSubmit
                  submitLabel={ar ? "إضافة سؤال" : "Add question"}
                />
              ) : null}
            </section>
          ) : state.kind === "disabled" ? (
            <p>
              {ar
                ? "لا يتم تحميل إعلان التوظيف حتى اكتمال عقد الجلسة وتفعيل الوحدة."
                : "The hiring post is not loaded until the session contract and module activation are complete."}
            </p>
          ) : null}
        </section>
        {preview !== null ? (
          <aside className="hiring-post-preview-panel">
            <section
              aria-labelledby="hiring-preview-title"
              className="hiring-post-preview"
            >
              <h3 id="hiring-preview-title">
                {ar
                  ? "معاينة إدارية غير منشورة"
                  : "Management preview — not public"}
              </h3>
              <article>
                <h4>{preview.title}</h4>
                <p>{preview.description}</p>
                <h5>{ar ? "المتطلبات" : "Requirements"}</h5>
                <p>{preview.requirements}</p>
                {preview.questions.map((question) => (
                  <section key={question.id}>
                    <h6>{question.prompt}</h6>
                    <p>
                      {question.responseType}
                      {question.required ? " • required" : ""}
                    </p>
                    {question.options.length > 0 ? (
                      <ul>
                        {question.options.map((option) => (
                          <li key={option}>{option}</li>
                        ))}
                      </ul>
                    ) : null}
                  </section>
                ))}
              </article>
            </section>
          </aside>
        ) : null}
      </div>
    </section>
  );
}

function JobQuestionForm({
  initial,
  locale,
  onCancel,
  onSubmit,
  resetAfterSubmit = false,
  submitLabel,
}: {
  readonly initial?: JobQuestionInput;
  readonly locale: "ar" | "en";
  readonly onCancel?: () => void;
  readonly onSubmit: (input: JobQuestionInput) => void | Promise<void>;
  readonly resetAfterSubmit?: boolean;
  readonly submitLabel: string;
}) {
  const ar = locale === "ar";
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<
    JobQuestionValidationIssue | "save-failed" | null
  >(null);
  return (
    <form
      className="hiring-post-question-form"
      onSubmit={(event) => {
        event.preventDefault();
        if (submitting) return;
        const form = event.currentTarget;
        const data = new FormData(form);
        const responseType = formQuestionResponseType(data);
        const normalized = normalizeJobQuestionInput({
          promptEn: formText(data, "promptEn"),
          promptAr: formText(data, "promptAr"),
          responseType,
          required: data.get("required") === "on",
          options: formText(data, "options").split("\n"),
        });
        if (!normalized.ok) {
          setError(normalized.issue);
          return;
        }
        setError(null);
        setSubmitting(true);
        void Promise.resolve(onSubmit(normalized.value))
          .then(() => {
            if (resetAfterSubmit) form.reset();
          })
          .catch(() => {
            setError("save-failed");
          })
          .finally(() => {
            setSubmitting(false);
          });
      }}
    >
      <label>
        {ar ? "السؤال بالعربية" : "Arabic prompt"}
        <input
          defaultValue={initial?.promptAr ?? ""}
          dir="rtl"
          maxLength={1000}
          name="promptAr"
          required
        />
      </label>
      <label>
        {ar ? "السؤال بالإنجليزية" : "English prompt"}
        <input
          defaultValue={initial?.promptEn ?? ""}
          dir="ltr"
          maxLength={1000}
          name="promptEn"
          required
        />
      </label>
      <label>
        {ar ? "نوع الإجابة" : "Response type"}
        <select
          defaultValue={initial?.responseType ?? "LONG_TEXT"}
          name="responseType"
        >
          {jobQuestionResponseTypes.map((responseType) => (
            <option key={responseType} value={responseType}>
              {responseType}
            </option>
          ))}
        </select>
      </label>
      <label>
        {ar ? "الخيارات، خيار في كل سطر" : "Options, one per line"}
        <textarea
          defaultValue={initial?.options.join("\n") ?? ""}
          name="options"
        />
      </label>
      <label>
        <input
          defaultChecked={initial?.required ?? false}
          name="required"
          type="checkbox"
        />
        {ar ? "إلزامي" : "Required"}
      </label>
      {error !== null ? (
        <p role="alert">{questionErrorMessage(error, ar)}</p>
      ) : null}
      <div className="hiring-post-question-form__actions">
        <button disabled={submitting} type="submit">
          {submitting ? (ar ? "جارٍ الحفظ" : "Saving") : submitLabel}
        </button>
        {onCancel ? (
          <button disabled={submitting} onClick={onCancel} type="button">
            {ar ? "إلغاء" : "Cancel"}
          </button>
        ) : null}
      </div>
    </form>
  );
}

function formQuestionResponseType(data: FormData): JobQuestionResponseType {
  const value = formText(data, "responseType");
  return jobQuestionResponseTypes.includes(value as JobQuestionResponseType)
    ? (value as JobQuestionResponseType)
    : "LONG_TEXT";
}

function questionErrorMessage(
  issue: JobQuestionValidationIssue | "save-failed",
  ar: boolean,
): string {
  const messages = {
    "prompt-required": [
      "أدخل السؤال باللغتين.",
      "Enter the question in both languages.",
    ],
    "prompt-too-long": [
      "نص السؤال طويل جدًا.",
      "The question prompt is too long.",
    ],
    "option-too-long": [
      "أحد الخيارات طويل جدًا.",
      "One of the options is too long.",
    ],
    "too-many-options": [
      "عدد الخيارات أكبر من المسموح.",
      "There are too many options.",
    ],
    "choice-options-required": [
      "أضف خيارين مختلفين على الأقل لسؤال الاختيار.",
      "Add at least two distinct options for a choice question.",
    ],
    "options-not-allowed": [
      "الخيارات متاحة فقط لأسئلة الاختيار.",
      "Options are only allowed for choice questions.",
    ],
    "save-failed": [
      "تعذر حفظ السؤال. راجع البيانات وحاول مرة أخرى.",
      "The question could not be saved. Review the data and try again.",
    ],
  } as const;
  return messages[issue][ar ? 0 : 1];
}

function displayInstant(value: UtcInstant | null, locale: "ar" | "en") {
  return value === null ? "—" : formatRiyadhInstant(value, locale);
}

function message(kind: HiringPostEditorState["kind"], ar: boolean) {
  const messages = {
    loading: ["جارٍ تحميل الإعلان", "Loading hiring post"],
    empty: ["لا يوجد إعلان", "No hiring post"],
    "filtered-empty": ["لا توجد نتيجة مطابقة", "No matching hiring post"],
    "permission-limited": [
      "الوصول غير متاح",
      "Hiring-post access is unavailable",
    ],
    validation: ["تعذر التحقق من الإعلان", "Hiring-post validation failed"],
    conflict: ["تغير الإعلان على الخادم", "Hiring post changed on the server"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة التوظيف غير متاحة",
      "Recruitment service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: [
      "محرر إعلان التوظيف غير متاح",
      "Hiring Post Editor is unavailable",
    ],
    submitting: ["جارٍ حفظ الإعلان", "Saving hiring post"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    success: ["محتوى الإعلان", "Hiring-post content"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: HiringPostEditorState["kind"]) {
  return [
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}

export default HiringPostEditorPage;

function formText(data: FormData, key: string): string {
  const value = data.get(key);
  return typeof value === "string" ? value : "";
}

function formNullableText(data: FormData, key: string): string | null {
  const value = formText(data, key).trim();
  return value === "" ? null : value;
}

function formJobType(data: FormData, fallback: HiringJobType): HiringJobType {
  const value = data.get("jobType");
  return typeof value === "string" &&
    ["FULL_TIME", "PART_TIME", "CONTRACT", "INTERNSHIP", "TEMPORARY"].includes(
      value,
    )
    ? (value as HiringJobType)
    : fallback;
}

function display(value: unknown, fallback = ""): string {
  return typeof value === "string" || typeof value === "number"
    ? String(value)
    : fallback;
}

function localDateTime(value: UtcInstant): string {
  return new Date(value).toISOString().slice(0, 16);
}
