/**
 * Legal document view projection (T-003).
 * Uses only PublicLegalDocumentResponse fields; never invents legal text.
 * TOC/sections are derived from published body headings when present.
 */

import type { PublicLegalDocumentResponse } from '@shared/api/generated/types.gen';
import type { LegalTocItem } from '@shared/ui/legal/LegalDocumentReader';

export type LegalRelatedLink = Readonly<{
  /** SPA path for related policy navigation. */
  to: '/privacy' | '/terms' | '/cookies' | '/contact';
  /** i18n key under routes.* */
  labelKey: 'privacy' | 'terms' | 'cookies' | 'contact';
  /** Backend type this link corresponds to (contact is a route, not a legal type). */
  legalType?: PublicLegalDocumentResponse['type'] | 'CONTACT';
}>;

export type LegalDocumentSection = Readonly<{
  id: string;
  label: string;
  level: 2 | 3 | 4;
}>;

export type LegalDocumentProjection = Readonly<{
  type: PublicLegalDocumentResponse['type'];
  title: string;
  version: string | undefined;
  publishedAt: string | undefined;
  /** Sanitization happens at render; body may be HTML or plain text. */
  body: string;
  sections: readonly LegalDocumentSection[];
  toc: readonly LegalTocItem[];
  related: readonly LegalRelatedLink[];
  inventsBody: false;
}>;

function slugifyHeading(label: string, index: number): string {
  const base = label
    .trim()
    .toLowerCase()
    .replace(/[^\p{L}\p{N}]+/gu, '-')
    .replace(/^-+|-+$/gu, '')
    .slice(0, 64);
  return base || `section-${String(index + 1)}`;
}

/**
 * Extract anchored sections from published body HTML headings (h2–h4).
 * Does not invent section titles when headings are absent.
 */
export function extractLegalSectionsFromBody(body: string | undefined): LegalDocumentSection[] {
  if (!body?.trim()) return [];
  const sections: LegalDocumentSection[] = [];
  const used = new Set<string>();
  const pattern = /<h([2-4])\b([^>]*)>([\s\S]*?)<\/h\1>/giu;
  let match: RegExpExecArray | null;
  let index = 0;
  while ((match = pattern.exec(body)) !== null) {
    const level = Number(match[1]) as 2 | 3 | 4;
    const attrs = match[2] ?? '';
    const inner = match[3] ?? '';
    const label = inner.replace(/<[^>]+>/gu, '').trim();
    if (!label) {
      index += 1;
      continue;
    }
    const idAttr = /\bid\s*=\s*["']([^"']+)["']/iu.exec(attrs);
    const fromAttr = idAttr?.[1]?.trim();
    let id = fromAttr && fromAttr.length > 0 ? fromAttr : slugifyHeading(label, index);
    if (used.has(id)) {
      id = `${id}-${String(index + 1)}`;
    }
    used.add(id);
    sections.push(Object.freeze({ id, label, level }));
    index += 1;
  }
  return sections;
}

/**
 * Ensure heading tags in body carry stable ids for TOC deep links.
 * Only rewrites opening tags when an id is missing.
 */
export function injectHeadingIds(body: string, sections: readonly LegalDocumentSection[]): string {
  if (!body.trim() || sections.length === 0) return body;
  let sectionIndex = 0;
  return body.replace(
    /<h([2-4])\b([^>]*)>([\s\S]*?)<\/h\1>/giu,
    (full, levelRaw: string, attrsRaw: string, innerRaw: string) => {
      const level = levelRaw;
      const attrs = attrsRaw;
      const inner = innerRaw;
      const label = inner.replace(/<[^>]+>/gu, '').trim();
      if (!label) return full;
      const section = sections[sectionIndex];
      sectionIndex += 1;
      if (!section) return full;
      if (/\bid\s*=/iu.test(attrs)) return full;
      return `<h${level} id="${section.id}"${attrs}>${inner}</h${level}>`;
    },
  );
}

/** Related policy destinations for a given legal type (SPA routes only). */
export function relatedPoliciesForType(
  type: PublicLegalDocumentResponse['type'] | undefined,
  options: Readonly<{ cookieConsentEnabled: boolean }> = { cookieConsentEnabled: false },
): readonly LegalRelatedLink[] {
  const links: LegalRelatedLink[] = [];
  if (type !== 'PRIVACY_POLICY') {
    links.push({ to: '/privacy', labelKey: 'privacy', legalType: 'PRIVACY_POLICY' });
  }
  if (type !== 'TERMS_AND_CONDITIONS') {
    links.push({ to: '/terms', labelKey: 'terms', legalType: 'TERMS_AND_CONDITIONS' });
  }
  if (options.cookieConsentEnabled && type !== 'COOKIE_POLICY') {
    links.push({ to: '/cookies', labelKey: 'cookies', legalType: 'COOKIE_POLICY' });
  }
  links.push({ to: '/contact', labelKey: 'contact', legalType: 'CONTACT' });
  return Object.freeze(links);
}

export function buildLegalDocumentProjection(
  document: PublicLegalDocumentResponse,
  options: Readonly<{ cookieConsentEnabled?: boolean }> = {},
): LegalDocumentProjection | null {
  const title = document.title?.trim();
  const bodyRaw = document.body?.trim();
  if (!title || !bodyRaw) return null;

  const sections = extractLegalSectionsFromBody(bodyRaw);
  const body = injectHeadingIds(bodyRaw, sections);
  const toc = sections.map((section) => Object.freeze({ id: section.id, label: section.label }));

  return Object.freeze({
    type: document.type,
    title,
    version: document.version?.trim() ? document.version.trim() : undefined,
    publishedAt: document.publishedAt,
    body,
    sections: Object.freeze(sections),
    toc: Object.freeze(toc),
    related: relatedPoliciesForType(document.type, {
      cookieConsentEnabled: Boolean(options.cookieConsentEnabled),
    }),
    inventsBody: false,
  });
}
