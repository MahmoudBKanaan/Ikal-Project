import { buildFaqProjection, filterFaqItems, parseFaqPairsFromContent } from './faq-projection';

describe('faq-projection (T-011)', () => {
  it('parses pipe and blank-line Q&A pairs from published content', () => {
    const pipe = parseFaqPairsFromContent(
      'How do I apply?|Use Careers.|How do I contact?|Open Contact.',
      'General',
      'g',
    );
    expect(pipe).toHaveLength(2);
    expect(pipe[0]?.question).toBe('How do I apply?');

    const blank = parseFaqPairsFromContent(
      'What brands exist?\nSee Brands.\n\nWhere are jobs?\nSee Careers.',
      'Browse',
      'b',
    );
    expect(blank).toHaveLength(2);
  });

  it('builds projection from faq page blocks without inventing answers', () => {
    const projection = buildFaqProjection({
      slug: 'faq',
      title: 'FAQ',
      pageType: 'FAQ',
      contentBlocks: [
        {
          blockKey: 'faq-featured',
          type: 'FEATURE_LIST',
          sortOrder: 1,
          content: 'How do I apply?|Visit Careers and open a published role.',
        },
        {
          blockKey: 'faq-category-orders',
          type: 'FEATURE_LIST',
          sortOrder: 2,
          content: 'Can I order online?|Only when a brand publishes digital ordering.',
        },
        {
          blockKey: 'contact-cta',
          type: 'CALL_TO_ACTION',
          sortOrder: 3,
          content: 'Still need help?',
        },
      ],
    });
    expect(projection?.inventsAnswers).toBe(false);
    expect(projection?.featured.length).toBe(1);
    expect(projection?.categories.length).toBeGreaterThanOrEqual(1);
    expect(projection?.allItems.length).toBeGreaterThanOrEqual(2);
    expect(projection?.contactCta?.to).toBe('/contact');
  });

  it('T-013/T-014: returns null when no Q&A pairs exist (no fabrication)', () => {
    expect(
      buildFaqProjection({
        slug: 'faq',
        title: 'FAQ',
        pageType: 'FAQ',
        contentBlocks: [{ blockKey: 'hero', type: 'HERO', content: 'Welcome only', sortOrder: 1 }],
      }),
    ).toBeNull();
  });

  it('parses Q&A pairs from plain RICH_TEXT body blocks (dev seed shape)', () => {
    const projection = buildFaqProjection({
      slug: 'faq',
      title: 'Frequently asked questions — development',
      pageType: 'FAQ',
      contentBlocks: [
        {
          blockKey: 'hero',
          type: 'HERO',
          sortOrder: 0,
          content: 'Synthetic FAQ introduction for local development.',
        },
        {
          blockKey: 'body',
          type: 'RICH_TEXT',
          sortOrder: 1,
          content:
            'How do I apply for a job?|Open Careers and submit.|How do I contact?|Use the Contact form.',
        },
      ],
    });
    expect(projection).not.toBeNull();
    expect(projection?.allItems.length).toBe(2);
    expect(projection?.pageTitle).toMatch(/Frequently asked/i);
    expect(projection?.intro).toBeUndefined();
  });

  it('filters items by search query', () => {
    const items = parseFaqPairsFromContent(
      'Alpha question|Answer A.|Beta question|Answer B.',
      'G',
      'x',
    );
    expect(filterFaqItems(items, 'beta', null)).toHaveLength(1);
    expect(filterFaqItems(items, '', null)).toHaveLength(2);
  });
});
