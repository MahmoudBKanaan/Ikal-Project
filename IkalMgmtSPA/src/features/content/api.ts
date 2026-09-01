import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  adaptBanner,
  adaptContactMessageDetail,
  adaptContactMessageForTriage,
  adaptContentBlock,
  adaptContentPage,
  adaptContentPageDetail,
  adaptContentPagePreview,
  adaptFaq,
  adaptHeroImage,
  adaptLegalDocument,
  type BannerViewModel,
  type ContactMessageDetailViewModel,
  type ContactMessageTriageItem,
  type ContentBlockViewModel,
  type ContentPageDetailViewModel,
  type ContentPagePreviewViewModel,
  type ContentPageViewModel,
  type FaqViewModel,
  type LegalDocumentViewModel,
  type PageType,
  type HeroImageViewModel,
} from "./model";
import {
  directPrivateUpload,
  executeCompleteUploadLifecycle,
  type FileLifecycleReceipt,
  type UploadGrant,
  type UploadLifecycleState,
} from "@shared/files/upload-flow";
import type { FileScanStatus, FileStatus } from "@shared/files/file-state";

export interface ContentPageWriteRequest {
  readonly slug: string;
  readonly titleEn: string;
  readonly titleAr: string;
  readonly pageType: PageType;
  readonly version?: number;
}

