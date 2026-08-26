import type {
  PublicContentBlockResponse,
  PublicPageResponse,
} from '@shared/api/generated/types.gen';

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function asString(value: unknown): string | undefined {
  return typeof value === 'string' && value.trim().length > 0 ? value.trim() : undefined;
}

/** Parse the `data` field of a successful public page envelope. */
export function parsePublicPage(data: unknown): PublicPageResponse {
  if (!isRecord(data)) {
    throw new Error('Public page projection must be an object.');
  }

  const contentBlocks = Array.isArray(data.contentBlocks)
    ? data.contentBlocks.filter(isRecord).map((block): PublicContentBlockResponse => ({
        blockKey: asString(block.blockKey),
        content: asString(block.content) ?? '',
        type: asString(block.type) as PublicContentBlockResponse['type'],
        sortOrder: typeof block.sortOrder === 'number' ? block.sortOrder : 0,
      }))
    : [];

  return {
    slug: asString(data.slug),
    title: asString(data.title),
    pageType: asString(data.pageType) as PublicPageResponse['pageType'],
    publishedAt: asString(data.publishedAt),
    contentBlocks,
  };
}

export function sortContentBlocks(
  blocks: readonly PublicContentBlockResponse[] | undefined,
): PublicContentBlockResponse[] {
  if (!blocks?.length) return [];
  return [...blocks].sort((left, right) => (left.sortOrder ?? 0) - (right.sortOrder ?? 0));
}

/** Identify explicit bilingual placeholder blocks used by local seed pages. */
export function isSyntheticPlaceholderBlock(block: PublicContentBlockResponse): boolean {
  const content = block.content?.trim() ?? '';
  return /^synthetic\b/iu.test(content) || /^.{0,48}اصطناع/iu.test(content);
}

export function isSyntheticPlaceholderHero(block: PublicContentBlockResponse): boolean {
  return block.type === 'HERO' && isSyntheticPlaceholderBlock(block);
}
