/**
 * Frozen FAQ projection from published public page `faq` (T-011).
 * No dedicated FAQ API — uses getPage only (ROUTE_OPERATION_MAP).
 * Never invents Q&A content.
 */

import { blockKey, contentLines, firstLine, restLines } from '@entities/content/block-parsing';
import { isSyntheticPlaceholderHero, sortContentBlocks } from '@entities/content/public-page-model';

import type {
  PublicContentBlockResponse,
  PublicPageResponse,
} from '@shared/api/generated/types.gen';
import type { FAQItem } from '@shared/ui/faq/FAQAccordion';

const HERO_KEY = /^(hero|intro|faq[-_]?hero|lead)$/iu;
const FEATURED_KEY = /featured|highlight|popular|top[-_]?question/iu;
const CATEGORY_KEY = /category|topic|section|group/iu;
const FAQ_ITEM_KEY = /faq|question|qa|q[-_]?a/iu;
const CTA_KEY = /cta|contact|call[-_]?to[-_]?action/iu;

export type FaqCategory = Readonly<{
  id: string;
  label: string;
  items: readonly FAQItem[];
}>;

export type FaqProjection = Readonly<{
  pageTitle: string;
  intro?: string;
  featured: readonly FAQItem[];
  categories: readonly FaqCategory[];
  /** Flattened searchable items (featured + category items, de-duplicated by id). */
  allItems: readonly FAQItem[];
  contactCta: Readonly<{ label: string; to: '/contact' }> | null;
  inventsAnswers: false;
}>;

function slugId(label: string, index: number): string {
  const base = label
    .trim()
    .toLowerCase()
    .replace(/[^\p{L}\p{N}]+/gu, '-')
    .replace(/^-+|-+$/gu, '')
    .slice(0, 48);
  return base || `faq-${String(index + 1)}`;
}

/**
 * Parse Q&A pairs from published block content.
 * Formats supported (backend-authored):
 * - Blank-line separated pairs: first line question, remaining lines answer
 * - Pipe pairs: Question|Answer|Question|Answer
 */
function toAnswerHtml(answer: string): string {
  // Wrap plain text only — never invent answer substance (T-014).
  const trimmed = answer.trim();
  if (!trimmed) return '';
  return trimmed.includes('<') ? trimmed : `<p>${trimmed}</p>`;
}

export function parseFaqPairsFromContent(
  content: string,
  category: string | undefined,
  idPrefix: string,
): FAQItem[] {
  const trimmed = content.trim();
  if (!trimmed) return [];

  if (trimmed.includes('|')) {
    const parts = trimmed
      .split('|')
      .map((part) => part.trim())
      .filter(Boolean);
    const items: FAQItem[] = [];
    for (let index = 0; index + 1 < parts.length; index += 2) {
      const question = parts[index];
      const answer = parts[index + 1];
      if (!question || !answer) continue;
      const answerHtml = toAnswerHtml(answer);
      if (!answerHtml) continue;
      items.push(
        Object.freeze({
          id: `${idPrefix}-${slugId(question, index)}`,
          question,
          answerHtml,
          category,
        }),
      );
    }
    if (items.length > 0) return items;
  }

  const chunks = trimmed
    .split(/\n{2,}/u)
    .map((chunk) => chunk.trim())
    .filter(Boolean);
  const items: FAQItem[] = [];
  chunks.forEach((chunk, index) => {
    const lines = contentLines(chunk);
    if (lines.length === 0) return;
    const question = firstLine(chunk);
    const answer = restLines(chunk) ?? lines.slice(1).join('\n');
    if (!question || !answer) return;
    const answerHtml = toAnswerHtml(answer);
    if (!answerHtml) return;
    items.push(
      Object.freeze({
        id: `${idPrefix}-${slugId(question, index)}`,
        question,
        answerHtml,
        category,
      }),
    );
  });
  return items;
}

function categoryLabelFromKey(key: string, fallback: string): string {
  const match = /(?:category|topic|section)[-_]?(.+)$/iu.exec(key);
  if (match?.[1]) {
    return match[1].replaceAll(/[-_]+/gu, ' ').trim();
  }
  return fallback;
}

function isHero(block: PublicContentBlockResponse): boolean {
  return block.type === 'HERO' || HERO_KEY.test(blockKey(block));
}

function isCta(block: PublicContentBlockResponse): boolean {
  return block.type === 'CALL_TO_ACTION' || CTA_KEY.test(blockKey(block));
}

function isFeatured(block: PublicContentBlockResponse): boolean {
  return FEATURED_KEY.test(blockKey(block));
}

function isFaqContent(block: PublicContentBlockResponse): boolean {
  const key = blockKey(block);
  return (
    FAQ_ITEM_KEY.test(key) ||
    CATEGORY_KEY.test(key) ||
    FEATURED_KEY.test(key) ||
    block.type === 'FEATURE_LIST' ||
    block.type === 'RICH_TEXT'
  );
}

