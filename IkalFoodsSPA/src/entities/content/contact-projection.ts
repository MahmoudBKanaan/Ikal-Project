import {
  blockKey,
  collectDestinations,
  contentLines,
  firstLine,
  resolveMediaUrl,
  restLines,
} from './block-parsing';
import { isSyntheticPlaceholderHero, sortContentBlocks } from './public-page-model';

import type {
  PublicContentBlockResponse,
  PublicPageResponse,
} from '@shared/api/generated/types.gen';
import type { HeroCta } from '@shared/ui/content/HeroSection';

/**
 * Contact page view model (R-001–R-002).
 * Phone, email, map, and social only when published on the Contact page projection.
 */

export type ContactChannelKind = 'phone' | 'email' | 'map' | 'social';

export type ContactChannel = Readonly<{
  id: string;
  kind: ContactChannelKind;
  label: string;
  /** tel:, mailto:, https:, or internal path — never invented. */
  href: string;
}>;

export type ContactHeroView = Readonly<{
  title: string;
  proposition?: string;
  mediaSrc?: string;
  mediaAlt?: string;
  primaryCta?: HeroCta;
}>;

export type ContactProjection = Readonly<{
  page: PublicPageResponse;
  hero: ContactHeroView | null;
  channels: readonly ContactChannel[];
  introHtml?: string;
  remainingBlocks: readonly PublicContentBlockResponse[];
}>;

const HERO_KEY = /^(hero|intro|contact[-_]?hero|lead)$/iu;
const PHONE_KEY = /phone|tel|mobile|call/iu;
const EMAIL_KEY = /email|mail|e-mail/iu;
const MAP_KEY = /map|location|address|directions|geo/iu;
const SOCIAL_KEY = /social|twitter|x\.com|instagram|linkedin|youtube|facebook|tiktok/iu;
const INTRO_KEY = /intro|about[-_]?contact|public[-_]?contact/iu;

