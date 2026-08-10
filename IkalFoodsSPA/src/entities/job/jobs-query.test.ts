import {
  careersSearchToRouter,
  parseCareersSearch,
  sanitizeJobsQuery,
  serializeJobsListQuery,
} from './jobs-query';

describe('jobs query serialization (Q-002)', () => {
  it('serializes only the OpenAPI query field', () => {
    expect(
      serializeJobsListQuery({
        query: 'barista',
        jobType: 'FULL_TIME',
        page: 3,
      }),
    ).toEqual({ query: 'barista' });
    expect(Object.keys(serializeJobsListQuery({ query: 'x', jobType: 'PART_TIME', page: 2 }))).toEqual([
      'query',
    ]);
  });

  it('omits empty query and never invents filter/sort/page/size keys', () => {
    const empty = serializeJobsListQuery({});
    expect(empty).toEqual({});
    expect(empty).not.toHaveProperty('filter');
    expect(empty).not.toHaveProperty('sort');
    expect(empty).not.toHaveProperty('page');
    expect(empty).not.toHaveProperty('size');
  });

  it('sanitizes and bounds query text', () => {
    expect(sanitizeJobsQuery('  hello\u0000world  ')).toBe('helloworld');
    expect(sanitizeJobsQuery('a'.repeat(200))?.length).toBe(120);
  });

  it('parses allowlisted client search state', () => {
    expect(
      parseCareersSearch({ query: 'chef', jobType: 'FULL_TIME', page: '2', evil: '1' }),
    ).toEqual({ query: 'chef', jobType: 'FULL_TIME', page: 2 });
    expect(parseCareersSearch({ jobType: 'NOT_A_TYPE' }).jobType).toBeUndefined();
  });
});

describe('X-004 Careers search, filter, sort, paging, and query serialization', () => {
  it('serializes API query separately from client-only filter and page', () => {
    const search = parseCareersSearch({
      query: '  barista  ',
      jobType: 'PART_TIME',
      page: '3',
      sort: 'newest',
      size: '50',
    });
    expect(search).toEqual({ query: 'barista', jobType: 'PART_TIME', page: 3 });
    // OpenAPI list payload: only `query`.
    expect(serializeJobsListQuery(search)).toEqual({ query: 'barista' });
    // Router URL may retain client refine + page for restore (not API sort/size).
    expect(careersSearchToRouter(search)).toEqual({
      query: 'barista',
      jobType: 'PART_TIME',
      page: '3',
    });
  });

  it('drops page=1 from router search and rejects unknown job types', () => {
    expect(careersSearchToRouter({ query: 'x', page: 1 })).toEqual({ query: 'x' });
    expect(parseCareersSearch({ jobType: 'FREELANCE', page: 'not-a-number' })).toEqual({
      query: undefined,
      jobType: undefined,
      page: undefined,
    });
  });

  it('never serializes invented filter/sort/page/size onto the OpenAPI list request', () => {
    const payload = serializeJobsListQuery({
      query: 'host',
      jobType: 'FULL_TIME',
      page: 9,
    });
    expect(payload).toEqual({ query: 'host' });
    expect(Object.keys(payload).sort()).toEqual(['query']);
  });
});