/**
 * Build FAQ view model from published page projection only (T-011).
 */
export function buildFaqProjection(page: PublicPageResponse): FaqProjection | null {
  const pageTitle = page.title?.trim();
  if (!pageTitle) return null;

  const blocks = sortContentBlocks(page.contentBlocks);
  let intro: string | undefined;
  const featured: FAQItem[] = [];
  const categories: FaqCategory[] = [];
  let contactCta: FaqProjection['contactCta'] = null;
  let pairIndex = 0;

  for (const block of blocks) {
    const key = blockKey(block);
    const content = block.content?.trim() ?? '';

    if (isHero(block)) {
      if (isSyntheticPlaceholderHero(block)) continue;
      intro =
        restLines(content) ?? (contentLines(content).length > 1 ? restLines(content) : undefined);
      if (!intro && content && !pageTitle.includes(firstLine(content))) {
        const body = restLines(content);
        intro = body;
      }
      continue;
    }

    if (isCta(block)) {
      // T-014: only use backend-authored CTA label; never invent copy.
      const label = firstLine(content);
      if (label) {
        contactCta = Object.freeze({ label, to: '/contact' as const });
      }
      continue;
    }

    if (!isFaqContent(block) || !content) continue;

    if (isFeatured(block)) {
      featured.push(
        ...parseFaqPairsFromContent(content, 'featured', `featured-${String(pairIndex++)}`),
      );
      continue;
    }

    if (CATEGORY_KEY.test(key) || block.type === 'FEATURE_LIST' || FAQ_ITEM_KEY.test(key)) {
      const label = categoryLabelFromKey(key, firstLine(content) || 'FAQ');
      // If first line looks like a category title (no answer pair), use remaining content.
      let body = content;
      let categoryLabel = label;
      if (CATEGORY_KEY.test(key)) {
        categoryLabel = categoryLabelFromKey(key, label);
      } else if (block.type === 'FEATURE_LIST' && restLines(content)) {
        // Prefer blockKey-derived label; keep full content as pairs.
        categoryLabel = categoryLabelFromKey(key, key || 'General');
      }
      const items = parseFaqPairsFromContent(
        body,
        categoryLabel,
        `cat-${slugId(categoryLabel, pairIndex++)}`,
      );
      if (items.length === 0 && restLines(content)) {
        // First line is category title, rest are pairs
        categoryLabel = firstLine(content);
        body = restLines(content) ?? '';
        const nested = parseFaqPairsFromContent(
          body,
          categoryLabel,
          `cat-${slugId(categoryLabel, pairIndex++)}`,
        );
        if (nested.length > 0) {
          categories.push(
            Object.freeze({
              id: slugId(categoryLabel, pairIndex),
              label: categoryLabel,
              items: nested,
            }),
          );
        }
        continue;
      }
      if (items.length > 0) {
        categories.push(
          Object.freeze({
            id: slugId(categoryLabel, pairIndex),
            label: categoryLabel,
            items,
          }),
        );
      }
      continue;
    }

    // Dev seed / CMS often publish Q&A as plain RICH_TEXT body (blockKey "body").
    // Parse pairs without inventing answers; skip when no Question|Answer structure.
    if (block.type === 'RICH_TEXT') {
      const items = parseFaqPairsFromContent(content, undefined, `body-${String(pairIndex++)}`);
      if (items.length > 0) {
        featured.push(...items);
      }
    }
  }

  const seen = new Set<string>();
  const allItems: FAQItem[] = [];
  for (const item of [...featured, ...categories.flatMap((category) => category.items)]) {
    if (seen.has(item.id)) continue;
    seen.add(item.id);
    allItems.push(item);
  }

  // T-013/T-014: no Q&A pairs ⇒ no usable projection (never invent answers).
  if (allItems.length === 0) {
    return null;
  }

  return Object.freeze({
    pageTitle,
    intro,
    featured: Object.freeze(featured),
    categories: Object.freeze(categories),
    allItems: Object.freeze(allItems),
    contactCta,
    inventsAnswers: false as const,
  });
}

export function filterFaqItems(
  items: readonly FAQItem[],
  query: string,
  categoryId: string | null,
): FAQItem[] {
  const normalized = query.trim().toLowerCase();
  return items.filter((item) => {
    if (categoryId && item.category !== categoryId && categoryId !== 'featured') {
      // category filter by label stored on item.category
      if (item.category?.toLowerCase() !== categoryId.toLowerCase()) return false;
    }
    if (categoryId === 'featured') {
      // featured filter applied by caller with featured list
    }
    if (!normalized) return true;
    const haystack = `${item.question} ${item.answerHtml}`.toLowerCase();
    return haystack.includes(normalized);
  });
}
