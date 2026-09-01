import { useMemo, useState, type SyntheticEvent } from "react";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import {
  createLegalDocument,
  loadLegalDocuments,
  publishLegalDocument,
  updateLegalDocument,
} from "./api";
import type { LegalDocumentType, LegalDocumentViewModel } from "./model";

const luqmaPolicyTypes = Object.freeze([
  "COOKIE_POLICY",
  "DELIVERY_POLICY",
  "LOYALTY_PROGRAM",
  "TERMS_AND_CONDITIONS",
  "REFUND_POLICY",
  "PRIVACY_POLICY",
] as const satisfies readonly LegalDocumentType[]);

type LuqmaPolicyType = (typeof luqmaPolicyTypes)[number];

interface PolicyCopy {
  readonly titleEn: string;
  readonly titleAr: string;
  readonly descriptionEn: string;
  readonly descriptionAr: string;
  readonly icon: string;
}

const policyCopy: Readonly<Record<LuqmaPolicyType, PolicyCopy>> = {
  COOKIE_POLICY: {
    titleEn: "Cookies",
    titleAr: "ملفات الارتباط",
    descriptionEn: "Storage, consent, and optional tracking.",
    descriptionAr: "التخزين والموافقة والتتبع الاختياري.",
    icon: "cookie",
  },
  DELIVERY_POLICY: {
    titleEn: "Delivery",
    titleAr: "سياسة التوصيل",
    descriptionEn: "Serviceability, fees, timing, and tracking.",
    descriptionAr: "نطاق الخدمة والرسوم والتوقيت والتتبع.",
    icon: "delivery",
  },
  LOYALTY_PROGRAM: {
    titleEn: "Loyalty",
    titleAr: "برنامج الولاء",
    descriptionEn: "Points, tiers, redemption, and expiry.",
    descriptionAr: "النقاط والمستويات والاستبدال والانتهاء.",
    icon: "loyalty",
  },
  TERMS_AND_CONDITIONS: {
    titleEn: "Terms",
    titleAr: "شروط الاستخدام",
    descriptionEn: "Account, ordering, and payment terms.",
    descriptionAr: "شروط الحساب والطلب والدفع.",
    icon: "terms",
  },
  REFUND_POLICY: {
    titleEn: "Cancellation & refunds",
    titleAr: "الإلغاء والاسترداد",
    descriptionEn: "Eligibility, requests, and refund handling.",
    descriptionAr: "الأهلية والطلبات ومعالجة الاسترداد.",
    icon: "refund",
  },
  PRIVACY_POLICY: {
    titleEn: "Privacy",
    titleAr: "الخصوصية",
    descriptionEn: "Customer data use, rights, and protection.",
    descriptionAr: "استخدام بيانات العميل وحقوقه وحمايتها.",
    icon: "privacy",
  },
};

interface PolicyDraft {
  readonly version: string;
  readonly titleEn: string;
  readonly titleAr: string;
  readonly bodyEn: string;
  readonly bodyAr: string;
}

const emptyDraft: PolicyDraft = {
  version: "",
  titleEn: "",
  titleAr: "",
  bodyEn: "",
  bodyAr: "",
};

