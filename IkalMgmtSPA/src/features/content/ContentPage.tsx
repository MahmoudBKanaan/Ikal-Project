import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import {
  pageTypes,
  type ContactMessageTriageItem,
  type PublicContentState,
} from "./model";
import type { ContentPageWriteRequest } from "./api";

export function PublicContentPage({
  locale,
  scope,
  state = { kind: "disabled" },
  contactMessages = [],
  canManage = false,
  submitting = false,
  onCreate,
  onUpdate,
  onPublish,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: PublicContentState;
  readonly contactMessages?: readonly ContactMessageTriageItem[];
  readonly canManage?: boolean;
  readonly submitting?: boolean;
  readonly onCreate?: (request: ContentPageWriteRequest) => Promise<void>;
  readonly onUpdate?: (
    pageId: string,
    request: ContentPageWriteRequest,
  ) => Promise<void>;
  readonly onPublish?: (pageId: string) => Promise<void>;
}) {
  const ar = locale === "ar";
  void scope;
  return (
    <section aria-labelledby="content-title" className="public-content-page">
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "المحتوى العام"] : ["Home", "Public content"]
        }
        title={ar ? "محرر المحتوى العام" : "Public Content Editor"}
      />
      <h1 id="content-title">
        {ar ? "محرر المحتوى العام" : "Public Content Editor"}
      </h1>
      {canManage && onCreate !== undefined ? (
        <button
          disabled={submitting}
          onClick={() => {
            const slug = window.prompt(ar ? "المعرّف النصي" : "Slug");
            const titleEn = window.prompt("English title");
            const titleAr = window.prompt("العنوان العربي");
            const requestedType = window.prompt(
              ar ? "نوع الصفحة" : "Page type",
              pageTypes[0],
            );
            const pageType = pageTypes.find(
              (candidate) => candidate === requestedType,
            );
            if (
              slug?.trim() &&
              titleEn?.trim() &&
              titleAr?.trim() &&
              pageType !== undefined
            ) {
              void onCreate({
                slug: slug.trim(),
                titleEn: titleEn.trim(),
                titleAr: titleAr.trim(),
                pageType,
              });
            }
          }}
          type="button"
        >
          {ar ? "إنشاء صفحة" : "Create page"}
        </button>
      ) : null}
      <div className="public-content-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{stateMessage(state.kind, ar)}</h2>
          {state.kind === "success" ? (
            <ul className="public-content-list">
              {state.pages.map((page) => (
                <li key={page.id}>
                  <span>{ar ? page.titleAr : page.titleEn}</span>
                  <dl>
                    <div>
                      <dt>{ar ? "المعرّف" : "Slug"}</dt>
                      <dd>
                        <bdi>{page.slug}</bdi>
                      </dd>
                    </div>
                    <div>
                      <dt>{ar ? "الحالة" : "Status"}</dt>
                      <dd>{page.status}</dd>
                    </div>
                    {page.publishedAt === null ? null : (
                      <div>
                        <dt>{ar ? "نُشر" : "Published"}</dt>
                        <dd>
                          <time dateTime={page.publishedAt}>
                            {formatRiyadhInstant(page.publishedAt, locale)}
                          </time>
                        </dd>
                      </div>
                    )}
                  </dl>
                  {canManage ? (
                    <div className="content-page-actions">
                      <button
                        disabled={submitting || onUpdate === undefined}
                        onClick={() => {
                          const titleEn = window.prompt(
                            "English title",
                            page.titleEn,
                          );
                          const titleAr = window.prompt(
                            "العنوان العربي",
                            page.titleAr,
                          );
                          if (titleEn?.trim() && titleAr?.trim()) {
                            void onUpdate?.(page.id, {
                              slug: page.slug,
                              titleEn: titleEn.trim(),
                              titleAr: titleAr.trim(),
                              pageType: page.pageType,
                            });
                          }
                        }}
                        type="button"
                      >
                        {ar ? "تعديل" : "Edit"}
                      </button>
                      {page.status === "PUBLISHED" ? null : (
                        <button
                          disabled={submitting || onPublish === undefined}
                          onClick={() => {
                            if (
                              window.confirm(
                                ar ? "نشر الصفحة؟" : "Publish this page?",
                              )
                            )
                              void onPublish?.(page.id);
                          }}
                          type="button"
                        >
                          {ar ? "نشر" : "Publish"}
                        </button>
                      )}
                    </div>
                  ) : null}
                </li>
              ))}
            </ul>
          ) : (
            <p>
              {ar
                ? "لا يتم تحميل المسودات أو رسائل التواصل حتى اعتماد العقد والصلاحيات."
                : "Drafts and contact messages are not loaded until contracts and permissions are approved."}
            </p>
          )}
        </section>
        <aside aria-label={ar ? "حالة التفعيل" : "Activation status"}>
          <h2>{ar ? "حالة الوحدة" : "Module status"}</h2>
          <p>{ar ? "موقوفة بأمان" : "Safely disabled"}</p>
          <section aria-labelledby="contact-message-queue-title">
            <h3 id="contact-message-queue-title">
              {ar ? "رسائل التواصل" : "Contact messages"}
            </h3>
            {contactMessages.length === 0 ? (
              <p>
                {ar ? "لا توجد رسائل متاحة" : "No contact messages available"}
              </p>
            ) : (
              <ul>
                {contactMessages.map((message) => (
                  <li key={message.id}>
                    <bdi>{message.id}</bdi> — {message.status} —{" "}
                    {formatRiyadhInstant(message.submittedAt, locale)}
                  </li>
                ))}
              </ul>
            )}
          </section>
          <p>
            {ar
              ? "قراءات الكتل واللافتات والأسئلة الشائعة والمستندات القانونية غير متاحة في عقد الإدارة الحالي؛ لذلك تظل أدواتها مخفية."
              : "Management reads for blocks, banners, FAQs, and legal documents are absent from the current contract, so those editors remain hidden."}
          </p>
        </aside>
      </div>
    </section>
  );
}

function stateMessage(kind: PublicContentState["kind"], ar: boolean): string {
  const messages = {
    loading: ["جارٍ تحميل المحتوى", "Loading content"],
    empty: ["لا يوجد محتوى", "No content"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching content"],
    "permission-limited": ["الوصول غير متاح", "Content access is unavailable"],
    validation: ["تعذر التحقق من المحتوى", "Content validation failed"],
    conflict: ["تغير المحتوى على الخادم", "Content changed on the server"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة المحتوى غير متاحة",
      "Content service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["محرر المحتوى غير متاح", "Content editor is unavailable"],
    submitting: ["جارٍ حفظ المحتوى", "Saving content"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    success: ["صفحات المحتوى", "Content pages"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: PublicContentState["kind"]): boolean {
  return [
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}
export default PublicContentPage;
