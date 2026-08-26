import { requestConfirmation } from "@shared/ui/confirmation-flow";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import type { PublicContentState } from "./model";
import { BrandContactManager } from "@features/brands-management/BrandContactManager";

export function PublicContentPage({
  locale,
  scope,
  state = { kind: "disabled" },
  canManage = false,
  canPreview = false,
  canPublish = false,
  canReadContactMessages = false,
  canReadBrand = false,
  canManageBrand = false,
  submitting = false,
  onPublish,
  onUnpublish,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: PublicContentState;
  readonly canManage?: boolean;
  readonly canPreview?: boolean;
  readonly canPublish?: boolean;
  readonly canReadContactMessages?: boolean;
  readonly canReadBrand?: boolean;
  readonly canManageBrand?: boolean;
  readonly submitting?: boolean;
  readonly onPublish?: (pageId: string) => Promise<void>;
  readonly onUnpublish?: (pageId: string) => Promise<void>;
}) {
  const ar = locale === "ar";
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
      <nav aria-label={ar ? "أقسام المحتوى" : "Content sections"}>
        {canManage ? (
          <SpaLink href="/content/pages/new">
            {ar ? "إنشاء صفحة" : "Create page"}
          </SpaLink>
        ) : null}
        {" · "}
        <SpaLink href="/content/banners">{ar ? "البنرات" : "Banners"}</SpaLink>
        {" · "}
        <SpaLink href="/content/faqs">{ar ? "الأسئلة الشائعة" : "FAQs"}</SpaLink>
        {" · "}
        <SpaLink href="/content/legal">
          {ar ? "المستندات القانونية" : "Legal documents"}
        </SpaLink>
        {canReadContactMessages ? (
          <>
            {" · "}
            <SpaLink href="/content/contact-messages">
              {ar ? "رسائل التواصل" : "Contact messages"}
            </SpaLink>
          </>
        ) : null}
        {canManage ? (
          <>
            {" · "}
            <SpaLink href="/content/hero">
              {ar ? "عارض الصور" : "Hero carousel"}
            </SpaLink>
          </>
        ) : null}
      </nav>
      {canReadBrand || canManageBrand ? (
        <BrandContactManager
          brandId={scope.brand?.id ?? null}
          canManage={canManageBrand}
          canRead={canReadBrand || canManageBrand}
          locale={locale}
        />
      ) : null}
      <section
        aria-busy={state.kind === "loading" || state.kind === "submitting"}
        role={isErrorState(state.kind) ? "alert" : "status"}
      >
        <h2>{stateMessage(state.kind, ar)}</h2>
        {state.kind === "success" ? (
          <ul className="public-content-list">
            {state.pages.map((page) => (
              <li key={page.id}>
                <SpaLink href={`/content/pages/${page.id}`}>
                  {ar ? page.titleAr : page.titleEn}
                </SpaLink>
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
                <div className="content-page-actions">
                  {canManage ? (
                    <SpaLink href={`/content/pages/${page.id}/edit`}>
                      {ar ? "تعديل" : "Edit"}
                    </SpaLink>
                  ) : null}
                  {canPreview ? (
                    <SpaLink href={`/content/pages/${page.id}`}>
                      {ar ? "معاينة" : "Preview"}
                    </SpaLink>
                  ) : null}
                  {canPublish && page.status === "PUBLISHED" ? (
                    <button
                      disabled={submitting || onUnpublish === undefined}
                      onClick={() => {
                        void requestConfirmation({
                          title: ar ? "إلغاء النشر" : "Unpublish page",
                          consequence: ar
                            ? "ستُسحب الصفحة من الموقع العام والتطبيق."
                            : "The page will be withdrawn from the public website and app.",
                        }).then((confirmed) => {
                          if (confirmed) void onUnpublish?.(page.id);
                        });
                      }}
                      type="button"
                    >
                      {ar ? "إلغاء النشر" : "Unpublish"}
                    </button>
                  ) : canPublish ? (
                    <button
                      disabled={submitting || onPublish === undefined}
                      onClick={() => {
                        void requestConfirmation({
                          title: ar ? "نشر الصفحة" : "Publish page",
                          consequence: ar
                            ? "ستظهر الصفحة المنشورة للزوار بعد إعادة التحقق من الذاكرة المؤقتة."
                            : "The published page will be visible to visitors after cache revalidation.",
                        }).then((confirmed) => {
                          if (confirmed) void onPublish?.(page.id);
                        });
                      }}
                      type="button"
                    >
                      {ar ? "نشر" : "Publish"}
                    </button>
                  ) : null}
                </div>
              </li>
            ))}
          </ul>
        ) : state.kind === "disabled" ? (
          <p>
            {ar
              ? "لا يتم تحميل المسودات أو رسائل التواصل حتى اعتماد العقد والصلاحيات."
              : "Drafts and contact messages are not loaded until contracts and permissions are approved."}
          </p>
        ) : null}
      </section>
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
