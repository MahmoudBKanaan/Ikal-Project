import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";

export const contentPermissions = Object.freeze({
  manage: Permission.ContentManage,
  preview: Permission.ContentPreview,
  publish: Permission.ContentPublish,
  legalPublish: Permission.LegalPublish,
  contactMessageRead: Permission.ContentContactMessageRead,
  fileManage: Permission.FileManage,
});

export const contentPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  draftsAllowedInUrlsLogsOrAnalytics: false,
  contactMessagesAllowedInPersistentCache: false,
  signedUrlsAllowedInPersistenceOrLogs: false,
  fixturesMayContainRealData: false,
  clearOnLogoutOrScopeChange: true,
});

export const contentDisplayPolicy = Object.freeze({
  timeZone: "Asia/Riyadh",
  bidiIsolation: true,
  currency: "not-applicable-no-money-field",
});

export const cmsSections = Object.freeze([
  "pages",
  "blocks",
  "banners",
  "faqs",
  "legal-documents",
  "contact-messages",
  "files",
] as const);

export const contentContractCapabilities = Object.freeze({
  pageList: true,
  pageCreate: true,
  pageUpdate: true,
  pagePublish: true,
  completeLists: true,
  detailReads: true,
  reorder: true,
  protectedPreview: true,
  unpublish: true,
  versionNote: false,
  publicationAuditResult: false,
  heroImageList: true,
  heroImageUpload: true,
  heroImageRemove: true,
  heroImageReorder: true,
});

export interface HeroImageViewModel {
  readonly id: string;
  readonly brandId: string;
  readonly fileAssetId: string | null;
  readonly imageUrl: string;
  readonly altTextEn: string;
  readonly altTextAr: string;
  readonly sortOrder: number;
  readonly pixelWidth: number;
  readonly pixelHeight: number;
}

export function adaptHeroImage(value: unknown): HeroImageViewModel {
  if (!isRecord(value)) throw new Error("Invalid hero image");
  const sortOrder = value["sortOrder"];
  const pixelWidth = value["pixelWidth"];
  const pixelHeight = value["pixelHeight"];
  if (
    !Number.isInteger(sortOrder) ||
    Number(sortOrder) < 0 ||
    Number(sortOrder) > 9
  )
    throw new Error("Invalid hero image sortOrder");
  if (!Number.isInteger(pixelWidth) || Number(pixelWidth) <= 0)
    throw new Error("Invalid hero image pixelWidth");
  if (!Number.isInteger(pixelHeight) || Number(pixelHeight) <= 0)
    throw new Error("Invalid hero image pixelHeight");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    brandId: uuid(value["brandId"], "brandId"),
    fileAssetId:
      value["fileAssetId"] == null
        ? null
        : uuid(value["fileAssetId"], "fileAssetId"),
    imageUrl: text(value["imageUrl"], "imageUrl"),
    altTextEn: text(value["altTextEn"], "altTextEn"),
    altTextAr: text(value["altTextAr"], "altTextAr"),
    sortOrder: Number(sortOrder),
    pixelWidth: Number(pixelWidth),
    pixelHeight: Number(pixelHeight),
  });
}

export const HERO_ASPECT_WIDTH = 4970;
export const HERO_ASPECT_HEIGHT = 2297;
export const HERO_ASPECT_TOLERANCE = 0.01;

export function validateHeroImageDimensions(
  width: number,
  height: number,
): boolean {
  if (
    !Number.isFinite(width) ||
    !Number.isFinite(height) ||
    width <= 0 ||
    height <= 0
  )
    return false;
  const expected = HERO_ASPECT_WIDTH / HERO_ASPECT_HEIGHT;
  return (
    Math.abs(width / height - expected) <= expected * HERO_ASPECT_TOLERANCE
  );
}

export const contentPreviewPolicy = Object.freeze({
  anonymousDraftPreviewAllowed: false,
  protectedPreviewAvailable: true,
  publicEndpointsMayReturnPublishedOnly: true,
});

export interface BilingualContentDraft {
  readonly titleEn: string;
  readonly titleAr: string;
  readonly bodyEn: string;
  readonly bodyAr: string;
  readonly versionNote: string;
}