export function LuqmaPolicyManager({
  locale,
  canRead,
  canManage,
  canPublish,
}: {
  readonly locale: "ar" | "en";
  readonly canRead: boolean;
  readonly canManage: boolean;
  readonly canPublish: boolean;
}) {
  const ar = locale === "ar";
  const [generation, setGeneration] = useState(0);
  const [selected, setSelected] = useState<LuqmaPolicyType>("DELIVERY_POLICY");
  const [draftState, setDraftState] = useState<{
    readonly key: string;
    readonly value: PolicyDraft;
  }>({ key: "", value: emptyDraft });
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const result = useBackendResource(
    JSON.stringify([locale, canRead, generation, "luqma-policies"]),
    (signal) =>
      canRead ? loadLegalDocuments(locale, signal) : Promise.resolve([]),
  );
  const currentByType = useMemo(
    () => currentPolicies(result.kind === "success" ? result.value : []),
    [result],
  );
  const publishedByType = useMemo(
    () => publishedPolicies(result.kind === "success" ? result.value : []),
    [result],
  );
  const current = currentByType.get(selected) ?? null;
  const publishedDocument = publishedByType.get(selected) ?? null;
  const draftDocument = current?.status === "DRAFT" ? current : null;
  const draftKey = `${selected}:${current?.id ?? "new"}:${String(current?.lockVersion ?? 0)}`;
  const initialDraft: PolicyDraft =
    current === null
      ? emptyDraft
      : {
          version: current.status === "DRAFT" ? current.version : "",
          titleEn: current.titleEn,
          titleAr: current.titleAr,
          bodyEn: current.bodyEn,
          bodyAr: current.bodyAr,
        };
  const draft = draftState.key === draftKey ? draftState.value : initialDraft;

  const updateDraft = (field: keyof PolicyDraft, value: string) => {
    setDraftState({ key: draftKey, value: { ...draft, [field]: value } });
    setNotice(null);
  };

  const save = async (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (submitting) return;
    setSubmitting(true);
    setError(null);
    setNotice(null);
    try {
      const body = {
        type: selected,
        version: draft.version.trim(),
        titleEn: draft.titleEn.trim(),
        titleAr: draft.titleAr.trim(),
        bodyEn: draft.bodyEn.trim(),
        bodyAr: draft.bodyAr.trim(),
      };
      if (draftDocument === null) {
        await createLegalDocument(locale, body);
      } else {
        await updateLegalDocument(locale, draftDocument.id, {
          ...body,
          lockVersion: draftDocument.lockVersion,
        });
      }
      setNotice(
        ar
          ? "حُفظت مسودة السياسة. انشرها عندما تصبح جاهزة للظهور في تطبيق لقمة."
          : "Policy draft saved. Publish it when it is ready for the Luqma app.",
      );
      setGeneration((value) => value + 1);
    } catch (cause) {
      setError(
        cause instanceof Error
          ? cause.message
          : ar
            ? "تعذر حفظ السياسة."
            : "The policy could not be saved.",
      );
    } finally {
      setSubmitting(false);
    }
  };

  const publish = async () => {
    if (draftDocument === null || submitting) return;
    const confirmed = await requestConfirmation({
      title: ar ? "نشر السياسة" : "Publish policy",
      consequence: ar
        ? "ستصبح هذه النسخة هي السياسة الحالية التي يقرأها تطبيق لقمة."
        : "This version will become the current policy read by the Luqma app.",
    });
    if (!confirmed) return;
    setSubmitting(true);
    setError(null);
    setNotice(null);
    try {
      await publishLegalDocument(locale, draftDocument.id);
      setNotice(
        ar
          ? "نُشرت السياسة وأصبحت متاحة لتطبيق لقمة."
          : "Policy published and available to the Luqma app.",
      );
      setGeneration((value) => value + 1);
    } catch (cause) {
      setError(
        cause instanceof Error
          ? cause.message
          : ar
            ? "تعذر نشر السياسة."
            : "The policy could not be published.",
      );
    } finally {
      setSubmitting(false);
    }
  };

  const publishedCount = publishedByType.size;

  return (
    <section
      className="luqma-policy-manager"
      id="luqma-policies"
      aria-labelledby="luqma-policy-title"
    >
      <header className="luqma-section-heading">
        <span className="luqma-section-icon" aria-hidden="true">
          <PolicyIcon name="policy" />
        </span>
        <div>
          <span className="content-page-eyebrow">
            {ar ? "صفحة المعلومات" : "Information screen"}
          </span>
          <h2 id="luqma-policy-title">
            {ar ? "سياسات تطبيق لقمة" : "Luqma app policies"}
          </h2>
          <p>
            {ar
              ? "حرّر الإصدارات العربية والإنجليزية التي تظهر مباشرة في تبويبات المعلومات داخل التطبيق."
              : "Edit the Arabic and English releases shown in the app’s information tabs."}
          </p>
        </div>
        <span className="luqma-published-count" aria-live="polite">
          <strong>{publishedCount}</strong>
          <small>{ar ? "منشورة من 6" : "of 6 published"}</small>
        </span>
      </header>

      {!canRead ? (
        <p className="content-state-surface" role="status">
          {ar
            ? "تحتاج إلى صلاحية قراءة المحتوى لعرض سياسات لقمة."
            : "Content-read access is required to view Luqma policies."}
        </p>
      ) : result.kind === "loading" ? (
        <p className="content-state-surface" role="status">
          {ar ? "جارٍ تحميل السياسات…" : "Loading policies…"}
        </p>
      ) : result.kind !== "success" ? (
        <div
          className="content-state-surface content-state-surface--error"
          role="alert"
        >
          <p>
            {ar
              ? "تعذر تحميل سياسات تطبيق لقمة."
              : "Luqma app policies could not be loaded."}
          </p>
          <button
            type="button"
            onClick={() => {
              setGeneration((value) => value + 1);
            }}
          >
            {ar ? "إعادة المحاولة" : "Try again"}
          </button>
        </div>
      ) : (
        <div className="luqma-policy-workspace">
          <nav
            className="luqma-policy-selector"
            aria-label={ar ? "أنواع السياسات" : "Policy types"}
          >
            {luqmaPolicyTypes.map((type) => {
              const item = currentByType.get(type);
              const copy = policyCopy[type];
              return (
                <button
                  aria-pressed={selected === type}
                  className="luqma-policy-option"
                  key={type}
                  onClick={() => {
                    setSelected(type);
                  }}
                  type="button"
                >
                  <span
                    className="luqma-policy-option__icon"
                    aria-hidden="true"
                  >
                    <PolicyIcon name={copy.icon} />
                  </span>
                  <span className="luqma-policy-option__copy">
                    <strong>{ar ? copy.titleAr : copy.titleEn}</strong>
                    <small>
                      {ar ? copy.descriptionAr : copy.descriptionEn}
                    </small>
                  </span>
                  <span
                    className="content-status-pill"
                    data-status={(item?.status ?? "missing").toLowerCase()}
                  >
                    {policyStatus(item, ar)}
                  </span>
                </button>
              );
            })}
          </nav>

          <form
            className="luqma-policy-editor"
            onSubmit={(event) => void save(event)}
          >
            <header className="content-panel-heading">
              <div>
                <span className="content-page-eyebrow">
                  {draftDocument === null
                    ? ar
                      ? "إصدار جديد"
                      : "New release"
                    : ar
                      ? "مسودة قابلة للتحرير"
                      : "Editable draft"}
                </span>
                <h3>
                  {ar
                    ? policyCopy[selected].titleAr
                    : policyCopy[selected].titleEn}
                </h3>
                <p>
                  {draftDocument === null
                    ? ar
                      ? "المحتوى المنشور ثابت. أدخل رقم إصدار جديد لحفظ التغييرات كمسودة."
                      : "Published content is immutable. Enter a new version to save these changes as a draft."
                    : ar
                      ? "احفظ التغييرات ثم انشر المسودة لإظهارها في التطبيق."
                      : "Save changes, then publish the draft to expose it in the app."}
                </p>
              </div>
              {current === null ? null : (
                <span
                  className="content-status-pill"
                  data-status={current.status.toLowerCase()}
                >
                  {current.status}
                </span>
              )}
            </header>

            <div className="luqma-policy-meta">
              <label>
                {ar ? "رقم الإصدار" : "Version"}
                <input
                  disabled={!canManage || draftDocument !== null}
                  maxLength={64}
                  onChange={(event) => {
                    updateDraft("version", event.currentTarget.value);
                  }}
                  placeholder={draftDocument === null ? "3.2" : undefined}
                  required
                  value={draft.version}
                />
              </label>
              <div className="luqma-policy-current-release">
                <small>{ar ? "الإصدار الحالي" : "Current release"}</small>
                <strong>
                  {publishedDocument === null
                    ? "—"
                    : `v${publishedDocument.version}`}
                </strong>
                {publishedDocument?.publishedAt == null ? null : (
                  <time dateTime={publishedDocument.publishedAt}>
                    {formatRiyadhInstant(publishedDocument.publishedAt, locale)}
                  </time>
                )}
              </div>
            </div>

            <div className="luqma-policy-language-grid">
              <fieldset dir="ltr">
                <legend>English</legend>
                <label>
                  Title
                  <input
                    disabled={!canManage}
                    maxLength={255}
                    onChange={(event) => {
                      updateDraft("titleEn", event.currentTarget.value);
                    }}
                    required
                    value={draft.titleEn}
                  />
                </label>
                <label>
                  Policy content
                  <textarea
                    disabled={!canManage}
                    onChange={(event) => {
                      updateDraft("bodyEn", event.currentTarget.value);
                    }}
                    required
                    value={draft.bodyEn}
                  />
                </label>
              </fieldset>
              <fieldset dir="rtl">
                <legend>العربية</legend>
                <label>
                  العنوان
                  <input
                    disabled={!canManage}
                    maxLength={255}
                    onChange={(event) => {
                      updateDraft("titleAr", event.currentTarget.value);
                    }}
                    required
                    value={draft.titleAr}
                  />
                </label>
                <label>
                  محتوى السياسة
                  <textarea
                    disabled={!canManage}
                    onChange={(event) => {
                      updateDraft("bodyAr", event.currentTarget.value);
                    }}
                    required
                    value={draft.bodyAr}
                  />
                </label>
              </fieldset>
            </div>

            {notice === null ? null : (
              <p className="luqma-policy-notice" role="status">
                {notice}
              </p>
            )}
            {error === null ? null : (
              <p className="hero-image-error" role="alert">
                {error}
              </p>
            )}
            <footer className="luqma-policy-actions">
              <span>
                {ar
                  ? "يقرأ تطبيق لقمة أحدث إصدار منشور من الخادم."
                  : "The Luqma app reads the latest published backend release."}
              </span>
              {canPublish && draftDocument !== null ? (
                <button
                  className="luqma-policy-publish"
                  disabled={submitting}
                  onClick={() => void publish()}
                  type="button"
                >
                  {ar ? "نشر في تطبيق لقمة" : "Publish to Luqma"}
                </button>
              ) : null}
              {canManage ? (
                <button disabled={submitting} type="submit">
                  {submitting
                    ? ar
                      ? "جارٍ الحفظ…"
                      : "Saving…"
                    : draftDocument === null
                      ? ar
                        ? "إنشاء المسودة"
                        : "Create draft"
                      : ar
                        ? "حفظ التغييرات"
                        : "Save changes"}
                </button>
              ) : null}
            </footer>
          </form>
        </div>
      )}
    </section>
  );
}