export async function loadLuqmaBrandId(
  locale: ApiLocale,
  companyId: string,
  signal?: AbortSignal,
): Promise<string | null> {
  const query = new URLSearchParams({
    ikalCompanyId: companyId,
    query: "LUQMA",
    status: "ACTIVE",
  });
  return (
    await apiRequest({
      operationKey: "content.luqma-brand.resolve",
      path: generatedOperationPath("searchBrands", { query }),
      locale,
      parseData: (value) => {
        const match = collectionContent(value).find((item) => {
          if (typeof item !== "object" || item === null) return false;
          const code = (item as Record<string, unknown>)["brandCode"];
          return typeof code === "string" && code.toUpperCase() === "LUQMA";
        });
        if (typeof match !== "object" || match === null) return null;
        const id = (match as Record<string, unknown>)["id"];
        return typeof id === "string" ? id : null;
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

function collectionContent(value: unknown): readonly unknown[] {
  const content =
    typeof value === "object" && value !== null && "content" in value
      ? (value as { readonly content: unknown }).content
      : value;
  return Array.isArray(content) ? content : [];
}

export async function loadContentPages(
  locale: ApiLocale,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "content.pages.list",
      path: generatedOperationPath("listContentPages"),
      locale,
      parseData: (value) => {
        const content = collectionContent(value);
        return Object.freeze(content.map(adaptContentPage));
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadContactMessages(
  locale: ApiLocale,
  signal?: AbortSignal,
): Promise<readonly ContactMessageTriageItem[]> {
  return (
    await apiRequest({
      operationKey: "content.contact-messages.list",
      path: generatedOperationPath("searchContactMessages"),
      locale,
      parseData: (value) => {
        return Object.freeze(
          collectionContent(value).map(adaptContactMessageForTriage),
        );
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

async function writeContentPage(
  locale: ApiLocale,
  operationKey: string,
  path: `/${string}`,
  method: "POST" | "PATCH",
  body?: ContentPageWriteRequest,
): Promise<ContentPageViewModel> {
  return (
    await apiRequest({
      operationKey,
      path,
      locale,
      method,
      idempotencyKey: crypto.randomUUID(),
      ...(body === undefined
        ? {}
        : {
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body),
          }),
      parseData: adaptContentPage,
      retryMode: "none",
    })
  ).data;
}

export interface ContentBlockWriteRequest {
  readonly blockKey: string;
  readonly contentEn: string;
  readonly contentAr: string;
  readonly type: string;
  readonly sortOrder: number;
  readonly version?: number;
}

export function createContentPage(
  locale: ApiLocale,
  body: ContentPageWriteRequest,
) {
  return writeContentPage(
    locale,
    "content.pages.create",
    generatedOperationPath("createContentPage"),
    "POST",
    body,
  );
}

export function updateContentPage(
  locale: ApiLocale,
  pageId: string,
  body: ContentPageWriteRequest,
) {
  return writeContentPage(
    locale,
    "content.pages.update",
    generatedOperationPath("updateContentPage", { path: { id: pageId } }),
    "PATCH",
    body,
  );
}

export function publishContentPage(locale: ApiLocale, pageId: string) {
  return writeContentPage(
    locale,
    "content.pages.publish",
    generatedOperationPath("publishContentPage", { path: { id: pageId } }),
    "POST",
  );
}

export function unpublishContentPage(locale: ApiLocale, pageId: string) {
  return writeContentPage(
    locale,
    "content.pages.unpublish",
    generatedOperationPath("unpublishContentPage", { path: { id: pageId } }),
    "POST",
  );
}

function recordValue(value: unknown): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new Error("Invalid content workflow response");
  }
  return value as Record<string, unknown>;
}

async function contentMutation(
  locale: ApiLocale,
  operationKey: string,
  operationId:
    | "createContentBlock"
    | "updateContentBlock"
    | "reorderContentBlocks"
    | "previewContentPage"
    | "publishFaq"
    | "publishLegalDocument"
    | "resolveContactMessage"
    | "createBanner"
    | "updateBanner"
    | "createFaq"
    | "updateFaq"
    | "createLegalDocument"
    | "updateLegalDocument",
  path: Readonly<Record<string, string>>,
  body?: object,
  parseData: (value: unknown) => unknown = recordValue,
) {
  const method =
    operationId === "updateContentBlock" ||
    operationId === "updateBanner" ||
    operationId === "updateFaq" ||
    operationId === "updateLegalDocument"
      ? "PATCH"
      : "POST";
  return (
    await apiRequest({
      operationKey,
      path: generatedOperationPath(operationId, { path }),
      locale,
      method,
      idempotencyKey: crypto.randomUUID(),
      ...(body === undefined
        ? {}
        : {
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body),
          }),
      parseData,
    })
  ).data;
}

export async function loadContentPageDetail(
  locale: ApiLocale,
  pageId: string,
  signal?: AbortSignal,
): Promise<ContentPageDetailViewModel> {
  return (
    await apiRequest({
      operationKey: "content.pages.detail",
      path: generatedOperationPath("getContentPage", {
        path: { id: pageId },
      }),
      locale,
      parseData: adaptContentPageDetail,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export function createContentBlock(
  locale: ApiLocale,
  pageId: string,
  body: ContentBlockWriteRequest,
): Promise<ContentBlockViewModel> {
  return contentMutation(
    locale,
    "content.blocks.create",
    "createContentBlock",
    { id: pageId },
    body,
    adaptContentBlock,
  ) as Promise<ContentBlockViewModel>;
}

export function updateContentBlock(
  locale: ApiLocale,
  blockId: string,
  body: ContentBlockWriteRequest,
): Promise<ContentBlockViewModel> {
  return contentMutation(
    locale,
    "content.blocks.update",
    "updateContentBlock",
    { id: blockId },
    body,
    adaptContentBlock,
  ) as Promise<ContentBlockViewModel>;
}

export function reorderContentBlocks(
  locale: ApiLocale,
  pageId: string,
  blockIds: readonly string[],
): Promise<ContentPageDetailViewModel> {
  return contentMutation(
    locale,
    "content.blocks.reorder",
    "reorderContentBlocks",
    { id: pageId },
    { blockIds },
    adaptContentPageDetail,
  ) as Promise<ContentPageDetailViewModel>;
}

export function previewContentPage(
  locale: ApiLocale,
  pageId: string,
): Promise<ContentPagePreviewViewModel> {
  return contentMutation(
    locale,
    "content.pages.preview",
    "previewContentPage",
    { id: pageId },
    undefined,
    adaptContentPagePreview,
  ) as Promise<ContentPagePreviewViewModel>;
}

export function publishFaq(locale: ApiLocale, faqId: string) {
  return contentMutation(locale, "content.faqs.publish", "publishFaq", {
    id: faqId,
  });
}

export function publishLegalDocument(locale: ApiLocale, documentId: string) {
  return contentMutation(
    locale,
    "content.legal.publish",
    "publishLegalDocument",
    { id: documentId },
  );
}

export async function loadContactMessageDetail(
  locale: ApiLocale,
  messageId: string,
): Promise<ContactMessageDetailViewModel> {
  return (
    await apiRequest({
      operationKey: "content.contact-messages.detail",
      path: generatedOperationPath("getContactMessage", {
        path: { id: messageId },
      }),
      locale,
      parseData: adaptContactMessageDetail,
      retryMode: "safe-read",
    })
  ).data;
}

async function loadTypedCollection<T>(
  locale: ApiLocale,
  operationId: "listBanners" | "listFaqs" | "listLegalDocuments",
  operationKey: string,
  adapt: (value: unknown) => T,
  signal?: AbortSignal,
): Promise<readonly T[]> {
  return (
    await apiRequest({
      operationKey,
      path: generatedOperationPath(operationId),
      locale,
      parseData: (value) => Object.freeze(collectionContent(value).map(adapt)),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export function loadBanners(locale: ApiLocale, signal?: AbortSignal) {
  return loadTypedCollection(
    locale,
    "listBanners",
    "content.banners.list",
    adaptBanner,
    signal,
  );
}

export function loadFaqs(locale: ApiLocale, signal?: AbortSignal) {
  return loadTypedCollection(
    locale,
    "listFaqs",
    "content.faqs.list",
    adaptFaq,
    signal,
  );
}

export function loadLegalDocuments(locale: ApiLocale, signal?: AbortSignal) {
  return loadTypedCollection(
    locale,
    "listLegalDocuments",
    "content.legal.list",
    adaptLegalDocument,
    signal,
  );
}

export function createBanner(
  locale: ApiLocale,
  body: Readonly<Record<string, unknown>>,
): Promise<BannerViewModel> {
  return contentMutation(
    locale,
    "content.banners.create",
    "createBanner",
    {},
    body,
    adaptBanner,
  ) as Promise<BannerViewModel>;
}

export function updateBanner(
  locale: ApiLocale,
  bannerId: string,
  body: Readonly<Record<string, unknown>>,
): Promise<BannerViewModel> {
  return contentMutation(
    locale,
    "content.banners.update",
    "updateBanner",
    { id: bannerId },
    body,
    adaptBanner,
  ) as Promise<BannerViewModel>;
}

export function createFaq(
  locale: ApiLocale,
  body: Readonly<Record<string, unknown>>,
): Promise<FaqViewModel> {
  return contentMutation(
    locale,
    "content.faqs.create",
    "createFaq",
    {},
    body,
    adaptFaq,
  ) as Promise<FaqViewModel>;
}

export function updateFaq(
  locale: ApiLocale,
  faqId: string,
  body: Readonly<Record<string, unknown>>,
): Promise<FaqViewModel> {
  return contentMutation(
    locale,
    "content.faqs.update",
    "updateFaq",
    { id: faqId },
    body,
    adaptFaq,
  ) as Promise<FaqViewModel>;
}

export function createLegalDocument(
  locale: ApiLocale,
  body: Readonly<Record<string, unknown>>,
): Promise<LegalDocumentViewModel> {
  return contentMutation(
    locale,
    "content.legal.create",
    "createLegalDocument",
    {},
    body,
    adaptLegalDocument,
  ) as Promise<LegalDocumentViewModel>;
}

export function updateLegalDocument(
  locale: ApiLocale,
  documentId: string,
  body: Readonly<Record<string, unknown>>,
): Promise<LegalDocumentViewModel> {
  return contentMutation(
    locale,
    "content.legal.update",
    "updateLegalDocument",
    { id: documentId },
    body,
    adaptLegalDocument,
  ) as Promise<LegalDocumentViewModel>;
}

export function resolveContactMessage(
  locale: ApiLocale,
  messageId: string,
  resolutionNote: string,
) {
  return contentMutation(
    locale,
    "content.contact-messages.resolve",
    "resolveContactMessage",
    { id: messageId },
    { resolutionNote },
  );
}

export async function loadContentCollection(
  locale: ApiLocale,
  path: `/${string}`,
  operationKey: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey,
      path,
      locale,
      parseData: collectionContent,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data as readonly Record<string, unknown>[];
}

export async function loadHeroImages(
  locale: ApiLocale,
  brandId: string,
  signal?: AbortSignal,
): Promise<readonly HeroImageViewModel[]> {
  return (
    await apiRequest({
      operationKey: "content.hero-images.list",
      path: generatedOperationPath("list_3", { query: { brandId } }),
      locale,
      parseData: (value) => {
        return Object.freeze(collectionContent(value).map(adaptHeroImage));
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

function adaptUploadGrant(value: unknown): UploadGrant {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new Error("Invalid upload grant");
  const record = value as Record<string, unknown>;
  const upload = record["upload"];
  if (typeof upload !== "object" || upload === null || Array.isArray(upload))
    throw new Error("Invalid upload target");
  const target = upload as Record<string, unknown>;
  if (
    typeof record["uploadRequestId"] !== "string" ||
    typeof record["safeDisplayFilename"] !== "string" ||
    typeof target["uploadUrl"] !== "string" ||
    typeof target["expiresAt"] !== "string" ||
    typeof target["requiredHeaders"] !== "object" ||
    target["requiredHeaders"] === null
  )
    throw new Error("Invalid upload grant");
  return {
    uploadRequestId: record["uploadRequestId"],
    ...(typeof record["completionToken"] === "string"
      ? { completionToken: record["completionToken"] }
      : {}),
    safeDisplayFilename: record["safeDisplayFilename"],
    upload: {
      uploadUrl: target["uploadUrl"],
      expiresAt: target["expiresAt"],
      requiredHeaders: target["requiredHeaders"] as Readonly<
        Record<string, string>
      >,
    },
  };
}

function adaptFileLifecycleReceipt(
  value: unknown,
  knownFileId?: string,
): FileLifecycleReceipt {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new TypeError("Invalid file lifecycle receipt");
  const record = value as Record<string, unknown>;
  const scanStatuses = new Set<FileScanStatus>([
    "PENDING",
    "CLEAN",
    "INFECTED",
    "FAILED",
  ]);
  const statuses = new Set<FileStatus>([
    "PENDING",
    "ACTIVE",
    "REJECTED",
    "QUARANTINED",
    "DELETED",
  ]);
  const fileId = typeof record["id"] === "string" ? record["id"] : knownFileId;
  if (fileId === undefined) throw new TypeError("Invalid file ID");
  if (
    typeof record["scanStatus"] !== "string" ||
    !scanStatuses.has(record["scanStatus"] as FileScanStatus)
  )
    throw new TypeError("Invalid file scan status");
  if (
    typeof record["status"] !== "string" ||
    !statuses.has(record["status"] as FileStatus)
  )
    throw new TypeError("Invalid file status");
  return Object.freeze({
    fileId,
    scanStatus: record["scanStatus"] as FileScanStatus,
    status: record["status"] as FileStatus,
  });
}

export async function uploadHeroImageFile(
  locale: ApiLocale,
  file: File,
  onState?: (state: UploadLifecycleState) => void,
): Promise<string> {
  const receipt = await executeCompleteUploadLifecycle(
    {
      originalFilename: file.name,
      contentType: file.type,
      sizeBytes: file.size,
      purpose: "BANNER_IMAGE",
    },
    file,
    {
      requestUpload: async (body) =>
        (
          await apiRequest({
            operationKey: "files.hero-image.upload-request",
            path: generatedOperationPath("createFileUploadRequest"),
            locale,
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body),
            idempotencyKey: crypto.randomUUID(),
            parseData: adaptUploadGrant,
            retryMode: "none",
          })
        ).data,
      uploadPrivate: (upload, blob, onProgress) =>
        directPrivateUpload(upload, blob, undefined, onProgress),
      completeUpload: async (requestId, completionToken) =>
        (
          await apiRequest({
            operationKey: "files.hero-image.complete",
            path: generatedOperationPath("completeFileUploadRequest", {
              path: { id: requestId },
            }),
            locale,
            method: "POST",
            ...(completionToken === undefined
              ? {}
              : { headers: { "X-Completion-Token": completionToken } }),
            idempotencyKey: crypto.randomUUID(),
            parseData: adaptFileLifecycleReceipt,
            retryMode: "none",
          })
        ).data,
      readFileStatus: async (fileId) =>
        (
          await apiRequest({
            operationKey: "files.hero-image.scan-status",
            path: generatedOperationPath("getFileScanStatus", {
              path: { id: fileId },
            }),
            locale,
            parseData: (value) => adaptFileLifecycleReceipt(value, fileId),
            retryMode: "safe-read",
          })
        ).data,
      ...(onState === undefined ? {} : { onState }),
    },
  );
  return receipt.fileId;
}

export async function createHeroImage(
  locale: ApiLocale,
  body: {
    readonly brandId: string;
    readonly fileAssetId: string;
    readonly altTextEn: string;
    readonly altTextAr: string;
  },
): Promise<HeroImageViewModel> {
  return (
    await apiRequest({
      operationKey: "content.hero-images.create",
      path: generatedOperationPath("create_5"),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
      parseData: adaptHeroImage,
      retryMode: "none",
    })
  ).data;
}

export async function removeHeroImage(
  locale: ApiLocale,
  imageId: string,
): Promise<void> {
  await apiRequest({
    operationKey: "content.hero-images.remove",
    path: generatedOperationPath("remove", { path: { id: imageId } }),
    locale,
    method: "DELETE",
    parseData: () => undefined,
    retryMode: "none",
  });
}

export async function reorderHeroImages(
  locale: ApiLocale,
  brandId: string,
  imageIds: readonly string[],
): Promise<readonly HeroImageViewModel[]> {
  return (
    await apiRequest({
      operationKey: "content.hero-images.reorder",
      path: generatedOperationPath("reorder"),
      locale,
      method: "PUT",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ brandId, imageIds }),
      parseData: (value) => {
        if (!Array.isArray(value)) throw new Error("Invalid hero image list");
        return Object.freeze(value.map(adaptHeroImage));
      },
      retryMode: "none",
    })
  ).data;
}