export function validateBilingualContentDraft(draft: BilingualContentDraft) {
  const errors: string[] = [];
  if (draft.titleEn.trim() === "") errors.push("titleEn");
  if (draft.titleAr.trim() === "") errors.push("titleAr");
  if (draft.bodyEn.trim() === "") errors.push("bodyEn");
  if (draft.bodyAr.trim() === "") errors.push("bodyAr");
  return Object.freeze(errors);
}

export function requirePublishConfirmation(
  pageId: string,
  confirmed: boolean,
): boolean {
  return pageId.trim() !== "" && confirmed;
}

export const contactMessageStatuses = Object.freeze([
  "NEW",
  "IN_REVIEW",
  "RESOLVED",
  "SPAM",
] as const);
export type ContactMessageStatus = (typeof contactMessageStatuses)[number];

export interface ContactMessageTriageItem {
  readonly id: string;
  readonly status: ContactMessageStatus;
  readonly sourcePage: string | null;
  readonly sourceApp: string | null;
  readonly submittedAt: UtcInstant;
}

export function adaptContactMessageForTriage(
  value: unknown,
): ContactMessageTriageItem {
  if (!isRecord(value)) throw new Error("Invalid contact message");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    status: enumValue(value["status"], contactMessageStatuses, "status"),
    sourcePage:
      value["sourcePage"] == null
        ? null
        : text(value["sourcePage"], "sourcePage"),
    sourceApp:
      value["sourceApp"] == null ? null : text(value["sourceApp"], "sourceApp"),
    submittedAt: parseUtcInstant(value["submittedAt"]),
  });
}

export function contactMessagesQueryKey(scope: CurrentScope) {
  return [...contentQueryKey(scope), "contact-messages"] as const;
}

export const contactMessageQueuePolicy = Object.freeze({
  readOnly: true,
  persistentCacheAllowed: false,
  queryTextAllowedInUrl: false,
  senderDataShownInQueue: false,
  messageBodyShownInQueue: false,
  loadDetailOnDemand: true,
});

export function contentAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayRead:
      permissions.has(Permission.ContentRead) ||
      permissions.has(contentPermissions.manage) ||
      permissions.has(contentPermissions.preview) ||
      permissions.has(contentPermissions.publish) ||
      permissions.has(contentPermissions.legalPublish) ||
      permissions.has(contentPermissions.contactMessageRead),
    mayManage: permissions.has(contentPermissions.manage),
    mayPreview: permissions.has(contentPermissions.preview),
    mayPublish: permissions.has(contentPermissions.publish),
    mayPublishLegal: permissions.has(contentPermissions.legalPublish),
    mayReadContactMessages: permissions.has(
      contentPermissions.contactMessageRead,
    ),
    mayManageFiles: permissions.has(contentPermissions.fileManage),
  });
}

export const pageTypes = Object.freeze([
  "HOME",
  "ABOUT",
  "BRANDS",
  "SERVICES",
  "CONTACT",
  "CAREERS",
  "FAQ",
  "PRIVACY_POLICY",
  "TERMS",
  "COOKIE_POLICY",
  "REFUND_POLICY",
  "DELIVERY_POLICY",
] as const);
export const pageStatuses = Object.freeze([
  "DRAFT",
  "PUBLISHED",
  "ARCHIVED",
] as const);
export type PageType = (typeof pageTypes)[number];
export type PageStatus = (typeof pageStatuses)[number];

export interface ContentPageViewModel {
  readonly id: string;
  readonly slug: string;
  readonly titleEn: string;
  readonly titleAr: string;
  readonly pageType: PageType;
  readonly status: PageStatus;
  readonly publishedAt: UtcInstant | null;
  readonly version: number;
}

