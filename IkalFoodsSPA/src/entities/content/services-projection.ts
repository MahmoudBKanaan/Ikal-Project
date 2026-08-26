import {
  blockKey,
  collectDestinations,
  contentLines,
  firstLine,
  isRestrictedBusinessClaimBlock,
  resolveMediaUrl,
  restLines,
  type ResolvedDestination,
} from './block-parsing';
import { isSyntheticPlaceholderHero, sortContentBlocks } from './public-page-model';

import type {
  PublicContentBlockResponse,
  PublicPageResponse,
} from '@shared/api/generated/types.gen';
import type { HeroCta } from '@shared/ui/content/HeroSection';
import type { IconName } from '@shared/ui/Icon/icon-registry';

/**
 * Services-only view model from published page blocks (O-005–O-011).
 * Availability qualifiers and channel coverage come only from backend content.
 */

const HERO_KEY = /^(hero|intro|services[-_]?hero|lead)$/iu;
const SERVICE_KEY =
  /service|channel|ordering|drive[-_]?through|in[-_]?branch|branch|storefront|physical/iu;
const DIGITAL_KEY = /digital|app|website|web[-_]?site|social|online[-_]?order/iu;
const CAREERS_KEY = /career|job|recruit|applicant/iu;
const CONTACT_KEY = /contact|enquiry|inquiry|business[-_]?enquir/iu;
const PRINCIPLE_KEY =
  /principle|experience[-_]?principle|design[-_]?principle|clarity|accessibility|privacy|bilingual/iu;
const CTA_KEY = /^(closing[-_]?)?cta|call[-_]?to[-_]?action/iu;
const MEDIA_KEY = /media|image|photo|banner/iu;
const PROPOSITION_KEY = /proposition|subtitle|tagline|lead[-_]?in/iu;

export type ServicesHeroView = Readonly<{
  title: string;
  proposition?: string;
  mediaSrc?: string;
  mediaAlt?: string;
  primaryCta?: HeroCta;
  secondaryCta?: HeroCta;
}>;

export type ServiceCardItem = Readonly<{
  id: string;
  title: string;
  description?: string;
  /** Backend-authored availability only — never universal promises (O-006/O-007). */
  qualifier?: string;
  icon: IconName;
  ctaLabel?: string;
  /** Internal SPA path when destination is internal. */
  ctaTo?: string;
  /** Safe external URL when destination is external (O-011). */
  externalHref?: string;
  /** True when a CTA was present but the destination is missing/unsafe (O-011). */
  destinationUnavailable?: boolean;
  /** True when content describes brand-specific digital channels. */
  brandSpecificChannel: boolean;
}>;

export type ServicesClosingCta = Readonly<{
  title: string;
  description?: string;
  actionLabel: string;
  actionTo: string;
}>;

export type ServicesProjection = Readonly<{
  page: PublicPageResponse;
  hero: ServicesHeroView | null;
  serviceCards: readonly ServiceCardItem[];
  digitalChannels: readonly ServiceCardItem[];
  /** Guidance copy for digital channels — only when published (O-007). */
  digitalGuidance?: string;
  careersCard: ServiceCardItem | null;
  contactCard: ServiceCardItem | null;
  principles: readonly ServiceCardItem[];
  closingCta: ServicesClosingCta | null;
  remainingBlocks: readonly PublicContentBlockResponse[];
  /** True when restricted claim blocks were suppressed (O-009). */
  restrictedClaimsSuppressed: boolean;
}>;

