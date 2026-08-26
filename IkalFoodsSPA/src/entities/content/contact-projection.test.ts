import { buildContactProjection } from './contact-projection';

import type { PublicPageResponse } from '@shared/api/generated/types.gen';

const sample: PublicPageResponse = {
  slug: 'contact',
  title: 'Contact Ikal',
  pageType: 'CONTACT',
  contentBlocks: [
    {
      blockKey: 'hero',
      type: 'HERO',
      sortOrder: 1,
      content: 'Contact Ikal\nPublic enquiries welcome',
    },
    {
      blockKey: 'contact-details',
      type: 'CONTACT_DETAILS',
      sortOrder: 2,
      content: 'Phone +966501234567\nhello@example.test\nhttps://instagram.com/ikal',
    },
    {
      blockKey: 'map-link',
      type: 'RICH_TEXT',
      sortOrder: 3,
      content: 'Map\nhttps://maps.google.com/?q=Abha',
    },
  ],
};

describe('contact projection (R-001–R-002)', () => {
  it('builds hero and only published channels', () => {
    const projection = buildContactProjection(sample);
    expect(projection.hero?.title).toBe('Contact Ikal');
    expect(projection.channels.some((channel) => channel.kind === 'phone')).toBe(true);
    expect(projection.channels.some((channel) => channel.kind === 'email')).toBe(true);
    expect(projection.channels.some((channel) => channel.kind === 'map')).toBe(true);
    expect(projection.channels.some((channel) => channel.kind === 'social')).toBe(true);
  });

  it('omits invented destinations when blocks lack values', () => {
    const empty = buildContactProjection({
      slug: 'contact',
      title: 'Contact',
      contentBlocks: [{ blockKey: 'hero', type: 'HERO', sortOrder: 1, content: 'Contact' }],
    });
    expect(empty.channels).toHaveLength(0);
  });

  it('suppresses local synthetic placeholder heroes', () => {
    const projection = buildContactProjection({
      ...sample,
      contentBlocks: [
        { blockKey: 'hero', type: 'HERO', sortOrder: 0, content: 'Synthetic Contact intro.' },
      ],
    });
    expect(projection.hero).toBeNull();
  });
});
