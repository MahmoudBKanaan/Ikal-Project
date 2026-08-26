import {
  requestConfirmation,
  requestTextInput,
} from "@shared/ui/confirmation-flow";
import type { CurrentScope } from "@shared/scope/current-scope";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import type { UtcInstant } from "@shared/api/adapters/date-time";
import { PageMeta } from "@shared/ui/PageMeta";
import type {
  HiringPostEditorState,
  HiringPostPreviewViewModel,
  JobQuestionViewModel,
} from "./model";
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
    | ((input: {
        promptEn: string;
        promptAr: string;
        responseType: string;
        required: boolean;
        options: readonly string[];
      }) => Promise<void>)
    | undefined;
  readonly onUpdateQuestion?:
    | ((question: Readonly<Record<string, unknown>>) => Promise<void>)
    | undefined;
  readonly onReorderQuestions?:
    ((questionIds: readonly string[]) => Promise<void>) | undefined;
  readonly onDeleteQuestion?:
    ((questionId: string, version: number) => Promise<void>) | undefined;
  readonly questions?: readonly JobQuestionViewModel[];
  readonly preview?: HiringPostPreviewViewModel | null;
}) {
  const ar = locale === "ar";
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
      <h1 id="hiring-post-title">
        {ar ? "تعديل إعلان وظيفي" : "Edit hiring post"}
      </h1>
      <bdi className="hiring-post-id">{jobId}</bdi>
      {onPublish !== undefined ? (
        <button onClick={async () => void onPublish()} type="button">
          {ar ? "نشر" : "Publish"}
        </button>
      ) : null}
      {onClose !== undefined ? (
        <button onClick={async () => void onClose()} type="button">
          {ar ? "إغلاق" : "Close"}
        </button>
      ) : null}
      {onArchive !== undefined ? (
        <button onClick={async () => void onArchive()} type="button">
          {ar ? "أرشفة" : "Archive"}
        </button>
      ) : null}
      <div className="hiring-post-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="hiring-post-state"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{message(state.kind, ar)}</h2>
          {state.kind === "success" ? (
            <form
              className="hiring-post-form"
              onSubmit={(event) => {
                event.preventDefault();
                const data = new FormData(event.currentTarget);
                void onSave?.({
                  titleEn: formText(data, "titleEn"),
                  titleAr: formText(data, "titleAr"),
                  descriptionEn: formText(data, "descriptionEn"),
                  descriptionAr: formText(data, "descriptionAr"),
                  requirementsEn: formText(data, "requirementsEn"),
                  requirementsAr: formText(data, "requirementsAr"),
                  jobType: formJobType(data, state.job.jobType),
                  brandId: state.job.brandId,
                  departmentId: state.job.departmentId,
                  outletId: state.job.outletId,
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
              <fieldset className="bilingual-field-group">
                <legend>
                  {ar ? "المحتوى ثنائي اللغة" : "Bilingual content"}
                </legend>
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
              </fieldset>
              <label htmlFor="job-type">
                {ar ? "نوع الوظيفة" : "Job type"}
              </label>
              <select
                defaultValue={state.job.jobType}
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
              <div className="hiring-post-dates">
                <label htmlFor="job-applications-open-at">
                  {ar ? "بدء استقبال الطلبات" : "Applications open"}
                </label>
                <input
                  defaultValue={localDateTime(state.job.applicationsOpenAt)}
                  id="job-applications-open-at"
                  name="applicationsOpenAt"
                  type="datetime-local"
                  required
                />
                <label htmlFor="job-applications-close-at">
                  {ar ? "انتهاء استقبال الطلبات" : "Applications close"}
                </label>
                <input
                  defaultValue={localDateTime(state.job.applicationsCloseAt)}
                  id="job-applications-close-at"
                  name="applicationsCloseAt"
                  type="datetime-local"
                  required
                />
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
                    <bdi>{state.job.status}</bdi>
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
                disabled={!state.canSave || onSave === undefined}
                type="submit"
              >
                {ar ? "حفظ المحتوى" : "Save content"}
              </button>
            </form>
          ) : null}
          {state.kind === "success" ? (
            <section aria-labelledby="job-questions-title">
              <h3 id="job-questions-title">
                {ar ? "أسئلة التقديم" : "Application questions"}
              </h3>
              {questions.length === 0 ? (
                <p>{ar ? "لا توجد أسئلة" : "No questions"}</p>
              ) : (
                <ul>
                  {questions.map((question, index) => (
                    <li key={question.id}>
                      {display(ar ? question.promptAr : question.promptEn)}
                      {onUpdateQuestion ? (
                        <button
                          onClick={async () => {
                            const prompt = await requestTextInput(
                              ar ? "نص السؤال" : "Question prompt",
                              display(
                                ar ? question.promptAr : question.promptEn,
                              ),
                            );
                            if (prompt === null || prompt.trim() === "") return;
                            void onUpdateQuestion({
                              ...question,
                              promptEn: prompt.trim(),
                              promptAr: prompt.trim(),
                              responseType: question.responseType,
                              required: question.required,
                              options: question.options,
                              sortOrder: question.sortOrder,
                              version: question.version,
                            });
                          }}
                          type="button"
                        >
                          {ar ? "تعديل" : "Edit"}
                        </button>
                      ) : null}
                      {onReorderQuestions && index > 0 ? (
                        <button
                          onClick={async () => {
                            const ids = questions.map((item) => item.id);
                            const prior = ids[index - 1];
                            const current = ids[index];
                            if (prior !== undefined && current !== undefined) {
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
                          onClick={async () => {
                            if (
                              await requestConfirmation(
                                ar ? "حذف السؤال؟" : "Delete question?",
                              )
                            )
                              await onDeleteQuestion(
                                question.id,
                                question.version,
                              );
                          }}
                          type="button"
                        >
                          {ar ? "حذف" : "Delete"}
                        </button>
                      ) : null}
                    </li>
                  ))}
                </ul>
              )}
              {onCreateQuestion ? (
                <form
                  onSubmit={(event) => {
                    event.preventDefault();
                    const data = new FormData(event.currentTarget);
                    const promptEn = formText(data, "promptEn").trim();
                    const promptAr = formText(data, "promptAr").trim();
                    const responseType = formText(data, "responseType");
                    const options = formText(data, "options")
                      .split("\n")
                      .map((option) => option.trim())
                      .filter(Boolean);
                    if (promptEn === "" || promptAr === "") return;
                    void onCreateQuestion({
                      promptEn,
                      promptAr,
                      responseType,
                      required: data.get("required") === "on",
                      options,
                    });
                    event.currentTarget.reset();
                  }}
                >
                  <label>
                    {ar ? "السؤال بالعربية" : "Arabic prompt"}
                    <input dir="rtl" name="promptAr" required />
                  </label>
                  <label>
                    {ar ? "السؤال بالإنجليزية" : "English prompt"}
                    <input dir="ltr" name="promptEn" required />
                  </label>
                  <label>
                    {ar ? "نوع الإجابة" : "Response type"}
                    <select name="responseType" defaultValue="LONG_TEXT">
                      <option value="SHORT_TEXT">SHORT_TEXT</option>
                      <option value="LONG_TEXT">LONG_TEXT</option>
                      <option value="SINGLE_CHOICE">SINGLE_CHOICE</option>
                      <option value="MULTIPLE_CHOICE">MULTIPLE_CHOICE</option>
                      <option value="BOOLEAN">BOOLEAN</option>
                    </select>
                  </label>
                  <label>
                    {ar ? "الخيارات، خيار في كل سطر" : "Options, one per line"}
                    <textarea name="options" />
                  </label>
                  <label>
                    <input name="required" type="checkbox" />
                    {ar ? "إلزامي" : "Required"}
                  </label>
                  <button type="submit">
                    {ar ? "إضافة سؤال" : "Add question"}
                  </button>
                </form>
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
        <aside
          className="hiring-post-contract"
          aria-label={ar ? "حالة عقد التوظيف" : "Recruitment contract status"}
        >
          <h2>{ar ? "حالة التفعيل" : "Activation status"}</h2>
          <p>
            {state.kind === "disabled"
              ? ar
                ? "موقوفة بأمان"
                : "Safely disabled"
              : ar
                ? "متصلة بالخادم"
                : "Backend connected"}
          </p>
          <SpaLink href="/recruitment/jobs/new">
            {ar ? "إنشاء إعلان جديد" : "Create new job"}
          </SpaLink>
          <SpaLink href="/recruitment/jobs">
            {ar ? "كل إعلانات الوظائف" : "All job posts"}
          </SpaLink>
          {preview !== null ? (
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
          ) : null}
        </aside>
      </div>
    </section>
  );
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