function classifyChannel(key: string, content: string, href: string): ContactChannelKind | null {
  const hay = `${key} ${content} ${href}`.toLowerCase();
  if (href.startsWith('tel:') || PHONE_KEY.test(hay)) return 'phone';
  if (href.startsWith('mailto:') || EMAIL_KEY.test(hay)) return 'email';
  if (MAP_KEY.test(hay) || /maps\.google|goo\.gl\/maps|openstreetmap/iu.test(href)) return 'map';
  if (SOCIAL_KEY.test(hay)) return 'social';
  if (/^https?:\/\//iu.test(href)) return 'social';
  return null;
}

function normalizeChannelHref(raw: string, kindHint: ContactChannelKind | null): string | null {
  const trimmed = raw.trim();
  if (!trimmed) return null;

  if (trimmed.startsWith('tel:') || trimmed.startsWith('mailto:')) return trimmed;
  if (trimmed.startsWith('/') && !trimmed.startsWith('//')) return trimmed;
  if (/^https?:\/\//iu.test(trimmed)) return trimmed;

  // Plain phone / email from published content
  if (kindHint === 'phone' || /^[+0-9][\d\s()-]{6,}$/u.test(trimmed)) {
    const digits = trimmed.replace(/[^\d+]/gu, '');
    return digits ? `tel:${digits}` : null;
  }
  if (kindHint === 'email' || /^[^\s@]+@[^\s@]+\.[^\s@]+$/u.test(trimmed)) {
    return `mailto:${trimmed}`;
  }
  return null;
}

function channelsFromBlock(block: PublicContentBlockResponse): ContactChannel[] {
  const key = blockKey(block);
  const content = block.content?.trim() ?? '';
  if (!content) return [];

  const channels: ContactChannel[] = [];
  const destinations = collectDestinations(content);
  const lines = contentLines(content);

  if (destinations.length > 0) {
    for (const [index, destination] of destinations.entries()) {
      if (!destination.href) continue;
      const kind = classifyChannel(key, content, destination.href);
      if (!kind) continue;
      const href = normalizeChannelHref(destination.href, kind);
      if (!href) continue;
      channels.push({
        id: `${key || 'channel'}-${String(index)}`,
        kind,
        label: destination.label || firstLine(content),
        href,
      });
    }
    return channels;
  }

  // Plain published values: "Phone\n+966..." or blockKey phone with content value
  const kindFromKey = PHONE_KEY.test(key)
    ? 'phone'
    : EMAIL_KEY.test(key)
      ? 'email'
      : MAP_KEY.test(key)
        ? 'map'
        : SOCIAL_KEY.test(key)
          ? 'social'
          : null;

  if (kindFromKey) {
    const valueLine = lines.length > 1 ? lines[1] : lines[0];
    const href = normalizeChannelHref(valueLine ?? '', kindFromKey);
    if (href) {
      channels.push({
        id: key || kindFromKey,
        kind: kindFromKey,
        label: lines.length > 1 ? (lines[0] ?? kindFromKey) : kindFromKey,
        href,
      });
    }
  }

  // CONTACT_DETAILS blocks: scan each line for tel/email/url
  if (block.type === 'CONTACT_DETAILS' || /contact[-_]?detail/iu.test(key)) {
    for (const [index, line] of lines.entries()) {
      const telMatch = /(?:tel:)?([+0-9][\d\s()-]{6,})/u.exec(line);
      const emailMatch = /([^\s@]+@[^\s@]+\.[^\s@]+)/u.exec(line);
      const urlMatch = /(https?:\/\/\S+)/iu.exec(line);
      if (telMatch?.[1]) {
        const href = normalizeChannelHref(telMatch[1], 'phone');
        if (href) {
          channels.push({
            id: `contact-phone-${String(index)}`,
            kind: 'phone',
            label: line.replace(telMatch[0], '').trim() || 'Phone',
            href,
          });
        }
      } else if (emailMatch?.[1]) {
        channels.push({
          id: `contact-email-${String(index)}`,
          kind: 'email',
          label: line.replace(emailMatch[0], '').trim() || 'Email',
          href: `mailto:${emailMatch[1]}`,
        });
      } else if (urlMatch?.[1]) {
        const kind = classifyChannel(key, line, urlMatch[1]) ?? 'social';
        channels.push({
          id: `contact-url-${String(index)}`,
          kind,
          label: line.replace(urlMatch[0], '').trim() || kind,
          href: urlMatch[1],
        });
      }
    }
  }

  return channels;
}

function selectHero(page: PublicPageResponse): ContactHeroView | null {
  const blocks = sortContentBlocks(page.contentBlocks);
  const heroBlock = blocks.find((block) => block.type === 'HERO' || HERO_KEY.test(blockKey(block)));
  if (heroBlock && isSyntheticPlaceholderHero(heroBlock)) return null;
  const titleFromHero = heroBlock?.content?.trim();
  const title = titleFromHero ? firstLine(titleFromHero) : page.title?.trim();
  if (!title) return null;

  const mediaBlock = blocks.find(
    (block) =>
      block.type === 'IMAGE' &&
      resolveMediaUrl(block.content) &&
      (HERO_KEY.test(blockKey(block)) || /media|image/iu.test(blockKey(block))),
  );

  return {
    title,
    proposition: titleFromHero ? restLines(titleFromHero) : undefined,
    mediaSrc: resolveMediaUrl(mediaBlock?.content),
    mediaAlt: mediaBlock ? title : undefined,
  };
}

export function buildContactProjection(page: PublicPageResponse): ContactProjection {
  const blocks = sortContentBlocks(page.contentBlocks);
  const hero = selectHero(page);

  const channels: ContactChannel[] = [];
  const seen = new Set<string>();
  for (const block of blocks) {
    for (const channel of channelsFromBlock(block)) {
      const dedupe = `${channel.kind}:${channel.href}`;
      if (seen.has(dedupe)) continue;
      seen.add(dedupe);
      channels.push(channel);
    }
  }

  const introBlock = blocks.find(
    (block) =>
      INTRO_KEY.test(blockKey(block)) &&
      block.type !== 'HERO' &&
      block.type !== 'IMAGE' &&
      block.content?.trim(),
  );

  const remainingBlocks = blocks.filter((block) => {
    const key = blockKey(block);
    if (block.type === 'HERO' || HERO_KEY.test(key)) return false;
    if (block.type === 'IMAGE') return false;
    if (INTRO_KEY.test(key)) return false;
    if (PHONE_KEY.test(key) || EMAIL_KEY.test(key) || MAP_KEY.test(key) || SOCIAL_KEY.test(key)) {
      return false;
    }
    if (block.type === 'CONTACT_DETAILS') return false;
    if (channelsFromBlock(block).length > 0) return false;
    return true;
  });

  return {
    page,
    hero,
    channels,
    introHtml: introBlock?.content?.trim(),
    remainingBlocks,
  };
}