export type PublicContentState =
  | { readonly kind: "loading" }
  | { readonly kind: "empty" }
  | { readonly kind: "filtered-empty" }
  | { readonly kind: "permission-limited" }
  | { readonly kind: "validation" }
  | { readonly kind: "conflict" }
  | { readonly kind: "rate-limited" }
  | { readonly kind: "integration-error" }
  | { readonly kind: "offline" }
  | { readonly kind: "disabled" }
  | { readonly kind: "submitting" }
  | { readonly kind: "not-found" }
  | {
      readonly kind: "success";
      readonly pages: readonly ContentPageViewModel[];
    };

export function adaptContentPage(value: unknown): ContentPageViewModel {
  if (!isRecord(value)) throw new Error("Invalid content page");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    slug: text(value["slug"], "slug"),
    titleEn: text(value["titleEn"], "titleEn"),
    titleAr: text(value["titleAr"], "titleAr"),
    pageType: enumValue(value["pageType"], pageTypes, "pageType"),
    status: enumValue(value["status"], pageStatuses, "status"),
    publishedAt:
      value["publishedAt"] == null
        ? null
        : parseUtcInstant(value["publishedAt"]),
    version: versionOf(value["version"]),
  });
}

export const contentBlockTypes = Object.freeze([
  "HERO",
  "RICH_TEXT",
  "IMAGE",
  "IMAGE_TEXT",
  "CALL_TO_ACTION",
  "FEATURE_LIST",
  "BRAND_GRID",
  "CONTACT_DETAILS",
] as const);
export type ContentBlockType = (typeof contentBlockTypes)[number];
export const contentBlockStatuses = Object.freeze([
  "ACTIVE",
  "INACTIVE",
] as const);
export type ContentBlockStatus = (typeof contentBlockStatuses)[number];

export interface ContentBlockViewModel {
  readonly id: string;
  readonly pageId: string;
  readonly blockKey: string;
  readonly contentEn: string;
  readonly contentAr: string;
  readonly type: ContentBlockType;
  readonly sortOrder: number;
  readonly status: ContentBlockStatus | null;
  readonly version: number;
}

export interface ContentPageDetailViewModel {
  readonly page: ContentPageViewModel;
  readonly blocks: readonly ContentBlockViewModel[];
}

export interface ContentPagePreviewViewModel {
  readonly page: ContentPageViewModel;
  readonly blocks: readonly ContentBlockViewModel[];
  readonly previewedAt: UtcInstant;
}

export const pageConflictFields = Object.freeze([
  "slug",
  "titleEn",
  "titleAr",
  "pageType",
] as const);

export const blockConflictFields = Object.freeze([
  "blockKey",
  "contentEn",
  "contentAr",
  "type",
  "sortOrder",
] as const);

export function adaptContentBlock(value: unknown): ContentBlockViewModel {
  if (!isRecord(value)) throw new Error("Invalid content block");
  const sortOrder = value["sortOrder"];
  if (!Number.isInteger(sortOrder) || Number(sortOrder) < 0) {
    throw new Error("Invalid sortOrder");
  }
  return Object.freeze({
    id: uuid(value["id"], "id"),
    pageId: uuid(value["pageId"], "pageId"),
    blockKey: text(value["blockKey"], "blockKey"),
    contentEn: text(value["contentEn"], "contentEn"),
    contentAr: text(value["contentAr"], "contentAr"),
    type: enumValue(value["type"], contentBlockTypes, "type"),
    sortOrder: Number(sortOrder),
    status:
      value["status"] == null
        ? null
        : enumValue(value["status"], contentBlockStatuses, "status"),
    version: versionOf(value["version"]),
  });
}

export function adaptContentPageDetail(
  value: unknown,
): ContentPageDetailViewModel {
  if (!isRecord(value)) throw new Error("Invalid content page detail");
  const page = adaptContentPage(value["page"]);
  const blocks = Array.isArray(value["blocks"])
    ? value["blocks"].map(adaptContentBlock)
    : [];
  return Object.freeze({ page, blocks: Object.freeze(blocks) });
}

export function adaptContentPagePreview(
  value: unknown,
): ContentPagePreviewViewModel {
  const detail = adaptContentPageDetail(value);
  if (!isRecord(value)) throw new Error("Invalid content preview");
  return Object.freeze({
    ...detail,
    previewedAt: parseUtcInstant(value["previewedAt"]),
  });
}

