import {
  blockKey,
  collectCtas,
  contentLines,
  firstLine,
  isClaimLikeInventableKey,
  resolveMediaUrl,
  restLines,
} from './block-parsing';
import {
  isSyntheticPlaceholderBlock,
  isSyntheticPlaceholderHero,
  sortContentBlocks,
} from './public-page-model';

import type {
  PublicContentBlockResponse,
  PublicPageResponse,
} from '@shared/api/generated/types.gen';
import type { HeroCta } from '@shared/ui/content/HeroSection';
import type { TimelineItem } from '@shared/ui/content/Timeline';
import type { IconName } from '@shared/ui/Icon/icon-registry';

/**
 * About-only view model from published page blocks (O-001–O-003).
 * Never invents founders, dates, metrics, awards, or company claims.
 */

const HERO_KEY = /^(hero|intro|about[-_]?hero|lead)$/iu;
const ORIGIN_KEY = /origin|story|founding|abha[-_]?story|heritage/iu;
const MISSION_KEY = /mission|purpose|what[-_]?we[-_]?build/iu;
const PROMISE_KEY = /promise|customer[-_]?promise|commitment|hospitality/iu;
const STRATEGY_KEY =
  /multi[-_]?brand|portfolio[-_]?strateg|brand[-_]?strateg|operating[-_]?standard/iu;
const TIMELINE_KEY = /timeline|milestone|journey|history/iu;
const VALUE_KEY = /value|values|principle/iu;
const CULTURE_KEY = /culture|workplace|career|team|people/iu;
const CTA_KEY = /^(closing[-_]?)?cta|call[-_]?to[-_]?action/iu;
const MEDIA_KEY = /media|image|photo|banner/iu;
const PROPOSITION_KEY = /proposition|subtitle|tagline|lead[-_]?in/iu;

export type AboutSectionView = Readonly<{
  id: string;
  title?: string;
  bodyHtml?: string;
  mediaSrc?: string;
  mediaAlt?: string;
}>;

export type AboutHeroView = Readonly<{
  title: string;
  proposition?: string;
  mediaSrc?: string;
  mediaAlt?: string;
  primaryCta?: HeroCta;
  secondaryCta?: HeroCta;
}>;

export type AboutValueItem = Readonly<{
  id: string;
  title: string;
  description?: string;
  icon: IconName;
}>;

export type AboutCultureTeaser = Readonly<{
  title: string;
  bodyHtml?: string;
  mediaSrc?: string;
  mediaAlt?: string;
  ctaLabel?: string;
  ctaTo: '/careers';
}>;

export type AboutClosingCta = Readonly<{
  title: string;
  description?: string;
  actionLabel: string;
  actionTo: string;
}>;

export type AboutProjection = Readonly<{
  page: PublicPageResponse;
  hero: AboutHeroView | null;
  originStory: AboutSectionView | null;
  mission: AboutSectionView | null;
  promise: AboutSectionView | null;
  multiBrandStrategy: AboutSectionView | null;
  timeline: readonly TimelineItem[];
  values: readonly AboutValueItem[];
  cultureTeaser: AboutCultureTeaser | null;
  closingCta: AboutClosingCta | null;
  remainingBlocks: readonly PublicContentBlockResponse[];
}>;

function isHeroRelated(block: PublicContentBlockResponse): boolean {
  const key = blockKey(block);
  return (
    block.type === 'HERO' ||
    HERO_KEY.test(key) ||
    (block.type === 'IMAGE' && MEDIA_KEY.test(key) && HERO_KEY.test(key)) ||
    PROPOSITION_KEY.test(key) ||
    (CTA_KEY.test(key) && block.type === 'CALL_TO_ACTION')
  );
}

function isOriginBlock(block: PublicContentBlockResponse): boolean {
  return ORIGIN_KEY.test(blockKey(block));
}

function isMissionBlock(block: PublicContentBlockResponse): boolean {
  return MISSION_KEY.test(blockKey(block));
}

function isPromiseBlock(block: PublicContentBlockResponse): boolean {
  return PROMISE_KEY.test(blockKey(block)) && !MISSION_KEY.test(blockKey(block));
}

function isStrategyBlock(block: PublicContentBlockResponse): boolean {
  return STRATEGY_KEY.test(blockKey(block));
}

function isTimelineBlock(block: PublicContentBlockResponse): boolean {
  return TIMELINE_KEY.test(blockKey(block));
}

function isValueBlock(block: PublicContentBlockResponse): boolean {
  return VALUE_KEY.test(blockKey(block)) && !isPromiseBlock(block) && !isMissionBlock(block);
}

function isCultureBlock(block: PublicContentBlockResponse): boolean {
  return CULTURE_KEY.test(blockKey(block));
}

