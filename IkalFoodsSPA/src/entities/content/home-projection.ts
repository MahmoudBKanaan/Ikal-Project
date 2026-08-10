import { isSafeHttpUrl } from '@shared/ui/content/safe-html';

import { sortContentBlocks } from './public-page-model';

import type { PublicContentBlockResponse, PublicPageResponse } from '@shared/api/generated/types.gen';
import type { HeroCta } from '@shared/ui/content/HeroSection';

/**
 * Home-only view model derived strictly from published page blocks.
 * No invented company claims, locations, offers, or marketing copy.
 */

const PROPOSITION_KEY = /^(hero[-_]?)?(proposition|subtitle|tagline|value[-_]?prop)$/iu;
const MEDIA_KEY = /^(hero[-_]?)?(media|image|photo|banner[-_]?image)$/iu;
const CTA_KEY = /^(hero[-_]?)?cta/iu;
const SERVICE_KEY = /service|channel|ordering|drive[-_]?through|digital/iu;
const TRUST_KEY = /trust|abha|hospitality|promise|values|commitment/iu;
const CAREERS_KEY = /career|job|recruit|hiring|workplace|culture/iu;
const CONTACT_KEY = /contact|enquiry|inquiry|get[-_]?in[-_]?touch/iu;
/** Explicit offer exclusion — never render these on Home MVP (N-008). */
const OFFER_KEY = /offer|coupon|deal|discount|promo|promotion|voucher/iu;

export type HomeHeroView = Readonly<{
  title: string;
  proposition?: string;
  mediaSrc?: string;
  mediaAlt?: string;
  primaryCta?: HeroCta;
  secondaryCta?: HeroCta;
}>;

export type HomeServiceItem = Readonly<{
  id: string;
  title: string;
  description?: string;
  qualifier?: string;
  ctaLabel?: string;
  ctaTo?: string;
}>;

export type HomeTrustSection = Readonly<{
  title?: string;
  blocks: readonly PublicContentBlockResponse[];
}>;

export type HomeCareersTeaser = Readonly<{
  title: string;
  bodyHtml?: string;
  ctaLabel?: string;
  ctaTo: '/careers';
}>;

export type HomeContactCta = Readonly<{
  title: string;
  description?: string;
  actionLabel: string;
  actionTo: '/contact';
}>;

export type HomeProjection = Readonly<{
  page: PublicPageResponse;
  hero: HomeHeroView | null;
  services: readonly HomeServiceItem[];
  trust: HomeTrustSection | null;
  careersTeaser: HomeCareersTeaser | null;
  contactCta: HomeContactCta | null;
  remainingBlocks: readonly PublicContentBlockResponse[];
  /** True when offer-like blocks were present and stripped (N-008). */
  offersSuppressed: boolean;
}>;

function blockKey(block: PublicContentBlockResponse): string {
  return block.blockKey?.trim() ?? '';
}

function firstLine(text: string): string {
  return text.split(/\r?\n/u).map((line) => line.trim()).find(Boolean) ?? text.trim();
}

function restLines(text: string): string | undefined {
  const lines = text
    .split(/\r?\n/u)
    .map((line) => line.trim())
    .filter(Boolean);
  if (lines.length < 2) return undefined;
  return lines.slice(1).join('\n');
}

function extractInternalCtas(html: string): HeroCta[] {
  if (typeof document === 'undefined') return [];
  const template = document.createElement('template');
  template.innerHTML = html;
  const ctas: HeroCta[] = [];
  template.content.querySelectorAll('a[href]').forEach((anchor) => {
    const href = anchor.getAttribute('href');
    if (href === null) return;
    const trimmedHref = href.trim();
    const label = anchor.textContent.trim();
    if (!label) return;
    if (trimmedHref.startsWith('/') && !trimmedHref.startsWith('//')) {
      ctas.push({ label, to: trimmedHref });
    }
  });
  return ctas;
}

function parsePipeCtas(content: string): HeroCta[] {
  const parts = content
    .split('|')
    .map((part) => part.trim())
    .filter(Boolean);
  const ctas: HeroCta[] = [];
  for (let index = 0; index + 1 < parts.length; index += 2) {
    const label = parts[index];
    const to = parts[index + 1];
    if (label && to?.startsWith('/') && !to.startsWith('//')) {
      ctas.push({ label, to });
    }
  }
  return ctas;
}

