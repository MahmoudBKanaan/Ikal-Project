import {
  buildCareersJobList,
  filterJobsByQuery,
  filterJobsByType,
  jobTypeOptionsFromList,
  paginateJobs,
  sortJobsByNewest,
  CAREERS_CLIENT_PAGE_SIZE,
} from './careers-list-model';

import type { PublicJobResponse } from '@shared/api/generated/types.gen';

const jobs: PublicJobResponse[] = [
  {
    id: '1',
    title: 'Barista',
    description: 'Cafe role',
    jobType: 'FULL_TIME',
    publishedAt: '2026-01-01T00:00:00Z',
  },
  {
    id: '2',
    title: 'Cook',
    description: 'Kitchen',
    jobType: 'PART_TIME',
    publishedAt: '2026-06-01T00:00:00Z',
  },
  {
    id: '3',
    title: 'Host',
    jobType: 'FULL_TIME',
    publishedAt: '2026-03-01T00:00:00Z',
  },
];

describe('careers list model (Q-003–Q-007)', () => {
  it('Q-003: builds list items from published jobs only', () => {
    const items = buildCareersJobList(jobs);
    expect(items).toHaveLength(3);
    expect(items.map((item) => item.showApply)).toEqual([true, true, true]);
    expect(buildCareersJobList([{ title: 'No id' }])).toHaveLength(0);
  });

  it('sorts newest first and filters by job type', () => {
    const items = sortJobsByNewest(buildCareersJobList(jobs));
    expect(items[0]?.title).toBe('Cook');
    expect(filterJobsByType(items, 'FULL_TIME')).toHaveLength(2);
    expect(jobTypeOptionsFromList(items)).toEqual(['FULL_TIME', 'PART_TIME']);
  });

  it('matches partial and exact English job titles without case sensitivity', () => {
    const items = buildCareersJobList([
      { id: 'english', title: 'Restaurant Supervisor' },
      { id: 'other', title: 'Barista' },
    ]);

    expect(filterJobsByQuery(items, 're').map((item) => item.id)).toEqual(['english']);
    expect(filterJobsByQuery(items, 'RESTAURANT SUPERVISOR').map((item) => item.id)).toEqual([
      'english',
    ]);
  });

  it('matches partial Arabic titles across diacritics, tatweel, and alef variants', () => {
    const items = buildCareersJobList([
      { id: 'arabic', title: 'مُشرف إدارة المطعم' },
      { id: 'other', title: 'باريستا' },
    ]);

    expect(filterJobsByQuery(items, 'مش').map((item) => item.id)).toEqual(['arabic']);
    expect(filterJobsByQuery(items, 'مشرف اداره').map((item) => item.id)).toEqual(['arabic']);
  });

  it('Q-007: client paginate supports load-more windows', () => {
    const many = buildCareersJobList(
      Array.from({ length: CAREERS_CLIENT_PAGE_SIZE + 3 }, (_, index) => ({
        id: String(index),
        title: `Role ${String(index)}`,
        jobType: 'FULL_TIME' as const,
      })),
    );
    const page1 = paginateJobs(many, 1);
    expect(page1.visible).toHaveLength(CAREERS_CLIENT_PAGE_SIZE);
    expect(page1.hasMore).toBe(true);
    const page2 = paginateJobs(many, 2);
    expect(page2.visible).toHaveLength(CAREERS_CLIENT_PAGE_SIZE + 3);
    expect(page2.hasMore).toBe(false);
  });
});

describe('X-004 careers filter, sort, and paging pipeline', () => {
  it('applies type filter then newest sort then client page window', () => {
    const items = buildCareersJobList(jobs);
    const filtered = filterJobsByType(items, 'FULL_TIME');
    expect(filtered.map((item) => item.title).sort()).toEqual(['Barista', 'Host']);
    const sorted = sortJobsByNewest(filtered);
    expect(sorted.map((item) => item.title)).toEqual(['Host', 'Barista']);
    const page = paginateJobs(sorted, 1, 1);
    expect(page.visible).toHaveLength(1);
    expect(page.visible[0]?.title).toBe('Host');
    expect(page.hasMore).toBe(true);
    expect(page.total).toBe(2);
  });

  it('returns all items when filter is cleared', () => {
    const items = buildCareersJobList(jobs);
    expect(filterJobsByType(items, undefined)).toHaveLength(3);
  });
});