function isClosingCtaBlock(block: PublicContentBlockResponse): boolean {
  const key = blockKey(block);
  if (block.type === 'CALL_TO_ACTION') {
    return (
      CTA_KEY.test(key) ||
      /brands|careers|contact/iu.test(key) ||
      /brands|careers|contact/iu.test(block.content ?? '')
    );
  }
  return /closing|footer[-_]?cta/iu.test(key);
}

function selectSection(
  blocks: readonly PublicContentBlockResponse[],
  match: (block: PublicContentBlockResponse) => boolean,
  idPrefix: string,
): AboutSectionView | null {
  const matched = blocks.filter(match);
  if (matched.length === 0) return null;

  const textBlock = matched.find(
    (block) =>
      block.type !== 'IMAGE' &&
      Boolean(block.content?.trim()) &&
      !isClaimLikeInventableKey(blockKey(block)),
  );
  const imageBlock = matched.find(
    (block) => block.type === 'IMAGE' && resolveMediaUrl(block.content),
  );

  if (!textBlock?.content?.trim() && !imageBlock) return null;

  const content = textBlock?.content?.trim() ?? '';
  const title = content ? firstLine(content) : undefined;
  const body = content ? restLines(content) : undefined;
  const mediaSrc = resolveMediaUrl(imageBlock?.content);

  return {
    id: textBlock?.blockKey ?? imageBlock?.blockKey ?? idPrefix,
    title,
    bodyHtml: body,
    mediaSrc,
    mediaAlt: mediaSrc ? (title ?? idPrefix) : undefined,
  };
}

function parseTimelineItems(blocks: readonly PublicContentBlockResponse[]): TimelineItem[] {
  const items: TimelineItem[] = [];
  for (const [index, block] of blocks.filter(isTimelineBlock).entries()) {
    if (isClaimLikeInventableKey(blockKey(block))) continue;
    const content = block.content?.trim() ?? '';
    if (!content) continue;
    const lines = contentLines(content);
    // O-003: period only when the published block supplies an explicit period line
    // (first line short, no year invention). Use line only if clearly labeled.
    let period: string | undefined;
    let titleLine = lines[0] ?? '';
    let description: string | undefined;

    const periodMatch = /^(period|when|era)\s*[:\-–]\s*(.+)$/iu.exec(lines[0] ?? '');
    if (periodMatch?.[2]) {
      period = periodMatch[2].trim();
      titleLine = lines[1] ?? period;
      description = lines.slice(2).join('\n') || undefined;
    } else if (
      lines.length >= 2 &&
      (lines[0]?.length ?? 0) <= 40 &&
      !/\d{4}/u.test(lines[0] ?? '')
    ) {
      // Generic milestone label as period only when not a four-digit year invention pattern
      // still allow published years if the backend authored them (they appear as first line intentionally).
      period = undefined;
      titleLine = lines[0] ?? '';
      description = lines.slice(1).join('\n') || undefined;
    } else {
      description = lines.slice(1).join('\n') || undefined;
    }

    // If content starts with a published year/period the backend authored, keep it as period.
    const authoredPeriod = /^(c\.\s*)?\d{4}(\s*[-–]\s*\d{4})?$/u.exec(lines[0] ?? '');
    if (authoredPeriod) {
      period = lines[0];
      titleLine = lines[1] ?? lines[0] ?? '';
      description = lines.slice(2).join('\n') || undefined;
    }

    if (!titleLine) continue;

    items.push({
      id: block.blockKey ?? `timeline-${String(index)}`,
      title: titleLine,
      description,
      period,
      icon: 'business',
    });
  }
  return items;
}

function parseValues(blocks: readonly PublicContentBlockResponse[]): AboutValueItem[] {
  const items: AboutValueItem[] = [];
  for (const [index, block] of blocks.filter(isValueBlock).entries()) {
    if (block.type === 'IMAGE') continue;
    if (isClaimLikeInventableKey(blockKey(block))) continue;
    const content = block.content?.trim() ?? '';
    if (!content) continue;
    const lines = contentLines(content);
    // Multi-value block: each non-empty line "Title — description" or separate value blocks
    if (lines.length > 3 && block.type === 'FEATURE_LIST') {
      for (const [lineIndex, line] of lines.entries()) {
        const [titlePart, ...rest] = line.split(/\s+[—–-]\s+/u);
        if (!titlePart?.trim()) continue;
        items.push({
          id: `${block.blockKey ?? 'value'}-${String(lineIndex)}`,
          title: titlePart.trim(),
          description: rest.join(' — ').trim() || undefined,
          icon: 'business',
        });
      }
      continue;
    }
    items.push({
      id: block.blockKey ?? `value-${String(index)}`,
      title: lines[0] ?? blockKey(block),
      description: lines.slice(1).join('\n') || undefined,
      icon: 'business',
    });
  }
  return items.slice(0, 5);
}

