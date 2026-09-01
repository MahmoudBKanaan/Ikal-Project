import { environment } from "@shared/config/environment";
import { useState, type SyntheticEvent } from "react";
import type { ContentBlockWriteRequest } from "./api";

const heroImageKeys = new Set([
  "media",
  "image",
  "photo",
  "banner-image",
  "hero-media",
  "hero-image",
  "hero-photo",
  "hero-banner-image",
]);

export function HomeHeroImageManager({
  ar,
  detail,
  canManage,
  submitting,
  onCreateBlock,
  onUpdateBlock,
}: {
  readonly ar: boolean;
  readonly detail: {
    readonly page?: unknown;
    readonly blocks?: unknown;
  };
  readonly canManage: boolean;
  readonly submitting: boolean;
  readonly onCreateBlock?:
    | ((pageId: string, body: ContentBlockWriteRequest) => Promise<void>)
    | undefined;
  readonly onUpdateBlock?:
    | ((blockId: string, body: ContentBlockWriteRequest) => Promise<void>)
    | undefined;
}) {
  const page = asRecord(detail.page);
  const blocks = asRecords(detail.blocks);
  const imageBlock = blocks.find(
    (block) =>
      text(block["type"]) === "IMAGE" &&
      heroImageKeys.has(
        text(block["blockKey"]).toLowerCase().replaceAll("_", "-"),
      ),
  );
  const pageId = text(page?.["id"]);
  const [imageUrlEn, setImageUrlEn] = useState(text(imageBlock?.["contentEn"]));
  const [imageUrlAr, setImageUrlAr] = useState(text(imageBlock?.["contentAr"]));
  const [error, setError] = useState<string | null>(null);
  const localizedUrl = ar ? imageUrlAr : imageUrlEn;
  if (text(page?.["pageType"]) !== "HOME") return null;

  const submit = async (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    const contentEn = imageUrlEn.trim();
    const contentAr = imageUrlAr.trim();
    if (!safeImageUrl(contentEn) || !safeImageUrl(contentAr)) {
      setError(
        ar
          ? "أدخل مسار صورة من الخادم أو رابط HTTPS صالحاً لكل لغة."
          : "Enter a backend image path or valid HTTPS image URL for both languages.",
      );
      return;
    }
    setError(null);
    if (imageBlock) {
      await onUpdateBlock?.(text(imageBlock["id"]), {
        blockKey: text(imageBlock["blockKey"], "hero-image"),
        contentEn,
        contentAr,
        type: "IMAGE",
        sortOrder: number(imageBlock["sortOrder"]),
      });
    } else if (pageId) {
      await onCreateBlock?.(pageId, {
        blockKey: "hero-image",
        contentEn,
        contentAr,
        type: "IMAGE",
        sortOrder: blocks.length,
      });
    }
  };

  return (
    <section
      aria-labelledby="home-hero-image-title"
      className="home-hero-image-manager"
    >
      <header className="content-panel-heading">
        <div>
          <span className="content-page-eyebrow">
            {ar ? "الوسائط" : "Media"}
          </span>
          <h3 id="home-hero-image-title">
            {ar ? "صورة واجهة الصفحة الرئيسية" : "Home page hero image"}
          </h3>
          <p>
            {ar
              ? "هذه هي الصورة التي يعرضها الموقع العام من محتوى الخادم المنشور."
              : "This is the image rendered by the Public SPA from published backend content."}
          </p>
        </div>
      </header>
      {safeImageUrl(localizedUrl) ? (
        <img
          alt={ar ? "معاينة صورة الواجهة" : "Home hero preview"}
          className="home-hero-image-manager__preview"
          src={resolveImageUrl(localizedUrl)}
        />
      ) : (
        <p role="status">
          {ar
            ? "لم تُضف صورة للواجهة بعد."
            : "No home hero image has been configured yet."}
        </p>
      )}
      <form onSubmit={(event) => void submit(event)}>
        <label>
          {ar ? "مسار الصورة للنسخة الإنجليزية" : "English image path"}
          <input
            disabled={!canManage || submitting}
            name="homeHeroImageEn"
            onChange={(event) => {
              setImageUrlEn(event.currentTarget.value);
            }}
            placeholder="/catalog/v1/home/hero.webp"
            required
            value={imageUrlEn}
          />
        </label>
        <label>
          {ar ? "مسار الصورة للنسخة العربية" : "Arabic image path"}
          <input
            dir="ltr"
            disabled={!canManage || submitting}
            name="homeHeroImageAr"
            onChange={(event) => {
              setImageUrlAr(event.currentTarget.value);
            }}
            placeholder="/catalog/v1/home/hero-ar.webp"
            required
            value={imageUrlAr}
          />
        </label>
        {error ? <p role="alert">{error}</p> : null}
        {canManage ? (
          <button disabled={submitting || pageId === ""} type="submit">
            {submitting
              ? ar
                ? "جارٍ الحفظ…"
                : "Saving…"
              : imageBlock
                ? ar
                  ? "تحديث صورة الواجهة"
                  : "Update hero image"
                : ar
                  ? "إضافة صورة الواجهة"
                  : "Add hero image"}
          </button>
        ) : null}
      </form>
      <p className="home-hero-image-manager__publish-note">
        {ar
          ? "انشر الصفحة بعد الحفظ لإظهار الصورة الجديدة في الموقع العام."
          : "Publish the page after saving to make the new image public."}
      </p>
    </section>
  );
}

function safeImageUrl(value: string): boolean {
  const trimmed = value.trim();
  try {
    const backendOrigin = "https://backend.invalid";
    const relative = trimmed.startsWith("/") && !trimmed.startsWith("//");
    const url = new URL(trimmed, backendOrigin);
    const pathname = url.pathname.toLowerCase();
    const supportedImage = [".avif", ".jpg", ".jpeg", ".png", ".webp"].some(
      (extension) => pathname.endsWith(extension),
    );
    if (!supportedImage || url.hash || url.username || url.password)
      return false;
    if (relative) {
      return (
        url.origin === backendOrigin &&
        !trimmed.includes("\\") &&
        !trimmed.includes("..")
      );
    }
    return url.protocol === "https:";
  } catch {
    return false;
  }
}

function resolveImageUrl(value: string): string {
  return new URL(value, environment.apiBaseUrl).toString();
}

function asRecord(value: unknown): Record<string, unknown> | null {
  return typeof value === "object" && value !== null && !Array.isArray(value)
    ? (value as Record<string, unknown>)
    : null;
}

function asRecords(value: unknown): readonly Record<string, unknown>[] {
  return Array.isArray(value)
    ? value.filter(
        (item): item is Record<string, unknown> => asRecord(item) !== null,
      )
    : [];
}

function text(value: unknown, fallback = ""): string {
  return typeof value === "string" ? value : fallback;
}

function number(value: unknown): number {
  return typeof value === "number" && Number.isInteger(value) && value >= 0
    ? value
    : 0;
}
