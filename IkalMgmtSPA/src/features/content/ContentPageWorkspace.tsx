import { type SyntheticEvent, useState } from "react";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import {
  captureOptimisticConflict,
  type OptimisticConflict,
} from "@shared/forms/conflict";
import {
  contentBlockTypes,
  pageConflictFields,
  pageTypes,
  validateBilingualContentDraft,
  type ContentBlockType,
  type ContentBlockViewModel,
  type ContentPageDetailViewModel,
  type ContentPagePreviewViewModel,
  type ContentPageViewModel,
  type PageType,
  type PublicContentState,
} from "./model";
import type { ContentBlockWriteRequest, ContentPageWriteRequest } from "./api";
import { ContentEditorFoundation } from "./ContentEditorFoundation";
import { HomeHeroImageManager } from "./HomeHeroImageManager";

export function ContentPageWorkspace({
  locale,
  mode,
  state,
  page,
  detail,
  preview,
  canManage,
  canPreview,
  canPublish,
  submitting,
  onCreate,
  onUpdate,
  onCreateBlock,
  onUpdateBlock,
  onReorderBlocks,
  onPreview,
  onPublish,
  onUnpublish,
}: {
  readonly locale: "ar" | "en";
  readonly mode: "create" | "detail" | "edit";
  readonly state: PublicContentState["kind"];
  readonly page: ContentPageViewModel | null;
  readonly detail: ContentPageDetailViewModel | null;
  readonly preview: ContentPagePreviewViewModel | null;
  readonly canManage: boolean;
  readonly canPreview: boolean;
  readonly canPublish: boolean;
  readonly submitting: boolean;
  readonly onCreate: (body: ContentPageWriteRequest) => Promise<void>;
  readonly onUpdate: (
    pageId: string,
    body: ContentPageWriteRequest,
  ) => Promise<void>;
  readonly onCreateBlock: (
    pageId: string,
    body: ContentBlockWriteRequest,
  ) => Promise<void>;
  readonly onUpdateBlock: (
    blockId: string,
    body: ContentBlockWriteRequest,
  ) => Promise<void>;
  readonly onReorderBlocks: (
    pageId: string,
    blockIds: readonly string[],
  ) => Promise<void>;
  readonly onPreview: (pageId: string) => Promise<void>;
  readonly onPublish: (pageId: string) => Promise<void>;
  readonly onUnpublish: (pageId: string) => Promise<void>;
}) {
  const ar = locale === "ar";
  const [conflict, setConflict] = useState<OptimisticConflict<
    Record<string, unknown>
  > | null>(null);
  const title =
    mode === "create"
      ? ar
        ? "إنشاء صفحة"
        : "Create page"
      : mode === "edit"
        ? ar
          ? "تعديل الصفحة"
          : "Edit page"
        : ar
          ? "تفاصيل الصفحة"
          : "Page detail";
  return (
    <section aria-labelledby="content-page-workspace-title">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "المحتوى العام", title]
            : ["Home", "Public content", title]
        }
        title={title}
      />
      <p>
        <SpaLink href="/content">{ar ? "كل الصفحات" : "All pages"}</SpaLink>
      </p>
      <h1 id="content-page-workspace-title">{title}</h1>
      {state === "loading" || state === "submitting" ? (
        <p role="status">{ar ? "جارٍ التحميل…" : "Loading…"}</p>
      ) : state === "not-found" && mode !== "create" ? (
        <p role="alert">{ar ? "الصفحة غير متاحة" : "Page unavailable"}</p>
      ) : mode === "detail" && page !== null ? (
        <PageDetail
          ar={ar}
          canManage={canManage}
          canPreview={canPreview}
          canPublish={canPublish}
          detail={detail}
          locale={locale}
          onPreview={onPreview}
          onPublish={onPublish}
          onReorderBlocks={onReorderBlocks}
          onUnpublish={onUnpublish}
          page={page}
          preview={preview}
          submitting={submitting}
        />
      ) : canManage ? (
        <PageEditor
          ar={ar}
          conflict={conflict}
          detail={detail}
          onCreateBlock={onCreateBlock}
          onSave={async (body) => {
            try {
              if (page === null) await onCreate(body);
              else await onUpdate(page.id, body);
              setConflict(null);
            } catch (error) {
              if (page !== null) {
                setConflict(
                  captureOptimisticConflict(
                    error,
                    {
                      slug: body.slug,
                      titleEn: body.titleEn,
                      titleAr: body.titleAr,
                      pageType: body.pageType,
                    },
                    {
                      slug: page.slug,
                      titleEn: page.titleEn,
                      titleAr: page.titleAr,
                      pageType: page.pageType,
                    },
                    [...pageConflictFields],
                  ),
                );
              }
              throw error;
            }
          }}
          onUpdateBlock={onUpdateBlock}
          page={page}
          submitting={submitting}
        />
      ) : (
        <p role="status">{ar ? "الوصول غير متاح" : "Content access is unavailable"}</p>
      )}
    </section>
  );
}