export function mapServiceIcon(key: string, content: string): IconName {
  const identity = `${key} ${firstLine(content)}`.toLowerCase();
  const haystack = `${key} ${content}`.toLowerCase();
  if (/drive[-_\s]?through|drive thru/u.test(identity)) return 'driveThrough';
  if (/in[-_\s]?branch|branch|storefront|physical channel/u.test(identity)) return 'storefront';
  if (/brand (creation|development)|identity|positioning|operating design/u.test(identity)) {
    return 'brandDesign';
  }
  if (/menu|قوائم|القوائم/u.test(identity)) return 'menuBook';
  if (/seasonal|event|temporary food|موسمي|فعاليات|الفعاليات/u.test(identity)) return 'event';
  if (/mobile app|brand app|\bapps?\b|تطبيق/u.test(identity)) return 'mobileApp';
  if (/website|web[-_\s]?site|partner site|موقع إلكتروني/u.test(identity)) return 'website';
  if (/partner|third[-_\s]?party|agreed project|شركاء|أطراف أخرى/u.test(identity)) {
    return 'handshake';
  }
  if (/restaurant|café|cafe|dining|food service|مطاعم|المطاعم|مقاهي/u.test(identity)) {
    return 'restaurant';
  }
  if (/career|job|work|recruit|applicant/u.test(identity)) return 'work';
  if (/contact|enquir|inquiry/u.test(identity)) return 'contact';
  if (/social|share/u.test(identity)) return 'share';
  if (/delivery|توصيل/u.test(identity)) return 'delivery';
  if (/pickup|استلام/u.test(identity)) return 'pickup';
  if (/digital ordering|online[-_\s]?order|customer channel|طلب رقمي/u.test(identity)) {
    return 'shoppingBag';
  }
  if (/accessibility|إتاحة|سهولة الوصول/u.test(identity)) return 'accessibility';
  if (/clarity|clear|وضوح/u.test(identity)) return 'visibility';
  if (/web|site|digital|online|language|bilingual|لغة|ثنائية/u.test(haystack)) return 'language';
  if (/privacy|policy|principle/u.test(haystack)) return 'policy';
  if (/location|place/u.test(haystack)) return 'location';
  return 'article';
}

function applyDestination(
  destinations: readonly ResolvedDestination[],
): Pick<ServiceCardItem, 'ctaLabel' | 'ctaTo' | 'externalHref' | 'destinationUnavailable'> {
  const primary = destinations[0];
  if (!primary) return {};
  if (primary.kind === 'internal' && primary.href) {
    return { ctaLabel: primary.label, ctaTo: primary.href };
  }
  if (primary.kind === 'external' && primary.href) {
    return { ctaLabel: primary.label, externalHref: primary.href };
  }
  return {
    ctaLabel: primary.label,
    destinationUnavailable: true,
  };
}

function parseServiceCard(
  block: PublicContentBlockResponse,
  index: number,
  brandSpecificHint: boolean,
): ServiceCardItem | null {
  if (isRestrictedBusinessClaimBlock(block)) return null;
  if (block.type === 'IMAGE') return null;
  const content = block.content?.trim() ?? '';
  if (!content) return null;

  const lines = contentLines(content);
  const key = blockKey(block);
  const title = lines[0] ?? (key || `service-${String(index)}`);
  if (!title.trim()) return null;

  const bodyLines = lines.slice(1);
  const destinations = collectDestinations(content);
  const lastLine = bodyLines.at(-1);
  const qualifier =
    bodyLines.length > 0 &&
    lastLine &&
    lastLine.length <= 100 &&
    !lastLine.includes('<') &&
    !lastLine.includes('|') &&
    (/available|varies|where|selected|some|not all|brand|when|may|optional|if offered/iu.test(
      lastLine,
    ) ||
      bodyLines.length > 1)
      ? lastLine
      : undefined;
  const descriptionLines = qualifier && bodyLines.length > 0 ? bodyLines.slice(0, -1) : bodyLines;
  const description =
    descriptionLines.filter((line) => !line.includes('|')).join('\n') || undefined;

  const brandSpecificChannel =
    brandSpecificHint ||
    DIGITAL_KEY.test(key) ||
    /individual brand|each brand|varies by brand|not all brands|where available/iu.test(content);

  return {
    id: block.blockKey ?? `service-${String(index)}`,
    title,
    description,
    qualifier,
    icon: mapServiceIcon(key, content),
    brandSpecificChannel,
    ...applyDestination(destinations),
  };
}

