import { isSafeHttpUrl } from '@shared/ui/content/safe-html';

import type { PublicContentBlockResponse } from '@shared/api/generated/types.gen';
import type { HeroCta } from '@shared/ui/content/HeroSection';

export function blockKey(block: PublicContentBlockResponse): string {
  return block.blockKey?.trim() ?? '';
}

export function firstLine(text: string): string {
  return text.split(/\r?\n/u).map((line) => line.trim()).find(Boolean) ?? text.trim();
}

export function restLines(text: string): string | undefined {
  const lines = text
    .split(/\r?\n/u)
    .map((line) => line.trim())
    .filter(Boolean);
  if (lines.length < 2) return undefined;
  return lines.slice(1).join('\n');
}

export function contentLines(content: string): string[] {
  return content
    .split(/\r?\n/u)
    .map((line) => line.trim())
    .filter(Boolean);
}

/** Destination resolved from published CTA content (O-011). */
export type ResolvedDestination = Readonly<{
  label: string;
  kind: 'internal' | 'external' | 'unavailable';
  /** Internal path (`/brands`) or absolute http(s) URL. */
  href?: string;
}>;

export function classifyDestinationHref(href: string | null | undefined): {
  kind: ResolvedDestination['kind'];
  href?: string;
} {
  const trimmed = href?.trim() ?? '';
  if (!trimmed) return { kind: 'unavailable' };
  if (trimmed.startsWith('/') && !trimmed.startsWith('//')) {
    return { kind: 'internal', href: trimmed };
  }
  if (isSafeHttpUrl(trimmed) && /^https?:\/\//iu.test(trimmed)) {
    return { kind: 'external', href: trimmed };
  }
  return { kind: 'unavailable' };
}

export function extractDestinations(html: string): ResolvedDestination[] {
  if (typeof document === 'undefined') return [];
  const template = document.createElement('template');
  template.innerHTML = html;
  const destinations: ResolvedDestination[] = [];
  template.content.querySelectorAll('a[href]').forEach((anchor) => {
    const label = anchor.textContent.trim();
    if (!label) return;
    const classified = classifyDestinationHref(anchor.getAttribute('href'));
    destinations.push({
      label,
      kind: classified.kind,
      href: classified.href,
    });
  });
  return destinations;
}

export function parsePipeDestinations(content: string): ResolvedDestination[] {
  const parts = content
    .split('|')
    .map((part) => part.trim())
    .filter(Boolean);
  const destinations: ResolvedDestination[] = [];
  for (let index = 0; index + 1 < parts.length; index += 2) {
    const label = parts[index];
    const to = parts[index + 1];
    if (!label || !to) continue;
    const classified = classifyDestinationHref(to);
    destinations.push({
      label,
      kind: classified.kind,
      href: classified.href,
    });
  }
  return destinations;
}

export function collectDestinations(content: string): ResolvedDestination[] {
  const fromHtml = extractDestinations(content);
  if (fromHtml.length > 0) return fromHtml;
  return parsePipeDestinations(content);
}

function toInternalCta(destination: ResolvedDestination): HeroCta | null {
  if (destination.kind !== 'internal' || !destination.href) return null;
  return { label: destination.label, to: destination.href };
}

export function extractInternalCtas(html: string): HeroCta[] {
  return extractDestinations(html)
    .map(toInternalCta)
    .filter((cta): cta is HeroCta => cta !== null);
}

export function parsePipeCtas(content: string): HeroCta[] {
  return parsePipeDestinations(content)
    .map(toInternalCta)
    .filter((cta): cta is HeroCta => cta !== null);
}

export function collectCtas(content: string): HeroCta[] {
  return collectDestinations(content)
    .map(toInternalCta)
    .filter((cta): cta is HeroCta => cta !== null);
}

export function resolveMediaUrl(content: string | undefined): string | undefined {
  const trimmed = content?.trim();
  if (!trimmed) return undefined;
  if (isSafeHttpUrl(trimmed) || trimmed.startsWith('/')) return trimmed;
  return undefined;
}

/**
 * Strip only known claim-injection markers from frontend presentation.
 * Never invent replacement facts (O-003).
 */
export function isClaimLikeInventableKey(key: string): boolean {
  return /award|metric|headcount|founder|investment|rating|guarantee|franchise[-_]?claim/iu.test(
    key,
  );
}

/**
 * Franchising / investment / wholesale / guarantee advertising (O-009).
 * Allowed only when the block key is intentionally authorized in published CMS data.
 */
const RESTRICTED_CLAIM = /franchise|franchising|investment|wholesale|guarantee|guaranteed/iu;

export function isIntentionallyAuthorizedClaimBlock(block: PublicContentBlockResponse): boolean {
  return /^authorized[-_](franchise|investment|wholesale|guarantee)/iu.test(blockKey(block));
}

export function isRestrictedBusinessClaimBlock(block: PublicContentBlockResponse): boolean {
  if (isIntentionallyAuthorizedClaimBlock(block)) return false;
  const key = blockKey(block);
  const content = block.content ?? '';
  return RESTRICTED_CLAIM.test(key) || RESTRICTED_CLAIM.test(content);
}