function PageDetail({
  ar,
  locale,
  page,
  detail,
  preview,
  canManage,
  canPreview,
  canPublish,
  submitting,
  onPreview,
  onPublish,
  onUnpublish,
  onReorderBlocks,
}: {
  readonly ar: boolean;
  readonly locale: "ar" | "en";
  readonly page: ContentPageViewModel;
  readonly detail: ContentPageDetailViewModel | null;
  readonly preview: ContentPagePreviewViewModel | null;
  readonly canManage: boolean;
  readonly canPreview: boolean;
  readonly canPublish: boolean;
  readonly submitting: boolean;
  readonly onPreview: (pageId: string) => Promise<void>;
  readonly onPublish: (pageId: string) => Promise<void>;
  readonly onUnpublish: (pageId: string) => Promise<void>;
  readonly onReorderBlocks: (
    pageId: string,
    blockIds: readonly string[],
  ) => Promise<void>;
}) {
  const blocks = detail?.blocks ?? [];
  return (
    <article>
      <h2>{ar ? page.titleAr : page.titleEn}</h2>
      <p>
        <bdi>{page.slug}</bdi> · {page.status} · v{page.version}
      </p>
      {page.publishedAt === null ? null : (
        <time dateTime={page.publishedAt}>
          {formatRiyadhInstant(page.publishedAt, locale)}
        </time>
      )}
      <div className="content-page-actions">
        {canManage ? (
          <SpaLink href={`/content/pages/${page.id}/edit`}>
            {ar ? "تعديل" : "Edit"}
          </SpaLink>
        ) : null}
        {canPreview ? (
          <button
            disabled={submitting}
            onClick={() => {
              void onPreview(page.id);
            }}
            type="button"
          >
            {ar ? "معاينة محمية" : "Protected preview"}
          </button>
        ) : null}
        {canPublish && page.status === "PUBLISHED" ? (
          <button
            disabled={submitting}
            onClick={() => {
              void requestConfirmation({
                title: ar ? "إلغاء النشر" : "Unpublish page",
                consequence: ar
                  ? "ستُسحب الصفحة من الموقع العام والتطبيق."
                  : "The page will be withdrawn from the public website and app.",
              }).then((confirmed) => {
                if (confirmed) void onUnpublish(page.id);
              });
            }}
            type="button"
          >
            {ar ? "إلغاء النشر" : "Unpublish"}
          </button>
        ) : canPublish ? (
          <button
            disabled={submitting}
            onClick={() => {
              void requestConfirmation({
                title: ar ? "نشر الصفحة" : "Publish page",
                consequence: ar
                  ? "ستظهر الصفحة المنشورة للزوار بعد إعادة التحقق من الذاكرة المؤقتة."
                  : "The published page will be visible to visitors after cache revalidation.",
              }).then((confirmed) => {
                if (confirmed) void onPublish(page.id);
              });
            }}
            type="button"
          >
            {ar ? "نشر" : "Publish"}
          </button>
        ) : null}
      </div>
      {detail !== null ? (
        <HomeHeroImageManager
          ar={ar}
          canManage={false}
          detail={{
            page: { id: detail.page.id, pageType: detail.page.pageType },
            blocks: detail.blocks,
          }}
          submitting={submitting}
        />
      ) : null}
      <ol>
        {blocks.map((block, index) => (
          <li key={block.id}>
            <strong>{block.blockKey}</strong> — {block.type}
            <button
              disabled={index === 0 || !canManage || submitting}
              onClick={() => {
                const ids = blocks.map((item) => item.id);
                const current = ids[index];
                const previous = ids[index - 1];
                if (current === undefined || previous === undefined) return;
                ids[index] = previous;
                ids[index - 1] = current;
                void onReorderBlocks(page.id, ids);
              }}
              type="button"
            >
              {ar ? "لأعلى" : "Move up"}
            </button>
            <button
              disabled={index === blocks.length - 1 || !canManage || submitting}
              onClick={() => {
                const ids = blocks.map((item) => item.id);
                const current = ids[index];
                const next = ids[index + 1];
                if (current === undefined || next === undefined) return;
                ids[index] = next;
                ids[index + 1] = current;
                void onReorderBlocks(page.id, ids);
              }}
              type="button"
            >
              {ar ? "لأسفل" : "Move down"}
            </button>
          </li>
        ))}
      </ol>
      {preview === null ? null : (
        <output>
          {ar ? "تم إنشاء المعاينة المحمية" : "Protected preview generated"} —{" "}
          {formatRiyadhInstant(preview.previewedAt, locale)}
        </output>
      )}
    </article>
  );
}