function selectHero(page: PublicPageResponse): ServicesHeroView | null {
  const blocks = sortContentBlocks(page.contentBlocks).filter(
    (block) => !isRestrictedBusinessClaimBlock(block),
  );
  const heroBlock = blocks.find((block) => block.type === 'HERO' || HERO_KEY.test(blockKey(block)));
  if (heroBlock && isSyntheticPlaceholderHero(heroBlock)) return null;
  const titleFromHero = heroBlock?.content?.trim();
  const title = titleFromHero ? firstLine(titleFromHero) : page.title?.trim();
  if (!title) return null;

  const propositionBlock = blocks.find(
    (block) => PROPOSITION_KEY.test(blockKey(block)) && block.content?.trim(),
  );
  const proposition =
    propositionBlock?.content?.trim() ?? (titleFromHero ? restLines(titleFromHero) : undefined);

  const mediaBlock = blocks.find(
    (block) =>
      block.type === 'IMAGE' &&
      (MEDIA_KEY.test(blockKey(block)) || HERO_KEY.test(blockKey(block))) &&
      resolveMediaUrl(block.content),
  );

  const ctaBlocks = blocks.filter(
    (block) =>
      block.type === 'CALL_TO_ACTION' &&
      !CAREERS_KEY.test(blockKey(block)) &&
      !CONTACT_KEY.test(blockKey(block)) &&
      !/closing/iu.test(blockKey(block)),
  );
  const ctas: HeroCta[] = [];
  for (const block of ctaBlocks) {
    for (const destination of collectDestinations(block.content?.trim() ?? '')) {
      if (destination.kind === 'internal' && destination.href) {
        ctas.push({ label: destination.label, to: destination.href });
      }
    }
  }

  return {
    title,
    proposition: proposition?.trim() ? proposition : undefined,
    mediaSrc: resolveMediaUrl(mediaBlock?.content),
    mediaAlt: mediaBlock ? title : undefined,
    primaryCta: ctas[0],
    secondaryCta: ctas[1],
  };
}

function isHeroRelated(block: PublicContentBlockResponse): boolean {
  const key = blockKey(block);
  return (
    block.type === 'HERO' ||
    HERO_KEY.test(key) ||
    PROPOSITION_KEY.test(key) ||
    (block.type === 'IMAGE' && MEDIA_KEY.test(key))
  );
}

function isDigitalGuidanceBlock(block: PublicContentBlockResponse): boolean {
  return /digital[-_]?guidance|channel[-_]?guidance|ordering[-_]?note/iu.test(blockKey(block));
}

function isDigitalBlock(block: PublicContentBlockResponse): boolean {
  if (isRestrictedBusinessClaimBlock(block)) return false;
  if (isDigitalGuidanceBlock(block)) return false;
  return DIGITAL_KEY.test(blockKey(block)) && !CAREERS_KEY.test(blockKey(block));
}

function isPhysicalServiceBlock(block: PublicContentBlockResponse): boolean {
  if (isRestrictedBusinessClaimBlock(block)) return false;
  if (
    isDigitalBlock(block) ||
    CAREERS_KEY.test(blockKey(block)) ||
    CONTACT_KEY.test(blockKey(block))
  ) {
    return false;
  }
  if (PRINCIPLE_KEY.test(blockKey(block))) return false;
  return (
    block.type === 'FEATURE_LIST' ||
    block.type === 'IMAGE_TEXT' ||
    (block.type === 'RICH_TEXT' && SERVICE_KEY.test(blockKey(block))) ||
    SERVICE_KEY.test(blockKey(block))
  );
}

function isCareersBlock(block: PublicContentBlockResponse): boolean {
  return CAREERS_KEY.test(blockKey(block)) && !isRestrictedBusinessClaimBlock(block);
}

function isContactBlock(block: PublicContentBlockResponse): boolean {
  return CONTACT_KEY.test(blockKey(block)) && !isRestrictedBusinessClaimBlock(block);
}

function isPrincipleBlock(block: PublicContentBlockResponse): boolean {
  return PRINCIPLE_KEY.test(blockKey(block)) && !isRestrictedBusinessClaimBlock(block);
}

function isClosingCtaBlock(block: PublicContentBlockResponse): boolean {
  const key = blockKey(block);
  if (block.type !== 'CALL_TO_ACTION' && !/closing|footer[-_]?cta/iu.test(key)) return false;
  return (
    CTA_KEY.test(key) ||
    /brands|contact/iu.test(key) ||
    /brands|contact/iu.test(block.content ?? '')
  );
}

