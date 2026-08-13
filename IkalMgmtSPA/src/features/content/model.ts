import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";

export const contentPermissions = Object.freeze({
  manage: "content.manage",
  contactMessageRead: "content.contact_message.read",
  fileManage: "file.manage",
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
  completeLists: false,
  detailReads: false,
  reorder: false,
  protectedPreview: false,
  unpublish: false,
  versionNote: false,
  publicationAuditResult: false,
});

export const contentPreviewPolicy = Object.freeze({
  anonymousDraftPreviewAllowed: false,
  protectedPreviewAvailable: false,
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
    mayManage: permissions.has(contentPermissions.manage),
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
  });
}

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
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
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
