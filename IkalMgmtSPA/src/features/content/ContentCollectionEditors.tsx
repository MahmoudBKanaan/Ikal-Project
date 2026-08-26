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
    <section>
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "المحتوى العام", "البنرات"]
            : ["Home", "Public content", "Banners"]
        }
        title={ar ? "البنرات" : "Banners"}
      />
      <p>
        <SpaLink href="/content">{ar ? "المحتوى العام" : "Public content"}</SpaLink>
      </p>
      <h1>{ar ? "البنرات" : "Banners"}</h1>
      {brandId === null ? (
        <p role="status">
          {ar
            ? "اختر علامة تجارية لإدارة البنرات."
            : "Select a brand scope to manage banners."}
        </p>
      ) : null}
      <ul>
        {banners.map((banner) => (
          <li key={banner.id}>
            {ar ? banner.titleAr : banner.titleEn} — {banner.status}
            {canManage ? (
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
            ) : null}
          </li>
        ))}
      </ul>
      {canManage && brandId !== null ? (
        <form onSubmit={(event) => void submit(event)}>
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
    <section>
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "المحتوى العام", "الأسئلة الشائعة"]
            : ["Home", "Public content", "FAQs"]
        }
        title={ar ? "الأسئلة الشائعة" : "FAQs"}
      />
      <p>
        <SpaLink href="/content">{ar ? "المحتوى العام" : "Public content"}</SpaLink>
      </p>
      <h1>{ar ? "الأسئلة الشائعة" : "FAQs"}</h1>
      <ul>
        {faqs.map((faq) => (
          <li key={faq.id}>
            {ar ? faq.questionAr : faq.questionEn} — {faq.status}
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
          </li>
        ))}
      </ul>
      {canManage ? (
        <form onSubmit={(event) => void submit(event)}>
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
    <section>
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "المحتوى العام", "المستندات القانونية"]
            : ["Home", "Public content", "Legal documents"]
        }
        title={ar ? "المستندات القانونية" : "Legal documents"}
      />
      <p>
        <SpaLink href="/content">{ar ? "المحتوى العام" : "Public content"}</SpaLink>
      </p>
      <h1>{ar ? "المستندات القانونية" : "Legal documents"}</h1>
      <p role="note">
        {ar
          ? "رقم الإصدار ثابت بعد الإنشاء. المستندات المنشورة لا تُعدّل؛ أنشئ إصداراً جديداً."
          : "The version identifier is immutable after create. Published documents cannot be edited; create a new version."}
      </p>
      <ul>
        {documents.map((document) => (
          <li key={document.id}>
            {document.type} · {document.version} · {document.status}
            {document.publishedAt === null ? null : (
              <time dateTime={document.publishedAt}>
                {formatRiyadhInstant(document.publishedAt, locale)}
              </time>
            )}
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
              <p>{ar ? "إصدار ثابت" : "Immutable version"}</p>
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
          </li>
        ))}
      </ul>
      {canManage ? (
        <form onSubmit={(event) => void submit(event)}>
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
