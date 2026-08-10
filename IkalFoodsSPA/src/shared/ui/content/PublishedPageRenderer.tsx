import { classNames } from '@shared/ui/class-names';

import { HeroSection } from './HeroSection';
import { SafeHtml } from './SafeHtml';

import type { PublicContentBlockResponse, PublicPageResponse } from '@shared/api/generated/types.gen';
import type { ReactNode } from 'react';

export type PublishedPageRendererProps = {
  page: PublicPageResponse;
  className?: string;
  /**
   * Heading level for the first structural block title.
   * Route-level pages should pass 2 when they already render an h1.
   */
  baseHeadingLevel?: 2 | 3;
  /** Optional custom render for a block type; return null to fall back. */
  renderBlock?: (block: PublicContentBlockResponse, context: BlockRenderContext) => ReactNode;
  /** When true, page.title is rendered as the section title at baseHeadingLevel. */
  showPageTitle?: boolean;
};

export type BlockRenderContext = Readonly<{
  headingLevel: 2 | 3 | 4;
  index: number;
}>;

function sortBlocks(
  blocks: readonly PublicContentBlockResponse[] | undefined,
): PublicContentBlockResponse[] {
  if (!blocks?.length) return [];
  return [...blocks].sort((left, right) => (left.sortOrder ?? 0) - (right.sortOrder ?? 0));
}

function clampHeading(level: number): 2 | 3 | 4 {
  if (level <= 2) return 2;
  if (level === 3) return 3;
  return 4;
}

/**
 * Ordered published content blocks with heading control and safe HTML (M-011).
 * Business content must come from the page projection — no invented copy.
 */
export function PublishedPageRenderer({
  baseHeadingLevel = 2,
  className,
  page,
  renderBlock,
  showPageTitle = false,
}: PublishedPageRendererProps) {
  const blocks = sortBlocks(page.contentBlocks);
  const TitleTag = baseHeadingLevel === 2 ? 'h2' : 'h3';

  return (
    <div className={classNames('published-page', className)} data-page-type={page.pageType}>
      {showPageTitle && page.title ? (
        <TitleTag className="published-page__title type-headline-medium">{page.title}</TitleTag>
      ) : null}

      <div className="published-page__blocks">
        {blocks.map((block, index) => {
          const headingLevel = clampHeading(baseHeadingLevel + (index === 0 ? 0 : 1));
          const custom = renderBlock?.(block, { headingLevel, index });
          if (custom !== undefined && custom !== null) {
            return (
              <div
                className="published-page__block"
                data-block-key={block.blockKey}
                data-block-type={block.type}
                key={block.blockKey ?? `block-${String(index)}`}
              >
                {custom}
              </div>
            );
          }

          return (
            <PublishedBlock
              baseHeadingLevel={baseHeadingLevel}
              block={block}
              headingLevel={headingLevel}
              key={block.blockKey ?? `block-${String(index)}`}
            />
          );
        })}
      </div>
    </div>
  );
}

function PublishedBlock({
  block,
  headingLevel,
}: {
  block: PublicContentBlockResponse;
  headingLevel: 2 | 3 | 4;
  baseHeadingLevel: 2 | 3;
}) {
  const type = block.type ?? 'RICH_TEXT';
  const content = block.content ?? '';

  if (type === 'HERO') {
    return (
      <div
        className="published-page__block"
        data-block-key={block.blockKey}
        data-block-type={type}
      >
        <HeroSection headingLevel={2} title={content} />
      </div>
    );
  }

  if (type === 'IMAGE') {
    // Content may be a URL when backend provides one; never invent media.
    if (!content || (!/^https?:\/\//iu.test(content) && !content.startsWith('/'))) {
      return null;
    }
    return (
      <figure
        className="published-page__block published-page__figure"
        data-block-key={block.blockKey}
        data-block-type={type}
      >
        <img alt="" className="published-page__image" decoding="async" loading="lazy" src={content} />
      </figure>
    );
  }

  if (type === 'CALL_TO_ACTION') {
    return (
      <div
        className="published-page__block published-page__cta-block"
        data-block-key={block.blockKey}
        data-block-type={type}
      >
        <SafeHtml
          baseHeadingLevel={headingLevel}
          className="published-page__rich-text"
          demoteHeadings
          html={content}
        />
      </div>
    );
  }

  // RICH_TEXT, IMAGE_TEXT, FEATURE_LIST, BRAND_GRID, CONTACT_DETAILS, default
  return (
    <section
      className="published-page__block published-page__rich-block"
      data-block-key={block.blockKey}
      data-block-type={type}
    >
      <SafeHtml
        baseHeadingLevel={headingLevel}
        className="published-page__rich-text"
        demoteHeadings
        html={content}
      />
    </section>
  );
}