export function isOfferLikeBlock(block: PublicContentBlockResponse): boolean {
  const key = blockKey(block);
  if (OFFER_KEY.test(key)) return true;
  const content = block.content?.toLowerCase() ?? '';
  // Only suppress when key or structured markers indicate offers — not ordinary words in prose.
  if (OFFER_KEY.test(key)) return true;
  if (/data-offer|class=["'][^"']*offer/iu.test(content)) return true;
  return false;
}

function isServiceBlock(block: PublicContentBlockResponse): boolean {
  if (isOfferLikeBlock(block)) return false;
  return (
    block.type === 'FEATURE_LIST' ||
    block.type === 'IMAGE_TEXT' ||
    (block.type === 'RICH_TEXT' && SERVICE_KEY.test(blockKey(block)))
  );
}

function isTrustBlock(block: PublicContentBlockResponse): boolean {
  if (isOfferLikeBlock(block)) return false;
  return TRUST_KEY.test(blockKey(block));
}

function isCareersBlock(block: PublicContentBlockResponse): boolean {
  if (isOfferLikeBlock(block)) return false;
  return CAREERS_KEY.test(blockKey(block));
}

function isContactBlock(block: PublicContentBlockResponse): boolean {
  if (isOfferLikeBlock(block)) return false;
  return (
    CONTACT_KEY.test(blockKey(block)) ||
    (block.type === 'CALL_TO_ACTION' && CONTACT_KEY.test(block.content ?? ''))
  );
}

function isHeroRelated(block: PublicContentBlockResponse): boolean {
  return (
    block.type === 'HERO' ||
    PROPOSITION_KEY.test(blockKey(block)) ||
    MEDIA_KEY.test(blockKey(block)) ||
    block.type === 'CALL_TO_ACTION' ||
    CTA_KEY.test(blockKey(block)) ||
    (block.type === 'IMAGE' && MEDIA_KEY.test(blockKey(block)))
  );
}

export function selectHomeHero(page: PublicPageResponse): HomeHeroView | null {
  const blocks = sortContentBlocks(page.contentBlocks).filter((block) => !isOfferLikeBlock(block));
  const heroBlock = blocks.find((block) => block.type === 'HERO');
  const titleFromHero = heroBlock?.content?.trim();
  const title = titleFromHero ? firstLine(titleFromHero) : page.title?.trim();
  if (!title) return null;

  const propositionBlock = blocks.find(
    (block) =>
      block.type === 'RICH_TEXT' &&
      PROPOSITION_KEY.test(blockKey(block)) &&
      Boolean(block.content?.trim()),
  );
  const propositionFromHero = titleFromHero ? restLines(titleFromHero) : undefined;
  const proposition = propositionBlock?.content?.trim() ?? propositionFromHero;

  const mediaBlock = blocks.find(
    (block) =>
      block.type === 'IMAGE' &&
      MEDIA_KEY.test(blockKey(block)) &&
      isSafeHttpUrl(block.content?.trim()),
  );
  const mediaSrc = mediaBlock?.content?.trim();

  const ctaBlocks = blocks.filter(
    (block) =>
      (block.type === 'CALL_TO_ACTION' || CTA_KEY.test(blockKey(block))) &&
      !isContactBlock(block) &&
      !isCareersBlock(block),
  );
  const ctas: HeroCta[] = [];
  for (const block of ctaBlocks) {
    const content = block.content?.trim() ?? '';
    if (!content) continue;
    const fromHtml = extractInternalCtas(content);
    if (fromHtml.length > 0) {
      ctas.push(...fromHtml);
      continue;
    }
    ctas.push(...parsePipeCtas(content));
  }

  return {
    title,
    proposition: proposition ?? undefined,
    mediaSrc: mediaSrc ?? undefined,
    mediaAlt: mediaSrc ? title : undefined,
    primaryCta: ctas[0],
    secondaryCta: ctas[1],
  };
}

export function selectHomeServices(page: PublicPageResponse): readonly HomeServiceItem[] {
  const blocks = sortContentBlocks(page.contentBlocks);
  return blocks.filter(isServiceBlock).map((block, index) => {
    const content = block.content?.trim() ?? '';
    const lines = content
      .split(/\r?\n/u)
      .map((line) => line.trim())
      .filter(Boolean);
    const key = blockKey(block);
    const title = lines[0] ?? (key.length > 0 ? key : `service-${String(index)}`);
    const bodyLines = lines.slice(1);
    const ctas = extractInternalCtas(content);
    const lastLine = bodyLines.at(-1);
    const qualifier =
      bodyLines.length > 1 && lastLine && lastLine.length <= 80 && !lastLine.includes('<')
        ? lastLine
        : undefined;
    const descriptionLines =
      qualifier && bodyLines.length > 0 ? bodyLines.slice(0, -1) : bodyLines;
    const description = descriptionLines.join('\n') || undefined;

    return {
      id: block.blockKey ?? `service-${String(index)}`,
      title,
      description,
      qualifier,
      ctaLabel: ctas[0]?.label,
      ctaTo: ctas[0]?.to,
    } satisfies HomeServiceItem;
  });
}

export function selectHomeTrust(page: PublicPageResponse): HomeTrustSection | null {
  const blocks = sortContentBlocks(page.contentBlocks).filter(isTrustBlock);
  if (blocks.length === 0) return null;

  const titleBlock = blocks.find((block) => /title|heading/iu.test(blockKey(block)));
  const bodyBlocks = titleBlock ? blocks.filter((block) => block !== titleBlock) : blocks;
  if (bodyBlocks.length === 0 && !titleBlock?.content?.trim()) return null;

  return {
    title: titleBlock?.content?.trim() ?? undefined,
    blocks: bodyBlocks.length > 0 ? bodyBlocks : titleBlock ? [titleBlock] : [],
  };
}

/** N-007: careers teaser only from approved careers-keyed published blocks. */
export function selectHomeCareersTeaser(page: PublicPageResponse): HomeCareersTeaser | null {
  const blocks = sortContentBlocks(page.contentBlocks).filter(isCareersBlock);
  if (blocks.length === 0) return null;

  const primary = blocks[0];
  if (!primary?.content?.trim()) return null;
  const content = primary.content.trim();
  const lines = content
    .split(/\r?\n/u)
    .map((line) => line.trim())
    .filter(Boolean);
  const title = firstLine(content);
  const bodyHtml = lines.length > 1 ? lines.slice(1).join('\n') : content.includes('<') ? content : undefined;
  const ctas = [...extractInternalCtas(content), ...parsePipeCtas(content)];
  const careersCta = ctas.find((cta) => cta.to.startsWith('/careers'));

  const richBody =
    bodyHtml && bodyHtml !== title
      ? bodyHtml
      : content.includes('<')
        ? content
        : undefined;

  return {
    title,
    bodyHtml: richBody,
    ctaLabel: careersCta?.label,
    ctaTo: '/careers',
  };
}

/**
 * N-007: contact CTA from contact-keyed published blocks only.
 * Falls back to null — route may still show chrome contact without business claims.
 */
export function selectHomeContactCta(page: PublicPageResponse): HomeContactCta | null {
  const blocks = sortContentBlocks(page.contentBlocks).filter(isContactBlock);
  if (blocks.length === 0) return null;

  const primary = blocks[0];
  if (!primary?.content?.trim()) return null;
  const content = primary.content.trim();
  const lines = content
    .split(/\r?\n/u)
    .map((line) => line.trim())
    .filter(Boolean);
  const title = firstLine(content);
  const description = restLines(content);
  const ctas = [...extractInternalCtas(content), ...parsePipeCtas(content)];
  const contactCta = ctas.find((cta) => cta.to.startsWith('/contact'));

  return {
    title,
    description: description && !description.includes('<') ? description : lines[1],
    actionLabel: contactCta?.label ?? title,
    actionTo: '/contact',
  };
}

export function buildHomeProjection(page: PublicPageResponse): HomeProjection {
  const all = sortContentBlocks(page.contentBlocks);
  const offersSuppressed = all.some(isOfferLikeBlock);
  const withoutOffers = all.filter((block) => !isOfferLikeBlock(block));
  const pageWithoutOffers: PublicPageResponse = {
    ...page,
    contentBlocks: withoutOffers,
  };

  const hero = selectHomeHero(pageWithoutOffers);
  const services = selectHomeServices(pageWithoutOffers);
  const trust = selectHomeTrust(pageWithoutOffers);
  const careersTeaser = selectHomeCareersTeaser(pageWithoutOffers);
  const contactCta = selectHomeContactCta(pageWithoutOffers);

  const remainingBlocks = withoutOffers.filter(
    (block) =>
      !isHeroRelated(block) &&
      !isServiceBlock(block) &&
      !isTrustBlock(block) &&
      !isCareersBlock(block) &&
      !isContactBlock(block) &&
      block.type !== 'BRAND_GRID' &&
      !isOfferLikeBlock(block),
  );

  return {
    page: pageWithoutOffers,
    hero,
    services,
    trust,
    careersTeaser,
    contactCta,
    remainingBlocks,
    offersSuppressed,
  };
}