function currentPolicies(documents: readonly LegalDocumentViewModel[]) {
  const result = new Map<LuqmaPolicyType, LegalDocumentViewModel>();
  for (const type of luqmaPolicyTypes) {
    const candidates = documents
      .filter((document) => document.type === type)
      .sort((left, right) => {
        const statusDifference =
          statusRank(left.status) - statusRank(right.status);
        if (statusDifference !== 0) return statusDifference;
        const publishedDifference =
          Date.parse(right.publishedAt ?? "") -
          Date.parse(left.publishedAt ?? "");
        if (Number.isFinite(publishedDifference) && publishedDifference !== 0) {
          return publishedDifference;
        }
        return right.lockVersion - left.lockVersion;
      });
    const current = candidates[0];
    if (current !== undefined) result.set(type, current);
  }
  return result;
}

function publishedPolicies(documents: readonly LegalDocumentViewModel[]) {
  const result = new Map<LuqmaPolicyType, LegalDocumentViewModel>();
  for (const type of luqmaPolicyTypes) {
    const current = documents
      .filter(
        (document) => document.type === type && document.status === "PUBLISHED",
      )
      .sort(
        (left, right) =>
          Date.parse(right.publishedAt ?? "") -
          Date.parse(left.publishedAt ?? ""),
      )[0];
    if (current !== undefined) result.set(type, current);
  }
  return result;
}

