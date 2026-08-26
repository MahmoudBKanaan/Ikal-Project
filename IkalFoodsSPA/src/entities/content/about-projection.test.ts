import { buildAboutProjection } from './about-projection';

import type { PublicPageResponse } from '@shared/api/generated/types.gen';

const sampleAbout: PublicPageResponse = {
  slug: 'about',
  title: 'About Ikal',
  pageType: 'ABOUT',
  contentBlocks: [
    {
      blockKey: 'hero',
      type: 'HERO',
      sortOrder: 1,
      content: 'About Ikal\nFrom Abha to multi-brand hospitality',
    },
    {
      blockKey: 'origin-story',
      type: 'RICH_TEXT',
      sortOrder: 2,
      content: 'Our origin\nPublished origin narrative only.',
    },
    {
      blockKey: 'mission',
      type: 'RICH_TEXT',
      sortOrder: 3,
      content: 'Mission\nBuild clear, accessible brand experiences.',
    },
    {
      blockKey: 'customer-promise',
      type: 'RICH_TEXT',
      sortOrder: 4,
      content: 'Customer promise\nHospitality with clarity.',
    },
    {
      blockKey: 'multi-brand-strategy',
      type: 'RICH_TEXT',
      sortOrder: 5,
      content: 'Multi-brand strategy\nDistinct brands share standards.',
    },
    {
      blockKey: 'timeline-1',
      type: 'FEATURE_LIST',
      sortOrder: 6,
      content: 'Origin in Abha\nPlace-based beginnings.',
    },
    {
      blockKey: 'value-clarity',
      type: 'RICH_TEXT',
      sortOrder: 7,
      content: 'Clarity\nClear menus and channels.',
    },
    {
      blockKey: 'culture-teaser',
      type: 'RICH_TEXT',
      sortOrder: 8,
      content: 'Culture\nPeople-first workplace\nJoin us|/careers',
    },
    {
      blockKey: 'closing-cta',
      type: 'CALL_TO_ACTION',
      sortOrder: 9,
      content: 'Explore brands\nSee the portfolio\nView brands|/brands',
    },
    {
      blockKey: 'award-metrics',
      type: 'RICH_TEXT',
      sortOrder: 10,
      content: 'Won 12 awards in 2019',
    },
  ],
};

describe('about projection (O-001–O-003)', () => {
  it('maps published sections without inventing claims', () => {
    const projection = buildAboutProjection(sampleAbout);
    expect(projection.hero?.title).toBe('About Ikal');
    expect(projection.originStory?.title).toBe('Our origin');
    expect(projection.mission?.title).toBe('Mission');
    expect(projection.promise?.title).toBe('Customer promise');
    expect(projection.multiBrandStrategy?.title).toBe('Multi-brand strategy');
    expect(projection.timeline[0]?.title).toBe('Origin in Abha');
    expect(projection.values[0]?.title).toBe('Clarity');
    expect(projection.cultureTeaser).toMatchObject({ ctaTo: '/careers' });
    expect(projection.closingCta).toMatchObject({ actionTo: '/brands' });
  });

  it('O-003: drops claim-like inventable keys and does not inject founders/metrics', () => {
    const projection = buildAboutProjection(sampleAbout);
    expect(
      (projection.page.contentBlocks ?? []).some((block) => block.blockKey === 'award-metrics'),
    ).toBe(false);
    const serialized = JSON.stringify(projection);
    expect(serialized).not.toMatch(/founder|headcount|12 awards/iu);
  });

  it('suppresses local synthetic placeholder heroes', () => {
    const projection = buildAboutProjection({
      ...sampleAbout,
      contentBlocks: [
        { blockKey: 'hero', type: 'HERO', sortOrder: 0, content: 'Synthetic About hero.' },
        {
          blockKey: 'body',
          type: 'RICH_TEXT',
          sortOrder: 1,
          content: 'Synthetic origin and mission content.',
        },
      ],
    });
    expect(projection.hero).toBeNull();
    expect(projection.remainingBlocks).toHaveLength(0);
  });
});