export const bannerStatuses = Object.freeze(["ACTIVE", "INACTIVE"] as const);
export type BannerStatus = (typeof bannerStatuses)[number];

export interface BannerViewModel {
  readonly id: string;
  readonly brandId: string | null;
  readonly titleEn: string;
  readonly titleAr: string;
  readonly imageFileId: string;
  readonly targetUrl: string | null;
  readonly status: BannerStatus;
  readonly version: number;
}

export function adaptBanner(value: unknown): BannerViewModel {
  if (!isRecord(value)) throw new Error("Invalid banner");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    brandId: value["brandId"] == null ? null : uuid(value["brandId"], "brandId"),
    titleEn: text(value["titleEn"], "titleEn"),
    titleAr: text(value["titleAr"], "titleAr"),
    imageFileId: text(value["imageFileId"], "imageFileId"),
    targetUrl:
      value["targetUrl"] == null
        ? null
        : text(value["targetUrl"], "targetUrl"),
    status: enumValue(value["status"], bannerStatuses, "status"),
    version: versionOf(value["version"]),
  });
}

export const faqStatuses = Object.freeze(["ACTIVE", "INACTIVE"] as const);
export type FaqStatus = (typeof faqStatuses)[number];

export interface FaqViewModel {
  readonly id: string;
  readonly questionEn: string;
  readonly questionAr: string;
  readonly answerEn: string;
  readonly answerAr: string;
  readonly sortOrder: number;
  readonly status: FaqStatus;
  readonly version: number;
}

export function adaptFaq(value: unknown): FaqViewModel {
  if (!isRecord(value)) throw new Error("Invalid FAQ");
  const sortOrder = value["sortOrder"];
  if (!Number.isInteger(sortOrder) || Number(sortOrder) < 0) {
    throw new Error("Invalid sortOrder");
  }
  return Object.freeze({
    id: uuid(value["id"], "id"),
    questionEn: text(value["questionEn"], "questionEn"),
    questionAr: text(value["questionAr"], "questionAr"),
    answerEn: text(value["answerEn"], "answerEn"),
    answerAr: text(value["answerAr"], "answerAr"),
    sortOrder: Number(sortOrder),
    status: enumValue(value["status"], faqStatuses, "status"),
    version: versionOf(value["version"]),
  });
}

export const legalDocumentTypes = Object.freeze([
  "PRIVACY_POLICY",
  "TERMS_AND_CONDITIONS",
  "COOKIE_POLICY",
  "LOYALTY_PROGRAM",
  "APPLICANT_PRIVACY_NOTICE",
  "CUSTOMER_PRIVACY_NOTICE",
  "EMPLOYEE_PRIVACY_NOTICE",
  "REFUND_POLICY",
  "DELIVERY_POLICY",
] as const);
export type LegalDocumentType = (typeof legalDocumentTypes)[number];
export const legalDocumentStatuses = Object.freeze([
  "DRAFT",
  "PUBLISHED",
  "ARCHIVED",
] as const);
export type LegalDocumentStatus = (typeof legalDocumentStatuses)[number];

export interface LegalDocumentViewModel {
  readonly id: string;
  readonly type: LegalDocumentType;
  readonly version: string;
  readonly titleEn: string;
  readonly titleAr: string;
  readonly bodyEn: string;
  readonly bodyAr: string;
  readonly status: LegalDocumentStatus;
  readonly publishedAt: UtcInstant | null;
  readonly lockVersion: number;
}

export function adaptLegalDocument(value: unknown): LegalDocumentViewModel {
  if (!isRecord(value)) throw new Error("Invalid legal document");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    type: enumValue(value["type"], legalDocumentTypes, "type"),
    version: text(value["version"], "version"),
    titleEn: text(value["titleEn"], "titleEn"),
    titleAr: text(value["titleAr"], "titleAr"),
    bodyEn: text(value["bodyEn"], "bodyEn"),
    bodyAr: text(value["bodyAr"], "bodyAr"),
    status: enumValue(value["status"], legalDocumentStatuses, "status"),
    publishedAt:
      value["publishedAt"] == null
        ? null
        : parseUtcInstant(value["publishedAt"]),
    lockVersion: versionOf(value["lockVersion"]),
  });
}

