import { type SyntheticEvent, useState } from "react";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import {
  legalDocumentIsMutable,
  legalDocumentTypes,
  type BannerViewModel,
  type FaqViewModel,
  type LegalDocumentType,
  type LegalDocumentViewModel,
} from "./model";

export function BannerEditorPage({
  locale,
  brandId,
  banners,
  canManage,
  submitting,
  onCreate,
  onUpdate,
}: {
  readonly locale: "ar" | "en";
  readonly brandId: string | null;
  readonly banners: readonly BannerViewModel[];
  readonly canManage: boolean;
  readonly submitting: boolean;
  readonly onCreate: (body: Readonly<Record<string, unknown>>) => Promise<void>;
  readonly onUpdate: (
    id: string,
    body: Readonly<Record<string, unknown>>,
  ) => Promise<void>;
}) {
  const ar = locale === "ar";
  const [titleEn, setTitleEn] = useState("");
  const [titleAr, setTitleAr] = useState("");
  const [imageFileId, setImageFileId] = useState("");
  const [targetUrl, setTargetUrl] = useState("");
  const submit = async (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (brandId === null) return;
    await onCreate({
      brandId,
      titleEn: titleEn.trim(),
      titleAr: titleAr.trim(),
      imageFileId: imageFileId.trim(),
      targetUrl: targetUrl.trim() === "" ? null : targetUrl.trim(),
    });
    setTitleEn("");
    setTitleAr("");
    setImageFileId("");
    setTargetUrl("");
  };
  return (
    <section className="content-workspace-page content-collection-page">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "محتوى إيكال", "البنرات"]
            : ["Home", "Ikal Content", "Banners"]
        }
        title={ar ? "البنرات" : "Banners"}
      />
      <p className="content-back-row">
        <SpaLink className="content-back-link" href="/content/ikal">
          <span aria-hidden="true">‹</span>
          {ar ? "محتوى إيكال" : "Ikal Content"}
        </SpaLink>
      </p>
      <header className="content-page-hero content-page-hero--compact">
        <div className="content-page-hero__copy">
          <span className="content-page-eyebrow">
            {ar ? "الوسائط" : "Media"}
          </span>
          <h1>{ar ? "البنرات" : "Banners"}</h1>
          <p>
            {ar
              ? "نظّم البنرات الترويجية المرتبطة بالعلامة ووجه الزوار إلى الوجهة الصحيحة."
              : "Organize brand campaign banners and guide visitors to the right destination."}
          </p>
        </div>
        <span className="content-count-badge">{banners.length}</span>
      </header>
      {brandId === null ? (
        <p className="content-state-surface" role="status">
          {ar
            ? "اختر علامة تجارية لإدارة البنرات."
            : "Select a brand scope to manage banners."}
        </p>
      ) : null}
      <ul className="content-collection-list">
        {banners.map((banner) => (
          <li key={banner.id}>
            <header className="content-record-heading">
              <div>
                <span className="content-page-eyebrow">
                  {ar ? "بنر" : "Banner"}
                </span>
                <h2>{ar ? banner.titleAr : banner.titleEn}</h2>
              </div>
              <span
                className="content-status-pill"
                data-status={banner.status.toLowerCase()}
              >
                {banner.status}
              </span>
            </header>
            {banner.targetUrl ? (
              <p>
                <bdi>{banner.targetUrl}</bdi>
              </p>
            ) : null}
            {canManage ? (
              <div className="content-page-actions">
                <button
                  disabled={submitting}
                  onClick={() => {
                    void onUpdate(banner.id, {
                      brandId: banner.brandId,
                      titleEn: banner.titleEn,
                      titleAr: banner.titleAr,
                      imageFileId: banner.imageFileId,
                      targetUrl: banner.targetUrl,
                      version: banner.version,
                    });
                  }}
                  type="button"
                >
                  {ar ? "حفظ" : "Save"}
                </button>
              </div>
            ) : null}
          </li>
        ))}
      </ul>
      {canManage && brandId !== null ? (
        <form
          className="content-collection-form"
          onSubmit={(event) => void submit(event)}
        >
          <header className="content-panel-heading">
            <div>
              <span className="content-page-eyebrow">
                {ar ? "إضافة" : "Add new"}
              </span>
              <h2>{ar ? "بنر جديد" : "New banner"}</h2>
            </div>
          </header>
          <label>
            English title
            <input
              onChange={(event) => {
                setTitleEn(event.currentTarget.value);
              }}
              required
              value={titleEn}
            />
          </label>
          <label>
            العنوان العربي
            <input
              dir="rtl"
              onChange={(event) => {
                setTitleAr(event.currentTarget.value);
              }}
              required
              value={titleAr}
            />
          </label>
          <label>
            {ar ? "معرّف ملف الصورة" : "Image file ID"}
            <input
              onChange={(event) => {
                setImageFileId(event.currentTarget.value);
              }}
              required
              value={imageFileId}
            />
          </label>
          <label>
            {ar ? "رابط الهدف" : "Target URL"}
            <input
              onChange={(event) => {
                setTargetUrl(event.currentTarget.value);
              }}
              value={targetUrl}
            />
          </label>
          <button disabled={submitting} type="submit">
            {ar ? "إنشاء بنر" : "Create banner"}
          </button>
        </form>
      ) : null}
    </section>
  );
}

