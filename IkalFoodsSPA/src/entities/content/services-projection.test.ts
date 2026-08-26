import { buildServicesProjection, mapServiceIcon } from './services-projection';

import type { PublicPageResponse } from '@shared/api/generated/types.gen';

const sampleServices: PublicPageResponse = {
  slug: 'services',
  title: 'Services',
  pageType: 'SERVICES',
  contentBlocks: [
    {
      blockKey: 'hero',
      type: 'HERO',
      sortOrder: 1,
      content: 'Services\nPhysical and digital channels',
    },
    {
      blockKey: 'channel-in-branch',
      type: 'FEATURE_LIST',
      sortOrder: 2,
      content:
        'In-branch ordering\nOrder at participating locations\nAvailability varies by brand and location',
    },
    {
      blockKey: 'channel-drive-through',
      type: 'FEATURE_LIST',
      sortOrder: 3,
      content: 'Drive-through\nWhere offered by the brand\nSelected brands only',
    },
    {
      blockKey: 'digital-ordering-apps',
      type: 'FEATURE_LIST',
      sortOrder: 4,
      content:
        'Brand apps\nDedicated apps where a brand publishes them\nNot all brands have every channel\nOpen app|https://example.invalid/app',
    },
    {
      blockKey: 'digital-broken-link',
      type: 'FEATURE_LIST',
      sortOrder: 5,
      content: 'Partner site\nPublished partner destination\nVisit|javascript:alert(1)',
    },
    {
      blockKey: 'digital-guidance',
      type: 'RICH_TEXT',
      sortOrder: 6,
      content: 'Individual brands may offer websites or apps. Availability varies by brand.',
    },
    {
      blockKey: 'careers-route',
      type: 'RICH_TEXT',
      sortOrder: 7,
      content: 'Careers\nApplicant privacy-conscious recruitment\nView roles|/careers',
    },
    {
      blockKey: 'contact-route',
      type: 'RICH_TEXT',
      sortOrder: 8,
      content: 'Business enquiries\nGeneral topics welcome\nContact|/contact',
    },
    {
      blockKey: 'principle-clarity',
      type: 'RICH_TEXT',
      sortOrder: 9,
      content: 'Clarity\nStraightforward channel guidance',
    },
    {
      blockKey: 'closing-cta',
      type: 'CALL_TO_ACTION',
      sortOrder: 10,
      content: 'Talk to us\nPublic contact\nContact|/contact',
    },
    {
      blockKey: 'franchise-offer',
      type: 'FEATURE_LIST',
      sortOrder: 11,
      content: 'Franchise opportunities\nWe offer franchising nationwide',
    },
    {
      blockKey: 'investment-pitch',
      type: 'RICH_TEXT',
      sortOrder: 12,
      content: 'Investment opportunities with guaranteed returns',
    },
  ],
};

describe('services projection (O-005–O-011)', () => {
  it('renders service cards with icons and backend qualifiers', () => {
    const projection = buildServicesProjection(sampleServices);
    expect(projection.hero?.title).toBe('Services');
    expect(projection.serviceCards.length).toBeGreaterThanOrEqual(2);
    expect(projection.serviceCards[0]?.qualifier).toMatch(/varies|selected/i);
    expect(mapServiceIcon('channel-drive-through', 'Drive-through')).toBe('driveThrough');
    expect(mapServiceIcon('channel-in-branch', 'In-branch ordering')).toBe('storefront');
    expect(mapServiceIcon('digital-ordering-apps', 'Brand apps')).toBe('mobileApp');
    expect(mapServiceIcon('digital-partner-site', 'Partner website')).toBe('website');
    expect(
      mapServiceIcon(
        'service-restaurant-operations',
        'Restaurant and café operations\nIncludes drive-through service',
      ),
    ).toBe('restaurant');
    const channelIcons = [...projection.serviceCards, ...projection.digitalChannels].map(
      (card) => card.icon,
    );
    expect(new Set(channelIcons).size).toBe(channelIcons.length);
    expect(projection.careersCard?.ctaTo).toBe('/careers');
    expect(projection.contactCard?.ctaTo).toBe('/contact');
  });

  it('O-007/O-009: digital guidance is brand-specific; restricted claims suppressed', () => {
    const projection = buildServicesProjection(sampleServices);
    expect(projection.digitalGuidance).toMatch(/varies by brand/i);
    expect(projection.digitalChannels.every((card) => card.brandSpecificChannel)).toBe(true);
    expect(projection.restrictedClaimsSuppressed).toBe(true);
    expect(
      projection.serviceCards.some((card) => /franchise|investment|guarantee/i.test(card.title)),
    ).toBe(false);
    expect(
      (projection.page.contentBlocks ?? []).some((block) =>
        /franchise|investment/i.test(block.blockKey ?? ''),
      ),
    ).toBe(false);
  });

  it('O-011: classifies safe external vs unavailable destinations', () => {
    const projection = buildServicesProjection(sampleServices);
    const appCard = projection.digitalChannels.find((card) => card.id === 'digital-ordering-apps');
    expect(appCard?.externalHref).toMatch(/^https:\/\//u);
    expect(appCard?.destinationUnavailable).toBeFalsy();

    const broken = projection.digitalChannels.find((card) => card.id === 'digital-broken-link');
    expect(broken?.destinationUnavailable).toBe(true);
    expect(broken?.externalHref).toBeUndefined();
    expect(broken?.ctaTo).toBeUndefined();
  });

  it('O-009: intentionally authorized claim keys may remain in remaining content', () => {
    const page: PublicPageResponse = {
      ...sampleServices,
      contentBlocks: [
        {
          blockKey: 'authorized-franchise',
          type: 'RICH_TEXT',
          sortOrder: 1,
          content: 'Franchise programme\nPublished authorized programme details only.',
        },
      ],
    };
    const projection = buildServicesProjection(page);
    expect(projection.restrictedClaimsSuppressed).toBe(false);
    expect(
      projection.remainingBlocks.some((block) => block.blockKey === 'authorized-franchise'),
    ).toBe(true);
  });

  it('suppresses Arabic local synthetic placeholder heroes', () => {
    const projection = buildServicesProjection({
      ...sampleServices,
      contentBlocks: [
        { blockKey: 'hero', type: 'HERO', sortOrder: 0, content: 'واجهة خدمات اصطناعية.' },
      ],
    });
    expect(projection.hero).toBeNull();
  });
});