export function legalDocumentIsMutable(document: LegalDocumentViewModel) {
  return document.status === "DRAFT";
}

export interface ContactMessageDetailViewModel {
  readonly id: string;
  readonly senderName: string;
  readonly senderPhone: string | null;
  readonly senderEmail: string;
  readonly subject: string;
  readonly messageBody: string;
  readonly sourcePage: string | null;
  readonly sourceApp: string | null;
  readonly status: ContactMessageStatus;
  readonly submittedAt: UtcInstant;
  readonly resolvedBy: string | null;
  readonly resolvedAt: UtcInstant | null;
  readonly resolutionNote: string | null;
}

export function adaptContactMessageDetail(
  value: unknown,
): ContactMessageDetailViewModel {
  if (!isRecord(value)) throw new Error("Invalid contact message detail");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    senderName: text(value["senderName"], "senderName"),
    senderPhone:
      value["senderPhone"] == null
        ? null
        : text(value["senderPhone"], "senderPhone"),
    senderEmail: text(value["senderEmail"], "senderEmail"),
    subject: text(value["subject"], "subject"),
    messageBody: text(value["messageBody"], "messageBody"),
    sourcePage:
      value["sourcePage"] == null
        ? null
        : text(value["sourcePage"], "sourcePage"),
    sourceApp:
      value["sourceApp"] == null ? null : text(value["sourceApp"], "sourceApp"),
    status: enumValue(value["status"], contactMessageStatuses, "status"),
    submittedAt: parseUtcInstant(value["submittedAt"]),
    resolvedBy:
      value["resolvedBy"] == null
        ? null
        : uuid(value["resolvedBy"], "resolvedBy"),
    resolvedAt:
      value["resolvedAt"] == null
        ? null
        : parseUtcInstant(value["resolvedAt"]),
    resolutionNote:
      value["resolutionNote"] == null
        ? null
        : text(value["resolutionNote"], "resolutionNote"),
  });
}

export const HERO_MAX_IMAGES = 10;
export const HERO_MIN_IMAGES = 1;
export const HERO_MAX_BYTES = 10 * 1024 * 1024;
export const HERO_ACCEPTED_TYPES = Object.freeze([
  "image/jpeg",
  "image/png",
  "image/webp",
] as const);

export function validateHeroImageFile(file: {
  readonly type: string;
  readonly size: number;
}): string | null {
  if (
    !HERO_ACCEPTED_TYPES.includes(
      file.type as (typeof HERO_ACCEPTED_TYPES)[number],
    )
  ) {
    return "Hero image must be PNG, JPEG, or WebP";
  }
  if (file.size <= 0 || file.size > HERO_MAX_BYTES) {
    return "Hero image must be 10 MB or smaller";
  }
  return null;
}

export function heroCarouselCanAdd(count: number): boolean {
  return count < HERO_MAX_IMAGES;
}

export function heroCarouselCanRemove(count: number): boolean {
  return count > HERO_MIN_IMAGES;
}

export const heroPublicCachePolicy = Object.freeze({
  maxAgeSeconds: 30,
  mustRevalidate: true,
  persistence: "forbidden",
});

export function contentQueryKey(scope: CurrentScope) {
  return [
    "content",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ] as const;
}
function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}
function text(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new Error(`Invalid ${field}`);
  return value;
}
function uuid(value: unknown, field: string): string {
  const candidate = text(value, field);
  if (
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/iu.test(
      candidate,
    )
  )
    throw new Error(`Invalid ${field}`);
  return candidate;
}
function enumValue<T extends string>(
  value: unknown,
  allowed: readonly T[],
  field: string,
): T {
  if (typeof value !== "string" || !allowed.includes(value as T))
    throw new Error(`Invalid ${field}`);
  return value as T;
}
function versionOf(value: unknown): number {
  if (value == null) return 0;
  if (!Number.isInteger(value) || Number(value) < 0) {
    throw new Error("Invalid version");
  }
  return Number(value);
}