function PageEditor({
  ar,
  page,
  detail,
  submitting,
  conflict,
  onSave,
  onCreateBlock,
  onUpdateBlock,
}: {
  readonly ar: boolean;
  readonly page: ContentPageViewModel | null;
  readonly detail: ContentPageDetailViewModel | null;
  readonly submitting: boolean;
  readonly conflict: OptimisticConflict<Record<string, unknown>> | null;
  readonly onSave: (body: ContentPageWriteRequest) => Promise<void>;
  readonly onCreateBlock: (
    pageId: string,
    body: ContentBlockWriteRequest,
  ) => Promise<void>;
  readonly onUpdateBlock: (
    blockId: string,
    body: ContentBlockWriteRequest,
  ) => Promise<void>;
}) {
  const [slug, setSlug] = useState(page?.slug ?? "");
  const [titleEn, setTitleEn] = useState(page?.titleEn ?? "");
  const [titleAr, setTitleAr] = useState(page?.titleAr ?? "");
  const [pageType, setPageType] = useState<PageType>(page?.pageType ?? "ABOUT");
  const [bodyEn, setBodyEn] = useState(
    detail?.blocks.find((block) => block.type === "RICH_TEXT")?.contentEn ?? "",
  );
  const [bodyAr, setBodyAr] = useState(
    detail?.blocks.find((block) => block.type === "RICH_TEXT")?.contentAr ?? "",
  );
  const [assetName, setAssetName] = useState("");
  const [blockKey, setBlockKey] = useState("body");
  const [blockType, setBlockType] = useState<ContentBlockType>("RICH_TEXT");
  const errors = validateBilingualContentDraft({
    titleEn,
    titleAr,
    bodyEn,
    bodyAr,
    versionNote: "",
  });
  const submitPage = async (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (slug.trim() === "" || errors.length > 0) return;
    await onSave({
      slug: slug.trim(),
      titleEn: titleEn.trim(),
      titleAr: titleAr.trim(),
      pageType,
      ...(page === null ? {} : { version: page.version }),
    });
  };
  const richTextBlock = detail?.blocks.find(
    (block) => block.blockKey === blockKey || block.type === "RICH_TEXT",
  );
  const saveBlock = async () => {
    if (detail === null || bodyEn.trim() === "" || bodyAr.trim() === "") return;
    const body: ContentBlockWriteRequest = {
      blockKey,
      contentEn: bodyEn.trim(),
      contentAr: bodyAr.trim(),
      type: blockType,
      sortOrder: richTextBlock?.sortOrder ?? detail.blocks.length,
      ...(richTextBlock === undefined ? {} : { version: richTextBlock.version }),
    };
    if (richTextBlock !== undefined) await onUpdateBlock(richTextBlock.id, body);
    else await onCreateBlock(detail.page.id, body);
  };
  return (
    <>
      <form onSubmit={(event) => void submitPage(event)}>
        <label>
          {ar ? "المعرّف النصي" : "Slug"}
          <input
            dir="ltr"
            onChange={(event) => {
              setSlug(event.currentTarget.value);
            }}
            required
            value={slug}
          />
        </label>
        <label>
          {ar ? "نوع الصفحة" : "Page type"}
          <select
            onChange={(event) => {
              setPageType(event.currentTarget.value as PageType);
            }}
            value={pageType}
          >
            {pageTypes.map((type) => (
              <option key={type} value={type}>
                {type}
              </option>
            ))}
          </select>
        </label>
        <ContentEditorFoundation
          draft={{ titleEn, titleAr, bodyEn, bodyAr, versionNote: "" }}
          onAsset={(event) => {
            setAssetName(event.currentTarget.files?.[0]?.name ?? "");
          }}
          onBodyAr={(event) => {
            setBodyAr(event.currentTarget.value);
          }}
          onBodyEn={(event) => {
            setBodyEn(event.currentTarget.value);
          }}
          onTitleAr={(event) => {
            setTitleAr(event.currentTarget.value);
          }}
          onTitleEn={(event) => {
            setTitleEn(event.currentTarget.value);
          }}
        />
        {assetName === "" ? null : (
          <p>
            {ar ? "أصل مختار" : "Selected asset"}: {assetName}
          </p>
        )}
        {page?.status === "DRAFT" ? (
          <p role="note">{ar ? "مسودة" : "Draft"}</p>
        ) : null}
        {conflict === null ? null : (
          <p role="alert">
            {ar
              ? "تغير المحتوى على الخادم. راجع الحقول ثم أعد الحفظ."
              : "Content changed on the server. Review fields, then save again."}
          </p>
        )}
        <button disabled={submitting || errors.length > 0} type="submit">
          {submitting
            ? ar
              ? "جارٍ الحفظ…"
              : "Saving…"
            : ar
              ? "حفظ الصفحة"
              : "Save page"}
        </button>
      </form>
      {detail === null ? null : (
        <section>
          <h2>{ar ? "أقسام المحتوى" : "Content blocks"}</h2>
          <p role="note">
            {ar
              ? "يُنقّى النص المنسق في الخادم قبل النشر."
              : "Rich text is sanitized by the server before publication."}
          </p>
          <label>
            {ar ? "مفتاح القسم" : "Block key"}
            <input
              onChange={(event) => {
                setBlockKey(event.currentTarget.value);
              }}
              value={blockKey}
            />
          </label>
          <label>
            {ar ? "نوع القسم" : "Block type"}
            <select
              onChange={(event) => {
                setBlockType(event.currentTarget.value as ContentBlockType);
              }}
              value={blockType}
            >
              {contentBlockTypes.map((type) => (
                <option key={type} value={type}>
                  {type}
                </option>
              ))}
            </select>
          </label>
          <HomeHeroImageManager
            ar={ar}
            canManage
            detail={{
              page: { id: detail.page.id, pageType: detail.page.pageType },
              blocks: detail.blocks,
            }}
            onCreateBlock={onCreateBlock}
            onUpdateBlock={onUpdateBlock}
            submitting={submitting}
          />
          <button
            disabled={submitting}
            onClick={() => {
              void saveBlock();
            }}
            type="button"
          >
            {ar ? "حفظ القسم" : "Save block"}
          </button>
          <BlockList blocks={detail.blocks} />
        </section>
      )}
    </>
  );
}

function BlockList({ blocks }: { readonly blocks: readonly ContentBlockViewModel[] }) {
  return (
    <ol>
      {blocks.map((block) => (
        <li key={block.id}>
          {block.blockKey} — {block.type}
        </li>
      ))}
    </ol>
  );
}
