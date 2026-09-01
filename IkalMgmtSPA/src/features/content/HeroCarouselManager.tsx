import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { useState, type SyntheticEvent } from "react";
import { environment } from "@shared/config/environment";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { FileStateIndicator } from "@shared/files/FileStateIndicator";
import {
  resolveFileDisplayState,
  type FileDisplayState,
} from "@shared/files/file-state";
import { UploadProgress } from "@shared/ui/content-tools";
import { captureOptimisticConflict } from "@shared/forms/conflict";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import {
  createHeroImage,
  loadHeroImages,
  removeHeroImage,
  reorderHeroImages,
  uploadHeroImageFile,
} from "./api";
import {
  HERO_MAX_IMAGES,
  heroCarouselCanAdd,
  heroCarouselCanRemove,
  validateHeroImageDimensions,
  validateHeroImageFile,
} from "./model";
import type { UploadLifecycleState } from "@shared/files/upload-flow";
import { LuqmaPolicyManager } from "./LuqmaPolicyManager";

export function HeroCarouselManager({
  locale,
  brandId,
  brandLookupState = "ready",
  canManage,
  canManageFiles,
  canRead = false,
  canPublishLegal = false,
}: {
  readonly locale: "ar" | "en";
  readonly brandId: string | null;
  readonly brandLookupState?: "loading" | "ready" | "unavailable";
  readonly canManage: boolean;
  readonly canManageFiles: boolean;
  readonly canRead?: boolean;
  readonly canPublishLegal?: boolean;
}) {
  const ar = locale === "ar";
  const [generation, setGeneration] = useState(0);
  const [file, setFile] = useState<File | null>(null);
  const [altTextEn, setAltTextEn] = useState("");
  const [altTextAr, setAltTextAr] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [uploadProgress, setUploadProgress] = useState(0);
  const [fileState, setFileState] = useState<FileDisplayState | null>(null);
  const result = useBackendResource(
    JSON.stringify([locale, brandId, canManage, generation]),
    async (signal) =>
      brandId === null || !canManage
        ? []
        : loadHeroImages(locale, brandId, signal),
  );
  const images = result.kind === "success" ? result.value : [];

  const mutate = async (operation: () => Promise<void>) => {
    if (submitting) return;
    setSubmitting(true);
    setError(null);
    try {
      await operation();
      setGeneration((value) => value + 1);
    } catch (cause) {
      const conflict = captureOptimisticConflict(
        cause,
        { imageIds: images.map((image) => image.id) },
        { imageIds: images.map((image) => image.id) },
        ["imageIds"],
      );
      setError(
        conflict !== null
          ? ar
            ? "تغير ترتيب الصور على الخادم. أعد التحميل ثم أعد المحاولة."
            : "Hero order changed on the server. Reload, then retry."
          : cause instanceof Error
            ? cause.message
            : ar
              ? "تعذر حفظ الصور"
              : "Unable to save hero images",
      );
    } finally {
      setSubmitting(false);
    }
  };

  const submit = async (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (brandId === null || file === null) return;
    await mutate(async () => {
      await requireValidHeroFile(file);
      setFileState("uploading");
      const fileAssetId = await uploadHeroImageFile(locale, file, (state) => {
        setFileState(displayStateFromUpload(state));
        if (state.phase === "upload") setUploadProgress(state.progress);
      });
      await createHeroImage(locale, {
        brandId,
        fileAssetId,
        altTextEn: altTextEn.trim(),
        altTextAr: altTextAr.trim(),
      });
      setFile(null);
      setAltTextEn("");
      setAltTextAr("");
      setUploadProgress(0);
      setFileState("clean-active");
      const input = document.getElementById(
        "hero-image-file",
      ) as HTMLInputElement | null;
      if (input) input.value = "";
    });
  };

  const move = async (index: number, delta: -1 | 1) => {
    if (brandId === null) return;
    const target = index + delta;
    if (target < 0 || target >= images.length) return;
    const ids = images.map((image) => image.id);
    const currentId = ids[index];
    const targetId = ids[target];
    if (currentId === undefined || targetId === undefined) return;
    ids[index] = targetId;
    ids[target] = currentId;
    await mutate(async () => {
      await reorderHeroImages(locale, brandId, ids);
    });
  };

  return (
    <section
      className="content-workspace-page hero-carousel-manager"
      aria-labelledby="hero-carousel-title"
    >
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "محتوى لقمة"] : ["Home", "Luqma Content"]
        }
        title={ar ? "محتوى لقمة" : "Luqma Content"}
      />
      <p className="content-back-row">
        <SpaLink className="content-back-link" href="/content/ikal">
          <span aria-hidden="true">‹</span>
          {ar ? "محتوى إيكال" : "Ikal Content"}
        </SpaLink>
      </p>
      <header className="content-page-hero content-page-hero--compact hero-carousel-heading">
        <div className="content-page-hero__copy">
          <span className="content-page-eyebrow">
            {ar ? "واجهة التطبيق" : "App storefront"}
          </span>
          <h1 id="hero-carousel-title">
            {ar ? "محتوى لقمة" : "Luqma Content"}
          </h1>
          <p>
            {ar
              ? "إدارة عارض الصفحة الرئيسية لتطبيق لقمة. استخدم من صورة واحدة إلى 10 صور بنسبة 4970:2297."
              : "Manage the Luqma app home carousel with 1–10 images at a 4970:2297 ratio."}
          </p>
        </div>
        <strong
          className="content-count-badge"
          aria-label={ar ? "عدد الصور" : "Image count"}
          aria-live="polite"
        >
          {images.length}/{HERO_MAX_IMAGES}
        </strong>
      </header>

      <nav
        className="luqma-content-nav"
        aria-label={ar ? "أقسام محتوى لقمة" : "Luqma content sections"}
      >
        <a href="#luqma-hero-images">
          <span aria-hidden="true">01</span>
          <strong>{ar ? "صور الواجهة" : "Hero images"}</strong>
          <small>{ar ? "عارض الصفحة الرئيسية" : "Home carousel"}</small>
        </a>
        <a href="#luqma-policies">
          <span aria-hidden="true">02</span>
          <strong>{ar ? "سياسات التطبيق" : "App policies"}</strong>
          <small>{ar ? "صفحة المعلومات" : "Information screen"}</small>
        </a>
      </nav>

      <header className="luqma-section-heading" id="luqma-hero-images">
        <span className="luqma-section-icon" aria-hidden="true">
          <svg viewBox="0 0 24 24">
            <path d="M4 5h16v14H4zm2 2v8l4-4 3 3 2-2 3 3V7zm9 1.5a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3Z" />
          </svg>
        </span>
        <div>
          <span className="content-page-eyebrow">
            {ar ? "الصفحة الرئيسية" : "Home screen"}
          </span>
          <h2>{ar ? "عارض صور الواجهة" : "Hero image carousel"}</h2>
          <p>
            {ar
              ? "رتّب الصور كما يجب أن تظهر للعملاء، وأضف وصفاً بديلاً باللغتين لكل صورة."
              : "Arrange images in customer-facing order and provide bilingual alternative text for every image."}
          </p>
        </div>
        <span className="luqma-published-count">
          <strong>{images.length}</strong>
          <small>{ar ? "صور نشطة" : "active images"}</small>
        </span>
      </header>

      {brandLookupState === "loading" ? (
        <p className="content-state-surface" role="status">
          {ar
            ? "جارٍ تحميل مساحة محتوى لقمة…"
            : "Loading the Luqma content workspace…"}
        </p>
      ) : brandId === null ? (
        <p className="content-state-surface" role="status">
          {ar
            ? "تعذر الوصول إلى علامة لقمة. يلزم توفر صلاحية قراءة العلامات وإدارة المحتوى."
            : "The Luqma brand is unavailable. Brand-read and content-management access are required."}
        </p>
      ) : result.kind === "loading" ? (
        <p className="content-state-surface" role="status">
          {ar ? "جارٍ تحميل الصور…" : "Loading hero images…"}
        </p>
      ) : result.kind !== "success" ? (
        <div
          className="content-state-surface content-state-surface--error"
          role="alert"
        >
          <p>
            {ar
              ? "تعذر تحميل صور الواجهة."
              : "Hero images could not be loaded."}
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
        <ol className="hero-image-list">
          {images.map((image, index) => (
            <li key={image.id}>
              <img
                crossOrigin="anonymous"
                src={resolveImageUrl(image.imageUrl)}
                alt={ar ? image.altTextAr : image.altTextEn}
              />
              <div className="hero-image-details">
                <strong>{ar ? image.altTextAr : image.altTextEn}</strong>
                <span>
                  <bdi>
                    {image.pixelWidth} × {image.pixelHeight}
                  </bdi>
                </span>
              </div>
              <div className="hero-image-actions">
                <button
                  type="button"
                  disabled={submitting || index === 0}
                  onClick={() => {
                    void move(index, -1);
                  }}
                >
                  {ar ? "للأعلى" : "Move up"}
                </button>
                <button
                  type="button"
                  disabled={submitting || index === images.length - 1}
                  onClick={() => {
                    void move(index, 1);
                  }}
                >
                  {ar ? "للأسفل" : "Move down"}
                </button>
                <button
                  type="button"
                  disabled={submitting || !heroCarouselCanRemove(images.length)}
                  onClick={() => {
                    void requestConfirmation({
                      title: ar ? "إزالة الصورة" : "Remove hero image",
                      consequence: ar
                        ? "ستُحذف الصورة من عارض العلامة بعد إعادة التحقق من الذاكرة المؤقتة العامة."
                        : "The image will leave this brand carousel after public cache revalidation.",
                    }).then((confirmed) => {
                      if (confirmed)
                        void mutate(() => removeHeroImage(locale, image.id));
                    });
                  }}
                >
                  {ar ? "إزالة" : "Remove"}
                </button>
              </div>
            </li>
          ))}
        </ol>
      )}

      {canManage && canManageFiles && brandId !== null ? (
        <form
          className="hero-image-form"
          onSubmit={(event) => void submit(event)}
        >
          <header className="content-panel-heading">
            <div>
              <span className="content-page-eyebrow">
                {ar ? "إضافة" : "Add new"}
              </span>
              <h2>{ar ? "إضافة صورة" : "Add image"}</h2>
            </div>
          </header>
          <label htmlFor="hero-image-file">
            {ar ? "ملف الصورة" : "Image file"}
          </label>
          <input
            id="hero-image-file"
            type="file"
            accept="image/jpeg,image/png,image/webp"
            disabled={submitting || !heroCarouselCanAdd(images.length)}
            required
            onChange={(event) => {
              setFile(event.currentTarget.files?.[0] ?? null);
            }}
          />
          <label htmlFor="hero-alt-en">English alternative text</label>
          <input
            id="hero-alt-en"
            value={altTextEn}
            maxLength={255}
            required
            onChange={(event) => {
              setAltTextEn(event.currentTarget.value);
            }}
          />
          <label htmlFor="hero-alt-ar">النص البديل العربي</label>
          <input
            id="hero-alt-ar"
            value={altTextAr}
            maxLength={255}
            required
            dir="rtl"
            onChange={(event) => {
              setAltTextAr(event.currentTarget.value);
            }}
          />
          {fileState === null ? null : <FileStateIndicator state={fileState} />}
          {fileState === "uploading" ? (
            <UploadProgress value={uploadProgress} />
          ) : null}
          <button
            type="submit"
            disabled={
              submitting ||
              !heroCarouselCanAdd(images.length) ||
              file === null ||
              altTextEn.trim() === "" ||
              altTextAr.trim() === ""
            }
          >
            {submitting
              ? ar
                ? "جارٍ الرفع…"
                : "Uploading…"
              : ar
                ? "رفع وإضافة"
                : "Upload and add"}
          </button>
        </form>
      ) : null}
      {!canManageFiles && canManage ? (
        <p className="content-state-surface" role="status">
          {ar
            ? "تحتاج إلى صلاحية إدارة الملفات لإضافة صور."
            : "File management permission is required to add images."}
        </p>
      ) : null}
      {error === null ? null : (
        <p className="hero-image-error" role="alert">
          {error}
        </p>
      )}
      {canRead ? (
        <LuqmaPolicyManager
          canManage={canManage}
          canPublish={canPublishLegal}
          canRead
          locale={locale}
        />
      ) : (
        <section className="luqma-policy-manager" id="luqma-policies">
          <p className="content-state-surface" role="status">
            {ar
              ? "تحتاج إلى صلاحية قراءة المحتوى لعرض سياسات لقمة."
              : "Content-read access is required to view Luqma policies."}
          </p>
        </section>
      )}
    </section>
  );
}

function resolveImageUrl(value: string): string {
  return new URL(value, environment.apiBaseUrl).toString();
}

async function requireValidHeroFile(file: File): Promise<void> {
  const typeError = validateHeroImageFile(file);
  if (typeError !== null) throw new Error(typeError);
  const bitmap = await createImageBitmap(file);
  try {
    if (!validateHeroImageDimensions(bitmap.width, bitmap.height))
      throw new Error(
        "Hero image ratio must be 4970:2297 (approximately 2.16:1)",
      );
  } finally {
    bitmap.close();
  }
}

function displayStateFromUpload(state: UploadLifecycleState): FileDisplayState {
  switch (state.phase) {
    case "ticket":
    case "upload":
      return resolveFileDisplayState({ clientPhase: "uploading" });
    case "completion":
      return resolveFileDisplayState({ clientPhase: "completing" });
    case "scan":
      return resolveFileDisplayState({ scanStatus: "PENDING" });
    case "active":
      return resolveFileDisplayState({
        scanStatus: "CLEAN",
        status: "ACTIVE",
      });
    case "rejected":
      return resolveFileDisplayState({
        scanStatus: state.scanStatus,
        status: state.status,
      });
  }
}
