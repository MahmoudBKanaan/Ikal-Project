import {
  buildHomeProjection,
  isOfferLikeBlock,
  selectHomeCareersTeaser,
  selectHomeContactCta,
  selectHomeHero,
  selectHomeServices,
  selectHomeTrust,
} from './home-projection';
import { parsePublicPage } from './public-page-model';

import type { PublicPageResponse } from '@shared/api/generated/types.gen';

const samplePage: PublicPageResponse = {
  slug: 'home',
  title: 'Ikal Foods',
  pageType: 'HOME',
  contentBlocks: [
    {
      blockKey: 'hero',
      type: 'HERO',
      sortOrder: 1,
      content: 'Welcome to Ikal\nMulti-brand hospitality from Abha',
    },
    {
      blockKey: 'hero-image',
      type: 'IMAGE',
      sortOrder: 2,
      content: '/media/home-hero.jpg',
    },
    {
      blockKey: 'hero-cta',
      type: 'CALL_TO_ACTION',
      sortOrder: 3,
      content: 'Explore brands|/brands',
    },
    {
      blockKey: 'channel-ordering',
      type: 'FEATURE_LIST',
      sortOrder: 4,
      content: 'Digital ordering\nBrand apps where available\nAvailability varies by brand',
    },
    {
      blockKey: 'trust-abha',
      type: 'RICH_TEXT',
      sortOrder: 5,
      content: '<p>Published trust statement only.</p>',
    },
    {
      blockKey: 'careers-teaser',
      type: 'RICH_TEXT',
      sortOrder: 6,
      content: 'Join our teams\nCulture-focused openings\nView roles|/careers',
    },
    {
      blockKey: 'contact-panel',
      type: 'CALL_TO_ACTION',
      sortOrder: 7,
      content: 'Talk to us\nPublic enquiries\nContact|/contact',
    },
    {
      blockKey: 'home-offers-banner',
      type: 'FEATURE_LIST',
      sortOrder: 8,
      content: '50% off this week',
    },
    {
      blockKey: 'misc-story',
      type: 'RICH_TEXT',
      sortOrder: 9,
      content: '<p>Extra published block.</p>',
    },
  ],
};

describe('home projection (N-001–N-008)', () => {
  it('parses page envelopes and builds hero from backend blocks only', () => {
    const page = parsePublicPage({
      slug: 'home',
      title: 'Ikal',
      contentBlocks: samplePage.contentBlocks,
    });
    expect(page.slug).toBe('home');

    const hero = selectHomeHero(samplePage);
    expect(hero).toMatchObject({
      title: 'Welcome to Ikal',
      proposition: 'Multi-brand hospitality from Abha',
      mediaSrc: '/media/home-hero.jpg',
      primaryCta: { label: 'Explore brands', to: '/brands' },
    });
  });

  it('selects services, trust, careers, and contact from published keys only', () => {
    expect(selectHomeServices(samplePage)[0]?.title).toBe('Digital ordering');
    expect(selectHomeTrust(samplePage)?.blocks[0]?.content).toContain('Published trust');
    expect(selectHomeCareersTeaser(samplePage)).toMatchObject({
      title: 'Join our teams',
      ctaTo: '/careers',
    });
    expect(selectHomeContactCta(samplePage)).toMatchObject({
      title: 'Talk to us',
      actionTo: '/contact',
    });
  });

  it('N-008: suppresses offer-like blocks even when fixtures include them', () => {
    expect(
      isOfferLikeBlock({
        blockKey: 'home-offers-banner',
        type: 'FEATURE_LIST',
        content: '50% off',
        sortOrder: 1,
      }),
    ).toBe(true);

    const projection = buildHomeProjection(samplePage);
    expect(projection.offersSuppressed).toBe(true);
    expect(
      projection.remainingBlocks.some((block) => block.blockKey === 'home-offers-banner'),
    ).toBe(false);
    expect(projection.services.some((item) => /offer|50%/iu.test(item.title))).toBe(false);
    expect(projection.remainingBlocks.some((block) => block.blockKey === 'misc-story')).toBe(true);
  });

  it('supports empty content without inventing sections', () => {
    const empty: PublicPageResponse = { slug: 'home', title: 'Ikal', contentBlocks: [] };
    expect(selectHomeHero(empty)?.title).toBe('Ikal');
    expect(selectHomeServices(empty)).toEqual([]);
    expect(selectHomeTrust(empty)).toBeNull();
    expect(selectHomeCareersTeaser(empty)).toBeNull();
    expect(selectHomeContactCta(empty)).toBeNull();
    expect(buildHomeProjection(empty).offersSuppressed).toBe(false);
  });
});