function statusRank(status: LegalDocumentViewModel["status"]) {
  if (status === "DRAFT") return 0;
  if (status === "PUBLISHED") return 1;
  return 2;
}

function policyStatus(
  document: LegalDocumentViewModel | undefined,
  ar: boolean,
) {
  if (document === undefined) return ar ? "غير متوفر" : "Missing";
  if (document.status === "PUBLISHED") return ar ? "منشور" : "Published";
  if (document.status === "DRAFT") return ar ? "مسودة" : "Draft";
  return ar ? "مؤرشف" : "Archived";
}

function PolicyIcon({ name }: { readonly name: string }) {
  if (name === "delivery") {
    return (
      <svg viewBox="0 0 24 24">
        <path d="M3 6h11v10H3zM14 10h4l3 3v3h-7zM7 19a2 2 0 1 0 0-4 2 2 0 0 0 0 4ZM18 19a2 2 0 1 0 0-4 2 2 0 0 0 0 4Z" />
      </svg>
    );
  }
  if (name === "loyalty") {
    return (
      <svg viewBox="0 0 24 24">
        <path d="m12 3 2.6 5.3 5.9.9-4.3 4.1 1 5.8-5.2-2.7-5.2 2.7 1-5.8-4.3-4.1 5.9-.9z" />
      </svg>
    );
  }
  if (name === "refund") {
    return (
      <svg viewBox="0 0 24 24">
        <path d="M7 7h8a5 5 0 1 1 0 10H9v-2h6a3 3 0 1 0 0-6H7v3L3 8l4-4z" />
      </svg>
    );
  }
  if (name === "cookie") {
    return (
      <svg viewBox="0 0 24 24">
        <path d="M13 2a4 4 0 0 0 5 5 4 4 0 0 0 4 4A10 10 0 1 1 13 2Zm-5 8a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3Zm5 5a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3Z" />
      </svg>
    );
  }
  if (name === "privacy") {
    return (
      <svg viewBox="0 0 24 24">
        <path d="M12 2 4 5v6c0 5 3.4 9.7 8 11 4.6-1.3 8-6 8-11V5zm0 5a3 3 0 1 1 0 6 3 3 0 0 1 0-6Zm0 11.5a8 8 0 0 1-4-2.4c.5-1.5 2-2.6 4-2.6s3.5 1.1 4 2.6a8 8 0 0 1-4 2.4Z" />
      </svg>
    );
  }
  if (name === "terms") {
    return (
      <svg viewBox="0 0 24 24">
        <path d="M6 2h9l4 4v16H6zm8 2v4h4M9 12h7M9 16h7" />
      </svg>
    );
  }
  return (
    <svg viewBox="0 0 24 24">
      <path d="M12 2 4 5v6c0 5 3.4 9.7 8 11 4.6-1.3 8-6 8-11V5zm-1 14-4-4 1.4-1.4 2.6 2.6 5.6-5.6L18 9z" />
    </svg>
  );
}