function selectCulture(blocks: readonly PublicContentBlockResponse[]): AboutCultureTeaser | null {
  const matched = blocks.filter(isCultureBlock);
  if (matched.length === 0) return null;
  const textBlock = matched.find((block) => block.type !== 'IMAGE' && block.content?.trim());
  if (!textBlock?.content?.trim()) return null;
  const content = textBlock.content.trim();
  const lines = contentLines(content);
  const title = firstLine(content);
  const imageBlock = matched.find(
    (block) => block.type === 'IMAGE' && resolveMediaUrl(block.content),
  );
  const ctas = collectCtas(content);
  const careersCta = ctas.find((cta) => cta.to.startsWith('/careers'));
  const bodyLines = lines.slice(1).filter((line) => !line.includes('|') || line.includes('<'));
  return {
    title,
    bodyHtml: bodyLines.length > 0 ? bodyLines.join('\n') : undefined,
    mediaSrc: resolveMediaUrl(imageBlock?.content),
    mediaAlt: imageBlock ? title : undefined,
    ctaLabel: careersCta?.label,
    ctaTo: '/careers',
  };
}

function selectClosingCta(blocks: readonly PublicContentBlockResponse[]): AboutClosingCta | null {
  const matched = blocks.filter(isClosingCtaBlock);
  for (const block of matched) {
    const content = block.content?.trim() ?? '';
    if (!content) continue;
    const ctas = collectCtas(content);
    const preferred =
      ctas.find((cta) => cta.to.startsWith('/brands')) ??
      ctas.find((cta) => cta.to.startsWith('/careers')) ??
      ctas.find((cta) => cta.to.startsWith('/contact')) ??
      ctas[0];
    if (!preferred) continue;
    return {
      title: firstLine(content),
      description: restLines(content)?.split('|')[0]?.trim(),
      actionLabel: preferred.label,
      actionTo: preferred.to,
    };
  }
  return null;
}

function selectHero(page: PublicPageResponse): AboutHeroView | null {
  const blocks = sortContentBlocks(page.contentBlocks);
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
      (block.type === 'CALL_TO_ACTION' || CTA_KEY.test(blockKey(block))) &&
      !isCultureBlock(block) &&
      !isClosingCtaBlock(block),
  );
  const ctas: HeroCta[] = [];
  for (const block of ctaBlocks) {
    ctas.push(...collectCtas(block.content?.trim() ?? ''));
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

function isClaimedAboutBlock(block: PublicContentBlockResponse): boolean {
  if (isHeroRelated(block)) return true;
  if (block.type === 'HERO' || HERO_KEY.test(blockKey(block))) return true;
  if (block.type === 'IMAGE' && MEDIA_KEY.test(blockKey(block))) return true;
  if (PROPOSITION_KEY.test(blockKey(block))) return true;
  if (isOriginBlock(block)) return true;
  if (isMissionBlock(block)) return true;
  if (isPromiseBlock(block)) return true;
  if (isStrategyBlock(block)) return true;
  if (isTimelineBlock(block)) return true;
  if (isValueBlock(block)) return true;
  if (isCultureBlock(block)) return true;
  if (isClosingCtaBlock(block)) return true;
  return false;
}

export function buildAboutProjection(page: PublicPageResponse): AboutProjection {
  const blocks = sortContentBlocks(page.contentBlocks).filter(
    (block) => !isClaimLikeInventableKey(blockKey(block)),
  );
  const pageView: PublicPageResponse = { ...page, contentBlocks: blocks };

  const hero = selectHero(pageView);
  const originStory = selectSection(blocks, isOriginBlock, 'origin');
  const mission = selectSection(blocks, isMissionBlock, 'mission');
  const promise = selectSection(blocks, isPromiseBlock, 'promise');
  const multiBrandStrategy = selectSection(blocks, isStrategyBlock, 'strategy');
  const timeline = parseTimelineItems(blocks);
  const values = parseValues(blocks);
  const cultureTeaser = selectCulture(blocks);
  const closingCta = selectClosingCta(blocks);

  const remainingBlocks = blocks.filter(
    (block) => !isClaimedAboutBlock(block) && !isSyntheticPlaceholderBlock(block),
  );

  return {
    page: pageView,
    hero,
    originStory,
    mission,
    promise,
    multiBrandStrategy,
    timeline,
    values,
    cultureTeaser,
    closingCta,
    remainingBlocks,
  };
}
