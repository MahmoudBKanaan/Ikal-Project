import { describe, expect, it } from 'vitest';

import { parsePublicJob } from './public-job-model';

describe('public job response adapter', () => {
  it('preserves the published application window and ordered question schema', () => {
    const job = parsePublicJob({
      id: '48d5259f-65ae-4313-847c-78acc33a55ba',
      title: 'Guest experience lead',
      description: 'Lead the guest journey.',
      requirements: 'Hospitality experience.',
      jobType: 'FULL_TIME',
      publishedAt: '2026-08-29T15:37:49Z',
      applicationsOpenAt: '2026-08-29T09:37:00Z',
      applicationsCloseAt: '2026-09-28T09:37:00Z',
      questions: [
        {
          id: '00000000-0000-4000-8000-000000000002',
          prompt: 'Which shift do you prefer?',
          responseType: 'SINGLE_CHOICE',
          required: false,
          options: ['Morning', 'Evening'],
          sortOrder: 1,
        },
        {
          id: '00000000-0000-4000-8000-000000000001',
          prompt: 'Why do you want this role?',
          responseType: 'LONG_TEXT',
          required: true,
          options: [],
          sortOrder: 0,
        },
      ],
    });

    expect(job.applicationsOpenAt).toBe('2026-08-29T09:37:00Z');
    expect(job.applicationsCloseAt).toBe('2026-09-28T09:37:00Z');
    expect(job.questions).toEqual([
      expect.objectContaining({
        id: '00000000-0000-4000-8000-000000000001',
        prompt: 'Why do you want this role?',
        required: true,
        sortOrder: 0,
      }),
      expect.objectContaining({
        id: '00000000-0000-4000-8000-000000000002',
        options: ['Morning', 'Evening'],
        sortOrder: 1,
      }),
    ]);
  });
});