function selectClosingCta(
  blocks: readonly PublicContentBlockResponse[],
): ServicesClosingCta | null {
  for (const block of blocks.filter(isClosingCtaBlock)) {
    if (isRestrictedBusinessClaimBlock(block)) continue;
    const content = block.content?.trim() ?? '';
    if (!content) continue;
    const destinations = collectDestinations(content);
    const preferred =
      destinations.find(
        (destination) => destination.kind === 'internal' && destination.href?.startsWith('/brands'),
      ) ??
      destinations.find(
        (destination) =>
          destination.kind === 'internal' && destination.href?.startsWith('/contact'),
      ) ??
      destinations.find((destination) => destination.kind === 'internal' && destination.href);
    if (!preferred?.href) continue;
    return {
      title: firstLine(content),
      description: restLines(content)?.split('|')[0]?.trim(),
      actionLabel: preferred.label,
      actionTo: preferred.href,
    };
  }
  return null;
}

function digitalGuidanceFromBlocks(
  blocks: readonly PublicContentBlockResponse[],
): string | undefined {
  const guidance = blocks.find(
    (block) =>
      /digital[-_]?guidance|channel[-_]?guidance|ordering[-_]?note/iu.test(blockKey(block)) &&
      block.content?.trim() &&
      !isRestrictedBusinessClaimBlock(block),
  );
  return guidance?.content?.trim();
}

export function buildServicesProjection(page: PublicPageResponse): ServicesProjection {
  const allBlocks = sortContentBlocks(page.contentBlocks);
  const restrictedClaimsSuppressed = allBlocks.some(isRestrictedBusinessClaimBlock);
  const blocks = allBlocks.filter((block) => !isRestrictedBusinessClaimBlock(block));

  const hero = selectHero({ ...page, contentBlocks: blocks });

  const serviceCards = blocks
    .filter(isPhysicalServiceBlock)
    .map((block, index) => parseServiceCard(block, index, false))
    .filter((item): item is ServiceCardItem => item !== null);

  const digitalChannels = blocks
    .filter(isDigitalBlock)
    .map((block, index) => parseServiceCard(block, index, true))
    .filter((item): item is ServiceCardItem => item !== null);

  const digitalGuidance = digitalGuidanceFromBlocks(blocks);

  const careersRaw = blocks.find(isCareersBlock);
  const careersParsed = careersRaw ? parseServiceCard(careersRaw, 0, false) : null;

  const contactRaw = blocks.find(isContactBlock);
  const contactParsed = contactRaw ? parseServiceCard(contactRaw, 0, false) : null;

  const principles = blocks
    .filter(isPrincipleBlock)
    .map((block, index) => parseServiceCard(block, index, false))
    .filter((item): item is ServiceCardItem => item !== null)
    .map((item) => ({ ...item, icon: item.icon === 'article' ? ('policy' as const) : item.icon }));

  const closingCta = selectClosingCta(blocks);

  const remainingBlocks = blocks.filter((block) => {
    if (isHeroRelated(block)) return false;
    if (isClosingCtaBlock(block)) return false;
    if (/digital[-_]?guidance|channel[-_]?guidance|ordering[-_]?note/iu.test(blockKey(block))) {
      return false;
    }
    if (isPhysicalServiceBlock(block) || isDigitalBlock(block) || isCareersBlock(block))
      return false;
    if (isContactBlock(block) || isPrincipleBlock(block)) return false;
    return true;
  });

  return {
    page: { ...page, contentBlocks: blocks },
    hero,
    serviceCards,
    digitalChannels,
    digitalGuidance,
    careersCard: careersParsed
      ? {
          ...careersParsed,
          icon: 'work',
          ctaTo: careersParsed.ctaTo ?? '/careers',
          externalHref: undefined,
          destinationUnavailable: false,
        }
      : null,
    contactCard: contactParsed
      ? {
          ...contactParsed,
          icon: 'contact',
          ctaTo: contactParsed.ctaTo ?? '/contact',
          externalHref: undefined,
          destinationUnavailable: false,
        }
      : null,
    principles,
    closingCta,
    remainingBlocks,
    restrictedClaimsSuppressed,
  };
}
