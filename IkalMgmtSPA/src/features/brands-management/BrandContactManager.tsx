import { useEffect, useState, type SyntheticEvent } from "react";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { loadBrandContact, saveBrandContact } from "./api";
import {
  validateBrandContactDraft,
  type BrandContactDraft,
  type ManagedBrandContact,
} from "./model";

const emptyDraft: BrandContactDraft = {
  phone: "",
  email: "",
  googleMapsUrl: "",
  instagramUrl: "",
  tiktokUrl: "",
  snapchatUrl: "",
  imageUrl: "",
  whatsappUrl: "",
};

export function BrandContactManager({
  locale,
  brandId,
  canRead,
  canManage,
}: {
  readonly locale: "ar" | "en";
  readonly brandId: string | null;
  readonly canRead: boolean;
  readonly canManage: boolean;
}) {
  const ar = locale === "ar";
  const [generation, setGeneration] = useState(0);
  const [draft, setDraft] = useState<BrandContactDraft>(emptyDraft);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const result = useBackendResource(
    JSON.stringify([locale, brandId, canRead, generation]),
    async (signal) =>
      brandId === null || !canRead
        ? null
        : loadBrandContact(locale, brandId, signal),
  );
  const contact = result.kind === "success" ? result.value : null;

  useEffect(() => {
    // The editable draft intentionally resets when a backend profile or brand changes.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    setDraft(contact ? toDraft(contact) : emptyDraft);
  }, [contact]);

  const save = async (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (brandId === null || !canManage) return;
    const invalid = validateBrandContactDraft(draft);
    if (invalid !== null) {
      setError(fieldError(invalid, ar));
      return;
    }
    setSubmitting(true);
    setError(null);
    try {
      await saveBrandContact(locale, brandId, draft);
      setGeneration((value) => value + 1);
    } catch (cause) {
      setError(
        cause instanceof Error
          ? cause.message
          : ar
            ? "تعذر حفظ بيانات التواصل"
            : "Unable to save brand contact",
      );
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <section
      className="brand-contact-manager"
      aria-labelledby="brand-contact-title"
    >
      <h2 id="brand-contact-title">
        {ar ? "بيانات تواصل العلامة" : "Brand contact"}
      </h2>
      <p>
        {ar
          ? "صورة العلامة وروابط الهاتف والبريد والخرائط ووسائل التواصل تُقرأ من الخادم."
          : "The brand image, phone, email, maps and social destinations are backend-owned."}
      </p>
      {brandId === null ? (
        <p role="status">
          {ar
            ? "اختر علامة تجارية لعرض بيانات التواصل."
            : "Select a brand scope to view its contact destinations."}
        </p>
      ) : !canRead ? (
        <p role="status">
          {ar
            ? "لا تتوفر صلاحية عرض بيانات التواصل."
            : "Contact read access is unavailable."}
        </p>
      ) : result.kind === "loading" ? (
        <p role="status">
          {ar ? "جارٍ تحميل بيانات التواصل…" : "Loading brand contact…"}
        </p>
      ) : result.kind !== "success" && result.kind !== "not-found" ? (
        <p role="alert">
          {ar
            ? "تعذر تحميل بيانات التواصل."
            : "Brand contact could not be loaded."}
        </p>
      ) : (
        <form onSubmit={(event) => void save(event)}>
          {draft.imageUrl ? (
            <img
              alt={ar ? "معاينة صورة العلامة" : "Brand image preview"}
              className="brand-contact-manager__image-preview"
              src={draft.imageUrl}
            />
          ) : null}
          <label>
            {ar ? "رابط صورة العلامة" : "Brand image URL"}
            <input
              disabled={!canManage || submitting}
              name="imageUrl"
              onChange={(event) => {
                setDraft((current) => ({
                  ...current,
                  imageUrl: event.target.value,
                }));
              }}
              placeholder="/catalog/v1/brands/brand.webp"
              value={draft.imageUrl ?? ""}
            />
          </label>
          <label>
            {ar ? "الهاتف" : "Phone"}
            <input
              disabled={!canManage || submitting}
              name="phone"
              onChange={(event) => {
                setDraft((current) => ({
                  ...current,
                  phone: event.target.value,
                }));
              }}
              value={draft.phone}
            />
          </label>
          <label>
            {ar ? "البريد" : "Email"}
            <input
              disabled={!canManage || submitting}
              name="email"
              onChange={(event) => {
                setDraft((current) => ({
                  ...current,
                  email: event.target.value,
                }));
              }}
              value={draft.email}
            />
          </label>
          <label>
            {ar ? "خرائط Google" : "Google Maps"}
            <input
              disabled={!canManage || submitting}
              name="googleMapsUrl"
              onChange={(event) => {
                setDraft((current) => ({
                  ...current,
                  googleMapsUrl: event.target.value,
                }));
              }}
              value={draft.googleMapsUrl}
            />
          </label>
          <label>
            Instagram
            <input
              disabled={!canManage || submitting}
              name="instagramUrl"
              onChange={(event) => {
                setDraft((current) => ({
                  ...current,
                  instagramUrl: event.target.value,
                }));
              }}
              value={draft.instagramUrl}
            />
          </label>
          <label>
            TikTok
            <input
              disabled={!canManage || submitting}
              name="tiktokUrl"
              onChange={(event) => {
                setDraft((current) => ({
                  ...current,
                  tiktokUrl: event.target.value,
                }));
              }}
              value={draft.tiktokUrl}
            />
          </label>
          <label>
            Snapchat
            <input
              disabled={!canManage || submitting}
              name="snapchatUrl"
              onChange={(event) => {
                setDraft((current) => ({
                  ...current,
                  snapchatUrl: event.target.value,
                }));
              }}
              value={draft.snapchatUrl}
            />
          </label>
          <label>
            WhatsApp
            <input
              disabled={!canManage || submitting}
              name="whatsappUrl"
              onChange={(event) => {
                setDraft((current) => ({
                  ...current,
                  whatsappUrl: event.target.value,
                }));
              }}
              value={draft.whatsappUrl ?? ""}
            />
          </label>
          {error ? <p role="alert">{error}</p> : null}
          {canManage ? (
            <button disabled={submitting} type="submit">
              {submitting
                ? ar
                  ? "جارٍ الحفظ…"
                  : "Saving…"
                : ar
                  ? "حفظ بيانات التواصل"
                  : "Save contact"}
            </button>
          ) : null}
        </form>
      )}
    </section>
  );
}

function toDraft(contact: ManagedBrandContact): BrandContactDraft {
  return {
    phone: contact.phone ?? "",
    email: contact.email ?? "",
    googleMapsUrl: contact.googleMapsUrl ?? "",
    instagramUrl: contact.instagramUrl ?? "",
    tiktokUrl: contact.tiktokUrl ?? "",
    snapchatUrl: contact.snapchatUrl ?? "",
    imageUrl: contact.imageUrl ?? "",
    whatsappUrl: contact.whatsappUrl ?? "",
  };
}

function fieldError(field: string, ar: boolean) {
  const messages: Record<string, [string, string]> = {
    phone: [
      "أدخل رقم هاتف سعودي بصيغة دولية.",
      "Enter a Saudi E.164 phone number.",
    ],
    email: ["أدخل بريداً إلكترونياً صالحاً.", "Enter a valid email address."],
    googleMapsUrl: [
      "أدخل رابط صفحة الفرع على خرائط Google.",
      "Enter the branch Google Maps page URL.",
    ],
    instagramUrl: [
      "أدخل رابط إنستغرام https صالحاً.",
      "Enter a valid https Instagram URL.",
    ],
    tiktokUrl: [
      "أدخل رابط تيك توك https صالحاً.",
      "Enter a valid https TikTok URL.",
    ],
    snapchatUrl: [
      "أدخل رابط سناب شات https صالحاً.",
      "Enter a valid https Snapchat URL.",
    ],
    imageUrl: [
      "أدخل مسار كتالوج مُصدّر أو رابط صورة https صالحاً.",
      "Enter a versioned catalog path or valid https image URL.",
    ],
    whatsappUrl: ["أدخل رابط واتساب صالحاً.", "Enter a valid WhatsApp URL."],
  };
  return (ar ? messages[field]?.[0] : messages[field]?.[1]) ?? field;
}
