import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  adaptContactMessageForTriage,
  adaptContentPage,
  type ContactMessageTriageItem,
  type ContentPageViewModel,
  type PageType,
} from "./model";

export interface ContentPageWriteRequest {
  readonly slug: string;
  readonly titleEn: string;
  readonly titleAr: string;
  readonly pageType: PageType;
}

export async function loadContentPages(
  locale: ApiLocale,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "content.pages.list",
      path: "/api/v1/content/pages",
      locale,
      parseData: (value) => {
        if (!Array.isArray(value)) throw new Error("Invalid content page list");
        return Object.freeze(value.map(adaptContentPage));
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
      path: "/api/v1/content/contact-messages",
      locale,
      parseData: (value) => {
        if (!Array.isArray(value))
          throw new Error("Invalid contact-message list");
        return Object.freeze(value.map(adaptContactMessageForTriage));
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

export function createContentPage(
  locale: ApiLocale,
  body: ContentPageWriteRequest,
) {
  return writeContentPage(
    locale,
    "content.pages.create",
    "/api/v1/content/pages",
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
    `/api/v1/content/pages/${encodeURIComponent(pageId)}`,
    "PATCH",
    body,
  );
}

export function publishContentPage(locale: ApiLocale, pageId: string) {
  return writeContentPage(
    locale,
    "content.pages.publish",
    `/api/v1/content/pages/${encodeURIComponent(pageId)}/publish`,
    "POST",
  );
}
