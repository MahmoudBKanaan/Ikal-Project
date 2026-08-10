import {
  buildJobDetailProjection,
  isJobCurrentlyApplicable,
  JOB_DETAIL_FORBIDDEN_COPY_PATTERN,
} from './job-detail-model';

import type { PublicJobResponse } from '@shared/api/generated/types.gen';

const openJob: PublicJobResponse = {
  id: 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1',
  title: 'Barista',
  description: 'Serve guests with care.\n\nMaintain station cleanliness.',
  requirements: 'Food safety certificate\nFriendly service mindset',
  jobType: 'FULL_TIME',
  publishedAt: '2026-06-01T00:00:00Z',
};

describe('job detail model (Q-009–Q-012)', () => {
  it('Q-010: builds summary and structured sections from backend fields', () => {
    const projection = buildJobDetailProjection(openJob);
    expect(projection).toMatchObject({
      id: openJob.id,
      title: 'Barista',
      isApplicable: true,
    });
    expect(projection?.sections.map((section) => section.kind)).toEqual([
      'overview',
      'requirements',
    ]);
    expect(projection?.sections[0]?.paragraphs.length).toBeGreaterThan(0);
  });

  it('Q-011: never invents salary, benefits, sponsorship, or promises', () => {
    const projection = buildJobDetailProjection(openJob);
    expect(projection?.inventsSalary).toBe(false);
    expect(projection?.inventsBenefits).toBe(false);
    expect(projection?.inventsSponsorship).toBe(false);
    expect(projection?.inventsClosingDate).toBe(false);
    expect(projection?.inventsResponsePromise).toBe(false);
    expect(JSON.stringify(projection)).not.toMatch(JOB_DETAIL_FORBIDDEN_COPY_PATTERN);
  });

  it('Q-012: applicability requires id and title from server', () => {
    expect(isJobCurrentlyApplicable(openJob)).toBe(true);
    expect(isJobCurrentlyApplicable({ title: 'No id' })).toBe(false);
    expect(buildJobDetailProjection({ id: 'x' })).toBeNull();
  });
});
