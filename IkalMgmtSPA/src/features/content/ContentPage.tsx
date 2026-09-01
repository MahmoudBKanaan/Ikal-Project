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
  const pages = state.kind === "success" ? state.pages : [];
  const publishedCount = pages.filter(
    (page) => page.status === "PUBLISHED",
  ).length;
  return (
    <section
      aria-labelledby="content-title"
      className="content-workspace-page public-content-page"
    >
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "محتوى إيكال"] : ["Home", "Ikal Content"]
        }
        title={ar ? "محتوى إيكال" : "Ikal Content"}
      />
      <header className="content-page-hero">
        <div className="content-page-hero__copy">
          <span className="content-page-eyebrow">
            {ar ? "مساحة النشر" : "Publishing workspace"}
          </span>
          <h1 id="content-title">{ar ? "محتوى إيكال" : "Ikal Content"}</h1>
          <p>
            {ar
              ? "أدر صفحات الموقع والبنرات والأسئلة الشائعة والمحتوى القانوني من مساحة واحدة واضحة."
              : "Manage website pages, banners, FAQs, legal content and customer messages from one clear workspace."}
          </p>
        </div>
        {canManage ? (
          <SpaLink
            className="content-primary-action"
            href="/content/ikal/pages/new"
          >
            <span aria-hidden="true">＋</span>
            {ar ? "إنشاء صفحة" : "Create page"}
          </SpaLink>
        ) : null}
      </header>

      <nav
        aria-label={ar ? "أقسام المحتوى" : "Content sections"}
        className="content-section-nav"
      >
        <SpaLink href="/content/ikal/banners">
          <span aria-hidden="true">01</span>
          <strong>{ar ? "البنرات" : "Banners"}</strong>
          <small>{ar ? "حملات مرئية" : "Visual campaigns"}</small>
        </SpaLink>
        <SpaLink href="/content/ikal/faqs">
          <span aria-hidden="true">02</span>
          <strong>{ar ? "الأسئلة الشائعة" : "FAQs"}</strong>
          <small>{ar ? "إجابات العملاء" : "Customer answers"}</small>
        </SpaLink>
        <SpaLink href="/content/ikal/legal">
          <span aria-hidden="true">03</span>
          <strong>{ar ? "المستندات القانونية" : "Legal documents"}</strong>
          <small>{ar ? "إصدارات وسياسات" : "Versions & policies"}</small>
        </SpaLink>
        {canReadContactMessages ? (
          <SpaLink href="/content/ikal/contact-messages">
            <span aria-hidden="true">04</span>
            <strong>{ar ? "رسائل التواصل" : "Contact messages"}</strong>
            <small>{ar ? "صندوق الوارد" : "Customer inbox"}</small>
          </SpaLink>
        ) : null}
      </nav>

      <div className="content-overview-grid">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="content-pages-panel"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <header className="content-panel-heading">
            <div>
              <span className="content-page-eyebrow">
                {ar ? "المكتبة" : "Library"}
              </span>
              <h2>{stateMessage(state.kind, ar)}</h2>
            </div>
            {state.kind === "success" ? (
              <div
                className="content-summary-chips"
                aria-label={ar ? "ملخص الصفحات" : "Page summary"}
              >
                <span>
                  {pages.length} {ar ? "صفحة" : "pages"}
                </span>
                <span>
                  {publishedCount} {ar ? "منشورة" : "published"}
                </span>
              </div>
            ) : null}
          </header>
          {state.kind === "success" ? (
            <ul className="public-content-list">
              {state.pages.map((page) => (
                <li data-status={page.status.toLowerCase()} key={page.id}>
                  <header className="content-record-heading">
                    <div>
                      <span className="content-page-type">
                        {page.pageType.replaceAll("_", " ")}
                      </span>
                      <h3>
                        <SpaLink href={`/content/ikal/pages/${page.id}`}>
                          {ar ? page.titleAr : page.titleEn}
                        </SpaLink>
                      </h3>
                    </div>
                    <span
                      className="content-status-pill"
                      data-status={page.status.toLowerCase()}
                    >
                      {page.status}
                    </span>
                  </header>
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
                      <SpaLink href={`/content/ikal/pages/${page.id}/edit`}>
                        {ar ? "تعديل" : "Edit"}
                      </SpaLink>
                    ) : null}
                    {canPreview ? (
                      <SpaLink href={`/content/ikal/pages/${page.id}`}>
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
        {canReadBrand || canManageBrand ? (
          <BrandContactManager
            brandId={scope.brand?.id ?? null}
            canManage={canManageBrand}
            canRead={canReadBrand || canManageBrand}
            locale={locale}
          />
        ) : null}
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