export function FaqEditorPage({
  locale,
  faqs,
  canManage,
  canPublish,
  submitting,
  onCreate,
  onUpdate,
  onPublish,
}: {
  readonly locale: "ar" | "en";
  readonly faqs: readonly FaqViewModel[];
  readonly canManage: boolean;
  readonly canPublish: boolean;
  readonly submitting: boolean;
  readonly onCreate: (body: Readonly<Record<string, unknown>>) => Promise<void>;
  readonly onUpdate: (
    id: string,
    body: Readonly<Record<string, unknown>>,
  ) => Promise<void>;
  readonly onPublish: (id: string) => Promise<void>;
}) {
  const ar = locale === "ar";
  const [questionEn, setQuestionEn] = useState("");
  const [questionAr, setQuestionAr] = useState("");
  const [answerEn, setAnswerEn] = useState("");
  const [answerAr, setAnswerAr] = useState("");
  const submit = async (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    await onCreate({
      questionEn: questionEn.trim(),
      questionAr: questionAr.trim(),
      answerEn: answerEn.trim(),
      answerAr: answerAr.trim(),
      sortOrder: faqs.length,
    });
    setQuestionEn("");
    setQuestionAr("");
    setAnswerEn("");
    setAnswerAr("");
  };
  return (
    <section className="content-workspace-page content-collection-page">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "محتوى إيكال", "الأسئلة الشائعة"]
            : ["Home", "Ikal Content", "FAQs"]
        }
        title={ar ? "الأسئلة الشائعة" : "FAQs"}
      />
      <p className="content-back-row">
        <SpaLink className="content-back-link" href="/content/ikal">
          <span aria-hidden="true">‹</span>
          {ar ? "محتوى إيكال" : "Ikal Content"}
        </SpaLink>
      </p>
      <header className="content-page-hero content-page-hero--compact">
        <div className="content-page-hero__copy">
          <span className="content-page-eyebrow">
            {ar ? "مركز المساعدة" : "Help center"}
          </span>
          <h1>{ar ? "الأسئلة الشائعة" : "FAQs"}</h1>
          <p>
            {ar
              ? "اكتب إجابات موجزة باللغتين وانشرها عندما تصبح جاهزة للعملاء."
              : "Create concise bilingual answers and publish them when they are ready for customers."}
          </p>
        </div>
        <span className="content-count-badge">{faqs.length}</span>
      </header>
      <ul className="content-collection-list">
        {faqs.map((faq) => (
          <li key={faq.id}>
            <header className="content-record-heading">
              <div>
                <span className="content-page-eyebrow">
                  {ar ? "سؤال" : "Question"}
                </span>
                <h2>{ar ? faq.questionAr : faq.questionEn}</h2>
              </div>
              <span
                className="content-status-pill"
                data-status={faq.status.toLowerCase()}
              >
                {faq.status}
              </span>
            </header>
            <p>{ar ? faq.answerAr : faq.answerEn}</p>
            <div className="content-page-actions">
              {canManage ? (
                <button
                  disabled={submitting}
                  onClick={() => {
                    void onUpdate(faq.id, {
                      questionEn: faq.questionEn,
                      questionAr: faq.questionAr,
                      answerEn: faq.answerEn,
                      answerAr: faq.answerAr,
                      sortOrder: faq.sortOrder,
                      version: faq.version,
                    });
                  }}
                  type="button"
                >
                  {ar ? "حفظ" : "Save"}
                </button>
              ) : null}
              {canPublish && faq.status !== "ACTIVE" ? (
                <button
                  disabled={submitting}
                  onClick={() => {
                    void requestConfirmation({
                      title: ar ? "نشر السؤال" : "Publish FAQ",
                      consequence: ar
                        ? "سيظهر السؤال للزوار بعد إعادة التحقق من الذاكرة المؤقتة."
                        : "The FAQ will be visible after cache revalidation.",
                    }).then((confirmed) => {
                      if (confirmed) void onPublish(faq.id);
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
      {canManage ? (
        <form
          className="content-collection-form"
          onSubmit={(event) => void submit(event)}
        >
          <header className="content-panel-heading">
            <div>
              <span className="content-page-eyebrow">
                {ar ? "إضافة" : "Add new"}
              </span>
              <h2>{ar ? "سؤال جديد" : "New FAQ"}</h2>
            </div>
          </header>
          <label>
            English question
            <input
              onChange={(event) => {
                setQuestionEn(event.currentTarget.value);
              }}
              required
              value={questionEn}
            />
          </label>
          <label>
            السؤال العربي
            <input
              dir="rtl"
              onChange={(event) => {
                setQuestionAr(event.currentTarget.value);
              }}
              required
              value={questionAr}
            />
          </label>
          <label>
            English answer
            <textarea
              onChange={(event) => {
                setAnswerEn(event.currentTarget.value);
              }}
              required
              value={answerEn}
            />
          </label>
          <label>
            الإجابة العربية
            <textarea
              dir="rtl"
              onChange={(event) => {
                setAnswerAr(event.currentTarget.value);
              }}
              required
              value={answerAr}
            />
          </label>
          <button disabled={submitting} type="submit">
            {ar ? "إضافة سؤال" : "Add FAQ"}
          </button>
        </form>
      ) : null}
    </section>
  );
}

export function LegalDocumentEditorPage({
  locale,
  documents,
  canManage,
  canPublishLegal,
  submitting,
  onCreate,
  onUpdate,
  onPublish,
}: {
  readonly locale: "ar" | "en";
  readonly documents: readonly LegalDocumentViewModel[];
  readonly canManage: boolean;
  readonly canPublishLegal: boolean;
  readonly submitting: boolean;
  readonly onCreate: (body: Readonly<Record<string, unknown>>) => Promise<void>;
  readonly onUpdate: (
    id: string,
    body: Readonly<Record<string, unknown>>,
  ) => Promise<void>;
  readonly onPublish: (id: string) => Promise<void>;
}) {
  const ar = locale === "ar";
  const [type, setType] = useState<LegalDocumentType>("PRIVACY_POLICY");
  const [version, setVersion] = useState("");
  const [titleEn, setTitleEn] = useState("");
  const [titleAr, setTitleAr] = useState("");
  const [bodyEn, setBodyEn] = useState("");
  const [bodyAr, setBodyAr] = useState("");
  const submit = async (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    await onCreate({
      type,
      version: version.trim(),
      titleEn: titleEn.trim(),
      titleAr: titleAr.trim(),
      bodyEn: bodyEn.trim(),
      bodyAr: bodyAr.trim(),
    });
    setVersion("");
    setTitleEn("");
    setTitleAr("");
    setBodyEn("");
    setBodyAr("");
  };
  return (
    <section className="content-workspace-page content-collection-page content-legal-page">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "محتوى إيكال", "المستندات القانونية"]
            : ["Home", "Ikal Content", "Legal documents"]
        }
        title={ar ? "المستندات القانونية" : "Legal documents"}
      />
      <p className="content-back-row">
        <SpaLink className="content-back-link" href="/content/ikal">
          <span aria-hidden="true">‹</span>
          {ar ? "محتوى إيكال" : "Ikal Content"}
        </SpaLink>
      </p>
      <header className="content-page-hero content-page-hero--compact">
        <div className="content-page-hero__copy">
          <span className="content-page-eyebrow">
            {ar ? "الحوكمة" : "Governance"}
          </span>
          <h1>{ar ? "المستندات القانونية" : "Legal documents"}</h1>
          <p>
            {ar
              ? "حافظ على سجل واضح للسياسات والشروط المنشورة وإصداراتها."
              : "Maintain a clear version history for published policies and terms."}
          </p>
        </div>
        <span className="content-count-badge">{documents.length}</span>
      </header>
      <p className="content-info-note" role="note">
        {ar
          ? "رقم الإصدار ثابت بعد الإنشاء. المستندات المنشورة لا تُعدّل؛ أنشئ إصداراً جديداً."
          : "Version identifiers are fixed after creation. To change published content, create a new version."}
      </p>
      <ul className="content-collection-list">
        {documents.map((document) => (
          <li key={document.id}>
            <header className="content-record-heading">
              <div>
                <span className="content-page-eyebrow">
                  {document.type.replaceAll("_", " ")}
                </span>
                <h2>{ar ? document.titleAr : document.titleEn}</h2>
                <p className="content-detail-meta">
                  <span>v{document.version}</span>
                  {document.publishedAt === null ? null : (
                    <time dateTime={document.publishedAt}>
                      {formatRiyadhInstant(document.publishedAt, locale)}
                    </time>
                  )}
                </p>
              </div>
              <span
                className="content-status-pill"
                data-status={document.status.toLowerCase()}
              >
                {document.status}
              </span>
            </header>
            <div className="content-page-actions">
              {canManage && legalDocumentIsMutable(document) ? (
                <button
                  disabled={submitting}
                  onClick={() => {
                    void onUpdate(document.id, {
                      type: document.type,
                      version: document.version,
                      titleEn: document.titleEn,
                      titleAr: document.titleAr,
                      bodyEn: document.bodyEn,
                      bodyAr: document.bodyAr,
                      lockVersion: document.lockVersion,
                    });
                  }}
                  type="button"
                >
                  {ar ? "حفظ المسودة" : "Save draft"}
                </button>
              ) : (
                <span className="content-lock-label">
                  {ar ? "إصدار ثابت" : "Immutable version"}
                </span>
              )}
              {canPublishLegal && document.status === "DRAFT" ? (
                <button
                  disabled={submitting}
                  onClick={() => {
                    void requestConfirmation({
                      title: ar ? "نشر الإصدار" : "Publish version",
                      consequence: ar
                        ? "سيصبح هذا الإصدار هو النسخة العامة الحالية لهذا النوع."
                        : "This version will become the current public document of this type.",
                    }).then((confirmed) => {
                      if (confirmed) void onPublish(document.id);
                    });
                  }}
                  type="button"
                >
                  {ar ? "نشر الإصدار" : "Publish version"}
                </button>
              ) : null}
            </div>
          </li>
        ))}
      </ul>
      {canManage ? (
        <form
          className="content-collection-form"
          onSubmit={(event) => void submit(event)}
        >
          <header className="content-panel-heading">
            <div>
              <span className="content-page-eyebrow">
                {ar ? "إصدار جديد" : "New release"}
              </span>
              <h2>{ar ? "إنشاء مستند" : "Create document"}</h2>
            </div>
          </header>
          <label>
            {ar ? "النوع" : "Type"}
            <select
              onChange={(event) => {
                setType(event.currentTarget.value as LegalDocumentType);
              }}
              value={type}
            >
              {legalDocumentTypes.map((item) => (
                <option key={item} value={item}>
                  {item}
                </option>
              ))}
            </select>
          </label>
          <label>
            {ar ? "رقم الإصدار" : "Version"}
            <input
              onChange={(event) => {
                setVersion(event.currentTarget.value);
              }}
              required
              value={version}
            />
          </label>
          <label>
            English title
            <input
              onChange={(event) => {
                setTitleEn(event.currentTarget.value);
              }}
              required
              value={titleEn}
            />
          </label>
          <label>
            العنوان العربي
            <input
              dir="rtl"
              onChange={(event) => {
                setTitleAr(event.currentTarget.value);
              }}
              required
              value={titleAr}
            />
          </label>
          <label>
            English body
            <textarea
              onChange={(event) => {
                setBodyEn(event.currentTarget.value);
              }}
              required
              value={bodyEn}
            />
          </label>
          <label>
            المحتوى العربي
            <textarea
              dir="rtl"
              onChange={(event) => {
                setBodyAr(event.currentTarget.value);
              }}
              required
              value={bodyAr}
            />
          </label>
          <button disabled={submitting} type="submit">
            {ar ? "إنشاء إصدار" : "Create version"}
          </button>
        </form>
      ) : null}
    </section>
  );
}
